package com.example.level

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

class LevelViewModel(application: Application) : AndroidViewModel(application) {

    private val feedbackManager = LevelFeedbackManager(application)
    private val calibrationStore = CalibrationStore(application)
    private val sensorManager = LevelSensorManager(
        context = application,
        onReading = { reading -> onSensorReading(reading) },
        onGyroSample = { sample -> onGyroSample(sample) },
    )

    private val initialCalibration = calibrationStore.load().also {
        sensorManager.applyCalibration(it)
    }

    private val _uiState = MutableStateFlow(
        LevelUiState(
            soundOn = true,
            hapticOn = true,
            sensorAvailable = sensorManager.isAvailable,
            calibration = CalibrationUiState(
                data = initialCalibration,
                hasGyroscope = sensorManager.hasGyroscope,
            ),
        ),
    )
    val uiState: StateFlow<LevelUiState> = _uiState.asStateFlow()

    private var wasLevel: Boolean = true
    private var lastAutoFeedbackMs: Long = 0L
    private var lastDialogGyroEmitMs: Long = 0L

    private var calibrationJob: Job? = null
    private var isCollectingCalibrationSamples: Boolean = false

    private val collectedAccelX = mutableListOf<Float>()
    private val collectedAccelY = mutableListOf<Float>()
    private val collectedGyroX = mutableListOf<Float>()
    private val collectedGyroY = mutableListOf<Float>()
    private val collectedGyroZ = mutableListOf<Float>()

    private var latestUncalX: Float = 0f
    private var latestUncalY: Float = 0f
    private var baselineAccelX: Float? = null
    private var baselineAccelY: Float? = null
    private var unstableDetected: Boolean = false

    fun startSensors() {
        sensorManager.start()
    }

    fun stopSensors() {
        sensorManager.stop()
    }

    private fun onGyroSample(sample: GyroSample) {
        if (isCollectingCalibrationSamples) {
            if (abs(sample.wxDegPerSec) > MAX_STILL_GYRO_DEG_PER_SEC ||
                abs(sample.wyDegPerSec) > MAX_STILL_GYRO_DEG_PER_SEC ||
                abs(sample.wzDegPerSec) > MAX_STILL_GYRO_DEG_PER_SEC
            ) {
                unstableDetected = true
            } else {
                collectedGyroX.add(sample.wxDegPerSec)
                collectedGyroY.add(sample.wyDegPerSec)
                collectedGyroZ.add(sample.wzDegPerSec)
            }
        }

        if (_uiState.value.calibration.isDialogVisible) {
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastDialogGyroEmitMs >= DIALOG_GYRO_EMIT_INTERVAL_MS) {
                lastDialogGyroEmitMs = nowMs
                _uiState.update { state ->
                    state.copy(
                        calibration = state.calibration.copy(
                            liveGyroX = sample.wxDegPerSec,
                            liveGyroY = sample.wyDegPerSec,
                            liveGyroZ = sample.wzDegPerSec,
                            liveSamplesCollected = collectedAccelX.size + collectedGyroX.size,
                        ),
                    )
                }
            }
        }
    }

    private fun onSensorReading(reading: SensorTiltReading) {
        latestUncalX = reading.uncalibratedXDeg
        latestUncalY = reading.uncalibratedYDeg

        if (isCollectingCalibrationSamples) {
            val baseX = baselineAccelX
            val baseY = baselineAccelY
            if (baseX == null || baseY == null) {
                baselineAccelX = reading.uncalibratedXDeg
                baselineAccelY = reading.uncalibratedYDeg
                collectedAccelX.add(reading.uncalibratedXDeg)
                collectedAccelY.add(reading.uncalibratedYDeg)
            } else if (
                abs(reading.uncalibratedXDeg - baseX) > MAX_STILL_TILT_DELTA_DEG ||
                abs(reading.uncalibratedYDeg - baseY) > MAX_STILL_TILT_DELTA_DEG
            ) {
                unstableDetected = true
            } else {
                collectedAccelX.add(reading.uncalibratedXDeg)
                collectedAccelY.add(reading.uncalibratedYDeg)
            }
        }

        val current = _uiState.value
        if (current.held) return

        val next = current.copy(
            rawX = reading.xDeg,
            rawY = reading.yDeg,
            deviceIsUpright = reading.isUpright,
        )
        commitState(next)
    }

    fun selectMode(mode: LevelMode) {
        val current = _uiState.value
        if (current.mode == mode) return
        if (current.hapticOn) feedbackManager.triggerHaptic()
        commitState(current.copy(mode = mode))
    }

    fun toggleSound() {
        val nextSound = !_uiState.value.soundOn
        _uiState.update { it.copy(soundOn = nextSound) }
        if (nextSound) {
            feedbackManager.playLevelBeep()
        }
    }

    fun toggleHaptic() {
        val nextHaptic = !_uiState.value.hapticOn
        _uiState.update { it.copy(hapticOn = nextHaptic) }
        if (nextHaptic) {
            feedbackManager.triggerHaptic(strong = true)
        }
    }

    fun toggleZeroCalibration() {
        val current = _uiState.value
        if (current.held) return

        val isAlreadyZeroedAtCurrent =
            abs(current.zeroX - current.rawX) < LevelUiState.DISPLAY_ZERO_THRESHOLD_DEG &&
                abs(current.zeroY - current.rawY) < LevelUiState.DISPLAY_ZERO_THRESHOLD_DEG &&
                (abs(current.rawX) >= LevelUiState.DISPLAY_ZERO_THRESHOLD_DEG ||
                    abs(current.rawY) >= LevelUiState.DISPLAY_ZERO_THRESHOLD_DEG)

        val next = if (isAlreadyZeroedAtCurrent) {
            current.copy(zeroX = 0f, zeroY = 0f)
        } else {
            current.copy(zeroX = current.rawX, zeroY = current.rawY)
        }
        if (next.hapticOn) feedbackManager.triggerHaptic(strong = true)
        commitState(next)
    }

    fun toggleHold() {
        val current = _uiState.value
        if (current.hapticOn) feedbackManager.triggerHaptic(strong = true)
        _uiState.update { it.copy(held = !it.held) }
    }

    fun openCalibrationDialog() {
        _uiState.update { state ->
            state.copy(
                calibration = state.calibration.copy(
                    isDialogVisible = true,
                    phase = CalibrationPhase.IDLE,
                    progress = 0f,
                    liveSamplesCollected = 0,
                ),
            )
        }
    }

    fun dismissCalibrationDialog() {
        cancelCalibrationInternal()
        _uiState.update { state ->
            state.copy(
                calibration = state.calibration.copy(
                    isDialogVisible = false,
                    phase = CalibrationPhase.IDLE,
                    progress = 0f,
                    liveSamplesCollected = 0,
                ),
            )
        }
    }

    fun cancelCalibration() {
        cancelCalibrationInternal()
        _uiState.update { state ->
            state.copy(
                calibration = state.calibration.copy(
                    phase = CalibrationPhase.IDLE,
                    progress = 0f,
                    liveSamplesCollected = 0,
                ),
            )
        }
    }

    fun startGyroCalibration() {
        cancelCalibrationInternal()
        clearSampleBuffers()
        isCollectingCalibrationSamples = true
        sensorManager.isCalibrationCollecting = true

        _uiState.update { state ->
            state.copy(
                held = false,
                calibration = state.calibration.copy(
                    phase = CalibrationPhase.CALIBRATING,
                    progress = 0f,
                    liveSamplesCollected = 0,
                ),
            )
        }

        calibrationJob = viewModelScope.launch {
            var elapsedMs = 0L
            while (elapsedMs < CALIBRATION_DURATION_MS) {
                delay(CALIBRATION_TICK_MS)

                if (unstableDetected) {
                    unstableDetected = false
                    clearSampleBuffers()
                    elapsedMs = 0L
                    _uiState.update { state ->
                        state.copy(
                            calibration = state.calibration.copy(
                                phase = CalibrationPhase.UNSTABLE,
                                progress = 0f,
                                liveSamplesCollected = 0,
                            ),
                        )
                    }
                    continue
                }

                elapsedMs += CALIBRATION_TICK_MS
                val progress = (elapsedMs.toFloat() / CALIBRATION_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                val count = collectedAccelX.size + collectedGyroX.size
                _uiState.update { state ->
                    state.copy(
                        calibration = state.calibration.copy(
                            phase = CalibrationPhase.CALIBRATING,
                            progress = progress,
                            liveSamplesCollected = count,
                        ),
                    )
                }
            }

            finalizeCalibration()
        }
    }

    fun resetGyroCalibration() {
        cancelCalibrationInternal()
        calibrationStore.clear()
        val cleared = GyroCalibrationData()
        sensorManager.applyCalibration(cleared)

        val current = _uiState.value
        if (current.hapticOn) feedbackManager.triggerHaptic()

        _uiState.update { state ->
            state.copy(
                zeroX = 0f,
                zeroY = 0f,
                rawX = latestUncalX,
                rawY = latestUncalY,
                calibration = state.calibration.copy(
                    data = cleared,
                    phase = CalibrationPhase.IDLE,
                    progress = 0f,
                    liveSamplesCollected = 0,
                ),
            )
        }
    }

    private fun finalizeCalibration() {
        isCollectingCalibrationSamples = false
        sensorManager.isCalibrationCollecting = false

        val accelCount = collectedAccelX.size
        val gyroCount = collectedGyroX.size

        if (accelCount == 0 && gyroCount == 0) {
            _uiState.update { state ->
                state.copy(
                    calibration = state.calibration.copy(
                        phase = CalibrationPhase.NO_SENSOR_DATA,
                        progress = 1f,
                        liveSamplesCollected = 0,
                    ),
                )
            }
            return
        }

        val meanTiltX = if (accelCount > 0) collectedAccelX.average().toFloat() else latestUncalX
        val meanTiltY = if (accelCount > 0) collectedAccelY.average().toFloat() else latestUncalY

        val noiseRms = if (accelCount > 1) {
            val varX = collectedAccelX.map { (it - meanTiltX) * (it - meanTiltX) }.average()
            val varY = collectedAccelY.map { (it - meanTiltY) * (it - meanTiltY) }.average()
            sqrt(varX + varY).toFloat()
        } else {
            0f
        }

        val meanGyroX = if (gyroCount > 0) collectedGyroX.average().toFloat() else 0f
        val meanGyroY = if (gyroCount > 0) collectedGyroY.average().toFloat() else 0f
        val meanGyroZ = if (gyroCount > 0) collectedGyroZ.average().toFloat() else 0f

        val calibratedData = GyroCalibrationData(
            isCalibrated = true,
            tiltBiasX = meanTiltX,
            tiltBiasY = meanTiltY,
            gyroBiasX = meanGyroX,
            gyroBiasY = meanGyroY,
            gyroBiasZ = meanGyroZ,
            noiseRmsDeg = noiseRms,
            gyroSampleCount = gyroCount,
            accelSampleCount = accelCount,
            timestampMs = System.currentTimeMillis(),
        )

        calibrationStore.save(calibratedData)
        sensorManager.applyCalibration(calibratedData)

        val current = _uiState.value
        if (current.soundOn) feedbackManager.playLevelBeep()
        if (current.hapticOn) feedbackManager.triggerHaptic(strong = true)

        val updated = current.copy(
            rawX = 0f,
            rawY = 0f,
            zeroX = 0f,
            zeroY = 0f,
            calibration = current.calibration.copy(
                data = calibratedData,
                phase = CalibrationPhase.SUCCESS,
                progress = 1f,
                liveSamplesCollected = accelCount + gyroCount,
            ),
        )
        wasLevel = updated.isLevel
        _uiState.value = updated
    }

    private fun clearSampleBuffers() {
        collectedAccelX.clear()
        collectedAccelY.clear()
        collectedGyroX.clear()
        collectedGyroY.clear()
        collectedGyroZ.clear()
        baselineAccelX = null
        baselineAccelY = null
        unstableDetected = false
    }

    private fun cancelCalibrationInternal() {
        calibrationJob?.cancel()
        calibrationJob = null
        isCollectingCalibrationSamples = false
        sensorManager.isCalibrationCollecting = false
        clearSampleBuffers()
    }

    private fun commitState(next: LevelUiState) {
        val nowLevel = next.isLevel
        _uiState.value = next
        if (nowLevel && !wasLevel) {
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastAutoFeedbackMs >= AUTO_FEEDBACK_COOLDOWN_MS) {
                lastAutoFeedbackMs = nowMs
                if (next.soundOn) feedbackManager.playLevelBeep()
                if (next.hapticOn) feedbackManager.triggerHaptic()
            }
        }
        wasLevel = nowLevel
    }

    override fun onCleared() {
        cancelCalibrationInternal()
        sensorManager.stop()
        feedbackManager.release()
        super.onCleared()
    }

    private companion object {
        const val CALIBRATION_DURATION_MS = 2800L
        const val CALIBRATION_TICK_MS = 80L
        const val DIALOG_GYRO_EMIT_INTERVAL_MS = 100L
        const val AUTO_FEEDBACK_COOLDOWN_MS = 450L
        const val MAX_STILL_GYRO_DEG_PER_SEC = 6.0f
        const val MAX_STILL_TILT_DELTA_DEG = 1.5f
    }
}
