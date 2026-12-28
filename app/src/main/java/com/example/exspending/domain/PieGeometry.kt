package com.example.exspending.domain

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

object PieGeometry {
    /**
     * Index of the slice at ([dx], [dy]) from the pie's center (y points down), or null outside
     * the pie. Slices run clockwise from the top.
     */
    fun sliceAt(amounts: List<Double>, dx: Float, dy: Float, radius: Float): Int? {
        val total = amounts.sum()
        if (total <= 0.0 || hypot(dx, dy) > radius) return null
        val clockwiseFromTop = atan2(dx.toDouble(), -dy.toDouble()).mod(2 * PI)
        val target = clockwiseFromTop / (2 * PI) * total
        var end = 0.0
        amounts.forEachIndexed { index, amount ->
            end += amount
            if (target < end) return index
        }
        return amounts.indexOfLast { it > 0.0 }
    }
}
