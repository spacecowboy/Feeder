package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Pull-to-refresh indicator backed by Material 3's [ContainedLoadingIndicator],
 * transitioning into a success or failure badge on completion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullRefreshIndicator(
    state: PullRefreshState,
    modifier: Modifier = Modifier,
    containerColor: Color = LoadingIndicatorDefaults.containedContainerColor,
    contentColor: Color = LoadingIndicatorDefaults.containedIndicatorColor,
    successColor: Color = MaterialTheme.colorScheme.tertiary,
    onSuccessColor: Color = MaterialTheme.colorScheme.onTertiary,
    failureColor: Color = MaterialTheme.colorScheme.error,
    onFailureColor: Color = MaterialTheme.colorScheme.onError,
    contentDescription: String? = null,
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(LoadingIndicatorDefaults.ContainerWidth)
                .let { base ->
                    if (contentDescription == null) {
                        base
                    } else {
                        base.semantics { this.contentDescription = contentDescription }
                    }
                },
    ) {
        AnimatedContent(
            targetState = state.phase,
            transitionSpec = {
                (scaleIn(animationSpec = spatialSpec, initialScale = 0.8f) + fadeIn(effectsSpec))
                    .togetherWith(
                        scaleOut(animationSpec = spatialSpec, targetScale = 0.8f) + fadeOut(effectsSpec),
                    )
            },
            label = "PullRefreshPhaseTransition",
        ) { phase ->
            when (phase) {
                PullRefreshPhase.Idle ->
                    ContainedLoadingIndicator(
                        progress = { (state.position / state.refreshingOffsetPx).coerceIn(0f, 1f) },
                        containerColor = containerColor,
                        indicatorColor = contentColor,
                    )

                PullRefreshPhase.Refreshing ->
                    ContainedLoadingIndicator(
                        containerColor = containerColor,
                        indicatorColor = contentColor,
                    )

                PullRefreshPhase.Result ->
                    ResultBadge(
                        outcome = state.outcome,
                        successColor = successColor,
                        onSuccessColor = onSuccessColor,
                        failureColor = failureColor,
                        onFailureColor = onFailureColor,
                    )
            }
        }
    }
}

@Composable
private fun ResultBadge(
    outcome: PullRefreshOutcome?,
    successColor: Color,
    onSuccessColor: Color,
    failureColor: Color,
    onFailureColor: Color,
    modifier: Modifier = Modifier,
) {
    if (outcome == null) return
    val success = outcome == PullRefreshOutcome.Success
    val badgeColor = if (success) successColor else failureColor
    val glyphColor = if (success) onSuccessColor else onFailureColor

    val glyphProgress = remember { Animatable(0f) }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(outcome) {
        glyphProgress.snapTo(0f)
        glyphProgress.animateTo(targetValue = 1f, animationSpec = effectsSpec)
    }

    val glyphPath = remember { Path() }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = CircleShape,
        color = badgeColor,
        shadowElevation = 3.dp,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val activeRadius = (size.minDimension * ACTIVE_TO_CONTAINER_RATIO) / 2f
            val r = activeRadius * 0.45f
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
                color = glyphColor,
                alpha = glyphProgress.value,
                style =
                    Stroke(
                        width = activeRadius * 0.15f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
            )
        }
    }
}

private const val ACTIVE_TO_CONTAINER_RATIO = 38f / 48f
