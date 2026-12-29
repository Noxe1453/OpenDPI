package com.opendpi.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opendpi.app.ui.theme.LocalOpenDpiPalette
import com.opendpi.app.ui.theme.LocalReducedMotion

/**
 * Motion tokens distilled from emil-design-eng & apple-design:
 * - Strong custom ease-out: cubic-bezier(0.23, 1, 0.32, 1) — never ease-in
 * - UI transitions strictly <= 240ms; button press 140ms
 * - Critically damped springs (damping = 1.0) for interruptible tactile interactions
 * - GPU compositor-only properties (graphicsLayer scale/alpha/rotation)
 */
object MotionTokens {
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    const val DURATION_PRESS_MS = 140
    const val DURATION_STATE_MS = 200
    const val DURATION_TRANSITION_MS = 220

    fun <T> stateTween(): TweenSpec<T> = tween(
        durationMillis = DURATION_STATE_MS,
        easing = EaseOutStrong
    )

    fun <T> transitionTween(): TweenSpec<T> = tween(
        durationMillis = DURATION_TRANSITION_MS,
        easing = EaseOutStrong
    )

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Zero-relayout, GPU-composited pointer-down feedback with reduced-motion gating
 * and causal haptic trigger (emil-design-eng + apple-design §1, §13, §14).
 */
fun Modifier.applePressFeedback(
    pressedScale: Float = 0.97f,
    enabled: Boolean = true,
    hapticOnPress: Boolean = false,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    var isPressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = MotionTokens.pressSpring(),
        label = "gpuPressScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled && reducedMotion) 0.72f else 1f,
        animationSpec = tween(MotionTokens.DURATION_PRESS_MS, easing = MotionTokens.EaseOutStrong),
        label = "gpuPressAlpha"
    )

    val base = this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .pointerInput(enabled, hapticOnPress) {
            if (!enabled) return@pointerInput
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (hapticOnPress) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        base.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        base
    }
}

/**
 * GPU-cached orbital progress sweep used ONLY while connecting/stopping.
 * Completely unmounts when idle or connected -> 0% idle battery & GPU cost.
 */
@Composable
fun ConnectingOrbSweep(
    size: Dp,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val angle = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "orbSweep")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbSweepAngle"
        )
        value
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val strokePx = 2.5.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                val sweepBrush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.55f to accentColor.copy(alpha = 0.25f),
                    1.0f to accentColor
                )
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                onDrawBehind {
                    rotate(degrees = angle) {
                        drawArc(
                            brush = sweepBrush,
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = stroke
                        )
                    }
                }
            }
    )
}

/**
 * Precision 16.dp AMOLED surface container (craft-floor: declare elevation once — hairline border
 * on AMOLED dark, clean surface contrast on Light; no nested cards).
 */
@Composable
fun AmoledSection(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalOpenDpiPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = palette.bgSurface),
            border = if (palette.isDark) BorderStroke(0.75.dp, palette.borderHairline) else null,
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = if (palette.isDark) 0.dp else 1.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content
            )
        }
    }
}

/**
 * Lightweight GPU-cached AMOLED sparkline for in-app live ping & throughput history.
 * Uses drawWithCache so path & gradient allocations happen only when points change.
 */
@Composable
fun AmoledSparkline(
    values: List<Long>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .drawWithCache {
                val minVal = (values.minOrNull() ?: 0L).toFloat()
                val maxVal = (values.maxOrNull() ?: 1L).toFloat()
                val span = (maxVal - minVal).coerceAtLeast(4f)
                val padY = 4.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(4f)
                val stepX = size.width / (values.size - 1).coerceAtLeast(1)

                val linePath = Path()
                val fillPath = Path()
                values.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val norm = ((v.toFloat() - minVal) / span).coerceIn(0f, 1f)
                    val y = padY + usableH * (1f - norm)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = (idx - 1) * stepX
                        val prevNorm = ((values[idx - 1].toFloat() - minVal) / span).coerceIn(0f, 1f)
                        val prevY = padY + usableH * (1f - prevNorm)
                        val midX = (prevX + x) * 0.5f
                        linePath.cubicTo(midX, prevY, midX, y, x, y)
                        fillPath.cubicTo(midX, prevY, midX, y, x, y)
                    }
                    if (idx == values.lastIndex) {
                        fillPath.lineTo(x, size.height)
                        fillPath.close()
                    }
                }

                val fillBrush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
                    startY = 0f,
                    endY = size.height
                )
                val stroke = Stroke(
                    width = 1.75.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                onDrawBehind {
                    drawPath(path = fillPath, brush = fillBrush)
                    drawPath(path = linePath, color = lineColor, style = stroke)
                }
            }
    )
}
