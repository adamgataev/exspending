package com.example.exspending.domain

/** Finds the neighboring Overview period when swiping. At either end the period stays the same. */
object OverviewPeriodStepper {

    /**
     * Follows the year buttons: Total (null), then [years], which are ordered newest first.
     */
    fun stepYear(years: List<Int>, year: Int?, forward: Boolean): Int? {
        val order = listOf<Int?>(null) + years
        val target = order.indexOf(year) + if (forward) 1 else -1
        return if (target in order.indices) order[target] else year
    }

    /**
     * Moves through time and across year boundaries (December → January of the next year).
     * Years without transactions have no button and are skipped. Returns year to month (1–12).
     */
    fun stepMonth(years: List<Int>, year: Int, month: Int, forward: Boolean): Pair<Int, Int> {
        val target = month + if (forward) 1 else -1
        if (target in 1..12) return year to target
        val nextYear = if (forward) {
            years.filter { it > year }.minOrNull()
        } else {
            years.filter { it < year }.maxOrNull()
        }
        return if (nextYear == null) year to month else nextYear to if (forward) 1 else 12
    }
}
