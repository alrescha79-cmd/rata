package com.example.level

import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.tan

enum class LevelMode {
    HORIZONTAL,
    VERTICAL,
    CENTER,
}

enum class SimulationPreset(
    val xDeg: Float,
    val yDeg: Float,
) {
    ZERO(0.0f, 0.0f),
    POS_2_4(2.4f, -1.2f),
    NEG_4_8(-4.8f, 3.5f),
}

enum class CalibrationPhase {
    IDLE,
    CALIBRATING,
    UNSTABLE,
    SUCCESS,
    NO_SENSOR_DATA,
}

data class CalibrationUiState(
    val isDialogVisible: Boolean = false,
    val phase: CalibrationPhase = CalibrationPhase.IDLE,
    val progress: Float = 0f,
    val liveSamplesCollected: Int = 0,
    val data: GyroCalibrationData = GyroCalibrationData(),
    val hasGyroscope: Boolean = false,
    val liveGyroX: Float = 0f,
    val liveGyroY: Float = 0f,
    val liveGyroZ: Float = 0f,
)

data class LevelUiState(
    val mode: LevelMode = LevelMode.HORIZONTAL,
    val rawX: Float = 0.0f,
    val rawY: Float = 0.0f,
    val zeroX: Float = 0.0f,
    val zeroY: Float = 0.0f,
    val soundOn: Boolean = true,
    val hapticOn: Boolean = true,
    val held: Boolean = false,
    val activePreset: SimulationPreset? = null,
    val sensorAvailable: Boolean = true,
    val deviceIsUpright: Boolean = false,
    val calibration: CalibrationUiState = CalibrationUiState(),
) {
    val x: Float get() = rawX - zeroX
    val y: Float get() = rawY - zeroY

    /**
     * Exact zero-snapped values used by the liquid bubble gauges so that whenever the
     * digital readout shows 0.0° (|angle| < 0.05°), the dot inside the liquid is
     * guaranteed to sit at exact geometric center (0.0f).
     */
    val snappedX: Float get() = if (abs(x) < DISPLAY_ZERO_THRESHOLD_DEG) 0.0f else x
    val snappedY: Float get() = if (abs(y) < DISPLAY_ZERO_THRESHOLD_DEG) 0.0f else y

    val combined: Float get() = hypot(x.toDouble(), y.toDouble()).toFloat()

    val isZeroCalibrated: Boolean
        get() = abs(zeroX) >= DISPLAY_ZERO_THRESHOLD_DEG || abs(zeroY) >= DISPLAY_ZERO_THRESHOLD_DEG

    val activeAngle: Float
        get() = when (mode) {
            LevelMode.HORIZONTAL -> x
            LevelMode.VERTICAL -> y
            LevelMode.CENTER -> combined
        }

    val isLevel: Boolean
        get() = when (mode) {
            LevelMode.HORIZONTAL -> abs(x) <= LEVEL_TOLERANCE_DEG
            LevelMode.VERTICAL -> abs(y) <= LEVEL_TOLERANCE_DEG
            LevelMode.CENTER -> abs(x) <= LEVEL_TOLERANCE_DEG && abs(y) <= LEVEL_TOLERANCE_DEG
        }

    val slopeMmPerMeter: Float
        get() {
            val clampedDeg = activeAngle.coerceIn(-89.0f, 89.0f)
            return (tan(Math.toRadians(clampedDeg.toDouble())) * 1000.0).toFloat()
        }

    companion object {
        const val LEVEL_TOLERANCE_DEG = 0.2f
        const val DISPLAY_ZERO_THRESHOLD_DEG = 0.05f

        fun formatSignedDegrees(value: Float): String {
            val rounded = round(value * 10f) / 10f
            if (abs(rounded) < DISPLAY_ZERO_THRESHOLD_DEG) return "0.0°"
            val prefix = if (rounded > 0f) "+" else ""
            return String.format(Locale.US, "%s%.1f°", prefix, rounded)
        }

        fun formatUnsignedDegrees(value: Float): String {
            val rounded = round(abs(value) * 10f) / 10f
            if (rounded < DISPLAY_ZERO_THRESHOLD_DEG) return "0.0°"
            return String.format(Locale.US, "%.1f°", rounded)
        }

        fun formatSlope(value: Float): String {
            val rounded = round(value * 10f) / 10f
            val normalized = if (abs(rounded) < DISPLAY_ZERO_THRESHOLD_DEG) 0.0f else rounded
            return String.format(Locale.US, "%.1f", normalized)
        }

        fun formatGyroRate(degPerSec: Float): String {
            val rounded = round(degPerSec * 100f) / 100f
            val normalized = if (abs(rounded) < 0.005f) 0.0f else rounded
            val prefix = if (normalized > 0f) "+" else ""
            return String.format(Locale.US, "%s%.2f°/s", prefix, normalized)
        }

        fun formatPrecisionOffset(deg: Float): String {
            val rounded = round(deg * 100f) / 100f
            val normalized = if (abs(rounded) < 0.005f) 0.0f else rounded
            val prefix = if (normalized > 0f) "+" else ""
            return String.format(Locale.US, "%s%.2f°", prefix, normalized)
        }
    }
}
