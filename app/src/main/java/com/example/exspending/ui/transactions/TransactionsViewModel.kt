package com.example.exspending.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.exspending.data.ExspendingRepository
import com.example.exspending.domain.CategoryType
import com.example.exspending.domain.TransactionSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How long typing has to pause before the search runs. */
private const val SEARCH_PAUSE_MS = 1_000L

/** The transactions to list, and the [query] that selected them. */
data class SearchResults(
    val query: String = "",
    val items: List<TransactionListItem> = emptyList()
)

class TransactionsViewModel(
    private val repository: ExspendingRepository
) : ViewModel() {

    val items: StateFlow<List<TransactionListItem>> =
        repository.observeTransactionListItems()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** What is in the search field. The list follows once typing pauses. */
    var typedQuery = ""
        private set
    private val appliedQuery = MutableStateFlow("")
    private var searchJob: Job? = null

    /** [items] matching the applied query; all of them when it is blank. */
    val results: StateFlow<SearchResults> =
        combine(items, appliedQuery) { items, query ->
            SearchResults(query, TransactionSearch.filter(items, query))
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    /** Applies [query] after a pause in typing; a blank one shows everything again at once. */
    fun search(query: String) {
        typedQuery = query
        searchJob?.cancel()
        if (query.isBlank()) {
            appliedQuery.value = ""
        } else {
            searchJob = viewModelScope.launch {
                delay(SEARCH_PAUSE_MS)
                appliedQuery.value = query
            }
        }
    }

    fun defaultCategoryIdFor(type: CategoryType, onReady: (Long?) -> Unit) {
        viewModelScope.launch {
            onReady(repository.getCategoriesByType(type).firstOrNull()?.id)
        }
    }
}
