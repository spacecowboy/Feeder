package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.max

/**
 * Pull-to-refresh host.
 *
 * Content is drawn normally; the indicator lives in an overlay on top of it. When a scroll state
 * is supplied, the overlay also knows about the content underneath:
 *
 * - if a visible item has [indicatorAnchorKey], the indicator emerges from that item's bottom edge
 *   instead of over it;
 * - items inserted above the viewport while refreshing are revealed by scrolling back to item 0;
 * - a programmatic refresh that starts while the user is scrolled down runs silently instead of
 *   covering rows.
 *
 * Pass [listState] for a `LazyColumn` or [gridState] for a `LazyVerticalStaggeredGrid`. If both are
 * supplied, [listState] wins.
 *
 * @param isRefreshing Caller-owned refresh flag.
 * @param onRefresh Invoked when the pull is released past the threshold.
 * @param outcome Result shown before the indicator hides. `null` skips the result phase.
 * @param listState The `LazyColumn` underneath, used for anchoring and insertion correction.
 * @param gridState The `LazyVerticalStaggeredGrid` underneath.
 * @param indicatorAnchorKey Key of the item the indicator should emerge from.
 * @param indicator The indicator itself, defaulting to Material 3's [PullRefreshIndicator].
 * @param content The scrollable content.
 */
@Composable
fun PullRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    outcome: PullRefreshOutcome? = null,
    listState: LazyListState? = null,
    gridState: LazyStaggeredGridState? = null,
    indicatorAnchorKey: Any? = null,
    enabled: Boolean = true,
    indicator: @Composable (PullRefreshState) -> Unit = { state ->
        PullRefreshIndicator(state = state)
    },
    content: @Composable () -> Unit,
) {
    val state =
        rememberPullRefreshState(
            refreshing = isRefreshing,
            onRefresh = onRefresh,
            outcome = outcome,
        )

    val scrollState =
        remember(listState, gridState) {
            when {
                listState != null -> LazyListPullRefreshScrollState(listState)
                gridState != null -> LazyStaggeredGridPullRefreshScrollState(gridState)
                else -> null
            }
        }

    if (scrollState != null) {
        LaunchedEffect(state, scrollState) {
            snapshotFlow { scrollState.isAtTop }.collect { atTop ->
                state.canReveal = atTop
            }
        }

        InsertedAboveEffect(state = state, scrollState = scrollState)
    }

    Box(
        modifier =
            modifier
                .pullRefresh(state = state, enabled = enabled),
    ) {
        content()

        PullRefreshOverlay(
            state = state,
            scrollState = scrollState,
            indicatorAnchorKey = indicatorAnchorKey,
            modifier = Modifier.matchParentSize(),
            indicator = indicator,
        )
    }
}

@Composable
private fun PullRefreshOverlay(
    state: PullRefreshState,
    scrollState: PullRefreshScrollState?,
    indicatorAnchorKey: Any?,
    modifier: Modifier = Modifier,
    indicator: @Composable (PullRefreshState) -> Unit,
) {
    Box(
        modifier =
            modifier
                .drawWithContent {
                    // Clip at the anchor item's bottom edge so the indicator never draws over it.
                    val edge = scrollState?.bottomOf(indicatorAnchorKey) ?: 0f
                    clipRect(top = edge) { this@drawWithContent.drawContent() }
                },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .graphicsLayer {
                        val gap = IndicatorGap.toPx()
                        val top = IndicatorTopInset.toPx() + gap
                        val anchor = scrollState?.bottomOf(indicatorAnchorKey)
                        val rest = if (anchor == null) top else max(top, anchor + gap)
                        val edge = anchor ?: 0f
                        val shadow = IndicatorShadowExtent.toPx()
                        val hidden = edge - size.height - shadow
                        val offset = state.refreshingOffsetPx
                        val reveal = (state.position / offset).coerceIn(0f, 1f)
                        val y =
                            hidden +
                                (rest - hidden) * reveal +
                                (state.position - offset).coerceAtLeast(0f)

                        translationY = y
                        alpha = ((y + size.height - edge) / shadow).coerceIn(0f, 1f)
                        // Standard offscreen compositing prevents layered surfaces/shapes inside
                        // ContainedLoadingIndicator from bleeding through each other during fade.
                        compositingStrategy = CompositingStrategy.Auto
                    },
        ) {
            indicator(state)
        }
    }
}

/**
 * While a refresh is active, watch for items being inserted above the viewport. Lazy layouts keep
 * their scroll position by item key, so a refresh that inserts rows at index 0 leaves them above
 * the viewport. `requestScrollToItem` is applied on the next measure pass, so the correction is
 * immediate and does not animate.
 */
@Composable
private fun InsertedAboveEffect(
    state: PullRefreshState,
    scrollState: PullRefreshScrollState,
) {
    LaunchedEffect(state, scrollState) {
        snapshotFlow { state.phase != PullRefreshPhase.Idle }.collectLatest { active ->
            if (!active) return@collectLatest

            var wasAtTop = scrollState.isAtTop
            snapshotFlow {
                scrollState.firstVisibleItemIndex to scrollState.firstVisibleItemScrollOffset
            }.collect { (index, offset) ->
                val insertedAbove = wasAtTop && index > 0 && offset == 0
                if (insertedAbove) {
                    scrollState.requestScrollToTop()
                } else {
                    wasAtTop = index == 0 && offset == 0
                }
            }
        }
    }
}

/**
 * The subset of scroll-state behaviour the pull refresh needs. Both [LazyListState] and
 * [LazyStaggeredGridState] provide it; this keeps the overlay and effects free of type branching.
 */
private interface PullRefreshScrollState {
    val firstVisibleItemIndex: Int
    val firstVisibleItemScrollOffset: Int

    val isAtTop: Boolean
        get() = firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0

    /** The bottom edge of the item with [key], in pixels relative to the top of the content. */
    fun bottomOf(key: Any?): Float?

    /** Jump to the very top on the next measure pass. */
    fun requestScrollToTop()
}

private class LazyListPullRefreshScrollState(
    private val state: LazyListState,
) : PullRefreshScrollState {
    override val firstVisibleItemIndex: Int
        get() = state.firstVisibleItemIndex

    override val firstVisibleItemScrollOffset: Int
        get() = state.firstVisibleItemScrollOffset

    override fun bottomOf(key: Any?): Float? {
        if (key == null) return null

        val info = state.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return null
        // Item offsets are relative to the content after padding.
        return (item.offset + item.size + info.beforeContentPadding).toFloat()
    }

    override fun requestScrollToTop() {
        state.requestScrollToItem(0)
    }
}

private class LazyStaggeredGridPullRefreshScrollState(
    private val state: LazyStaggeredGridState,
) : PullRefreshScrollState {
    override val firstVisibleItemIndex: Int
        get() = state.firstVisibleItemIndex

    override val firstVisibleItemScrollOffset: Int
        get() = state.firstVisibleItemScrollOffset

    override fun bottomOf(key: Any?): Float? {
        if (key == null) return null

        val info = state.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return null
        // Item offsets are relative to the content after padding.
        return (item.offset.y + item.size.height + info.beforeContentPadding).toFloat()
    }

    override fun requestScrollToTop() {
        state.requestScrollToItem(0)
    }
}

private val IndicatorGap = 8.dp
private val IndicatorTopInset = 0.dp
private val IndicatorShadowExtent = 6.dp
