package com.example.exspending.ui.util

import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs

/** Amounts have a decimal comma and no thousands separator, whatever the phone's language is. */
object MoneyFormat {
    /** "€1234,56" */
    fun format(amount: Double): String = withEuro(amount, decimals(abs(amount), 2))

    /** Short form for chart axes: "€750,00", "€1,5k", "€2M". */
    fun formatShort(amount: Double): String = when {
        amount == 0.0 -> "€0"
        abs(amount) >= 1_000_000 -> withEuro(amount, shortNumber(abs(amount) / 1_000_000) + "M")
        abs(amount) >= 1_000 -> withEuro(amount, shortNumber(abs(amount) / 1_000) + "k")
        else -> format(amount)
    }

    /** For the amount field: at least two decimals, and any others too, so saving changes nothing. */
    fun formatForInput(amount: Double): String {
        val exact = BigDecimal.valueOf(amount)
        return (if (exact.scale() < 2) exact.setScale(2) else exact).toPlainString().withDecimalComma()
    }

    /** Accepts a comma and a point. Null when [text] is not a number. */
    fun parse(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun withEuro(amount: Double, digits: String): String {
        // Rounding leftovers of a zero balance must not show as "-€0,00".
        val negative = amount < 0 && digits.any { it in '1'..'9' }
        return (if (negative) "-€" else "€") + digits
    }

    private fun shortNumber(value: Double) = decimals(value, 1).removeSuffix(",0")

    private fun decimals(value: Double, count: Int): String =
        String.format(Locale.ROOT, "%.${count}f", value).withDecimalComma()
}

/** A typed point becomes a comma, because some keyboards only have a point. */
fun String.withDecimalComma(): String = replace('.', ',')
