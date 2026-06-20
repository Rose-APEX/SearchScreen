package com.example.searchfeature.data.repository

import com.example.searchfeature.data.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.*

/**
 * Repository that provides searchable items.
 *
 * In a production app, this would call a remote API or Room database.
 * Here we use sample data to demonstrate the search/filter/sort pipeline.
 */
class SearchRepository {

    // ── Sample data ─────────────────────────────────────────────────

    private val sampleItems = listOf(
        SearchItem(1, "Maria's Hair Studio", "Professional hair styling and coloring services", "Beauty", 4.8f, 45.0, Availability.AVAILABLE, -1.2921, 36.8219),
        SearchItem(2, "TechFix Repairs", "Phone, laptop, and tablet repair specialists", "Technology", 4.5f, 30.0, Availability.AVAILABLE, -1.2864, 36.8172),
        SearchItem(3, "Green Garden Landscaping", "Full garden design and maintenance", "Home & Garden", 4.2f, 60.0, Availability.BUSY, -1.3028, 36.8301),
        SearchItem(4, "FitLife Personal Training", "Certified personal trainers and nutritionists", "Health & Fitness", 4.9f, 80.0, Availability.AVAILABLE, -1.2750, 36.8100),
        SearchItem(5, "QuickClean Services", "Residential and commercial cleaning", "Home & Garden", 3.8f, 25.0, Availability.AVAILABLE, -1.2985, 36.8250),
        SearchItem(6, "AutoCare Garage", "Complete auto servicing and body work", "Automotive", 4.1f, 55.0, Availability.BUSY, -1.3100, 36.8400),
        SearchItem(7, "PetPals Grooming", "Professional pet grooming and boarding", "Pets", 4.7f, 35.0, Availability.AVAILABLE, -1.2800, 36.8150),
        SearchItem(8, "CodeCraft Academy", "Programming courses and bootcamps", "Education", 4.6f, 150.0, Availability.AVAILABLE, -1.2890, 36.8200),
        SearchItem(9, "Sparkle Dental Clinic", "General and cosmetic dentistry", "Health & Fitness", 4.4f, 100.0, Availability.AVAILABLE, -1.2950, 36.8180),
        SearchItem(10, "SnapShot Photography", "Event and portrait photography services", "Creative", 4.3f, 70.0, Availability.BUSY, -1.2830, 36.8220),
        SearchItem(11, "Swift Courier", "Same-day delivery across the city", "Logistics", 3.9f, 15.0, Availability.AVAILABLE, -1.3000, 36.8300),
        SearchItem(12, "Bella Nails Spa", "Manicure, pedicure, and nail art", "Beauty", 4.0f, 20.0, Availability.AVAILABLE, -1.2870, 36.8190),
        SearchItem(13, "HomeTutor Plus", "One-on-one tutoring for all subjects", "Education", 4.8f, 40.0, Availability.AVAILABLE, -1.2910, 36.8210),
        SearchItem(14, "SafeGuard Security", "24/7 home and office security systems", "Security", 4.5f, 200.0, Availability.BUSY, -1.3050, 36.8350),
        SearchItem(15, "FreshBite Catering", "Custom catering for events and parties", "Food & Drink", 4.6f, 90.0, Availability.AVAILABLE, -1.2780, 36.8130)
    )

    /**
     * Returns all distinct categories from the data set.
     */
    fun getCategories(): List<String> =
        sampleItems.map { it.category }.distinct().sorted()

    /**
     * Returns the global price range across all items.
     */
    fun getPriceRange(): ClosedFloatingPointRange<Float> {
        val min = sampleItems.minOf { it.price }.toFloat()
        val max = sampleItems.maxOf { it.price }.toFloat()
        return min..max
    }

    /**
     * Core search + filter + sort pipeline.
     * Emits results as a Flow (simulating network delay for realism).
     */
    fun search(
        query: String,
        filterState: FilterState,
        userLat: Double? = null,
        userLng: Double? = null
    ): Flow<List<SearchItem>> = flow {
        // Simulate brief network/database delay
        delay(200)

        var results = sampleItems.toList()

        // ── 1. Text search ──────────────────────────────────────────
        if (query.isNotBlank()) {
            val q = query.lowercase()
            results = results.filter {
                it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
            }
        }

        // ── 2. Apply filters ────────────────────────────────────────

        // Category
        if (filterState.selectedCategories.isNotEmpty()) {
            results = results.filter { it.category in filterState.selectedCategories }
        }

        // Rating
        if (filterState.minRating > 1f) {
            results = results.filter { it.rating >= filterState.minRating }
        }

        // Price range
        results = results.filter {
            it.price >= filterState.priceRange.start &&
            it.price <= filterState.priceRange.endInclusive
        }

        // Availability
        when (filterState.availabilityFilter) {
            AvailabilityFilter.AVAILABLE ->
                results = results.filter { it.availability == Availability.AVAILABLE }
            AvailabilityFilter.BUSY ->
                results = results.filter { it.availability == Availability.BUSY }
            AvailabilityFilter.ALL -> { /* no filter */ }
        }

        // Distance
        if (filterState.maxDistanceKm != null && userLat != null && userLng != null) {
            results = results.filter { item ->
                if (item.latitude != null && item.longitude != null) {
                    haversineKm(userLat, userLng, item.latitude, item.longitude) <= filterState.maxDistanceKm
                } else false
            }
        }

        // ── 3. Sort ─────────────────────────────────────────────────
        results = when (filterState.sortOption) {
            SortOption.RELEVANCE -> results // default order (by text match)
            SortOption.RATING -> results.sortedByDescending { it.rating }
            SortOption.NEWEST -> results.sortedByDescending { it.createdAt }
            SortOption.DISTANCE -> {
                if (userLat != null && userLng != null) {
                    results.sortedBy { item ->
                        if (item.latitude != null && item.longitude != null)
                            haversineKm(userLat, userLng, item.latitude, item.longitude)
                        else Double.MAX_VALUE
                    }
                } else results
            }
        }

        emit(results)
    }

    // ── Haversine formula ───────────────────────────────────────────

    private fun haversineKm(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}
