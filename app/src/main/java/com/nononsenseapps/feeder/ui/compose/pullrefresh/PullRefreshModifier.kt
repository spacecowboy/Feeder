package com.nononsenseapps.feeder.ui.compose.pullrefresh

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScrollModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Velocity

/**
 * Connects pull-to-refresh to the nested-scroll system.
 *
 * The connection is split deliberately:
 * - pulling down is handled in [NestedScrollConnection.onPostScroll]: the list scrolls first and
 *   only the part it cannot consume reaches the indicator;
 * - pushing up is handled in [NestedScrollConnection.onPreScroll]: the indicator collapses before
 *   the list sees the delta;
 * - only [NestedScrollSource.UserInput] is considered, so a fling that reaches the top does not
 *   pull the indicator out by itself.
 */
fun Modifier.pullRefresh(
    state: PullRefreshState,
    enabled: Boolean = true,
): Modifier = this then PullRefreshElement(state = state, enabled = enabled)

private data class PullRefreshElement(
    val state: PullRefreshState,
    val enabled: Boolean,
) : ModifierNodeElement<PullRefreshNode>() {
    override fun create(): PullRefreshNode = PullRefreshNode(element = this)

    override fun update(node: PullRefreshNode) {
        node.element = this
    }
}

private class PullRefreshNode(
    var element: PullRefreshElement,
) : DelegatingNode(),
    NestedScrollConnection {
    // The node never draws; everything it changes is read in the draw phase elsewhere.
    override val shouldAutoInvalidate: Boolean = false

    init {
        delegate(nestedScrollModifierNode(connection = this, dispatcher = null))
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset =
        when {
            !element.enabled -> Offset.Zero
            source != NestedScrollSource.UserInput -> Offset.Zero
            available.y >= 0f -> Offset.Zero
            else -> Offset(0f, element.state.onPull(available.y))
        }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset =
        when {
            !element.enabled -> Offset.Zero
            source != NestedScrollSource.UserInput -> Offset.Zero
            available.y <= 0f -> Offset.Zero
            else -> Offset(0f, element.state.onPull(available.y))
        }

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (!element.enabled) {
            Velocity.Zero
        } else {
            Velocity(0f, element.state.onRelease(available.y))
        }
}
