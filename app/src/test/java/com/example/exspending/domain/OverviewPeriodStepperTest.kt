package com.example.exspending.domain

import com.example.exspending.domain.OverviewPeriodStepper.stepMonth
import com.example.exspending.domain.OverviewPeriodStepper.stepYear
import org.junit.Assert.assertEquals
import org.junit.Test

class OverviewPeriodStepperTest {
    private val years = listOf(2026, 2025, 2023)

    @Test
    fun stepYear_followsButtonOrder_andStopsAtEnds() {
        assertEquals(2026, stepYear(years, null, forward = true))
        assertEquals(2025, stepYear(years, 2026, forward = true))
        assertEquals(2023, stepYear(years, 2023, forward = true))
        assertEquals(null, stepYear(years, 2026, forward = false))
        assertEquals(null, stepYear(years, null, forward = false))
        assertEquals(null, stepYear(emptyList(), null, forward = true))
    }

    @Test
    fun stepMonth_crossesYears_andStopsAtEnds() {
        assertEquals(2025 to 12, stepMonth(years, 2025, 11, forward = true))
        assertEquals(2026 to 1, stepMonth(years, 2025, 12, forward = true))
        assertEquals(2025 to 12, stepMonth(years, 2026, 1, forward = false))
        assertEquals(2025 to 1, stepMonth(years, 2023, 12, forward = true))
        assertEquals(2026 to 12, stepMonth(years, 2026, 12, forward = true))
        assertEquals(2023 to 1, stepMonth(years, 2023, 1, forward = false))
    }
}
