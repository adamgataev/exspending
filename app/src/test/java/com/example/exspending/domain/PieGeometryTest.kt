package com.example.exspending.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PieGeometryTest {
    // Right half, bottom-left quarter, nothing, top-left quarter.
    private val amounts = listOf(50.0, 25.0, 0.0, 25.0)

    private fun sliceAt(dx: Float, dy: Float) = PieGeometry.sliceAt(amounts, dx, dy, radius = 100f)

    @Test
    fun findsSliceClockwiseFromTop() {
        assertEquals(0, sliceAt(5f, -90f))
        assertEquals(0, sliceAt(5f, 90f))
        assertEquals(1, sliceAt(-50f, 50f))
        assertEquals(3, sliceAt(-50f, -50f))
        assertEquals(3, sliceAt(-1f, -90f))
    }

    @Test
    fun outsideThePieIsNull() {
        assertNull(sliceAt(80f, 80f))
        assertNull(PieGeometry.sliceAt(emptyList(), 0f, 0f, 100f))
    }
}
