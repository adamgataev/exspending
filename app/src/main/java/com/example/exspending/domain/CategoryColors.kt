package com.example.exspending.domain

import com.example.exspending.data.entity.CategoryEntity

/**
 * Hands out color indexes. Every color belongs to at most one category, across all types.
 * An index is a position in `CategoryPalette` (ui/theme), or a color the user mixed: [custom].
 */
object CategoryColors {
    const val COUNT = 30

    /** Marks an index as custom; the lower 24 bits are the RGB value. Saved in existing data. */
    private const val CUSTOM = 0x1000000

    fun custom(rgb: Int): Int = CUSTOM or (rgb and 0xFFFFFF)

    /** The RGB value of a [custom] color, or null for any other index. */
    fun customRgb(colorIndex: Int): Int? = (colorIndex - CUSTOM).takeIf { it in 0..0xFFFFFF }

    private fun isValid(colorIndex: Int) =
        colorIndex in 0 until COUNT || customRgb(colorIndex) != null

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
                color != null && isValid(color) && used.add(color)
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
