package com.example.exspending.domain

import androidx.compose.ui.graphics.Color
import com.example.exspending.data.CategorySeed
import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.ui.theme.CategoryPalette
import com.example.exspending.ui.theme.categoryColor
import com.example.exspending.ui.theme.colorIndexOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryColorsTest {
    private fun expense(id: Long, colorIndex: Int? = null) =
        CategoryEntity(id, "Category %02d".format(id), "expense", colorIndex = colorIndex)

    @Test
    fun paletteMatchesCount_andHasNoDuplicates() {
        assertEquals(CategoryColors.COUNT, CategoryPalette.size)
        assertEquals(CategoryColors.COUNT, CategoryPalette.toSet().size)
    }

    @Test
    fun assignMissing_givesEveryDefaultCategoryItsOwnColor_expensesFirst() {
        val seed = CategorySeed.defaults().mapIndexed { i, c -> c.copy(id = i + 1L) }
        val colored = CategoryColors.assignMissing(seed)
        assertEquals(seed.size, colored.mapNotNull { it.colorIndex }.toSet().size)

        val expenses = colored.filter { it.type == "expense" }.sortedBy { it.name.lowercase() }
        assertEquals(expenses.indices.toList(), expenses.map { it.colorIndex })
    }

    @Test
    fun assignMissing_keepsValidColors_andReplacesInvalidOrDuplicateOnes() {
        val opening = CategoryEntity(99, SpecialCategories.OPENING_BALANCE, "income")
        val kept = expense(1, colorIndex = 0)
        val duplicate = expense(2, colorIndex = 0)
        val invalid = expense(3, colorIndex = 500)
        assertEquals(
            listOf(duplicate.copy(colorIndex = 1), invalid.copy(colorIndex = 2)),
            CategoryColors.assignMissing(listOf(invalid, duplicate, kept, opening))
        )
        assertTrue(CategoryColors.assignMissing(listOf(opening, kept)).isEmpty())
    }

    @Test
    fun customColors_areKept_butNotSharedByTwoCategories() {
        val black = CategoryColors.custom(0x000000)
        val white = CategoryColors.custom(0xFFFFFF)
        assertEquals(0xFFFFFF, CategoryColors.customRgb(white))
        assertNull(CategoryColors.customRgb(CategoryColors.COUNT - 1))
        assertNull(CategoryColors.customRgb(white + 1))

        val first = expense(1, colorIndex = black)
        val second = expense(2, colorIndex = white)
        val duplicate = expense(3, colorIndex = black)
        assertEquals(
            listOf(duplicate.copy(colorIndex = 0)),
            CategoryColors.assignMissing(listOf(first, second, duplicate))
        )
        assertEquals(0, CategoryColors.firstFree(listOf(first, second)))
    }

    @Test
    fun colorIndexOf_usesThePalettePosition_orStoresTheColorItself() {
        assertEquals(4, colorIndexOf(CategoryPalette[4]))
        val mixed = Color(0xFF123456)
        assertEquals(CategoryColors.custom(0x123456), colorIndexOf(mixed))
        assertEquals(mixed, categoryColor(colorIndexOf(mixed)))
    }

    @Test
    fun whenColorsRunOut_theRestStayWithoutColor() {
        val full = (1L..CategoryColors.COUNT).map { expense(it, colorIndex = it.toInt() - 1) }
        assertNull(CategoryColors.firstFree(full))
        assertTrue(CategoryColors.assignMissing(full + expense(50)).isEmpty())
        assertEquals(0, CategoryColors.firstFree(full.drop(1)))
    }
}
