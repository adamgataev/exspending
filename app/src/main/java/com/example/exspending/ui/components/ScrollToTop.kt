package com.example.exspending.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/** Tapping scrolls [listState] to the top. For text in the top bar. */
@Composable
fun Modifier.scrollToTopOnClick(listState: LazyListState): Modifier {
    val scope = rememberCoroutineScope()
    return clickable(onClickLabel = "Scroll to top") {
        scope.launch { listState.animateScrollToItem(0) }
    }.minimumInteractiveComponentSize()
}
