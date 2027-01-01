package com.example.exspending.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.domain.CategoryColors
import com.example.exspending.ui.theme.AppBackground
import com.example.exspending.ui.theme.CategoryPalette
import com.example.exspending.ui.theme.TextPrimary
import com.example.exspending.ui.theme.TextSecondary
import com.example.exspending.ui.theme.categoryColor
import com.example.exspending.ui.theme.contentColorOn

@Composable
fun CategoryDot(colorIndex: Int?, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(modifier.size(size).background(categoryColor(colorIndex), CircleShape))
}

/**
 * A fixed set of colors to choose from, and a last circle to mix any other color. Colors that one
 * of the [others] has can't be chosen.
 */
@Composable
fun CategoryColorPicker(
    selectedIndex: Int?,
    others: List<CategoryEntity>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val takenBy = others.associate { it.colorIndex to it.name }
    val customSelected = selectedIndex != null && CategoryColors.customRgb(selectedIndex) != null
    var mixing by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow {
            CategoryPalette.forEachIndexed { index, color ->
                val selected = index == selectedIndex
                val owner = takenBy[index]
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(
                            selected = selected,
                            enabled = owner == null,
                            role = Role.RadioButton
                        ) { onSelect(index) }
                        .semantics {
                            contentDescription = "Color ${index + 1}" +
                                if (owner != null) ", used by $owner" else ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Taken colors shrink to a faint dot, so they don't look like an option.
                    Box(
                        modifier = Modifier
                            .size(if (owner == null) 36.dp else 14.dp)
                            .background(
                                if (owner == null) color else color.copy(alpha = 0.35f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = AppBackground)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(selected = customSelected, role = Role.Button) { mixing = true }
                    .semantics { contentDescription = "Choose your own color" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Brush.sweepGradient(HueColors), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Once chosen, the color itself fills the middle of the color wheel.
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (customSelected) categoryColor(selectedIndex) else AppBackground,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (customSelected) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (customSelected) {
                                contentColorOn(categoryColor(selectedIndex))
                            } else {
                                TextPrimary
                            }
                        )
                    }
                }
            }
        }
        Text(
            text = "Small, faded colors are already used by another category. " +
                "Tap the last circle to choose your own color.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }

    if (mixing) {
        CustomColorDialog(
            initial = categoryColor(selectedIndex),
            takenBy = takenBy,
            onSelect = {
                mixing = false
                onSelect(it)
            },
            onDismiss = { mixing = false }
        )
    }
}
