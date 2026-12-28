package com.example.exspending.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.exspending.domain.OverviewAggregator

private const val MONTHS_PER_ROW = 3

/**
 * Picks a month to jump to. Only months in [monthsByYear] (year to months 1–12) can be chosen.
 */
@Composable
fun MonthPickerDialog(
    monthsByYear: Map<Int, Set<Int>>,
    currentYear: Int,
    currentMonth: Int,
    onPick: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val years = remember(monthsByYear) { monthsByYear.keys.sorted() }
    var year by remember { mutableStateOf(currentYear) }
    val previousYear = years.lastOrNull { it < year }
    val nextYear = years.firstOrNull { it > year }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go to month") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { previousYear?.let { year = it } },
                        enabled = previousYear != null
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous year"
                        )
                    }
                    Text(year.toString(), style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = { nextYear?.let { year = it } },
                        enabled = nextYear != null
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next year"
                        )
                    }
                }
                (1..12).chunked(MONTHS_PER_ROW).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { month ->
                            val isCurrent = year == currentYear && month == currentMonth
                            TextButton(
                                onClick = { onPick(year, month) },
                                enabled = month in monthsByYear[year].orEmpty(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    OverviewAggregator.monthLabels[month - 1],
                                    fontWeight = if (isCurrent) FontWeight.Bold else null
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
