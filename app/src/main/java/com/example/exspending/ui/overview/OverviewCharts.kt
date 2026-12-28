package com.example.exspending.ui.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exspending.domain.CategoryTotal
import com.example.exspending.domain.MonthCashflow
import com.example.exspending.domain.PieGeometry
import com.example.exspending.ui.theme.AppBackground
import com.example.exspending.ui.theme.ExpenseRed
import com.example.exspending.ui.theme.IncomeGreen
import com.example.exspending.ui.theme.SurfaceElevated
import com.example.exspending.ui.theme.TextHint
import com.example.exspending.ui.theme.TextPrimary
import com.example.exspending.ui.theme.TextSecondary
import com.example.exspending.ui.theme.categoryColor
import com.example.exspending.ui.util.MoneyFormat
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DIMMED_ALPHA = 0.25f
private const val Y_TICK_COUNT = 4
private val YAxisWidth = 32.dp
private const val AXIS_LABEL_COLOR = 0xFFCAC4D0.toInt()

@Composable
fun MonthlyCashflowChart(
    months: List<MonthCashflow>,
    modifier: Modifier = Modifier
) {
    val maxValue = remember(months) {
        niceCeiling(
            months.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
        )
    }
    val tickStep = maxValue / Y_TICK_COUNT
    val tickLabels = remember(maxValue) {
        List(Y_TICK_COUNT + 1) { formatAxisTick(tickStep * it) }
    }
    val labelPaint = remember { axisPaint(android.graphics.Paint.Align.RIGHT, 26f) }
    val monthPaint = remember { axisPaint(android.graphics.Paint.Align.CENTER, 28f) }
    val gridColor = TextHint.copy(alpha = 0.35f)
    var selectedIndex by remember(months) { mutableStateOf<Int?>(null) }

    Column(modifier = modifier) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerInput(months) {
                // The full height of a month's column is tappable, not just its bars.
                detectTapGestures { tap ->
                    val left = YAxisWidth.toPx()
                    val index = floor((tap.x - left) / ((size.width - left) / 12f)).toInt()
                    if (index in months.indices) {
                        selectedIndex = if (selectedIndex == index) null else index
                    }
                }
            }
    ) {
        val yAxisWidth = YAxisWidth.toPx()
        val chartLeft = yAxisWidth
        val chartRight = size.width
        val chartWidth = chartRight - chartLeft
        val chartBottom = size.height - 28f
        val chartTop = 8f
        val chartHeight = chartBottom - chartTop
        val groupWidth = chartWidth / 12f
        val barWidth = groupWidth * 0.32f

        selectedIndex?.let { index ->
            drawRoundRect(
                color = TextPrimary.copy(alpha = 0.1f),
                topLeft = Offset(chartLeft + index * groupWidth - groupWidth * 0.06f, 0f),
                size = Size(groupWidth, size.height),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }

        for (i in 0..Y_TICK_COUNT) {
            val value = tickStep * i
            val y = chartBottom - (value / maxValue * chartHeight).toFloat()
            drawLine(
                color = gridColor,
                start = Offset(chartLeft, y),
                end = Offset(chartRight, y),
                strokeWidth = 1.dp.toPx()
            )
            drawContext.canvas.nativeCanvas.drawText(
                tickLabels[i],
                chartLeft - 4.dp.toPx(),
                y + 8f,
                labelPaint
            )
        }

        months.forEachIndexed { index, month ->
            val x0 = chartLeft + index * groupWidth + groupWidth * 0.12f
            val incomeH = (month.income / maxValue * chartHeight).toFloat()
            val expenseH = (month.expense / maxValue * chartHeight).toFloat()
            val dimmed = selectedIndex != null && selectedIndex != index
            val barAlpha = if (dimmed) DIMMED_ALPHA else 1f

            drawRect(
                color = IncomeGreen,
                alpha = barAlpha,
                topLeft = Offset(x0, chartBottom - incomeH),
                size = Size(barWidth, incomeH)
            )
            drawRect(
                color = ExpenseRed,
                alpha = barAlpha,
                topLeft = Offset(x0 + barWidth + 4f, chartBottom - expenseH),
                size = Size(barWidth, expenseH)
            )

            monthPaint.color = if (dimmed) TextHint.toArgb() else AXIS_LABEL_COLOR
            drawContext.canvas.nativeCanvas.drawText(
                month.label,
                x0 + barWidth,
                size.height - 6f,
                monthPaint
            )
        }
    }

    // Amounts go in the legend rather than a popup, so they fit for every month and hide no bars.
    val selectedMonth = selectedIndex?.let(months::getOrNull)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        if (selectedMonth == null) {
            LegendDot(IncomeGreen, "Income")
            LegendDot(ExpenseRed, "Expenses")
        } else {
            Text(
                selectedMonth.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            LegendDot(
                IncomeGreen, "Income: ${MoneyFormat.format(selectedMonth.income)}", TextPrimary
            )
            LegendDot(
                ExpenseRed, "Expenses: ${MoneyFormat.format(selectedMonth.expense)}", TextPrimary
            )
        }
    }
    }
}

/**
 * Horizontal bars, largest first, with each category's name and amount always shown above its bar.
 */
@Composable
fun CategoryBarChart(
    title: String,
    rows: List<CategoryTotal>,
    barColor: Color
) {
    val sorted = remember(rows) { rows.sortedByDescending { it.amount } }
    val max = sorted.firstOrNull()?.amount ?: 0.0
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        if (sorted.isEmpty()) {
            Text("No categories", color = TextHint)
        }
        sorted.forEach { row ->
            val hasAmount = row.amount > 0.0
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasAmount) TextPrimary else TextHint
                    )
                    Text(
                        MoneyFormat.format(row.amount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (hasAmount) TextPrimary else TextHint
                    )
                }
                val fraction = if (hasAmount) (row.amount / max).toFloat() else 0f
                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    val radius = CornerRadius(4.dp.toPx())
                    drawRoundRect(color = SurfaceElevated, cornerRadius = radius)
                    if (hasAmount) {
                        // Keep tiny amounts visible.
                        val width = (size.width * fraction).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            color = barColor,
                            size = Size(width, size.height),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }
    }
}

private fun axisPaint(align: android.graphics.Paint.Align, size: Float) =
    android.graphics.Paint().apply {
        color = AXIS_LABEL_COLOR
        textAlign = align
        textSize = size
        isAntiAlias = true
    }

/** Round max up to a clean tick ceiling for ~[Y_TICK_COUNT] intervals. */
private fun niceCeiling(value: Double): Double {
    if (value <= 0.0) return 1.0
    val roughStep = value / Y_TICK_COUNT
    val magnitude = 10.0.pow(floor(log10(roughStep)))
    val residual = roughStep / magnitude
    val niceResidual = when {
        residual <= 1.0 -> 1.0
        residual <= 2.0 -> 2.0
        residual <= 5.0 -> 5.0
        else -> 10.0
    }
    val niceStep = niceResidual * magnitude
    return ceil(value / niceStep) * niceStep
}

private fun formatAxisTick(value: Double): String {
    if (value == 0.0) return "€0"
    if (value >= 1_000_000) {
        val m = value / 1_000_000
        return if (m % 1.0 == 0.0) "€${m.toInt()}M" else "€${"%.1f".format(m)}M"
    }
    if (value >= 1_000) {
        val k = value / 1_000
        return if (k % 1.0 == 0.0) "€${k.toInt()}k" else "€${"%.1f".format(k)}k"
    }
    return MoneyFormat.format(value)
}

/**
 * Pie with a legend. Tapping a slice or its legend item highlights it, dims the others and shows
 * its share; tapping it again clears the selection. Slices show their share when it fits.
 */
@Composable
fun CategoryPieChart(
    title: String,
    slices: List<CategoryTotal>
) {
    if (slices.isEmpty()) {
        Text("No data", color = TextHint)
        return
    }
    val total = slices.sumOf { it.amount }.coerceAtLeast(0.0001)
    val shareLabels = remember(slices) { slices.map { formatShare(it.amount / total) } }
    var selectedIndex by remember(slices) { mutableStateOf<Int?>(null) }
    val sharePaint = remember {
        axisPaint(android.graphics.Paint.Align.CENTER, 0f).apply {
            color = AppBackground.toArgb()
            isFakeBoldText = true
        }
    }

    fun isDimmed(index: Int) = selectedIndex != null && selectedIndex != index
    fun toggle(index: Int) {
        selectedIndex = if (selectedIndex == index) null else index
    }

    Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(
                modifier = Modifier
                    .size(160.dp)
                    .pointerInput(slices) {
                        detectTapGestures { tap ->
                            val radius = size.width / 2f
                            val index = PieGeometry.sliceAt(
                                slices.map { it.amount }, tap.x - radius, tap.y - radius, radius
                            )
                            if (index != null) toggle(index)
                        }
                    }
            ) {
                sharePaint.textSize = 12.sp.toPx()
                val labelRadius = size.minDimension / 2 * 0.68f
                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val sweep = (slice.amount / total * 360f).toFloat()
                    drawArc(
                        color = sliceColor(slice, isDimmed(index)),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height)
                    )
                    val label = shareLabels[index]
                    val availableWidth = Math.toRadians(sweep.toDouble()) * labelRadius
                    val fits = sharePaint.measureText(label) + 6.dp.toPx() <= availableWidth
                    if (fits && !isDimmed(index)) {
                        val middle = Math.toRadians((startAngle + sweep / 2).toDouble())
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            center.x + (cos(middle) * labelRadius).toFloat(),
                            center.y + (sin(middle) * labelRadius).toFloat() -
                                (sharePaint.ascent() + sharePaint.descent()) / 2,
                            sharePaint
                        )
                    }
                    startAngle += sweep
                }
            }
            Spacer(Modifier.width(8.dp))
            Column {
                slices.forEachIndexed { index, slice ->
                    val selected = selectedIndex == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .selectable(selected = selected) { toggle(index) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            drawCircle(sliceColor(slice, isDimmed(index)))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = buildString {
                                append("${slice.name}: ${MoneyFormat.format(slice.amount)}")
                                if (selected) append(" (${shareLabels[index]})")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (selected) FontWeight.SemiBold else null,
                            color = when {
                                selected -> TextPrimary
                                isDimmed(index) -> TextHint
                                else -> TextSecondary
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun sliceColor(slice: CategoryTotal, dimmed: Boolean): Color =
    categoryColor(slice.colorIndex).let { if (dimmed) it.copy(alpha = DIMMED_ALPHA) else it }

/** [share] is 0..1; small non-zero shares read "<1%" instead of "0%". */
private fun formatShare(share: Double): String =
    if (share < 0.01) "<1%" else "${(share * 100).roundToInt()}%"

@Composable
private fun LegendDot(color: Color, label: String, textColor: Color = TextSecondary) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(10.dp)) { drawCircle(color) }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = textColor)
    }
}
