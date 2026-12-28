package com.example.exspending.domain

import com.example.exspending.ui.transactions.TransactionListItem
import java.util.Locale

/**
 * Free-text search. Every word has to match the category, note, amount or date, so
 * "rent 2025" finds rent in 2025 and "november groceries" finds groceries in any November.
 */
object TransactionSearch {
    fun filter(items: List<TransactionListItem>, query: String): List<TransactionListItem> {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return items
        return items.filter { item -> words.all { matches(item, it) } }
    }

    private fun matches(item: TransactionListItem, word: String): Boolean =
        item.categoryName.contains(word, ignoreCase = true) ||
            item.note?.contains(word, ignoreCase = true) == true ||
            item.monthHeader.contains(word, ignoreCase = true) ||
            item.dateTime.contains(word) ||
            (word.any(Char::isDigit) && amountText(item.amount).startsWith(normalizeAmount(word)))

    private fun amountText(amount: Double) = String.format(Locale.ROOT, "%.2f", amount)

    /** Accepts "€250,50" as well as "250.50". */
    private fun normalizeAmount(word: String) = word.removePrefix("€").replace(',', '.')
}
