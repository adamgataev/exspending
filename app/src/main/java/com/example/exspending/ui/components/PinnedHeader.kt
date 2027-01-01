package com.example.exspending.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout

/**
 * The section header that has scrolled up against the glass top bar. This replaces `stickyHeader`,
 * which would stick at the top of the screen, behind the bar.
 *
 * [headers] are the list index and the value of each header, in list order.
 */
@Stable
class PinnedHeader<T : Any>(
    private val listState: LazyListState,
    private val headers: List<Pair<Int, T>>
) {
    private val headerIndexes = headers.mapTo(HashSet()) { it.first }

    /** Null while the first header is still at its own place in the list. */
    val current: T? by derivedStateOf {
        listState.layoutInfo.visibleItemsInfo
            .lastOrNull { it.offset < 0 }
            ?.let { item -> headers.lastOrNull { it.first <= item.index }?.second }
    }

    /** Less than [fullHeight] while the next header pushes this one away. */
    internal fun visibleHeight(fullHeight: Int): Int =
        listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.offset >= 0 && it.index in headerIndexes }
            ?.offset?.coerceAtMost(fullHeight)
            ?: fullHeight
}

/** Shows [header] in the glass bar, right over the same header in the list. */
@Composable
fun <T : Any> PinnedHeaderSlot(header: PinnedHeader<T>, content: @Composable (T) -> Unit) {
    val current = header.current ?: return
    Box(
        modifier = Modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = header.visibleHeight(placeable.height)
                layout(placeable.width, height) { placeable.place(0, height - placeable.height) }
            }
    ) {
        content(current)
    }
}
