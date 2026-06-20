package com.example.searchfeature.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.searchfeature.data.model.*
import kotlin.math.roundToInt

/**
 * Full-featured filter ModalBottomSheet.
 *
 * Sections:
 *  1. Sort options (single-select chips)
 *  2. Category (multi-select chips)
 *  3. Rating (slider 1–5 stars)
 *  4. Price range (RangeSlider)
 *  5. Availability (Available / Busy / All)
 *  6. Distance (slider, only shown when location is available)
 *
 * Includes "Apply Filters" and "Clear All" actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    sheetState: SheetState,
    filterState: FilterState,
    categories: List<String>,
    isLocationAvailable: Boolean,
    onSortChanged: (SortOption) -> Unit,
    onCategoryToggle: (String) -> Unit,
    onRatingChanged: (Float) -> Unit,
    onPriceRangeChanged: (ClosedFloatingPointRange<Float>) -> Unit,
    onAvailabilityChanged: (AvailabilityFilter) -> Unit,
    onDistanceChanged: (Float?) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // ── Header ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Filters & Sort",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            Spacer(Modifier.height(16.dp))

            // ═══════════════════════════════════════════════════════
            // 1. SORT OPTIONS
            // ═══════════════════════════════════════════════════════
            SectionHeader("Sort By")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SortOption.entries.forEach { option ->
                    // Hide Distance sort if location not available
                    if (option == SortOption.DISTANCE && !isLocationAvailable) return@forEach

                    FilterChip(
                        selected = filterState.sortOption == option,
                        onClick = { onSortChanged(option) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ═══════════════════════════════════════════════════════
            // 2. CATEGORY (multi-select)
            // ═══════════════════════════════════════════════════════
            SectionHeader("Category")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = category in filterState.selectedCategories,
                        onClick = { onCategoryToggle(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ═══════════════════════════════════════════════════════
            // 3. RATING (slider: 1–5 stars)
            // ═══════════════════════════════════════════════════════
            SectionHeader("Minimum Rating")

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                // Star display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(5) { index ->
                        val starIndex = index + 1
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (starIndex <= filterState.minRating.roundToInt())
                                Color(0xFFFFC107) else Color(0xFFE0E0E0),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${filterState.minRating.roundToInt()}+ stars",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Slider(
                    value = filterState.minRating,
                    onValueChange = { onRatingChanged(it) },
                    valueRange = 1f..5f,
                    steps = 3, // 1, 2, 3, 4, 5
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(Modifier.height(24.dp))

            // ═══════════════════════════════════════════════════════
            // 4. PRICE RANGE (RangeSlider)
            // ═══════════════════════════════════════════════════════
            SectionHeader("Price Range")

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$${filterState.priceRange.start.roundToInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$${filterState.priceRange.endInclusive.roundToInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                RangeSlider(
                    value = filterState.priceRange,
                    onValueChange = { onPriceRangeChanged(it) },
                    valueRange = filterState.priceMin..filterState.priceMax,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            Spacer(Modifier.height(24.dp))

            // ═══════════════════════════════════════════════════════
            // 5. AVAILABILITY
            // ═══════════════════════════════════════════════════════
            SectionHeader("Availability")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvailabilityFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filterState.availabilityFilter == option,
                        onClick = { onAvailabilityChanged(option) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (option) {
                                AvailabilityFilter.AVAILABLE -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                AvailabilityFilter.BUSY -> Color(0xFFFF5722).copy(alpha = 0.15f)
                                AvailabilityFilter.ALL -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            selectedLabelColor = when (option) {
                                AvailabilityFilter.AVAILABLE -> Color(0xFF2E7D32)
                                AvailabilityFilter.BUSY -> Color(0xFFD84315)
                                AvailabilityFilter.ALL -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    )
                }
            }

            // ═══════════════════════════════════════════════════════
            // 6. DISTANCE (only if location granted)
            // ═══════════════════════════════════════════════════════
            if (isLocationAvailable) {
                Spacer(Modifier.height(24.dp))
                SectionHeader("Maximum Distance")

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    val distance = filterState.maxDistanceKm ?: 50f

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filterState.maxDistanceKm != null)
                                "${distance.roundToInt()} km" else "No limit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Toggle distance filter on/off
                        Switch(
                            checked = filterState.maxDistanceKm != null,
                            onCheckedChange = { enabled ->
                                onDistanceChanged(if (enabled) 50f else null)
                            }
                        )
                    }

                    if (filterState.maxDistanceKm != null) {
                        Slider(
                            value = distance,
                            onValueChange = { onDistanceChanged(it) },
                            valueRange = 1f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // ── Action buttons ──────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onClearFilters,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Clear All")
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply Filters")
                }
            }
        }
    }
}

/**
 * Reusable section header for filter groups.
 */
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}
