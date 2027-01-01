package com.example.exspending.ui.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.exspending.domain.OverviewAggregator
import com.example.exspending.ui.components.GlassScaffold
import com.example.exspending.ui.components.PinnedHeader
import com.example.exspending.ui.components.PinnedHeaderSlot
import com.example.exspending.ui.components.glassTopAppBarColors
import com.example.exspending.ui.components.navigationBarClearance
import com.example.exspending.ui.components.scrollToTopOnClick
import com.example.exspending.ui.theme.ExpenseRed
import com.example.exspending.ui.theme.IncomeGreen
import com.example.exspending.ui.theme.TextPrimary
import com.example.exspending.ui.theme.TextSecondary
import com.example.exspending.ui.theme.TransferAmber
import com.example.exspending.ui.util.MoneyFormat
import kotlin.math.abs
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(viewModel: OverviewViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var modeExpanded by remember { mutableStateOf(false) }
    val scrollState = rememberLazyListState()

    LaunchedEffect(ui.statsMode) {
        scrollState.scrollToItem(0)
    }

    // Otherwise the dropdown keeps its blue "focused" border after it closes.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(modeExpanded) {
        if (!modeExpanded) focusManager.clearFocus()
    }

    val pinnedPeriod = remember(scrollState) {
        PinnedHeader(scrollState, listOf(PERIOD_TITLE_INDEX to Unit))
    }

    GlassScaffold(
        topBar = {
            TopAppBar(
                title = { Text("Overview", Modifier.scrollToTopOnClick(scrollState)) },
                actions = {
                    ExposedDropdownMenuBox(
                        expanded = modeExpanded,
                        onExpandedChange = { modeExpanded = it },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .width(168.dp)
                            .height(52.dp)
                    ) {
                        OutlinedTextField(
                            value = when (ui.statsMode) {
                                OverviewStatsMode.YEARLY -> "Yearly stats"
                                OverviewStatsMode.MONTHLY -> "Monthly stats"
                            },
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .height(52.dp),
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                        ExposedDropdownMenu(
                            expanded = modeExpanded,
                            onDismissRequest = { modeExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Yearly stats") },
                                onClick = {
                                    viewModel.selectStatsMode(OverviewStatsMode.YEARLY)
                                    modeExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Monthly stats") },
                                onClick = {
                                    viewModel.selectStatsMode(OverviewStatsMode.MONTHLY)
                                    modeExpanded = false
                                }
                            )
                        }
                    }
                },
                colors = glassTopAppBarColors()
            )
        },
        // Stays in view while scrolling, so it is always clear which period the numbers are for.
        pinnedHeader = { PinnedHeaderSlot(pinnedPeriod) { PeriodTitle(ui) } }
    ) { padding ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .horizontalSwipe(onSwipe = viewModel::step),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = navigationBarClearance()
            )
        ) {
            item(key = "chips") {
                Column(
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    YearChips(
                        years = ui.years,
                        selectedYear = ui.selectedYear,
                        includeTotal = ui.statsMode == OverviewStatsMode.YEARLY,
                        onSelect = viewModel::selectYear
                    )
                    if (ui.statsMode == OverviewStatsMode.MONTHLY) {
                        ChipRow(
                            labels = OverviewAggregator.monthLabels,
                            selectedIndex = ui.selectedMonth - 1,
                            onSelect = { viewModel.selectMonth(it + 1) }
                        )
                    }
                }
            }

            item(key = "period") { PeriodTitle(ui) }

            item(key = "stats") {
                PeriodAnimatedContent(
                    ui,
                    Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp)
                ) { shown ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        when (shown.statsMode) {
                            OverviewStatsMode.YEARLY -> YearlyStatsContent(shown)
                            OverviewStatsMode.MONTHLY -> MonthlyStatsContent(shown)
                        }
                    }
                }
            }
        }
    }
}

/** Position of the period title in the list, after the year and month buttons. */
private const val PERIOD_TITLE_INDEX = 1

@Composable
private fun PeriodTitle(ui: OverviewUiState) {
    PeriodAnimatedContent(ui, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = it.period.label,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Slides [content] sideways when the period changes, but not when only its numbers do. */
@Composable
private fun PeriodAnimatedContent(
    ui: OverviewUiState,
    modifier: Modifier = Modifier,
    content: @Composable (OverviewUiState) -> Unit
) {
    AnimatedContent(
        targetState = ui,
        modifier = modifier,
        transitionSpec = { periodTransition(initialState, targetState) },
        contentKey = { it.statsMode to it.timelinePosition() },
        label = "overviewPeriod"
    ) { shown -> content(shown) }
}

private val SwipeThreshold = 56.dp

/**
 * Calls [onSwipe] with true for a right-to-left swipe (next) and false for left-to-right.
 * Children that scroll sideways, such as the chip rows, keep their own drags.
 */
private fun Modifier.horizontalSwipe(onSwipe: (forward: Boolean) -> Unit): Modifier =
    pointerInput(Unit) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onDragEnd = {
                if (abs(distance) >= SwipeThreshold.toPx()) onSwipe(distance < 0)
            }
        ) { change, dragAmount ->
            change.consume()
            distance += dragAmount
        }
    }

/** Left-to-right position of the shown period, matching the swipe direction. */
private fun OverviewUiState.timelinePosition(): Int = when (statsMode) {
    // Total first, then years newest to oldest.
    OverviewStatsMode.YEARLY -> selectedYear?.let { -it } ?: Int.MIN_VALUE
    OverviewStatsMode.MONTHLY -> (selectedYear ?: 0) * 12 + selectedMonth
}

private fun periodTransition(from: OverviewUiState, to: OverviewUiState): ContentTransform {
    if (from.statsMode != to.statsMode) return fadeIn() togetherWith fadeOut()
    val direction = if (to.timelinePosition() > from.timelinePosition()) 1 else -1
    return (slideInHorizontally { it * direction } + fadeIn()) togetherWith
        (slideOutHorizontally { -it * direction } + fadeOut())
}

@Composable
private fun YearlyStatsContent(ui: OverviewUiState) {
    val period = ui.period
    PeriodSummary(period)

    Spacer(Modifier.height(4.dp))
    Text(
        "Income vs expenses by month",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary
    )
    MonthlyCashflowChart(
        months = period.months,
        modifier = Modifier.offset(x = (-8).dp)
    )

    Spacer(Modifier.height(8.dp))
    val expenseSlices = remember(period) { period.expenseByCategory.filter { it.amount > 0.0 } }
    CategoryPieChart(
        title = "Expenses by category",
        slices = expenseSlices
    )

    val avgDivisor = OverviewAggregator.yearlyAverageDivisor(ui.selectedYear, ui.years.size)
    CategoryBarChart(
        title = "Income by category (monthly avg)",
        rows = OverviewAggregator.asMonthlyAverages(period.incomeByCategory, avgDivisor),
        barColor = IncomeGreen
    )
    Spacer(Modifier.height(8.dp))
    CategoryBarChart(
        title = "Expenses by category (monthly avg)",
        rows = OverviewAggregator.asMonthlyAverages(period.expenseByCategory, avgDivisor),
        barColor = ExpenseRed
    )
}

@Composable
private fun MonthlyStatsContent(ui: OverviewUiState) {
    val period = ui.period
    PeriodSummary(period)

    Spacer(Modifier.height(4.dp))
    CategoryBarChart(
        title = "Income by category",
        rows = period.incomeByCategory,
        barColor = IncomeGreen
    )
    Spacer(Modifier.height(8.dp))
    CategoryBarChart(
        title = "Expenses by category",
        rows = period.expenseByCategory,
        barColor = ExpenseRed
    )
}

@Composable
private fun YearChips(
    years: List<Int>,
    selectedYear: Int?,
    includeTotal: Boolean,
    onSelect: (Int?) -> Unit
) {
    val options = remember(years, includeTotal) {
        if (includeTotal) listOf(null) + years else years
    }
    ChipRow(
        labels = options.map { it?.toString() ?: "Total" },
        selectedIndex = options.indexOf(selectedYear),
        onSelect = { onSelect(options[it]) }
    )
}

/** Sideways scrolling chips that keep the selected one in view, also after a swipe. */
@Composable
private fun ChipRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex, labels.size) {
        if (selectedIndex < 0) return@LaunchedEffect
        val layout = snapshotFlow { listState.layoutInfo }
            .first { it.totalItemsCount == labels.size && it.visibleItemsInfo.isNotEmpty() }
        val fullyVisible = layout.visibleItemsInfo.any {
            it.index == selectedIndex &&
                it.offset >= layout.viewportStartOffset &&
                it.offset + it.size <= layout.viewportEndOffset
        }
        // Leave the previous chip visible as a hint that there is more to the left.
        if (!fullyVisible) listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
    }
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(labels) { index, label ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun PeriodSummary(period: com.example.exspending.domain.PeriodOverview) {
    SummaryRow("Income", MoneyFormat.format(period.income), IncomeGreen)
    SummaryRow("Expenses", MoneyFormat.format(period.expense), ExpenseRed)
    SummaryRow("Transfers (savings)", MoneyFormat.format(period.transfer), TransferAmber)
    SummaryRow("±", MoneyFormat.format(period.net), TextPrimary)
}

@Composable
private fun SummaryRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary)
        Text(value, color = color, fontWeight = FontWeight.SemiBold)
    }
}
