package com.example.exspending.domain

import com.example.exspending.ui.transactions.TransactionListItem
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionSearchTest {
    private fun item(id: Long, date: String, amount: Double, category: String, note: String? = null) =
        DateTimeHelper.parse(date).let {
            TransactionListItem(
                id = id, dateTime = date, amount = amount, note = note, categoryId = 1,
                categoryName = category, categoryType = CategoryType.EXPENSE, categoryColorIndex = 0,
                isInitialBalance = false, runningBalance = 0.0, year = it.year, month = it.monthValue,
                monthKey = DateTimeHelper.monthKey(it), monthHeader = DateTimeHelper.monthHeader(it)
            )
        }

    private val items = listOf(
        item(1, "2025-11-03 10:00", 750.0, "Rent"),
        item(2, "2024-11-03 10:00", 700.0, "Rent"),
        item(3, "2025-12-24 18:30", 82.35, "Groceries", note = "Christmas dinner")
    )

    private fun search(query: String) = TransactionSearch.filter(items, query).map { it.id }

    @Test
    fun matchesCategoryNoteDateAndAmount() {
        assertEquals(listOf(1L, 2L), search("RENT"))
        assertEquals(listOf(3L), search("christmas"))
        assertEquals(listOf(1L, 2L), search("november"))
        assertEquals(listOf(3L), search("2025-12-24"))
        for (amount in listOf("82,35", "82.35", "€82,35", "€82.35")) {
            assertEquals(listOf(3L), search(amount))
        }
        assertEquals(listOf(1L), search("€750"))
    }

    @Test
    fun everyWordHasToMatch_andBlankShowsAll() {
        assertEquals(listOf(1L), search("rent 2025"))
        assertEquals(emptyList<Long>(), search("rent december"))
        assertEquals(listOf(1L, 2L, 3L), search("  "))
    }
}
