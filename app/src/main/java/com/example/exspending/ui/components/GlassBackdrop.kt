package com.example.exspending.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

private val GlassBlurRadius = 20.dp

/** Blurring mixes colors into gray on the dark theme; this brings them back. */
private val GlassColorBoost = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(2f) })

/** Android can only blur from version 12. Older phones get a nearly opaque surface instead. */
private val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Content that [glass] surfaces on top of it show blurred. */
class GlassBackdrop internal constructor(
    internal val layer: GraphicsLayer,
    internal val background: Color
) {
    internal var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlassBackdrop(background: Color): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer, background) { GlassBackdrop(layer, background) }
}

/** Marks the content that shines through. It must not contain the [glass] surfaces themselves. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier =
    if (!supportsBlur) this else this
        .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

/** Frosted glass in [shape]: the [backdrop] behind it, blurred, under a thin layer of [tint]. */
fun Modifier.glass(
    backdrop: GlassBackdrop,
    shape: Shape,
    tint: Color = Color.Unspecified
): Modifier = composed {
    val cover = tint.takeOrElse { MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) }
    if (!supportsBlur) return@composed background(
        cover.compositeOver(backdrop.background).copy(alpha = 0.95f), shape
    )

    val blurred = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    onGloballyPositioned { origin = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val radius = GlassBlurRadius.toPx()
            // Capture past the edges, so what is just outside blurs in as well.
            val margin = radius * 2
            val offset = backdrop.origin - origin + Offset(margin, margin)
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.colorFilter = GlassColorBoost
            blurred.record(
                size = IntSize(
                    ceil(size.width + margin * 2).toInt(),
                    ceil(size.height + margin * 2).toInt()
                )
            ) {
                drawRect(backdrop.background)
                translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
            }
            translate(-margin, -margin) { drawLayer(blurred) }
            drawRect(cover)
        }
}
