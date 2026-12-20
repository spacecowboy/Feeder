package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The three phases of a pull-to-refresh cycle.
 *
 * There is deliberately no "cancelled" phase: once a refresh is requested it cannot be undone by
 * pushing the indicator back up, because the work is still running underneath. An upward gesture
 * can only collapse the overpull.
 */
internal enum class PullRefreshPhase {
    Idle,
    Refreshing,
    Result,
}

/**
 * How a refresh ended. The caller owns this value; the indicator uses it to show a result glyph.
 *
 * Pass `null` when the outcome is not known (for example, when a refresh only schedules background
 * work and never reports back). In that case the indicator simply hides after the minimum display
 * time.
 */
enum class PullRefreshOutcome {
    Success,
    Failure,
}

/**
 * Creates a [PullRefreshState] that is remembered across compositions.
 *
 * @param refreshing Whether the caller is currently refreshing. The caller owns this flag; the
 * state machine only reacts to it.
 * @param onRefresh Invoked when the user pulls past [refreshThreshold] and releases.
 * @param outcome The result of the last refresh, shown as a glyph before the indicator hides.
 * @param refreshThreshold The pull distance, in dp, that arms the refresh.
 * @param maxDistance The pull distance, in dp, at which the rubber band is at its stiffest.
 */
@Composable
fun rememberPullRefreshState(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    outcome: PullRefreshOutcome? = null,
    refreshThreshold: Dp = PullRefreshDefaults.RefreshThreshold,
    maxDistance: Dp = PullRefreshDefaults.MaxDistance,
): PullRefreshState {
    require(refreshThreshold > 0.dp) { "The refresh threshold must be greater than zero!" }
    require(maxDistance > refreshThreshold) { "maxDistance must be greater than refreshThreshold" }

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val onRefreshState = rememberUpdatedState(onRefresh)

    val density = LocalDensity.current
    val thresholdPx = with(density) { refreshThreshold.toPx() }
    val maxDistancePx = with(density) { maxDistance.toPx() }

    val state =
        remember(scope, haptics, thresholdPx, maxDistancePx) {
            PullRefreshState(
                scope = scope,
                onRefreshState = onRefreshState,
                haptics = haptics,
                refreshingOffsetPx = thresholdPx,
                maxDistancePx = maxDistancePx,
            )
        }

    LaunchedEffect(refreshing, outcome) {
        state.syncCallerState(refreshing = refreshing, outcome = outcome)
    }

    return state
}

/**
 * State and logic for a pull-to-refresh gesture.
 *
 * The drawn value [position] is written synchronously from the nested-scroll callback, so the
 * indicator always tracks the finger. All animations write the same value from a coroutine, which
 * means grabbing the indicator mid-animation cancels the animation instead of fighting it.
 */
@Stable
class PullRefreshState internal constructor(
    private val scope: CoroutineScope,
    private val onRefreshState: State<() -> Unit>,
    private val haptics: HapticFeedback,
    internal val refreshingOffsetPx: Float,
    internal val maxDistancePx: Float,
) {
    /**
     * How far the indicator is pulled, in pixels. Zero means fully hidden above the top edge;
     * [refreshingOffsetPx] means fully revealed at its resting position.
     */
    var position by mutableFloatStateOf(0f)
        private set

    internal var phase: PullRefreshPhase by mutableStateOf(PullRefreshPhase.Idle)

    var outcome: PullRefreshOutcome? by mutableStateOf(null)
        private set

    /**
     * Whether a programmatic refresh may reveal the indicator. When the list is scrolled away from
     * the top, a refresh that the user did not pull for runs silently instead of covering rows.
     */
    internal var canReveal: Boolean = true

    private var armed = false
    private var dragging = false
    private var hideRequested = false
    private var refreshObserved = false
    private var revealed = true
    private var lastCallerRefreshing = false
    private var pendingOutcome: PullRefreshOutcome? = null
    private var refreshStartedAt = TimeSource.Monotonic.markNow()
    private var settleJob: Job? = null
    private var finishJob: Job? = null
    private var confirmJob: Job? = null

    /**
     * Called from the nested-scroll connection for every user-input delta.
     *
     * Positive delta means the user is pulling down, negative means pushing back up. The returned
     * value is what the connection consumed. Pulling down consumes the whole delta (the excess is
     * rubber-banded, not passed to a list that is already at the top). Pushing up consumes only
     * what is needed to collapse the indicator, so the rest reaches the list.
     */
    internal fun onPull(delta: Float): Float {
        if (delta == 0f) return 0f

        val floor = collapseFloor()
        if (delta < 0f && position <= floor) return 0f

        // A new gesture wins over any running settle or hide animation.
        settleJob?.cancel()

        if (delta > 0f) {
            if (!dragging && phase == PullRefreshPhase.Result && hideRequested) {
                // A *new* gesture starts a new pull. The same gesture that is still holding the
                // indicator must not re-arm and fire a second refresh.
                hideRequested = false
                phase = PullRefreshPhase.Idle
                outcome = null
            }
            position += delta * pullRate(position)
            dragging = true
            updateArmed()
            return delta
        }

        val start = position
        position = (position + delta).coerceAtLeast(floor)
        dragging = true
        updateArmed()
        return position - start
    }

    /**
     * Called when the gesture ends. Does not suspend: the settle animation is started in the
     * state's own scope, so the parent's fling velocity is not held hostage by it.
     */
    internal fun onRelease(velocity: Float): Float {
        dragging = false

        if (position <= 0f) {
            if (phase == PullRefreshPhase.Idle) armed = false
            return 0f
        }

        when (phase) {
            PullRefreshPhase.Idle ->
                if (armed) {
                    startRefresh()
                } else {
                    launchSettle(target = 0f, spec = SettleSpec)
                }

            PullRefreshPhase.Refreshing -> launchSettle(target = refreshingOffsetPx, spec = SettleSpec)

            PullRefreshPhase.Result ->
                if (hideRequested) {
                    launchSettle(target = 0f, spec = HideSpec) { resetToIdle() }
                } else {
                    launchSettle(target = refreshingOffsetPx, spec = SettleSpec)
                }
        }

        armed = false
        return if (velocity > 0f) velocity else 0f
    }

    /** Synchronises the caller-owned [refreshing] flag and outcome with the state machine. */
    internal fun syncCallerState(
        refreshing: Boolean,
        outcome: PullRefreshOutcome?,
    ) {
        pendingOutcome = outcome

        if (refreshing == lastCallerRefreshing) return
        lastCallerRefreshing = refreshing

        if (refreshing) {
            when (phase) {
                // The caller is already refreshing (an automatic sync, or a refresh that started
                // before this state existed), so no gesture fired. Reveal only if the list is at
                // the top, and skip the "did the caller ever answer?" safety net.
                PullRefreshPhase.Idle -> {
                    beginRefresh()
                    observeCallerRefresh()
                }

                PullRefreshPhase.Refreshing -> observeCallerRefresh()

                PullRefreshPhase.Result -> {
                    beginRefresh()
                    observeCallerRefresh()
                }
            }
        } else if (phase == PullRefreshPhase.Refreshing) {
            finish()
        }
    }

    /** The caller has confirmed a refresh is in flight; the confirm window is no longer needed. */
    private fun observeCallerRefresh() {
        refreshObserved = true
        confirmJob?.cancel()
    }

    private fun startRefresh() {
        beginRefresh()
        // A background sync may already be running, in which case the caller's flag will not
        // change and the confirm window must not cut the refresh short.
        if (lastCallerRefreshing) observeCallerRefresh()
        onRefreshState.value()
    }

    private fun beginRefresh() {
        settleJob?.cancel()
        finishJob?.cancel()
        confirmJob?.cancel()

        phase = PullRefreshPhase.Refreshing
        outcome = null
        hideRequested = false
        refreshObserved = false
        armed = false
        refreshStartedAt = TimeSource.Monotonic.markNow()
        revealed = canReveal

        if (revealed) {
            launchSettle(target = refreshingOffsetPx, spec = SettleSpec)
        } else {
            position = 0f
        }

        // The caller may never flip `refreshing` to true (a synchronous cache read, a no-op).
        // Finish anyway instead of spinning forever.
        confirmJob =
            scope.launch {
                delay(ConfirmWindow)
                if (!refreshObserved && phase == PullRefreshPhase.Refreshing) {
                    finish()
                }
            }
    }

    private fun finish() {
        if (phase != PullRefreshPhase.Refreshing) return
        confirmJob?.cancel()
        if (finishJob?.isActive == true) return

        finishJob =
            scope.launch {
                val remaining = MinRefreshDuration - refreshStartedAt.elapsedNow()
                if (remaining > Duration.ZERO) delay(remaining)

                if (!revealed || position <= 0f) {
                    resetToIdle()
                    return@launch
                }

                // The caller's outcome can arrive a frame or two after `refreshing` drops when the
                // two values come from different flows. Give it a brief window before hiding
                // without a result glyph.
                if (pendingOutcome == null) delay(OutcomeGrace)

                pendingOutcome?.let { result ->
                    outcome = result
                    phase = PullRefreshPhase.Result
                    haptics.performHapticFeedback(
                        when (result) {
                            PullRefreshOutcome.Success -> HapticFeedbackType.Confirm
                            PullRefreshOutcome.Failure -> HapticFeedbackType.Reject
                        },
                    )
                    delay(ResultHoldDuration)
                }

                hideRequested = true
                if (!dragging) {
                    launchSettle(target = 0f, spec = HideSpec) { resetToIdle() }
                }
            }
    }

    private fun resetToIdle() {
        phase = PullRefreshPhase.Idle
        outcome = null
        hideRequested = false
        armed = false
        refreshObserved = false
        refreshStartedAt = TimeSource.Monotonic.markNow()
    }

    private fun launchSettle(
        target: Float,
        spec: AnimationSpec<Float>,
        onFinished: (() -> Unit)? = null,
    ) {
        settleJob?.cancel()
        settleJob =
            scope.launch {
                animate(initialValue = position, targetValue = target, animationSpec = spec) { value, _ ->
                    position = value
                }
                onFinished?.invoke()
            }
    }

    private fun updateArmed() {
        val newArmed = phase == PullRefreshPhase.Idle && position >= refreshingOffsetPx
        // Crossing the threshold fires exactly once, at the moment letting go starts a refresh.
        if (newArmed && !armed) {
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
        armed = newArmed
    }

    /**
     * The indicator tracks the finger one-to-one up to the refresh threshold, then resistance
     * grows quadratically until the pull stalls at [maxDistancePx]. Overpulling an already-resting
     * indicator therefore feels like the tail end of the first pull.
     */
    private fun pullRate(position: Float): Float {
        if (position < refreshingOffsetPx) return 1f

        val overpullSpan = (maxDistancePx - refreshingOffsetPx).coerceAtLeast(1f)
        val tension = (1f - (position - refreshingOffsetPx) / overpullSpan).coerceIn(MIN_TENSION, 1f)
        return RUBBER_BAND_COEFFICIENT * tension * tension
    }

    /**
     * An upward gesture may collapse the overpull but never the resting indicator. During a
     * refresh the request is still running, and pretending it can be dismissed would be a lie.
     */
    private fun collapseFloor(): Float =
        when {
            phase == PullRefreshPhase.Idle || hideRequested -> 0f
            position >= refreshingOffsetPx -> refreshingOffsetPx
            else -> 0f
        }
}

/** Defaults for [rememberPullRefreshState]. */
object PullRefreshDefaults {
    /** Pull distance that arms a refresh. Also the indicator's resting offset. */
    val RefreshThreshold = 80.dp

    /** Pull distance at which the rubber band is at its stiffest. */
    val MaxDistance = 160.dp
}

private const val RUBBER_BAND_COEFFICIENT = 0.55f
private const val MIN_TENSION = 0.02f

private val SettleSpec =
    spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

private val HideSpec =
    tween<Float>(
        durationMillis = 320,
        easing = FastOutLinearInEasing,
    )

private val MinRefreshDuration = 700.milliseconds
private val ResultHoldDuration = 650.milliseconds

// How long to wait for the caller's outcome after `refreshing` turns false. Usually the outcome
// is already there; this only covers delivery across separate flows.
private val OutcomeGrace = 150.milliseconds

// The caller is expected to answer promptly. Five seconds matches the fallback Feeder already
// uses for a refresh that never turns into a sync (no feeds, an error, or a no-op).
private val ConfirmWindow = 5.seconds
