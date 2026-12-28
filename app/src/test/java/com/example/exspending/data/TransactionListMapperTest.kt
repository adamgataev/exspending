package com.example.exspending.data

import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.data.entity.TransactionEntity
import com.example.exspending.data.model.TransactionWithCategory
import com.example.exspending.domain.CategoryTotal
import com.example.exspending.domain.OverviewAggregator
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionListMapperTest {
    private val categories = listOf(
        CategoryEntity(id = 1, name = "Opening balance", type = "income"),
        CategoryEntity(id = 2, name = "Salary", type = "income"),
        CategoryEntity(id = 3, name = "Rent", type = "expense"),
        CategoryEntity(id = 4, name = "Savings", type = "transfer")
    )

    private fun row(id: Long, dateTime: String, amount: Double, categoryId: Long, initial: Int = 0) =
        categories.first { it.id == categoryId }.let {
            TransactionWithCategory(
                TransactionEntity(id, dateTime, amount, categoryId, null, initial), it.name, it.type
            )
        }

    private val rowsDesc = listOf(
        row(5, "2025-02-01 09:00", 50.0, 4),
        row(4, "2025-01-31 10:00", 300.0, 3),
        row(3, "2025-01-31 10:00", 200.0, 2),
        row(1, "2024-12-31 23:59", 1000.0, 1, initial = 1)
    )

    @Test
    fun map_keepsNewestFirst_withBalancesAccumulatedFromOldest() {
        val items = TransactionListMapper.map(rowsDesc)
        assertEquals(listOf(5L, 4L, 3L, 1L), items.map { it.id })
        assertEquals(listOf(850.0, 900.0, 1200.0, 1000.0), items.map { it.runningBalance })
        assertEquals(listOf("2025-02", "2025-01", "2025-01", "2024-12"), items.map { it.monthKey })
        assertEquals("February 2025", items.first().monthHeader)
    }

    @Test
    fun overview_excludesOpeningBalance_andFiltersByMonth() {
        val items = TransactionListMapper.map(rowsDesc)
        assertEquals(listOf(2025), OverviewAggregator.years(items))

        val january = OverviewAggregator.forMonth(items, categories, 2025, 1)
        assertEquals(200.0, january.income, 0.0)
        assertEquals(300.0, january.expense, 0.0)
        assertEquals(0.0, january.transfer, 0.0)
        assertEquals(listOf(CategoryTotal("Salary", 200.0)), january.incomeByCategory)
        assertEquals(50.0, OverviewAggregator.forAll(items, categories).months[1].transfer, 0.0)
    }
}
