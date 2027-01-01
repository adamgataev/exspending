package com.example.exspending.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.exspending.ui.theme.AppBackground
import com.example.exspending.ui.theme.TextSecondary
import com.example.exspending.ui.theme.colorIndexOf

/** All hues in order, starting and ending at red. */
internal val HueColors = (0..360 step 60).map { Color.hsv(it.toFloat(), 1f, 1f) }

/** Lowest contrast at which a category name is still readable on the dark background. */
private const val MIN_CONTRAST = 3f

/**
 * Mixes any color. [onSelect] gets the color index to store. [takenBy] has the category names by
 * color index; those colors can't be chosen.
 */
@Composable
fun CustomColorDialog(
    initial: Color,
    takenBy: Map<Int?, String>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val start = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }

    // Through ARGB, so it is exactly the color that gets stored.
    val color = Color(Color.hsv(hue, saturation, brightness).toArgb())
    val colorIndex = colorIndexOf(color)
    val owner = takenBy[colorIndex]
    val contrast = (color.luminance() + 0.05f) / (AppBackground.luminance() + 0.05f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your own color") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShadeField(
                    hue = hue,
                    saturation = saturation,
                    brightness = brightness,
                    color = color,
                    onChange = { newSaturation, newBrightness ->
                        saturation = newSaturation
                        brightness = newBrightness
                    }
                )
                HueSlider(hue = hue, onChange = { hue = it })
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppBackground, RoundedCornerShape(8.dp)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(22.dp).background(color, CircleShape))
                    }
                    Text("Category name", color = color)
                }
                Text(
                    text = when {
                        owner != null -> "Already used by $owner."
                        contrast < MIN_CONTRAST -> "This color is hard to read on the dark background."
                        else -> ""
                    },
                    minLines = 2, // Keeps the dialog the same size when a hint appears.
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(colorIndex) }, enabled = owner == null) { Text("Use") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** All shades of [hue]: more color to the right, brighter to the top. */
@Composable
private fun ShadeField(
    hue: Float,
    saturation: Float,
    brightness: Float,
    color: Color,
    onChange: (saturation: Float, brightness: Float) -> Unit
) {
    val currentOnChange by rememberUpdatedState(onChange)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = "Shade" }
            .pointerInput(Unit) {
                fun pick(position: Offset) = currentOnChange(
                    (position.x / size.width).coerceIn(0f, 1f),
                    1f - (position.y / size.height).coerceIn(0f, 1f)
                )
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pick(down.position)
                    drag(down.id) {
                        it.consume()
                        pick(it.position)
                    }
                }
            }
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val center = Offset(saturation * size.width, (1f - brightness) * size.height)
        drawCircle(color, radius = 12.dp.toPx(), center = center)
        drawCircle(Color.Black, radius = 13.dp.toPx(), center = center, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, radius = 13.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HueSlider(hue: Float, onChange: (Float) -> Unit) {
    Slider(
        value = hue,
        onValueChange = onChange,
        modifier = Modifier.semantics { contentDescription = "Color" },
        valueRange = 0f..360f,
        thumb = {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(22.dp).background(Color.hsv(hue, 1f, 1f), CircleShape))
            }
        },
        track = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(Brush.horizontalGradient(HueColors), CircleShape)
            )
        }
    )
}
