package com.example.exspending.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val BarShape = RoundedCornerShape(32.dp)
private val BarHeight = 68.dp
private val BarBottomInset = 24.dp

/** A tab: [filledIcon] when selected, [outlinedIcon] otherwise. [title] is for screen readers. */
class NavigationTab(
    val route: String,
    val title: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
)

/** Distance from the screen bottom to the bar: higher when Android's own buttons need more room. */
@Composable
private fun barBottomInset(): Dp {
    val system = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (system <= BarBottomInset) BarBottomInset else system + 8.dp
}

/**
 * Height from the screen bottom to the top of [GlassNavigationBar]. Pages run on behind the bar, so
 * they add this below their content to let the last item scroll clear of it.
 */
@Composable
fun navigationBarClearance(): Dp = barBottomInset() + BarHeight

/** Floating frosted glass bar that shows [backdrop] blurred, on a soft fade to the background. */
@Composable
fun GlassNavigationBar(
    tabs: List<NavigationTab>,
    currentRoute: String,
    onSelect: (NavigationTab) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier
) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(background.copy(alpha = 0f), background.copy(alpha = 0.7f))
                )
            )
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = barBottomInset())
    ) {
        NavigationBar(
            modifier = Modifier
                .glass(backdrop, BarShape)
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), BarShape)
                .height(BarHeight),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            tabs.forEach { tab ->
                val selected = tab.route == currentRoute
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) tab.filledIcon else tab.outlinedIcon,
                            contentDescription = tab.title,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        unselectedIconColor = Color.White,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}
