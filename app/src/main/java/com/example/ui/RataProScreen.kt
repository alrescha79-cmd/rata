package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AlignHorizontalCenter
import androidx.compose.material.icons.outlined.AlignVerticalCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.level.LevelMode
import com.example.level.LevelUiState
import com.example.level.LevelViewModel
import com.example.level.SimulationPreset
import com.example.ui.theme.MonoLabelTextStyle
import com.example.ui.theme.MonoMediumTextStyle

@Composable
fun RataProRoute(
    viewModel: LevelViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startSensors()
                Lifecycle.Event.ON_PAUSE -> viewModel.stopSensors()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopSensors()
        }
    }

    RataProScreen(
        state = uiState,
        onSelectMode = viewModel::selectMode,
        onSelectPreset = viewModel::selectSimulationPreset,
        onToggleSound = viewModel::toggleSound,
        onToggleHaptic = viewModel::toggleHaptic,
        onToggleZero = viewModel::toggleZeroCalibration,
        onToggleHold = viewModel::toggleHold,
        onOpenCalibration = viewModel::openCalibrationDialog,
    )

    if (uiState.calibration.isDialogVisible) {
        CalibrationDialog(
            calibration = uiState.calibration,
            onStart = viewModel::startGyroCalibration,
            onCancel = viewModel::cancelCalibration,
            onReset = viewModel::resetGyroCalibration,
            onDismiss = viewModel::dismissCalibrationDialog,
        )
    }
}

@Composable
fun RataProScreen(
    state: LevelUiState,
    onSelectMode: (LevelMode) -> Unit,
    onSelectPreset: (SimulationPreset) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptic: () -> Unit,
    onToggleZero: () -> Unit,
    onToggleHold: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Top App Header
            RataProHeader(
                state = state,
                onOpenCalibration = onOpenCalibration,
            )

            // 2. Mode Switcher (Horizontal / Vertikal / Center)
            ModeTabSwitcher(
                activeMode = state.mode,
                onSelectMode = onSelectMode,
            )

            // 3. Primary Digital Angle Readout Card
            PrimaryReadoutCard(state = state)

            // 4. Active Spirit Level Instrument Panel
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                },
                label = "mode_panel_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .heightIn(min = 276.dp),
            ) { mode ->
                when (mode) {
                    LevelMode.HORIZONTAL -> HorizontalTubePanel(
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                    )

                    LevelMode.VERTICAL -> VerticalTubePanel(
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                    )

                    LevelMode.CENTER -> CenterBullseyePanel(
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 5. Dual-Axis Telemetry Cards
            DualAxisTelemetryRow(state = state)

            // 6. Quick Tilt Simulator Bar
            SimulationPresetBar(
                activePreset = state.activePreset,
                held = state.held,
                onSelectPreset = onSelectPreset,
            )

            // 7. Bottom Field Control Dock
            BottomControlDock(
                state = state,
                onToggleSound = onToggleSound,
                onToggleHaptic = onToggleHaptic,
                onToggleZero = onToggleZero,
                onToggleHold = onToggleHold,
            )
        }
    }
}

@Composable
private fun RataProHeader(
    state: LevelUiState,
    onOpenCalibration: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "header_status_color",
    )
    val badgeText = if (isLevel) {
        stringResource(R.string.status_level_format)
    } else {
        stringResource(R.string.status_tilted_format, kotlin.math.abs(state.activeAngle))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colorScheme.primary)
                        .border(1.dp, colorScheme.primary, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = stringResource(R.string.brand_icon_desc),
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column {
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.brand_subtitle),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Status Badge (numeric)
                Surface(
                    modifier = Modifier
                        .testTag("status_badge")
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(4.dp),
                    color = colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, accentColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                        Text(
                            text = badgeText,
                            style = MonoLabelTextStyle,
                            color = accentColor,
                            maxLines = 1,
                        )
                    }
                }

                // Gyro Calibration Trigger Button (48dp touch target)
                val isGyroCalibrated = state.calibration.data.isCalibrated
                val calCd = stringResource(R.string.cd_open_calibration)
                Surface(
                    onClick = onOpenCalibration,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_open_calibration")
                        .semantics { contentDescription = calCd },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isGyroCalibrated) colorScheme.surfaceVariant else colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isGyroCalibrated) colorScheme.primary else colorScheme.outlineVariant,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = if (isGyroCalibrated) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        if (isGyroCalibrated) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(7.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun ModeTabSwitcher(
    activeMode: LevelMode,
    onSelectMode: (LevelMode) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeTabButton(
                label = stringResource(R.string.mode_horizontal),
                icon = Icons.Outlined.AlignHorizontalCenter,
                isSelected = activeMode == LevelMode.HORIZONTAL,
                testTag = "tab_horizontal",
                onClick = { onSelectMode(LevelMode.HORIZONTAL) },
                modifier = Modifier.weight(1f),
            )
            ModeTabButton(
                label = stringResource(R.string.mode_vertical),
                icon = Icons.Outlined.AlignVerticalCenter,
                isSelected = activeMode == LevelMode.VERTICAL,
                testTag = "tab_vertical",
                onClick = { onSelectMode(LevelMode.VERTICAL) },
                modifier = Modifier.weight(1f),
            )
            ModeTabButton(
                label = stringResource(R.string.mode_center),
                icon = Icons.Outlined.Adjust,
                isSelected = activeMode == LevelMode.CENTER,
                testTag = "tab_center",
                onClick = { onSelectMode(LevelMode.CENTER) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primary else colorScheme.surfaceContainer,
        animationSpec = tween(durationMillis = 120),
        label = "tab_bg_$testTag",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 120),
        label = "tab_fg_$testTag",
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .semantics {
                role = Role.Tab
                selected = isSelected
            },
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrimaryReadoutCard(state: LevelUiState) {
    val colorScheme = MaterialTheme.colorScheme
    val accentColor by animateColorAsState(
        targetValue = if (state.isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "readout_color",
    )

    val subtitle = when (state.mode) {
        LevelMode.HORIZONTAL -> stringResource(R.string.subtitle_horizontal)
        LevelMode.VERTICAL -> stringResource(R.string.subtitle_vertical)
        LevelMode.CENTER -> stringResource(R.string.subtitle_center)
    }

    val mainAngleText = when (state.mode) {
        LevelMode.HORIZONTAL -> LevelUiState.formatSignedDegrees(state.x)
        LevelMode.VERTICAL -> LevelUiState.formatSignedDegrees(state.y)
        LevelMode.CENTER -> LevelUiState.formatUnsignedDegrees(state.combined)
    }

    val slopeText = stringResource(
        R.string.slope_format,
        state.slopeMmPerMeter,
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(
                    text = subtitle,
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.calibration.data.isCalibrated || state.isZeroCalibrated) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.calibration.data.isCalibrated) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colorScheme.surfaceVariant)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                    .testTag("gyro_cal_badge"),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_gyro_calibrated),
                                    style = MonoLabelTextStyle.copy(fontSize = 9.sp),
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (state.isZeroCalibrated) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colorScheme.surfaceVariant)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_zeroed),
                                    style = MonoLabelTextStyle.copy(fontSize = 9.sp),
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = mainAngleText,
                        style = MaterialTheme.typography.displayMedium,
                        color = accentColor,
                        modifier = Modifier.testTag("main_angle_readout"),
                    )
                    if (state.held) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colorScheme.secondary)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("hold_indicator"),
                        ) {
                            Text(
                                text = stringResource(R.string.badge_locked),
                                style = MonoLabelTextStyle,
                                color = colorScheme.onSecondary,
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.label_slope),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = slopeText,
                    style = MonoMediumTextStyle,
                    color = colorScheme.onSurface,
                    modifier = Modifier.testTag("slope_readout"),
                )
            }
        }
    }
}

@Composable
private fun DualAxisTelemetryRow(state: LevelUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AxisTelemetryCard(
            title = stringResource(R.string.axis_x_title),
            value = LevelUiState.formatSignedDegrees(state.x),
            icon = Icons.Outlined.SwapHoriz,
            iconDesc = stringResource(R.string.axis_x_icon_desc),
            testTag = "axis_x_value",
            modifier = Modifier.weight(1f),
        )
        AxisTelemetryCard(
            title = stringResource(R.string.axis_y_title),
            value = LevelUiState.formatSignedDegrees(state.y),
            icon = Icons.Outlined.SwapVert,
            iconDesc = stringResource(R.string.axis_y_icon_desc),
            testTag = "axis_y_value",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AxisTelemetryCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconDesc: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = iconDesc,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = value,
                style = MonoMediumTextStyle,
                color = colorScheme.onSurface,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
private fun SimulationPresetBar(
    activePreset: SimulationPreset?,
    held: Boolean,
    onSelectPreset: (SimulationPreset) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sim_label),
                style = MonoLabelTextStyle,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SimPresetButton(
                    label = stringResource(R.string.sim_preset_zero),
                    selected = activePreset == SimulationPreset.ZERO,
                    enabled = !held,
                    testTag = "sim_preset_zero",
                    onClick = { onSelectPreset(SimulationPreset.ZERO) },
                    modifier = Modifier.weight(1f),
                )
                SimPresetButton(
                    label = stringResource(R.string.sim_preset_pos),
                    selected = activePreset == SimulationPreset.POS_2_4,
                    enabled = !held,
                    testTag = "sim_preset_pos",
                    onClick = { onSelectPreset(SimulationPreset.POS_2_4) },
                    modifier = Modifier.weight(1f),
                )
                SimPresetButton(
                    label = stringResource(R.string.sim_preset_neg),
                    selected = activePreset == SimulationPreset.NEG_4_8,
                    enabled = !held,
                    testTag = "sim_preset_neg",
                    onClick = { onSelectPreset(SimulationPreset.NEG_4_8) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SimPresetButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cd = stringResource(R.string.cd_sim_preset, label)

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .semantics {
                contentDescription = cd
                this.selected = selected
            },
        shape = RoundedCornerShape(4.dp),
        color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colorScheme.primary else colorScheme.outlineVariant,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Text(
                text = label,
                style = MonoLabelTextStyle.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = when {
                    selected -> colorScheme.onPrimaryContainer
                    !enabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    else -> colorScheme.onSurface
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BottomControlDock(
    state: LevelUiState,
    onToggleSound: () -> Unit,
    onToggleHaptic: () -> Unit,
    onToggleZero: () -> Unit,
    onToggleHold: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DockButton(
            icon = if (state.soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
            label = stringResource(R.string.btn_sound),
            containerColor = if (state.soundOn) colorScheme.primary else colorScheme.surfaceContainerLowest,
            contentColor = if (state.soundOn) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            borderColor = if (state.soundOn) colorScheme.primary else colorScheme.outlineVariant,
            contentDescription = stringResource(R.string.cd_sound_toggle),
            testTag = "btn_sound",
            onClick = onToggleSound,
            modifier = Modifier.weight(1f),
        )

        DockButton(
            icon = if (state.hapticOn) Icons.Outlined.Vibration else Icons.Outlined.Smartphone,
            label = stringResource(R.string.btn_haptic),
            containerColor = if (state.hapticOn) colorScheme.primary else colorScheme.surfaceContainerLowest,
            contentColor = if (state.hapticOn) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            borderColor = if (state.hapticOn) colorScheme.primary else colorScheme.outlineVariant,
            contentDescription = stringResource(R.string.cd_haptic_toggle),
            testTag = "btn_haptic",
            onClick = onToggleHaptic,
            modifier = Modifier.weight(1f),
        )

        DockButton(
            icon = Icons.Outlined.RestartAlt,
            label = stringResource(R.string.btn_zero),
            containerColor = if (state.isZeroCalibrated) colorScheme.surfaceVariant else colorScheme.surfaceContainerLowest,
            contentColor = if (state.isZeroCalibrated) colorScheme.primary else colorScheme.onSurface,
            borderColor = if (state.isZeroCalibrated) colorScheme.primary else colorScheme.outlineVariant,
            contentDescription = stringResource(R.string.cd_zero_button),
            testTag = "btn_zero",
            enabled = !state.held,
            onClick = onToggleZero,
            modifier = Modifier.weight(1f),
        )

        DockButton(
            icon = if (state.held) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            label = stringResource(if (state.held) R.string.btn_held else R.string.btn_hold),
            containerColor = if (state.held) colorScheme.secondary else colorScheme.surfaceContainerLowest,
            contentColor = if (state.held) colorScheme.onSecondary else colorScheme.onSurface,
            borderColor = if (state.held) colorScheme.secondary else colorScheme.outlineVariant,
            contentDescription = stringResource(R.string.cd_hold_toggle),
            testTag = "btn_hold",
            onClick = onToggleHold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DockButton(
    icon: ImageVector,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    contentDescription: String,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(durationMillis = 120),
        label = "dock_bg_$testTag",
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 120),
        label = "dock_fg_$testTag",
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (enabled) borderColor else borderColor.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = 120),
        label = "dock_border_$testTag",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 60.dp)
            .testTag(testTag)
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = label
            },
        shape = RoundedCornerShape(6.dp),
        color = animatedBg,
        border = BorderStroke(1.dp, animatedBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = animatedFg,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MonoLabelTextStyle,
                color = animatedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
