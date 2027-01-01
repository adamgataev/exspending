package com.example.exspending.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Row of action buttons at the bottom of a screen, just above the navigation bar. Screens without
 * that bar (edit and detail routes) keep its space free, so buttons are at the same height everywhere.
 */
@Composable
fun ActionBottomBar(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.End,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 16.dp + navigationBarClearance()),
        horizontalArrangement = horizontalArrangement,
        content = content
    )
}
