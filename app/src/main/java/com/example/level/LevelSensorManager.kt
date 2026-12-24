package com.example.level

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.SystemClock
import android.view.Display
import android.view.Surface
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class SensorTiltReading(
    val xDeg: Float,
    val yDeg: Float,
    val uncalibratedXDeg: Float,
    val uncalibratedYDeg: Float,
    val isUpright: Boolean,
)

data class GyroSample(
    val wxDegPerSec: Float,
    val wyDegPerSec: Float,
    val wzDegPerSec: Float,
)

class LevelSensorManager(
    context: Context,
    private val onReading: (SensorTiltReading) -> Unit,
    private val onGyroSample: (GyroSample) -> Unit = {},
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)

    private val gravitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val gyroSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val isAvailable: Boolean get() = gravitySensor != null
    val hasGyroscope: Boolean get() = gyroSensor != null

    private var calibration = GyroCalibrationData()

    private var filteredGx = 0f
    private var filteredGy = 0f
    private var filteredGz = 9.81f
    private var hasGravitySample = false

    // Complementary filter fused tilt state
    private var fusedXDeg = 0f
    private var fusedYDeg = 0f
    private var hasFusedInit = false
    private var lastIsUpright = false
    private var lastGyroTimestampNs = 0L

    // UI emission throttling for smooth 50 Hz updates without wasted recompositions
    private var lastEmitMs = 0L
    private var lastEmittedX = Float.NaN
    private var lastEmittedY = Float.NaN
    private var lastEmittedUpright = false

    @Volatile
    var isCalibrationCollecting: Boolean = false

    private var isListening = false

    fun applyCalibration(data: GyroCalibrationData) {
        calibration = data
        hasFusedInit = false
        lastEmitMs = 0L
    }

    fun start() {
        if (isListening || sensorManager == null) return
        gravitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        lastGyroTimestampNs = 0L
        lastEmitMs = 0L
        isListening = gravitySensor != null || gyroSensor != null
    }

    fun stop() {
        if (!isListening || sensorManager == null) return
        sensorManager.unregisterListener(this)
        lastGyroTimestampNs = 0L
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size < 3) return
        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> handleGyroEvent(event)
            Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> handleGravityEvent(event)
        }
    }

    private fun handleGyroEvent(event: SensorEvent) {
        val rotation = currentDisplayRotation()
        val rawWx = event.values[0]
        val rawWy = event.values[1]
        val rawWz = event.values[2]

        val (rotWx, rotWy) = when (rotation) {
            Surface.ROTATION_90 -> -rawWy to rawWx
            Surface.ROTATION_180 -> -rawWx to -rawWy
            Surface.ROTATION_270 -> rawWy to -rawWx
            else -> rawWx to rawWy
        }

        val wxDeg = Math.toDegrees(rotWx.toDouble()).toFloat()
        val wyDeg = Math.toDegrees(rotWy.toDouble()).toFloat()
        val wzDeg = Math.toDegrees(rawWz.toDouble()).toFloat()

        onGyroSample(GyroSample(wxDeg, wyDeg, wzDeg))

        if (lastGyroTimestampNs != 0L && hasFusedInit) {
            val dt = ((event.timestamp - lastGyroTimestampNs) * NS_TO_SECONDS)
                .toFloat()
                .coerceIn(0f, 0.2f)

            val correctedWx = wxDeg - if (calibration.isCalibrated) calibration.gyroBiasX else 0f
            val correctedWy = wyDeg - if (calibration.isCalibrated) calibration.gyroBiasY else 0f
            val correctedWz = wzDeg - if (calibration.isCalibrated) calibration.gyroBiasZ else 0f

            val deltaX = if (lastIsUpright) -correctedWz * dt else -correctedWy * dt
            val deltaY = if (lastIsUpright) correctedWz * dt else correctedWx * dt

            val clampedDx = if (abs(deltaX) < 0.002f) 0f else deltaX
            val clampedDy = if (abs(deltaY) < 0.002f) 0f else deltaY

            fusedXDeg = (fusedXDeg + clampedDx).coerceIn(-45f, 45f)
            fusedYDeg = (fusedYDeg + clampedDy).coerceIn(-45f, 45f)
        }
        lastGyroTimestampNs = event.timestamp
    }

    private fun handleGravityEvent(event: SensorEvent) {
        val rawAx = event.values[0]
        val rawAy = event.values[1]
        val rawAz = event.values[2]

        val rotation = currentDisplayRotation()
        val (gx, gy) = when (rotation) {
            Surface.ROTATION_90 -> -rawAy to rawAx
            Surface.ROTATION_180 -> -rawAx to -rawAy
            Surface.ROTATION_270 -> rawAy to -rawAx
            else -> rawAx to rawAy
        }
        val gz = rawAz

        if (!hasGravitySample) {
            filteredGx = gx
            filteredGy = gy
            filteredGz = gz
            hasGravitySample = true
        } else {
            val alpha = if (event.sensor.type == Sensor.TYPE_GRAVITY) 0.35f else 0.18f
            filteredGx += alpha * (gx - filteredGx)
            filteredGy += alpha * (gy - filteredGy)
            filteredGz += alpha * (gz - filteredGz)
        }

        val isUpright = abs(filteredGy) > abs(filteredGz) && abs(filteredGy) > 4.5f

        val uncalibratedXDeg = Math.toDegrees(
            atan2(
                filteredGx.toDouble(),
                hypot(filteredGy.toDouble(), filteredGz.toDouble()),
            ),
        ).toFloat().coerceIn(-45f, 45f)

        val uncalibratedYDeg = if (isUpright) {
            Math.toDegrees(
                atan2(
                    -filteredGx.toDouble(),
                    abs(filteredGy.toDouble()),
                ),
            ).toFloat().coerceIn(-45f, 45f)
        } else {
            Math.toDegrees(
                atan2(
                    filteredGy.toDouble(),
                    hypot(filteredGx.toDouble(), filteredGz.toDouble()),
                ),
            ).toFloat().coerceIn(-45f, 45f)
        }

        val tiltBiasX = if (calibration.isCalibrated && !isUpright) calibration.tiltBiasX else 0f
        val tiltBiasY = if (calibration.isCalibrated && !isUpright) calibration.tiltBiasY else 0f

        val gravityXDeg = (uncalibratedXDeg - tiltBiasX).coerceIn(-45f, 45f)
        val gravityYDeg = (uncalibratedYDeg - tiltBiasY).coerceIn(-45f, 45f)

        if (!hasFusedInit || isUpright != lastIsUpright || !hasGyroscope) {
            fusedXDeg = gravityXDeg
            fusedYDeg = gravityYDeg
            hasFusedInit = true
            lastIsUpright = isUpright
        } else {
            val diffX = abs(gravityXDeg - fusedXDeg)
            val diffY = abs(gravityYDeg - fusedYDeg)
            if (diffX > 12f || diffY > 12f) {
                fusedXDeg = gravityXDeg
                fusedYDeg = gravityYDeg
            } else {
                val gyroWeight = if (calibration.isCalibrated) 0.72f else 0.55f
                fusedXDeg = gyroWeight * fusedXDeg + (1f - gyroWeight) * gravityXDeg
                fusedYDeg = gyroWeight * fusedYDeg + (1f - gyroWeight) * gravityYDeg
            }
        }

        val nowMs = SystemClock.elapsedRealtime()
        val deltaChanged =
            isCalibrationCollecting ||
                lastEmittedX.isNaN() ||
                abs(fusedXDeg - lastEmittedX) >= MIN_EMIT_DELTA_DEG ||
                abs(fusedYDeg - lastEmittedY) >= MIN_EMIT_DELTA_DEG ||
                isUpright != lastEmittedUpright

        val minInterval = if (isCalibrationCollecting) 0L else MIN_EMIT_INTERVAL_MS
        if (nowMs - lastEmitMs >= minInterval && deltaChanged) {
            lastEmitMs = nowMs
            lastEmittedX = fusedXDeg
            lastEmittedY = fusedYDeg
            lastEmittedUpright = isUpright
            onReading(
                SensorTiltReading(
                    xDeg = fusedXDeg,
                    yDeg = fusedYDeg,
                    uncalibratedXDeg = uncalibratedXDeg,
                    uncalibratedYDeg = uncalibratedYDeg,
                    isUpright = isUpright,
                ),
            )
        }
    }

    private fun currentDisplayRotation(): Int {
        return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Accuracy changes are reflected continuously in the fused sensor estimate.
    }

    private companion object {
        const val NS_TO_SECONDS = 1.0 / 1_000_000_000.0
        const val MIN_EMIT_INTERVAL_MS = 20L // ~50 Hz max UI update rate
        const val MIN_EMIT_DELTA_DEG = 0.02f
    }
}
