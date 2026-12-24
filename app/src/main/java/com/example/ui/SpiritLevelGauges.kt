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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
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
    val density = LocalDensity.current
    val stroke1 = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
    val stroke1_5 = remember(density) { Stroke(width = with(density) { 1.5.dp.toPx() }) }
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "h_accent_color",
    )
    val bubbleGlowColor = if (isLevel) colorScheme.primaryContainer else colorScheme.secondaryContainer
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.44f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val channelColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    val targetNormX = (state.snappedX / 12f).coerceIn(-1f, 1f)
    val animatedOffsetX by animateFloatAsState(
        targetValue = targetNormX,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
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
                .padding(horizontal = 14.dp, vertical = 14.dp),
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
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

                        drawLine(col, Offset(tx, 0f), Offset(tx, tickH), strokeWidth = strokeW)
                        drawLine(col, Offset(tx, size.height - tickH), Offset(tx, size.height), strokeWidth = strokeW)
                    }

                    val channelH = 60.dp.toPx()
                    val channelLeft = 10.dp.toPx()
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
                        style = stroke1,
                    )

                    val bubbleW = 62.dp.toPx()
                    val bubbleH = 48.dp.toPx()
                    val maxTravel = ((channelW - bubbleW) / 2f - 4.dp.toPx()).coerceAtLeast(0f)
                    val bubbleCenterX = cx + normalizedOffsetX * maxTravel
                    val bubbleLeft = bubbleCenterX - bubbleW / 2f
                    val bubbleTop = cy - bubbleH / 2f
                    val bubbleRadius = CornerRadius(bubbleH / 2f, bubbleH / 2f)

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(bubbleGlowColor, accentColor),
                            startY = bubbleTop,
                            endY = bubbleTop + bubbleH,
                        ),
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleW, bubbleH),
                        cornerRadius = bubbleRadius,
                    )
                    drawRoundRect(
                        color = bubbleBorderColor,
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleW, bubbleH),
                        cornerRadius = bubbleRadius,
                        style = stroke1_5,
                    )

                    val sheenW = 22.dp.toPx()
                    val sheenH = 6.dp.toPx()
                    drawRoundRect(
                        color = bubbleHighlightColor,
                        topLeft = Offset(bubbleCenterX - sheenW / 2f, bubbleTop + 6.dp.toPx()),
                        size = Size(sheenW, sheenH),
                        cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f),
                    )

                    // Precision dead-center dot inside the liquid bubble
                    drawCircle(
                        color = bubbleDotColor,
                        radius = 3.5.dp.toPx(),
                        center = Offset(bubbleCenterX, cy),
                    )

                    val refHalfW = 34.dp.toPx()
                    drawLine(primaryColor, Offset(cx - refHalfW, channelTop), Offset(cx - refHalfW, channelTop + channelH), strokeWidth = 2.dp.toPx())
                    drawLine(primaryColor, Offset(cx + refHalfW, channelTop), Offset(cx + refHalfW, channelTop + channelH), strokeWidth = 2.dp.toPx())
                    drawLine(tickColor.copy(alpha = 0.7f), Offset(cx, channelTop), Offset(cx, channelTop + channelH), strokeWidth = 1.dp.toPx())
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
                        .padding(horizontal = 6.dp),
                    maxLines = 1,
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
    val density = LocalDensity.current
    val stroke1 = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
    val stroke1_5 = remember(density) { Stroke(width = with(density) { 1.5.dp.toPx() }) }
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "v_accent_color",
    )
    val bubbleGlowColor = if (isLevel) colorScheme.primaryContainer else colorScheme.secondaryContainer
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.44f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val primaryColor = colorScheme.primary
    val channelColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    val targetNormY = (state.snappedY / 11f).coerceIn(-1f, 1f)
    val animatedOffsetY by animateFloatAsState(
        targetValue = targetNormY,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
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
                .padding(horizontal = 14.dp, vertical = 14.dp),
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
                    text = stringResource(if (isLevel) R.string.status_v_plumb else R.string.status_v_tilted),
                    style = MonoLabelTextStyle,
                    color = accentColor,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.height(216.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(stringResource(R.string.range_pos_15), style = MonoLabelTextStyle, color = colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.range_pos_5), style = MonoLabelTextStyle, color = colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.range_90_ref), style = MonoLabelTextStyle, color = colorScheme.primary)
                    Text(stringResource(R.string.range_neg_5), style = MonoLabelTextStyle, color = colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.range_neg_15), style = MonoLabelTextStyle, color = colorScheme.onSurfaceVariant)
                }

                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(216.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colorScheme.surfaceContainerLowest)
                        .border(1.dp, colorScheme.outline, RoundedCornerShape(4.dp))
                        .semantics { contentDescription = gaugeCd },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val channelW = 60.dp.toPx()
                        val channelTop = 14.dp.toPx()
                        val channelH = (size.height - channelTop * 2f).coerceAtLeast(1f)
                        val channelLeft = cx - channelW / 2f
                        val channelRadius = CornerRadius(channelW / 2f, channelW / 2f)

                        for (i in 0..8) {
                            val ty = channelTop + channelH * (i / 8f)
                            val isCenter = i == 4
                            val isMajor = i % 2 == 0
                            val tickW = when {
                                isCenter -> 10.dp.toPx()
                                isMajor -> 6.5.dp.toPx()
                                else -> 4.dp.toPx()
                            }
                            val strokeW = if (isCenter) 2.dp.toPx() else 1.dp.toPx()
                            val col = if (isCenter) primaryColor else tickColor
                            drawLine(col, Offset(0f, ty), Offset(tickW, ty), strokeWidth = strokeW)
                            drawLine(col, Offset(size.width - tickW, ty), Offset(size.width, ty), strokeWidth = strokeW)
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
                            style = stroke1,
                        )

                        val bubbleW = 48.dp.toPx()
                        val bubbleH = 62.dp.toPx()
                        val maxTravel = ((channelH - bubbleH) / 2f - 4.dp.toPx()).coerceAtLeast(0f)
                        val bubbleCenterY = cy + normalizedOffsetY * maxTravel
                        val bubbleLeft = cx - bubbleW / 2f
                        val bubbleTop = bubbleCenterY - bubbleH / 2f
                        val bubbleRadius = CornerRadius(bubbleW / 2f, bubbleW / 2f)

                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(bubbleGlowColor, accentColor),
                                startX = bubbleLeft,
                                endX = bubbleLeft + bubbleW,
                            ),
                            topLeft = Offset(bubbleLeft, bubbleTop),
                            size = Size(bubbleW, bubbleH),
                            cornerRadius = bubbleRadius,
                        )
                        drawRoundRect(
                            color = bubbleBorderColor,
                            topLeft = Offset(bubbleLeft, bubbleTop),
                            size = Size(bubbleW, bubbleH),
                            cornerRadius = bubbleRadius,
                            style = stroke1_5,
                        )

                        val sheenW = 6.dp.toPx()
                        val sheenH = 22.dp.toPx()
                        drawRoundRect(
                            color = bubbleHighlightColor,
                            topLeft = Offset(bubbleLeft + 6.dp.toPx(), bubbleCenterY - sheenH / 2f),
                            size = Size(sheenW, sheenH),
                            cornerRadius = CornerRadius(sheenW / 2f, sheenW / 2f),
                        )

                        drawCircle(
                            color = bubbleDotColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(cx, bubbleCenterY),
                        )

                        val refHalfH = 34.dp.toPx()
                        drawLine(primaryColor, Offset(channelLeft, cy - refHalfH), Offset(channelLeft + channelW, cy - refHalfH), strokeWidth = 2.dp.toPx())
                        drawLine(primaryColor, Offset(channelLeft, cy + refHalfH), Offset(channelLeft + channelW, cy + refHalfH), strokeWidth = 2.dp.toPx())
                        drawLine(tickColor.copy(alpha = 0.7f), Offset(channelLeft, cy), Offset(channelLeft + channelW, cy), strokeWidth = 1.dp.toPx())
                    }
                }

                Column(
                    modifier = Modifier.widthIn(max = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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

            Box(modifier = Modifier.height(1.dp))
        }
    }
}

@Composable
fun CenterBullseyePanel(
    state: LevelUiState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val stroke1 = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
    val stroke1_5 = remember(density) { Stroke(width = with(density) { 1.5.dp.toPx() }) }
    val stroke2 = remember(density) { Stroke(width = with(density) { 2.dp.toPx() }) }
    val isLevel = state.isLevel
    val accentColor by animateColorAsState(
        targetValue = if (isLevel) colorScheme.primary else colorScheme.secondary,
        animationSpec = tween(durationMillis = 120),
        label = "c_accent_color",
    )
    val bubbleGlowColor = if (isLevel) colorScheme.primaryContainer else colorScheme.secondaryContainer
    val bubbleHighlightColor = colorScheme.onPrimary.copy(alpha = 0.42f)
    val bubbleDotColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary
    val tickColor = colorScheme.outlineVariant
    val liquidColor = colorScheme.surfaceVariant
    val bubbleBorderColor = if (isLevel) colorScheme.onPrimary else colorScheme.onSecondary

    val sx = state.snappedX
    val sy = state.snappedY
    val dist = hypot(sx.toDouble(), sy.toDouble()).toFloat()
    val maxNorm = 0.64f
    val rawNormX = if (dist > 0.001f) (sx / dist) * (dist / 8f).coerceAtMost(1f) * maxNorm else 0f
    val rawNormY = if (dist > 0.001f) (sy / dist) * (dist / 8f).coerceAtMost(1f) * maxNorm else 0f

    val animNormX by animateFloatAsState(
        targetValue = rawNormX,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "c_bubble_x",
    )
    val animNormY by animateFloatAsState(
        targetValue = rawNormY,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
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
                .padding(horizontal = 14.dp, vertical = 14.dp),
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
                    text = stringResource(if (isLevel) R.string.status_c_locked else R.string.status_c_unlevel),
                    style = MonoLabelTextStyle,
                    color = accentColor,
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerLowest)
                    .border(1.dp, colorScheme.outline, CircleShape)
                    .semantics { contentDescription = gaugeCd },
                contentAlignment = Alignment.Center,
            ) {
                val discDiameter = maxWidth * (190f / 220f)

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

                        drawCircle(tickColor, radius = radius * (60f / 95f), center = center, style = stroke1)
                        drawLine(tickColor, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.dp.toPx())
                        drawLine(tickColor, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.dp.toPx())
                        drawCircle(accentColor, radius = radius * (25f / 95f), center = center, style = stroke2)

                        val bubbleRadius = 21.dp.toPx()
                        val bubbleCenter = Offset(
                            x = center.x + effectiveNormX * (radius - bubbleRadius * 0.42f),
                            y = center.y + effectiveNormY * (radius - bubbleRadius * 0.42f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(bubbleGlowColor, accentColor),
                                center = Offset(bubbleCenter.x, bubbleCenter.y - bubbleRadius * 0.25f),
                                radius = bubbleRadius * 1.25f,
                            ),
                            radius = bubbleRadius,
                            center = bubbleCenter,
                        )
                        drawCircle(bubbleBorderColor, radius = bubbleRadius, center = bubbleCenter, style = stroke1_5)

                        val sheenW = 14.dp.toPx()
                        val sheenH = 5.5.dp.toPx()
                        drawRoundRect(
                            color = bubbleHighlightColor,
                            topLeft = Offset(
                                x = bubbleCenter.x - sheenW / 2f,
                                y = bubbleCenter.y - bubbleRadius + 4.5.dp.toPx(),
                            ),
                            size = Size(sheenW, sheenH),
                            cornerRadius = CornerRadius(sheenH / 2f, sheenH / 2f),
                        )

                        drawCircle(
                            color = bubbleDotColor,
                            radius = 3.5.dp.toPx(),
                            center = bubbleCenter,
                        )
                    }

                    Text(
                        text = stringResource(R.string.axis_pos_y),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_neg_y),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_neg_x),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.axis_pos_x),
                        style = MonoLabelTextStyle,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
                    )
                }
            }

            Text(
                text = stringResource(if (isLevel) R.string.hint_c_level else R.string.hint_c_tilted),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
