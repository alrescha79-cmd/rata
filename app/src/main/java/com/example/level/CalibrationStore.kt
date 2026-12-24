package com.example.level

import android.content.Context
import android.content.SharedPreferences

data class GyroCalibrationData(
    val isCalibrated: Boolean = false,
    val tiltBiasX: Float = 0f,
    val tiltBiasY: Float = 0f,
    val gyroBiasX: Float = 0f,
    val gyroBiasY: Float = 0f,
    val gyroBiasZ: Float = 0f,
    val noiseRmsDeg: Float = 0f,
    val gyroSampleCount: Int = 0,
    val accelSampleCount: Int = 0,
    val timestampMs: Long = 0L,
)

class CalibrationStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GyroCalibrationData {
        val isCalibrated = prefs.getBoolean(KEY_IS_CALIBRATED, false)
        if (!isCalibrated) return GyroCalibrationData()
        return GyroCalibrationData(
            isCalibrated = true,
            tiltBiasX = prefs.getFloat(KEY_TILT_BIAS_X, 0f),
            tiltBiasY = prefs.getFloat(KEY_TILT_BIAS_Y, 0f),
            gyroBiasX = prefs.getFloat(KEY_GYRO_BIAS_X, 0f),
            gyroBiasY = prefs.getFloat(KEY_GYRO_BIAS_Y, 0f),
            gyroBiasZ = prefs.getFloat(KEY_GYRO_BIAS_Z, 0f),
            noiseRmsDeg = prefs.getFloat(KEY_NOISE_RMS, 0f),
            gyroSampleCount = prefs.getInt(KEY_GYRO_SAMPLES, 0),
            accelSampleCount = prefs.getInt(KEY_ACCEL_SAMPLES, 0),
            timestampMs = prefs.getLong(KEY_TIMESTAMP, 0L),
        )
    }

    fun save(data: GyroCalibrationData) {
        prefs.edit()
            .putBoolean(KEY_IS_CALIBRATED, data.isCalibrated)
            .putFloat(KEY_TILT_BIAS_X, data.tiltBiasX)
            .putFloat(KEY_TILT_BIAS_Y, data.tiltBiasY)
            .putFloat(KEY_GYRO_BIAS_X, data.gyroBiasX)
            .putFloat(KEY_GYRO_BIAS_Y, data.gyroBiasY)
            .putFloat(KEY_GYRO_BIAS_Z, data.gyroBiasZ)
            .putFloat(KEY_NOISE_RMS, data.noiseRmsDeg)
            .putInt(KEY_GYRO_SAMPLES, data.gyroSampleCount)
            .putInt(KEY_ACCEL_SAMPLES, data.accelSampleCount)
            .putLong(KEY_TIMESTAMP, data.timestampMs)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "ratapro_calibration"
        const val KEY_IS_CALIBRATED = "is_calibrated"
        const val KEY_TILT_BIAS_X = "tilt_bias_x"
        const val KEY_TILT_BIAS_Y = "tilt_bias_y"
        const val KEY_GYRO_BIAS_X = "gyro_bias_x"
        const val KEY_GYRO_BIAS_Y = "gyro_bias_y"
        const val KEY_GYRO_BIAS_Z = "gyro_bias_z"
        const val KEY_NOISE_RMS = "noise_rms_deg"
        const val KEY_GYRO_SAMPLES = "gyro_samples"
        const val KEY_ACCEL_SAMPLES = "accel_samples"
        const val KEY_TIMESTAMP = "timestamp_ms"
    }
}
