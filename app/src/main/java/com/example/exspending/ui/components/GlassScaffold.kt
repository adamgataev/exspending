package com.example.exspending.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import com.example.exspending.ui.theme.TextPrimary

/**
 * Scaffold with a frosted glass top bar. The content starts at the top of the screen, behind the
 * bar, so scrolling pages add the given padding inside their scrolling area.
 *
 * [topBar] is a TopAppBar with [glassTopAppBarColors]. [pinnedHeader] goes below it, inside the
 * glass. It may come and go while scrolling, so the padding doesn't include it.
 * [bottomBar] gets the backdrop for its own glass, such as [GlassButton].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassScaffold(
    topBar: @Composable () -> Unit,
    pinnedHeader: @Composable () -> Unit = {},
    bottomBar: @Composable (GlassBackdrop) -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val background = MaterialTheme.colorScheme.background
    val backdrop = rememberGlassBackdrop(background)
    val topBarHeight = TopAppBarDefaults.TopAppBarExpandedHeight +
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .glass(backdrop, RectangleShape, tint = background.copy(alpha = 0.5f))
                    // Taps on the bar must not reach the content behind it.
                    .pointerInput(Unit) {}
            ) {
                topBar()
                pinnedHeader()
            }
        },
        bottomBar = { bottomBar(backdrop) },
        snackbarHost = snackbarHost
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().glassSource(backdrop)) {
            content(
                PaddingValues(top = topBarHeight, bottom = padding.calculateBottomPadding())
            )
        }
    }
}

/** For a TopAppBar inside [GlassScaffold]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
    titleContentColor = TextPrimary,
    actionIconContentColor = TextPrimary
)
