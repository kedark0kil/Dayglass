package com.dayglass.app.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dayglass.app.data.repository.DayglassRepository
import com.dayglass.app.data.repository.SearchResults
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

enum class SearchFilter(val displayName: String) {
    ALL("All"),
    GOALS("Goals"),
    TASKS("Tasks"),
    EVENTS("Events"),
    IDEAS("Ideas"),
    NOTES("Notes"),
    EXPENSES("Expenses")
}

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val results: SearchResults = SearchResults()
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repository: DayglassRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SearchFilter.ALL)

    private val rawResults = query
        .debounce(150)
        .mapLatest { q -> repository.searchAll(q) }

    val uiState: StateFlow<SearchUiState> = combine(
        query,
        filter,
        rawResults
    ) { q, f, res ->
        val filtered = when (f) {
            SearchFilter.ALL -> res
            SearchFilter.GOALS -> res.copy(tasks = emptyList(), events = emptyList(), ideas = emptyList(), notes = emptyList(), expenses = emptyList())
            SearchFilter.TASKS -> res.copy(goals = emptyList(), events = emptyList(), ideas = emptyList(), notes = emptyList(), expenses = emptyList())
            SearchFilter.EVENTS -> res.copy(goals = emptyList(), tasks = emptyList(), ideas = emptyList(), notes = emptyList(), expenses = emptyList())
            SearchFilter.IDEAS -> res.copy(goals = emptyList(), tasks = emptyList(), events = emptyList(), notes = emptyList(), expenses = emptyList())
            SearchFilter.NOTES -> res.copy(goals = emptyList(), tasks = emptyList(), events = emptyList(), ideas = emptyList(), expenses = emptyList())
            SearchFilter.EXPENSES -> res.copy(goals = emptyList(), tasks = emptyList(), events = emptyList(), ideas = emptyList(), notes = emptyList())
        }
        SearchUiState(query = q, filter = f, results = filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState()
    )

    fun setQuery(q: String) {
        query.value = q
    }

    fun setFilter(f: SearchFilter) {
        filter.value = f
    }
}
