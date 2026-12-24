package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.level.CalibrationPhase
import com.example.level.CalibrationUiState
import com.example.level.LevelUiState
import com.example.ui.theme.MonoLabelTextStyle
import kotlin.math.roundToInt

@Composable
fun CalibrationDialog(
    calibration: CalibrationUiState,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isCalibrating = calibration.phase == CalibrationPhase.CALIBRATING ||
        calibration.phase == CalibrationPhase.UNSTABLE

    val animatedProgress by animateFloatAsState(
        targetValue = calibration.progress,
        animationSpec = tween(durationMillis = 80),
        label = "cal_progress",
    )

    val statusColor by animateColorAsState(
        targetValue = when (calibration.phase) {
            CalibrationPhase.UNSTABLE, CalibrationPhase.NO_SENSOR_DATA -> colorScheme.secondary
            CalibrationPhase.SUCCESS -> colorScheme.primary
            CalibrationPhase.CALIBRATING -> colorScheme.primary
            CalibrationPhase.IDLE -> if (calibration.data.isCalibrated) colorScheme.primary else colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 120),
        label = "cal_status_color",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calibration_dialog"),
            shape = RoundedCornerShape(6.dp),
            color = colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colorScheme.surfaceVariant)
                                .border(1.dp, colorScheme.primary, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.cal_dialog_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.cal_dialog_subtitle),
                                style = MonoLabelTextStyle,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cal_close_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cal_btn_close),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(color = colorScheme.outlineVariant, thickness = 1.dp)

                // Hardware & status badges row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (calibration.hasGyroscope) {
                                R.string.cal_sensor_fused
                            } else {
                                R.string.cal_sensor_accel_only
                            },
                        ),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (calibration.data.isCalibrated) colorScheme.primary else colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (calibration.data.isCalibrated) colorScheme.primary else colorScheme.outline,
                                    ),
                            )
                            Text(
                                text = stringResource(
                                    if (calibration.data.isCalibrated) {
                                        R.string.cal_status_active_badge
                                    } else {
                                        R.string.cal_status_default_badge
                                    },
                                ),
                                style = MonoLabelTextStyle,
                                color = if (calibration.data.isCalibrated) colorScheme.primary else colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Instruction copy
                Text(
                    text = stringResource(R.string.cal_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                )

                // Live status & progress card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val statusIcon = when (calibration.phase) {
                                CalibrationPhase.UNSTABLE, CalibrationPhase.NO_SENSOR_DATA -> Icons.Outlined.WarningAmber
                                CalibrationPhase.SUCCESS -> Icons.Outlined.CheckCircle
                                else -> Icons.Outlined.Info
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(18.dp),
                            )
                            val statusMessage = when (calibration.phase) {
                                CalibrationPhase.IDLE -> stringResource(R.string.cal_status_idle_ready)
                                CalibrationPhase.CALIBRATING -> stringResource(
                                    R.string.cal_status_calibrating,
                                    (calibration.progress * 100f).roundToInt(),
                                    calibration.liveSamplesCollected,
                                )
                                CalibrationPhase.UNSTABLE -> stringResource(R.string.cal_status_unstable)
                                CalibrationPhase.SUCCESS -> stringResource(R.string.cal_status_success)
                                CalibrationPhase.NO_SENSOR_DATA -> stringResource(R.string.cal_status_no_data)
                            }
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = statusColor,
                                modifier = Modifier.testTag("cal_status_text"),
                            )
                        }

                        if (isCalibrating || calibration.phase == CalibrationPhase.SUCCESS) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = statusColor,
                                trackColor = colorScheme.surfaceVariant,
                            )
                        }
                    }
                }

                // Telemetry & stored bias summary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    color = colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CalibrationMetricRow(
                            label = stringResource(R.string.cal_label_tilt_offset),
                            value = stringResource(
                                R.string.cal_axis_pair_format,
                                LevelUiState.formatPrecisionOffset(calibration.data.tiltBiasX),
                                LevelUiState.formatPrecisionOffset(calibration.data.tiltBiasY),
                            ),
                        )

                        if (calibration.hasGyroscope) {
                            CalibrationMetricRow(
                                label = stringResource(R.string.cal_label_gyro_bias),
                                value = stringResource(
                                    R.string.cal_axis_triple_format,
                                    LevelUiState.formatGyroRate(calibration.data.gyroBiasX),
                                    LevelUiState.formatGyroRate(calibration.data.gyroBiasY),
                                    LevelUiState.formatGyroRate(calibration.data.gyroBiasZ),
                                ),
                            )
                            CalibrationMetricRow(
                                label = stringResource(R.string.cal_label_live_gyro),
                                value = stringResource(
                                    R.string.cal_axis_triple_format,
                                    LevelUiState.formatGyroRate(calibration.liveGyroX),
                                    LevelUiState.formatGyroRate(calibration.liveGyroY),
                                    LevelUiState.formatGyroRate(calibration.liveGyroZ),
                                ),
                            )
                        }

                        if (calibration.data.isCalibrated) {
                            CalibrationMetricRow(
                                label = stringResource(R.string.cal_label_noise),
                                value = stringResource(
                                    R.string.cal_noise_format,
                                    calibration.data.noiseRmsDeg,
                                ),
                            )
                            Text(
                                text = stringResource(
                                    R.string.cal_samples_format,
                                    calibration.data.gyroSampleCount,
                                    calibration.data.accelSampleCount,
                                ),
                                style = MonoLabelTextStyle,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isCalibrating) {
                        Surface(
                            onClick = onCancel,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cal_cancel_button"),
                            shape = RoundedCornerShape(4.dp),
                            color = colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.cal_btn_cancel),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                    } else {
                        if (calibration.data.isCalibrated) {
                            Surface(
                                onClick = onReset,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("cal_reset_button"),
                                shape = RoundedCornerShape(4.dp),
                                color = colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.cal_btn_reset),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onStart,
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("cal_start_button"),
                            shape = RoundedCornerShape(4.dp),
                            color = colorScheme.primary,
                            border = BorderStroke(1.dp, colorScheme.primary),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = stringResource(
                                        if (calibration.data.isCalibrated) {
                                            R.string.cal_btn_recalibrate
                                        } else {
                                            R.string.cal_btn_start
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationMetricRow(
    label: String,
    value: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MonoLabelTextStyle,
            color = colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MonoLabelTextStyle.copy(fontWeight = FontWeight.SemiBold),
            color = colorScheme.onSurface,
        )
    }
}
