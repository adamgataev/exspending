package com.example.exspending.ui.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class MoneyFormatTest {
    private val originalLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(originalLocale)

    @Test
    fun format_hasCommaAndNoThousandsSeparator_inEveryLanguage() {
        for (tag in listOf("en-US", "nl-BE", "de-DE", "fr-FR", "ar-EG")) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            assertEquals("€12,50", MoneyFormat.format(12.5))
            assertEquals("€1234,56", MoneyFormat.format(1234.56))
            assertEquals("€1234567,00", MoneyFormat.format(1234567.0))
            assertEquals("-€3323,40", MoneyFormat.format(-3323.4))
            assertEquals("€1,5k", MoneyFormat.formatShort(1500.0))
            assertEquals("1234,56", MoneyFormat.formatForInput(1234.56))
        }
    }

    @Test
    fun format_zeroHasNoMinus() {
        assertEquals("€0,00", MoneyFormat.format(0.0))
        assertEquals("€0,00", MoneyFormat.format(-0.0000001))
    }

    @Test
    fun formatShort_forChartLabels() {
        assertEquals("€0", MoneyFormat.formatShort(0.0))
        assertEquals("€750,00", MoneyFormat.formatShort(750.0))
        assertEquals("€2k", MoneyFormat.formatShort(2000.0))
        assertEquals("€1,5M", MoneyFormat.formatShort(1_500_000.0))
        assertEquals("€3M", MoneyFormat.formatShort(3_000_000.0))
    }

    @Test
    fun typing_pointBecomesComma_andBothAreAccepted() {
        assertEquals("12,5", "12.5".withDecimalComma())
        assertEquals("12,", "12.".withDecimalComma())
        assertEquals(12.5, MoneyFormat.parse("12,5")!!, 0.0)
        assertEquals(12.5, MoneyFormat.parse("12.5")!!, 0.0)
        assertEquals(1234.56, MoneyFormat.parse(" 1234,56 ")!!, 0.0)
        for (text in listOf("", "abc", "1,2,3", "NaN")) assertNull(MoneyFormat.parse(text))
    }

    @Test
    fun editingWithoutChanges_keepsTheExactAmount() {
        assertEquals("12,50", MoneyFormat.formatForInput(12.5))
        assertEquals("750,00", MoneyFormat.formatForInput(750.0))
        assertEquals("12345678,90", MoneyFormat.formatForInput(12345678.9))
        for (amount in listOf(0.0, 0.1, 9.99, 33.333, 1234.56, 12345678.9, 25000000.0)) {
            assertEquals(amount, MoneyFormat.parse(MoneyFormat.formatForInput(amount))!!, 0.0)
        }
    }
}
