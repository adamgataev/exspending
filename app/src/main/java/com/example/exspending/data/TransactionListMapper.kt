package com.example.exspending.data

import com.example.exspending.data.model.TransactionWithCategory
import com.example.exspending.domain.BalanceCalculator
import com.example.exspending.domain.BalanceInput
import com.example.exspending.domain.CategoryType
import com.example.exspending.domain.DateTimeHelper
import com.example.exspending.ui.transactions.TransactionListItem

/** Builds list rows (with running balances) from the joined transaction query. */
internal object TransactionListMapper {
    private const val MONTH_PREFIX_LENGTH = 7 // yyyy-MM

    private class MonthInfo(val year: Int, val month: Int, val key: String, val header: String)

    /** [rowsDesc] must be ordered newest → oldest (`date_time` DESC, `id` DESC). */
    fun map(rowsDesc: List<TransactionWithCategory>): List<TransactionListItem> {
        val types = rowsDesc.map { CategoryType.fromStorage(it.categoryType) }
        val lastIndex = rowsDesc.lastIndex
        val balancesAsc = BalanceCalculator.withRunningBalances(
            List(rowsDesc.size) { i ->
                val tx = rowsDesc[lastIndex - i].transaction
                BalanceInput(
                    id = tx.id,
                    amount = tx.amount,
                    type = types[lastIndex - i],
                    isInitialBalance = tx.isInitialBalance == 1
                )
            }
        )

        // Date parsing is the expensive part; do it once per month instead of per row.
        val months = HashMap<String, MonthInfo>()
        return rowsDesc.mapIndexed { index, row ->
            val tx = row.transaction
            val month = months.getOrPut(tx.dateTime.take(MONTH_PREFIX_LENGTH)) {
                val parsed = DateTimeHelper.parse(tx.dateTime)
                MonthInfo(
                    year = parsed.year,
                    month = parsed.monthValue,
                    key = DateTimeHelper.monthKey(parsed),
                    header = DateTimeHelper.monthHeader(parsed)
                )
            }
            TransactionListItem(
                id = tx.id,
                dateTime = tx.dateTime,
                amount = tx.amount,
                note = tx.note,
                categoryId = tx.categoryId,
                categoryName = row.categoryName,
                categoryType = types[index],
                categoryColorIndex = row.categoryColorIndex,
                isInitialBalance = tx.isInitialBalance == 1,
                runningBalance = balancesAsc[lastIndex - index].runningBalance,
                year = month.year,
                month = month.month,
                monthKey = month.key,
                monthHeader = month.header
            )
        }
    }
}
