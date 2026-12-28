package com.example.exspending.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.exspending.data.ExspendingRepository
import com.example.exspending.domain.OverviewAggregator
import com.example.exspending.domain.OverviewPeriodStepper
import com.example.exspending.domain.PeriodOverview
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class OverviewStatsMode {
    YEARLY,
    MONTHLY
}

data class OverviewUiState(
    val statsMode: OverviewStatsMode = OverviewStatsMode.YEARLY,
    val years: List<Int> = emptyList(),
    /** null = all-time total (yearly mode only) */
    val selectedYear: Int? = null,
    val selectedMonth: Int = 1,
    val period: PeriodOverview = PeriodOverview(
        label = "Total",
        income = 0.0,
        expense = 0.0,
        transfer = 0.0,
        months = emptyList(),
        incomeByCategory = emptyList(),
        expenseByCategory = emptyList()
    )
)

class OverviewViewModel(
    repository: ExspendingRepository
) : ViewModel() {

    /** One value, so changing year and month together never shows a period in between. */
    private data class Selection(val mode: OverviewStatsMode, val year: Int?, val month: Int)

    private val selection = MutableStateFlow(
        Selection(OverviewStatsMode.YEARLY, year = null, month = LocalDate.now().monthValue)
    )

    val ui: StateFlow<OverviewUiState> = combine(
        // Years only change with the data, not with the selected period.
        repository.observeTransactionListItems().map { it to OverviewAggregator.years(it) },
        repository.observeCategories(),
        selection
    ) { (items, years), categories, (mode, year, month) ->
        val today = LocalDate.now()

        when (mode) {
            OverviewStatsMode.YEARLY -> {
                val effectiveYear = when {
                    year != null && year in years -> year
                    years.isNotEmpty() && year == null -> null
                    years.isNotEmpty() -> years.first()
                    else -> null
                }
                val period = if (effectiveYear == null) {
                    OverviewAggregator.forAll(items, categories)
                } else {
                    OverviewAggregator.forYear(items, categories, effectiveYear)
                }
                OverviewUiState(
                    statsMode = mode,
                    years = years,
                    selectedYear = effectiveYear,
                    selectedMonth = month,
                    period = period
                )
            }
            OverviewStatsMode.MONTHLY -> {
                val effectiveYear = when {
                    year != null && year in years -> year
                    years.isNotEmpty() -> years.first()
                    else -> today.year
                }
                val effectiveMonth = month.coerceIn(1, 12)
                OverviewUiState(
                    statsMode = mode,
                    years = years,
                    selectedYear = effectiveYear,
                    selectedMonth = effectiveMonth,
                    period = OverviewAggregator.forMonth(
                        items = items,
                        categories = categories,
                        year = effectiveYear,
                        month = effectiveMonth
                    )
                )
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OverviewUiState())

    fun selectStatsMode(mode: OverviewStatsMode) {
        selection.update {
            if (mode == OverviewStatsMode.MONTHLY) {
                val today = LocalDate.now()
                Selection(mode, year = it.year ?: today.year, month = today.monthValue)
            } else {
                it.copy(mode = mode)
            }
        }
    }

    fun selectYear(year: Int?) {
        selection.update {
            val today = LocalDate.now()
            val jumpToToday = it.mode == OverviewStatsMode.MONTHLY && year == today.year
            it.copy(year = year, month = if (jumpToToday) today.monthValue else it.month)
        }
    }

    fun selectMonth(month: Int) {
        selection.update { it.copy(month = month.coerceIn(1, 12)) }
    }

    /** Moves to the next ([forward]) or previous period, starting from what is on screen. */
    fun step(forward: Boolean) {
        val shown = ui.value
        val shownYear = shown.selectedYear
        when (shown.statsMode) {
            OverviewStatsMode.YEARLY -> {
                val year = OverviewPeriodStepper.stepYear(shown.years, shownYear, forward)
                selection.update { it.copy(year = year) }
            }
            OverviewStatsMode.MONTHLY -> {
                if (shownYear == null) return
                val (year, month) = OverviewPeriodStepper.stepMonth(
                    shown.years, shownYear, shown.selectedMonth, forward
                )
                selection.update { it.copy(year = year, month = month) }
            }
        }
    }
}
