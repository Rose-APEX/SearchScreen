package com.example.searchfeature.data.model

/**
 * Holds the complete filter + sort state for the search screen.
 * Immutable – create copies via .copy() to update.
 */
data class FilterState(
    // ── Category filter (multi-select) ──
    val selectedCategories: Set<String> = emptySet(),

    // ── Rating filter ──
    val minRating: Float = 1f,   // 1–5 slider

    // ── Price range filter ──
    val priceRange: ClosedFloatingPointRange<Float> = 0f..1000f,
    val priceMin: Float = 0f,     // absolute min for the slider
    val priceMax: Float = 1000f,  // absolute max for the slider

    // ── Availability filter ──
    val availabilityFilter: AvailabilityFilter = AvailabilityFilter.ALL,

    // ── Distance filter (only when location is granted) ──
    val maxDistanceKm: Float? = null, // null = no distance filter

    // ── Sort ──
    val sortOption: SortOption = SortOption.RELEVANCE
) {
    /**
     * Returns true when any filter deviates from default (ignoring sort).
     */
    val hasActiveFilters: Boolean
        get() = selectedCategories.isNotEmpty()
                || minRating > 1f
                || priceRange != priceMin..priceMax
                || availabilityFilter != AvailabilityFilter.ALL
                || maxDistanceKm != null

    /**
     * Returns a human-readable list of active filter labels for chip display.
     */
    fun activeFilterLabels(): List<ActiveFilter> = buildList {
        if (selectedCategories.isNotEmpty()) {
            selectedCategories.forEach { add(ActiveFilter.Category(it)) }
        }
        if (minRating > 1f) {
            add(ActiveFilter.Rating(minRating))
        }
        if (priceRange != priceMin..priceMax) {
            add(ActiveFilter.Price(priceRange))
        }
        if (availabilityFilter != AvailabilityFilter.ALL) {
            add(ActiveFilter.AvailabilityLabel(availabilityFilter))
        }
        if (maxDistanceKm != null) {
            add(ActiveFilter.Distance(maxDistanceKm))
        }
    }

    companion object {
        val DEFAULT = FilterState()
    }
}

/**
 * Availability filter options including "All".
 */
enum class AvailabilityFilter(val label: String) {
    ALL("All"),
    AVAILABLE("Available"),
    BUSY("Busy")
}

/**
 * Represents a single active filter chip shown above results.
 */
sealed class ActiveFilter(val displayText: String) {
    data class Category(val name: String) : ActiveFilter(name)
    data class Rating(val min: Float) : ActiveFilter("★ ${min}+")
    data class Price(val range: ClosedFloatingPointRange<Float>) :
        ActiveFilter("$${range.start.toInt()} – $${range.endInclusive.toInt()}")
    data class AvailabilityLabel(val filter: AvailabilityFilter) :
        ActiveFilter(filter.label)
    data class Distance(val km: Float) : ActiveFilter("≤ ${km.toInt()} km")
}
