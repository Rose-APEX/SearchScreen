package com.example.searchfeature.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.searchfeature.data.local.RecentSearchManager
import com.example.searchfeature.data.model.*
import com.example.searchfeature.data.repository.SearchRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel that orchestrates search, filter, sort, and recent-search state.
 *
 * Automatically re-executes the search whenever the query or filters change,
 * with a 300 ms debounce on text input.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SearchRepository()
    private val recentSearchManager = RecentSearchManager(application)

    // ── Query ───────────────────────────────────────────────────────
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // ── Filters ─────────────────────────────────────────────────────
    private val _filterState = MutableStateFlow(
        FilterState.DEFAULT.copy(
            priceMin = repository.getPriceRange().start,
            priceMax = repository.getPriceRange().endInclusive,
            priceRange = repository.getPriceRange()
        )
    )
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    // ── Available categories (for filter chips) ─────────────────────
    val categories: List<String> = repository.getCategories()

    // ── Recent searches ─────────────────────────────────────────────
    val recentSearches: StateFlow<List<String>> = recentSearchManager.recentSearches

    // ── Suggestions (filtered recent searches based on current query) ──
    val suggestions: StateFlow<List<String>> = _query
        .map { q -> recentSearchManager.getSuggestions(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── User location (set externally when permission granted) ──────
    private val _userLat = MutableStateFlow<Double?>(null)
    private val _userLng = MutableStateFlow<Double?>(null)
    val isLocationAvailable: StateFlow<Boolean> = combine(_userLat, _userLng) { lat, lng ->
        lat != null && lng != null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // ── Loading state ───────────────────────────────────────────────
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ── Search results ──────────────────────────────────────────────
    val searchResults: StateFlow<List<SearchItem>> = combine(
        _query.debounce(300),
        _filterState,
        _userLat,
        _userLng
    ) { q, filters, lat, lng ->
        SearchParams(q, filters, lat, lng)
    }.flatMapLatest { params ->
        _isLoading.value = true
        repository.search(params.query, params.filters, params.lat, params.lng)
            .onEach { _isLoading.value = false }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Actions ─────────────────────────────────────────────────────

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    /**
     * Called when the user submits a search (e.g. presses Enter).
     * Saves the query to recent searches.
     */
    fun onSearchSubmitted() {
        val q = _query.value.trim()
        if (q.isNotBlank()) {
            recentSearchManager.addSearch(q)
        }
    }

    fun onSuggestionSelected(suggestion: String) {
        _query.value = suggestion
        recentSearchManager.addSearch(suggestion)
    }

    fun removeRecentSearch(query: String) {
        recentSearchManager.removeSearch(query)
    }

    fun clearRecentSearches() {
        recentSearchManager.clearAll()
    }

    // ── Filter mutations ────────────────────────────────────────────

    fun toggleCategory(category: String) {
        _filterState.update { state ->
            val updated = state.selectedCategories.toMutableSet()
            if (category in updated) updated.remove(category) else updated.add(category)
            state.copy(selectedCategories = updated)
        }
    }

    fun setMinRating(rating: Float) {
        _filterState.update { it.copy(minRating = rating) }
    }

    fun setPriceRange(range: ClosedFloatingPointRange<Float>) {
        _filterState.update { it.copy(priceRange = range) }
    }

    fun setAvailability(filter: AvailabilityFilter) {
        _filterState.update { it.copy(availabilityFilter = filter) }
    }

    fun setMaxDistance(km: Float?) {
        _filterState.update { it.copy(maxDistanceKm = km) }
    }

    fun setSortOption(option: SortOption) {
        _filterState.update { it.copy(sortOption = option) }
    }

    fun clearFilters() {
        _filterState.value = FilterState.DEFAULT.copy(
            priceMin = repository.getPriceRange().start,
            priceMax = repository.getPriceRange().endInclusive,
            priceRange = repository.getPriceRange()
        )
    }

    fun removeActiveFilter(filter: ActiveFilter) {
        _filterState.update { state ->
            when (filter) {
                is ActiveFilter.Category -> state.copy(
                    selectedCategories = state.selectedCategories - filter.name
                )
                is ActiveFilter.Rating -> state.copy(minRating = 1f)
                is ActiveFilter.Price -> state.copy(priceRange = state.priceMin..state.priceMax)
                is ActiveFilter.AvailabilityLabel -> state.copy(
                    availabilityFilter = AvailabilityFilter.ALL
                )
                is ActiveFilter.Distance -> state.copy(maxDistanceKm = null)
            }
        }
    }

    // ── Location ────────────────────────────────────────────────────

    fun setUserLocation(lat: Double, lng: Double) {
        _userLat.value = lat
        _userLng.value = lng
    }

    // ── Internal ────────────────────────────────────────────────────

    private data class SearchParams(
        val query: String,
        val filters: FilterState,
        val lat: Double?,
        val lng: Double?
    )
}
