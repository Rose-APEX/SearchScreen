package com.example.searchfeature.data.model

/**
 * Available sort options for search results.
 */
enum class SortOption(val label: String) {
    RELEVANCE("Relevance"),
    RATING("Rating"),
    NEWEST("Newest"),
    DISTANCE("Distance")
}
