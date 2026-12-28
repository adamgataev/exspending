package com.example.exspending.domain

import com.example.exspending.data.entity.CategoryEntity

/**
 * Hands out palette positions. Every color belongs to at most one category, across all types.
 * The actual colors are in `CategoryPalette` (ui/theme).
 */
object CategoryColors {
    const val COUNT = 30

    /** First color no category uses, or null when all are taken. */
    fun firstFree(categories: List<CategoryEntity>): Int? {
        val used = categories.mapTo(HashSet()) { it.colorIndex }
        return (0 until COUNT).firstOrNull { it !in used }
    }

    /**
     * Returns the categories whose color has to change so that each has its own: those without a
     * valid color, and those sharing one with an older category. When the colors run out, the rest
     * have none (shown gray). Expenses go first and alphabetically, which is the pie chart order
     * the palette is tuned for.
     */
    fun assignMissing(categories: List<CategoryEntity>): List<CategoryEntity> {
        val used = HashSet<Int>()
        val needColor = categories
            .filterNot { SpecialCategories.isOpeningBalance(it.name) }
            .sortedBy { it.id }
            .filterNot { category ->
                val color = category.colorIndex
                color != null && color in 0 until COUNT && used.add(color)
            }
        val free = (0 until COUNT).filter { it !in used }.iterator()
        return needColor
            .sortedWith(
                compareBy(
                    { CategoryType.fromStorage(it.type) != CategoryType.EXPENSE },
                    { it.name.lowercase() }
                )
            )
            .map { it to it.copy(colorIndex = if (free.hasNext()) free.next() else null) }
            .filter { (before, after) -> before != after }
            .map { (_, after) -> after }
    }
}
