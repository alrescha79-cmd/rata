package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.level.LevelUiState
import com.example.ui.theme.MonoLabelTextStyle
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun HorizontalTubePanel(
    state: LevelUiState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "h_accent_color",
    )
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.36f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val channelColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    // Zero-snapped target so 0.0° locks the bubble mathematically to exact center (0f)
    val targetNormX = (state.snappedX / 12f).coerceIn(-1f, 1f)
    val animatedOffsetX by animateFloatAsState(
        targetValue = targetNormX,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "h_bubble_offset",
    )
    val normalizedOffsetX = if (targetNormX == 0f && abs(animatedOffsetX) < 0.004f) 0f else animatedOffsetX

    val formattedAngle = LevelUiState.formatSignedDegrees(state.x)
    val gaugeCd = stringResource(R.string.cd_horizontal_gauge, formattedAngle)
    val hintText = when {
        isLevel -> stringResource(R.string.hint_h_level)
        state.x > 0f -> stringResource(R.string.hint_h_tilt_right)
        else -> stringResource(R.string.hint_h_tilt_left)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.panel_h_title),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.panel_h_tolerance),
                    style = MonoLabelTextStyle,
                    color = colorScheme.primary,
                )
            }

            // Glass Spirit Tube Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colorScheme.surfaceContainerLowest)
                    .border(1.dp, colorScheme.outline, RoundedCornerShape(4.dp))
                    .semantics { contentDescription = gaugeCd },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sidePadding = 16.dp.toPx()
                    val usableWidth = (size.width - sidePadding * 2f).coerceAtLeast(1f)
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Top & Bottom precision tick rulers (9 ticks, center thick teal)
                    for (i in 0..8) {
                        val tx = sidePadding + usableWidth * (i / 8f)
                        val isCenter = i == 4
                        val isMajor = i % 2 == 0
                        val tickH = when {
                            isCenter -> 12.dp.toPx()
                            isMajor -> 8.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val strokeW = if (isCenter) 2.dp.toPx() else 1.dp.toPx()
                        val col = if (isCenter) primaryColor else tickColor

                        drawLine(
                            color = col,
                            start = Offset(tx, 0f),
                            end = Offset(tx, tickH),
                            strokeWidth = strokeW,
                        )
                        drawLine(
                            color = col,
                            start = Offset(tx, size.height - tickH),
                            end = Offset(tx, size.height),
                            strokeWidth = strokeW,
                        )
                    }

                    // Inner pill liquid channel
                    val channelH = 56.dp.toPx()
                    val channelLeft = 12.dp.toPx()
                    val channelW = (size.width - channelLeft * 2f).coerceAtLeast(1f)
                    val channelTop = cy - channelH / 2f
                    val channelRadius = CornerRadius(channelH / 2f, channelH / 2f)

                    drawRoundRect(
                        color = channelColor,
                        topLeft = Offset(channelLeft, channelTop),
                        size = Size(channelW, channelH),
                        cornerRadius = channelRadius,
                    )
                    drawRoundRect(
                        color = tickColor,
                        topLeft = Offset(channelLeft, channelTop),
                        size = Size(channelW, channelH),
                        cornerRadius = channelRadius,
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    // Moving air bubble inside liquid channel
                    val bubbleW = 56.dp.toPx()
                    val bubbleH = 44.dp.toPx()
                    val maxTravel = ((channelW - bubbleW) / 2f - 4.dp.toPx()).coerceAtLeast(0f)
                    val bubbleCenterX = cx + normalizedOffsetX * maxTravel
                    val bubbleLeft = bubbleCenterX - bubbleW / 2f
                    val bubbleTop = cy - bubbleH / 2f
                    val bubbleRadius = CornerRadius(bubbleH / 2f, bubbleH / 2f)

                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleW, bubbleH),
                        cornerRadius = bubbleRadius,
                    )
                    drawRoundRect(
                        color = bubbleBorderColor,
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleW, bubbleH),
                        cornerRadius = bubbleRadius,
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    // Symmetrically centered specular highlight
                    val sheenW = 20.dp.toPx()
                    val sheenH = 6.dp.toPx()
                    drawRoundRect(
                        color = bubbleHighlightColor,
                        topLeft = Offset(bubbleCenterX - sheenW / 2f, bubbleTop + 6.dp.toPx()),
                        size = Size(sheenW, sheenH),
                        cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f),
                    )

                    // Precision center dot inside the liquid bubble
                    drawCircle(
                        color = bubbleDotColor,
                        radius = 3.dp.toPx(),
                        center = Offset(bubbleCenterX, cy),
                    )

                    // Center reference hairlines (64dp window + subtle exact center axis)
                    val refHalfW = 32.dp.toPx()
                    drawLine(
                        color = primaryColor,
                        start = Offset(cx - refHalfW, channelTop),
                        end = Offset(cx - refHalfW, channelTop + channelH),
                        strokeWidth = 2.dp.toPx(),
                    )
                    drawLine(
                        color = primaryColor,
                        start = Offset(cx + refHalfW, channelTop),
                        end = Offset(cx + refHalfW, channelTop + channelH),
                        strokeWidth = 2.dp.toPx(),
                    )
                    drawLine(
                        color = tickColor.copy(alpha = 0.7f),
                        start = Offset(cx, channelTop),
                        end = Offset(cx, channelTop + channelH),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.range_neg_15),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                Text(
                    text = stringResource(R.string.range_pos_15),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun VerticalTubePanel(
    state: LevelUiState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "v_accent_color",
    )
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.36f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val channelColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    // Zero-snapped target so 0.0° locks the bubble mathematically to exact center (0f)
    val targetNormY = (state.snappedY / 11f).coerceIn(-1f, 1f)
    val animatedOffsetY by animateFloatAsState(
        targetValue = targetNormY,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "v_bubble_offset",
    )
    val normalizedOffsetY = if (targetNormY == 0f && abs(animatedOffsetY) < 0.004f) 0f else animatedOffsetY

    val formattedAngle = LevelUiState.formatSignedDegrees(state.y)
    val gaugeCd = stringResource(R.string.cd_vertical_gauge, formattedAngle)
    val hintText = when {
        isLevel -> stringResource(R.string.hint_v_level)
        state.y > 0f -> stringResource(R.string.hint_v_tilt_pos)
        else -> stringResource(R.string.hint_v_tilt_neg)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.panel_v_title),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        if (isLevel) R.string.status_v_plumb else R.string.status_v_tilted,
                    ),
                    style = MonoLabelTextStyle,
                    color = accentColor,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Vertical scale labels
                Column(
                    modifier = Modifier.height(208.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = stringResource(R.string.range_pos_15),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.range_pos_5),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.range_90_ref),
                        style = MonoLabelTextStyle,
                        color = colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.range_neg_5),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.range_neg_15),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                // Vertical Glass Spirit Tube
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(208.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colorScheme.surfaceContainerLowest)
                        .border(1.dp, colorScheme.outline, RoundedCornerShape(4.dp))
                        .semantics { contentDescription = gaugeCd },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val channelW = 56.dp.toPx()
                        val channelTop = 14.dp.toPx()
                        val channelH = (size.height - channelTop * 2f).coerceAtLeast(1f)
                        val channelLeft = cx - channelW / 2f
                        val channelRadius = CornerRadius(channelW / 2f, channelW / 2f)

                        // Left & Right precision ticks
                        for (i in 0..8) {
                            val ty = channelTop + channelH * (i / 8f)
                            val isCenter = i == 4
                            val isMajor = i % 2 == 0
                            val tickW = when {
                                isCenter -> 10.dp.toPx()
                                isMajor -> 7.dp.toPx()
                                else -> 4.dp.toPx()
                            }
                            val strokeW = if (isCenter) 2.dp.toPx() else 1.dp.toPx()
                            val col = if (isCenter) primaryColor else tickColor
                            drawLine(col, Offset(0f, ty), Offset(tickW, ty), strokeWidth = strokeW)
                            drawLine(
                                col,
                                Offset(size.width - tickW, ty),
                                Offset(size.width, ty),
                                strokeWidth = strokeW,
                            )
                        }

                        drawRoundRect(
                            color = channelColor,
                            topLeft = Offset(channelLeft, channelTop),
                            size = Size(channelW, channelH),
                            cornerRadius = channelRadius,
                        )
                        drawRoundRect(
                            color = tickColor,
                            topLeft = Offset(channelLeft, channelTop),
                            size = Size(channelW, channelH),
                            cornerRadius = channelRadius,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        // Moving vertical air bubble
                        val bubbleW = 44.dp.toPx()
                        val bubbleH = 56.dp.toPx()
                        val maxTravel = ((channelH - bubbleH) / 2f - 4.dp.toPx()).coerceAtLeast(0f)
                        val bubbleCenterY = cy + normalizedOffsetY * maxTravel
                        val bubbleLeft = cx - bubbleW / 2f
                        val bubbleTop = bubbleCenterY - bubbleH / 2f
                        val bubbleRadius = CornerRadius(bubbleW / 2f, bubbleW / 2f)

                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(bubbleLeft, bubbleTop),
                            size = Size(bubbleW, bubbleH),
                            cornerRadius = bubbleRadius,
                        )
                        drawRoundRect(
                            color = bubbleBorderColor,
                            topLeft = Offset(bubbleLeft, bubbleTop),
                            size = Size(bubbleW, bubbleH),
                            cornerRadius = bubbleRadius,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        // Symmetrically centered side specular highlight
                        val sheenW = 6.dp.toPx()
                        val sheenH = 20.dp.toPx()
                        drawRoundRect(
                            color = bubbleHighlightColor,
                            topLeft = Offset(bubbleLeft + 6.dp.toPx(), bubbleCenterY - sheenH / 2f),
                            size = Size(sheenW, sheenH),
                            cornerRadius = CornerRadius(sheenW / 2f, sheenW / 2f),
                        )

                        // Precision center dot inside the liquid bubble
                        drawCircle(
                            color = bubbleDotColor,
                            radius = 3.dp.toPx(),
                            center = Offset(cx, bubbleCenterY),
                        )

                        // Center horizontal target frame
                        val refHalfH = 32.dp.toPx()
                        drawLine(
                            color = primaryColor,
                            start = Offset(channelLeft, cy - refHalfH),
                            end = Offset(channelLeft + channelW, cy - refHalfH),
                            strokeWidth = 2.dp.toPx(),
                        )
                        drawLine(
                            color = primaryColor,
                            start = Offset(channelLeft, cy + refHalfH),
                            end = Offset(channelLeft + channelW, cy + refHalfH),
                            strokeWidth = 2.dp.toPx(),
                        )
                        drawLine(
                            color = tickColor.copy(alpha = 0.7f),
                            start = Offset(channelLeft, cy),
                            end = Offset(channelLeft + channelW, cy),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }

                // Side guidance text
                Column(
                    modifier = Modifier.widthIn(max = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_correction_dir),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor,
                    )
                }
            }
        }
    }
}

@Composable
fun CenterBullseyePanel(
    state: LevelUiState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "c_accent_color",
    )
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.34f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val liquidColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    // Zero-snapped coordinates so 0.0° locks the bubble mathematically to exact (0, 0) center
    val sx = state.snappedX
    val sy = state.snappedY
    val dist = hypot(sx.toDouble(), sy.toDouble()).toFloat()
    val maxNorm = 0.64f
    val rawNormX = if (dist > 0.001f) (sx / dist) * (dist / 8f).coerceAtMost(1f) * maxNorm else 0f
    val rawNormY = if (dist > 0.001f) (sy / dist) * (dist / 8f).coerceAtMost(1f) * maxNorm else 0f

    val animNormX by animateFloatAsState(
        targetValue = rawNormX,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "c_bubble_x",
    )
    val animNormY by animateFloatAsState(
        targetValue = rawNormY,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "c_bubble_y",
    )

    val effectiveNormX = if (rawNormX == 0f && abs(animNormX) < 0.004f) 0f else animNormX
    val effectiveNormY = if (rawNormY == 0f && abs(animNormY) < 0.004f) 0f else animNormY

    val formattedCombined = LevelUiState.formatUnsignedDegrees(state.combined)
    val gaugeCd = stringResource(R.string.cd_center_gauge, formattedCombined)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.panel_c_title),
                    style = MonoLabelTextStyle,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        if (isLevel) R.string.status_c_locked else R.string.status_c_unlevel,
                    ),
                    style = MonoLabelTextStyle,
                    color = accentColor,
                )
            }

            // 2D Circular Bull's-Eye Spirit Level
            BoxWithConstraints(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(208.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerLowest)
                    .border(1.dp, colorScheme.outline, CircleShape)
                    .semantics { contentDescription = gaugeCd },
                contentAlignment = Alignment.Center,
            ) {
                val outerDiameter = maxWidth
                val discDiameter = outerDiameter * (176f / 208f)

                Box(
                    modifier = Modifier
                        .size(discDiameter)
                        .clip(CircleShape)
                        .background(liquidColor)
                        .border(1.dp, tickColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f

                        // Mid reference ring
                        drawCircle(
                            color = tickColor,
                            radius = radius * (56f / 88f),
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        // Crosshair axes intersecting strictly at center
                        drawLine(
                            color = tickColor,
                            start = Offset(0f, center.y),
                            end = Offset(size.width, center.y),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x, 0f),
                            end = Offset(center.x, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )

                        // Center target ring (flips color between primary & secondary)
                        drawCircle(
                            color = accentColor,
                            radius = radius * (24f / 88f),
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )

                        // Floating 2D air bubble locked at exact center when 0.0°
                        val bubbleRadius = 20.dp.toPx()
                        val bubbleCenter = Offset(
                            x = center.x + effectiveNormX * (radius - bubbleRadius * 0.4f),
                            y = center.y + effectiveNormY * (radius - bubbleRadius * 0.4f),
                        )
                        drawCircle(
                            color = accentColor,
                            radius = bubbleRadius,
                            center = bubbleCenter,
                        )
                        drawCircle(
                            color = bubbleBorderColor,
                            radius = bubbleRadius,
                            center = bubbleCenter,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        // Symmetrically centered inner gloss arc (balanced optically around exact center)
                        val sheenW = 14.dp.toPx()
                        val sheenH = 6.dp.toPx()
                        drawRoundRect(
                            color = bubbleHighlightColor,
                            topLeft = Offset(
                                x = bubbleCenter.x - sheenW / 2f,
                                y = bubbleCenter.y - bubbleRadius + 4.5.dp.toPx(),
                            ),
                            size = Size(sheenW, sheenH),
                            cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f),
                        )

                        // Exact geometric center dot inside the liquid bubble
                        drawCircle(
                            color = bubbleDotColor,
                            radius = 3.dp.toPx(),
                            center = bubbleCenter,
                        )
                    }

                    // Axis Labels
                    Text(
                        text = stringResource(R.string.axis_pos_y),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_neg_y),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_neg_x),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_pos_x),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp),
                    )
                }
            }

            Text(
                text = stringResource(
                    if (isLevel) R.string.hint_c_level else R.string.hint_c_tilted,
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}
