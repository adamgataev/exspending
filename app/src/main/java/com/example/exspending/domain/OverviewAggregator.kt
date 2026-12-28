package com.example.exspending.domain

import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.ui.transactions.TransactionListItem

data class MonthCashflow(
    val month: Int,
    val label: String,
    val income: Double,
    val expense: Double,
    val transfer: Double
) {
    val net: Double get() = income - expense - transfer
}

data class CategoryTotal(
    val name: String,
    val amount: Double,
    val colorIndex: Int? = null
)

data class PeriodOverview(
    val label: String,
    val income: Double,
    val expense: Double,
    val transfer: Double,
    val months: List<MonthCashflow>,
    val incomeByCategory: List<CategoryTotal>,
    val expenseByCategory: List<CategoryTotal>
) {
    val net: Double get() = income - expense - transfer
}

object OverviewAggregator {
    val monthLabels = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun years(items: List<TransactionListItem>): List<Int> =
        items
            .filter { !it.isInitialBalance }
            .map { it.year }
            .distinct()
            .sortedDescending()

    fun forYear(
        items: List<TransactionListItem>,
        categories: List<CategoryEntity>,
        year: Int
    ): PeriodOverview {
        val filtered = items.filter {
            !it.isInitialBalance && it.year == year
        }
        return build(items = filtered, categories = categories, label = "$year")
    }

    fun forAll(
        items: List<TransactionListItem>,
        categories: List<CategoryEntity>
    ): PeriodOverview {
        val filtered = items.filter { !it.isInitialBalance }
        return build(items = filtered, categories = categories, label = "Total")
    }

    fun forMonth(
        items: List<TransactionListItem>,
        categories: List<CategoryEntity>,
        year: Int,
        month: Int
    ): PeriodOverview {
        val filtered = items.filter {
            !it.isInitialBalance && it.year == year && it.month == month
        }
        return build(
            items = filtered,
            categories = categories,
            label = "${monthLabels[month - 1]} $year",
            singleMonth = month
        )
    }

    /** Monthly average divisor for yearly tables: 12 per year, or years×12 for Total. */
    fun yearlyAverageDivisor(selectedYear: Int?, yearCount: Int): Double =
        if (selectedYear == null) (yearCount.coerceAtLeast(1) * 12).toDouble() else 12.0

    fun asMonthlyAverages(rows: List<CategoryTotal>, divisor: Double): List<CategoryTotal> {
        val safe = divisor.coerceAtLeast(1.0)
        return rows.map { it.copy(amount = it.amount / safe) }
    }

    private fun build(
        items: List<TransactionListItem>,
        categories: List<CategoryEntity>,
        label: String,
        singleMonth: Int? = null
    ): PeriodOverview {
        var income = 0.0
        var expense = 0.0
        var transfer = 0.0
        // Indexed by month - 1.
        val monthIncome = DoubleArray(12)
        val monthExpense = DoubleArray(12)
        val monthTransfer = DoubleArray(12)
        val incomeCats = mutableMapOf<String, Double>()
        val expenseCats = mutableMapOf<String, Double>()

        items.forEach { item ->
            val monthIndex = item.month - 1
            when (item.categoryType) {
                CategoryType.INCOME -> {
                    income += item.amount
                    monthIncome[monthIndex] += item.amount
                    incomeCats[item.categoryName] =
                        (incomeCats[item.categoryName] ?: 0.0) + item.amount
                }
                CategoryType.EXPENSE -> {
                    expense += item.amount
                    monthExpense[monthIndex] += item.amount
                    expenseCats[item.categoryName] =
                        (expenseCats[item.categoryName] ?: 0.0) + item.amount
                }
                CategoryType.TRANSFER -> {
                    transfer += item.amount
                    monthTransfer[monthIndex] += item.amount
                }
            }
        }

        val months = (if (singleMonth != null) singleMonth..singleMonth else 1..12).map {
            MonthCashflow(
                month = it,
                label = monthLabels[it - 1],
                income = monthIncome[it - 1],
                expense = monthExpense[it - 1],
                transfer = monthTransfer[it - 1]
            )
        }

        return PeriodOverview(
            label = label,
            income = income,
            expense = expense,
            transfer = transfer,
            months = months,
            incomeByCategory = fillCategoryRows(
                categories = categories,
                type = CategoryType.INCOME,
                totals = incomeCats
            ),
            expenseByCategory = fillCategoryRows(
                categories = categories,
                type = CategoryType.EXPENSE,
                totals = expenseCats
            )
        )
    }

    fun fillCategoryRows(
        categories: List<CategoryEntity>,
        type: CategoryType,
        totals: Map<String, Double>
    ): List<CategoryTotal> =
        categories
            .filter {
                it.name != SpecialCategories.OPENING_BALANCE &&
                    CategoryType.fromStorage(it.type) == type
            }
            .sortedBy { it.name.lowercase() }
            .map { cat ->
                CategoryTotal(
                    name = cat.name,
                    amount = totals[cat.name] ?: 0.0,
                    colorIndex = cat.colorIndex
                )
            }
}
