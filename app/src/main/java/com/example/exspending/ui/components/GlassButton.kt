package com.example.exspending.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Floating button of frosted glass with a hue of [color]. It must be outside the [backdrop]. */
@Composable
fun GlassButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        // At the minimum touch height, or the glass would stick out above and below the button.
        modifier = modifier
            .height(48.dp)
            .glass(backdrop, ButtonDefaults.shape, tint = color.copy(alpha = 0.4f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Text(text)
    }
}
