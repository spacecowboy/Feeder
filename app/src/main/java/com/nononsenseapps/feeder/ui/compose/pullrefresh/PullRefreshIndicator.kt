package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.MutableCubic
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The pull-to-refresh indicator: a white disc with a soft shadow that morphs between gears while
 * refreshing and settles into a result glyph afterwards.
 *
 * Everything that changes per frame (rotation, morph, hub size, glyph progress) is an
 * [Animatable] owned by [IndicatorMotion]. Their values are only read inside a draw lambda, so
 * dragging and spinning invalidate the draw phase and never recompose.
 */
@Composable
fun PullRefreshIndicator(
    state: PullRefreshState,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    contentColor: Color = Color.Black,
    successColor: Color = Color(0xFF2E7D32),
    failureColor: Color = Color(0xFFC62828),
    contentDescription: String? = null,
) {
    val motion = remember { IndicatorMotion() }

    LaunchedEffect(state, motion) {
        snapshotFlow { state.phase }.collectLatest { phase ->
            when (phase) {
                PullRefreshPhase.Idle -> motion.reset()
                PullRefreshPhase.Refreshing -> motion.spin(state)
                PullRefreshPhase.Result -> motion.settle(state)
            }
        }
    }

    val shapePath = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    val glyphPath = remember { Path() }
    val cubic = remember { MutableCubic() }
    val matrix = remember { Matrix() }

    Box(
        modifier =
            modifier
                .size(IndicatorSize)
                .let { base ->
                    if (contentDescription == null) {
                        base
                    } else {
                        base.semantics { this.contentDescription = contentDescription }
                    }
                }.drawIndicatorBehind(
                    state = state,
                    motion = motion,
                    shapePath = shapePath,
                    glyphPath = glyphPath,
                    cubic = cubic,
                    matrix = matrix,
                    containerColor = containerColor,
                    contentColor = contentColor,
                    successColor = successColor,
                    failureColor = failureColor,
                ),
    )
}

private fun Modifier.drawIndicatorBehind(
    state: PullRefreshState,
    motion: IndicatorMotion,
    shapePath: Path,
    glyphPath: Path,
    cubic: MutableCubic,
    matrix: Matrix,
    containerColor: Color,
    contentColor: Color,
    successColor: Color,
    failureColor: Color,
): Modifier =
    this.then(
        Modifier.drawBehind {
            val center = this.center
            val circleRadius = size.minDimension / 2f
            val shapeRadius = size.minDimension * 0.31f
            val pullProgress = (state.position / state.refreshingOffsetPx).coerceIn(0f, 1f)
            val phase = state.phase

            drawIndicatorShadow(center = center, circleRadius = circleRadius)
            drawCircle(color = containerColor, radius = circleRadius, center = center)

            when (phase) {
                PullRefreshPhase.Idle ->
                    drawWasher(
                        center = center,
                        shapeRadius = shapeRadius,
                        progress = pullProgress,
                        color = contentColor,
                    )

                PullRefreshPhase.Refreshing ->
                    drawSpin(
                        center = center,
                        shapeRadius = shapeRadius,
                        motion = motion,
                        shapePath = shapePath,
                        cubic = cubic,
                        matrix = matrix,
                        color = contentColor,
                    )

                PullRefreshPhase.Result ->
                    drawResult(
                        center = center,
                        shapeRadius = shapeRadius,
                        motion = motion,
                        outcome = state.outcome,
                        shapePath = shapePath,
                        glyphPath = glyphPath,
                        cubic = cubic,
                        matrix = matrix,
                        glyphColor = containerColor,
                        successColor = successColor,
                        failureColor = failureColor,
                    )
            }
        },
    )

private fun DrawScope.drawIndicatorShadow(
    center: Offset,
    circleRadius: Float,
) {
    val extent = circleRadius * 0.35f
    val offsetY = circleRadius * 0.10f
    val radius = circleRadius + extent

    drawOval(
        brush =
            Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent),
                center = center + Offset(0f, offsetY),
                radius = radius,
            ),
        topLeft = Offset(center.x - radius, center.y - radius + offsetY),
        size = Size(radius * 2f, radius * 2f),
    )
}

private fun DrawScope.drawWasher(
    center: Offset,
    shapeRadius: Float,
    progress: Float,
    color: Color,
) {
    val radius = shapeRadius * (0.4f + 0.6f * progress)
    val stroke = (radius * 0.38f).coerceAtLeast(1f)
    drawCircle(
        color = color,
        radius = (radius - stroke / 2f).coerceAtLeast(0.5f),
        center = center,
        style = Stroke(width = stroke),
    )
}

private fun DrawScope.drawSpin(
    center: Offset,
    shapeRadius: Float,
    motion: IndicatorMotion,
    shapePath: Path,
    cubic: MutableCubic,
    matrix: Matrix,
    color: Color,
) {
    val morph = PullRefreshShapes.spinMorphs[motion.spinIndex]
    shapePath.rewind()
    morph.toPath(progress = motion.morph.value, path = shapePath, cubic = cubic)

    val hub = HUB_RADIUS * motion.hub.value
    if (hub > 0f) {
        shapePath.addOval(Rect(-hub, -hub, hub, hub))
    }

    matrix.reset()
    matrix.translate(center.x, center.y)
    matrix.rotateZ(motion.rotation.value)
    matrix.scale(shapeRadius, shapeRadius)
    shapePath.transform(matrix)

    drawPath(path = shapePath, color = color)
}

private fun DrawScope.drawResult(
    center: Offset,
    shapeRadius: Float,
    motion: IndicatorMotion,
    outcome: PullRefreshOutcome?,
    shapePath: Path,
    glyphPath: Path,
    cubic: MutableCubic,
    matrix: Matrix,
    glyphColor: Color,
    successColor: Color,
    failureColor: Color,
) {
    if (outcome == null) return
    val success = outcome == PullRefreshOutcome.Success
    val morph = PullRefreshShapes.resultMorph(motion.resultFromIndex, outcome)

    shapePath.rewind()
    morph.toPath(progress = motion.settle.value, path = shapePath, cubic = cubic)

    // The hub shrinks away as the result glyph appears, so the check/cross has a solid face.
    val hub = HUB_RADIUS * (1f - motion.settle.value)
    if (hub > 0.01f) {
        shapePath.addOval(Rect(-hub, -hub, hub, hub))
    }

    matrix.reset()
    matrix.translate(center.x, center.y)
    matrix.rotateZ(motion.rotation.value)
    matrix.scale(shapeRadius, shapeRadius)
    shapePath.transform(matrix)

    drawPath(
        path = shapePath,
        color = if (success) successColor else failureColor,
    )

    val glyphProgress = ((motion.settle.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
    if (glyphProgress > 0f) {
        drawGlyph(
            center = center,
            shapeRadius = shapeRadius,
            success = success,
            color = glyphColor,
            alpha = glyphProgress,
            glyphPath = glyphPath,
        )
    }
}

private fun DrawScope.drawGlyph(
    center: Offset,
    shapeRadius: Float,
    success: Boolean,
    color: Color,
    alpha: Float,
    glyphPath: Path,
) {
    val r = shapeRadius * 0.5f
    glyphPath.reset()

    if (success) {
        glyphPath.moveTo(center.x - r * 0.7f, center.y)
        glyphPath.lineTo(center.x - r * 0.15f, center.y + r * 0.55f)
        glyphPath.lineTo(center.x + r * 0.8f, center.y - r * 0.55f)
    } else {
        glyphPath.moveTo(center.x - r * 0.4f, center.y - r * 0.4f)
        glyphPath.lineTo(center.x + r * 0.4f, center.y + r * 0.4f)
        glyphPath.moveTo(center.x + r * 0.4f, center.y - r * 0.4f)
        glyphPath.lineTo(center.x - r * 0.4f, center.y + r * 0.4f)
    }

    drawPath(
        path = glyphPath,
        color = color,
        alpha = alpha,
        style =
            Stroke(
                width = shapeRadius * 0.16f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
    )
}

/**
 * Writes a morph into [path] using a reused [MutableCubic], so spinning does not allocate a new
 * cubic list on every frame.
 */
private fun Morph.toPath(
    progress: Float,
    path: Path,
    cubic: MutableCubic,
) {
    var first = true
    forEachCubic(progress, cubic) { segment ->
        if (first) {
            path.moveTo(segment.anchor0X, segment.anchor0Y)
            first = false
        }
        path.cubicTo(
            segment.control0X,
            segment.control0Y,
            segment.control1X,
            segment.control1Y,
            segment.anchor1X,
            segment.anchor1Y,
        )
    }
    path.close()
}

@Stable
private class IndicatorMotion {
    val rotation = Animatable(0f)
    val morph = Animatable(0f)
    val settle = Animatable(0f)
    val hub = Animatable(1f)

    var spinIndex by mutableIntStateOf(0)
        private set

    var resultFromIndex by mutableIntStateOf(0)
        private set

    suspend fun reset() {
        rotation.snapTo(0f)
        morph.snapTo(0f)
        settle.snapTo(0f)
        hub.snapTo(1f)
        spinIndex = 0
        resultFromIndex = 0
    }

    suspend fun spin(state: PullRefreshState) =
        coroutineScope {
            reset()
            hub.snapTo(1f)

            val startAngle = (state.position / state.refreshingOffsetPx).coerceIn(0f, 1f) * 180f
            rotation.snapTo(startAngle)

            var angle = startAngle
            val rotateJob =
                launch {
                    while (isActive) {
                        rotation.animateTo(
                            targetValue = angle + 360f,
                            animationSpec = tween(durationMillis = 1400, easing = LinearEasing),
                        )
                        angle += 360f
                        if (angle > 3600f) angle %= 360f
                    }
                }

            try {
                while (isActive) {
                    morph.snapTo(0f)
                    morph.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 220f),
                    )
                    spinIndex = (spinIndex + 1) % PullRefreshShapes.spin.size
                }
            } finally {
                rotateJob.cancel()
            }
        }

    suspend fun settle(state: PullRefreshState) =
        coroutineScope {
            val outcome = state.outcome ?: return@coroutineScope
            resultFromIndex = spinIndex

            // Stop the rotation on a multiple of 30 degrees instead of wherever the spin was.
            val target = (rotation.value / 30f).roundToInt() * 30f
            launch {
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 400, easing = FastOutLinearInEasing),
                )
            }
            launch {
                hub.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 280),
                )
            }

            settle.snapTo(0f)
            settle.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
            )
        }
}

private val IndicatorSize = 48.dp

/** Hub radius in unit shape coordinates (the shapes themselves have radius 1). */
private const val HUB_RADIUS = 0.30f
