package com.example.searchfeature.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.searchfeature.ui.components.*
import com.example.searchfeature.ui.viewmodel.SearchViewModel

/**
 * Main SearchScreen composable.
 *
 * Layout (top to bottom):
 *  1. SearchBar (with back, clear, filter icon)
 *  2. SearchSuggestionsDropdown (recent searches, shown when query empty/focused)
 *  3. ActiveFilterChips (shown when filters are active)
 *  4. Search results list  /  Empty state  /  Loading indicator
 *  5. FilterBottomSheet (modal, triggered by filter icon)
 *
 * @param viewModel  The SearchViewModel (provide via ViewModelProvider or hiltViewModel).
 * @param onNavigateBack Called when user taps the back arrow.
 * @param onItemClick Called when user taps a search result item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNavigateBack: () -> Unit,
    onItemClick: (Int) -> Unit
) {
    // ── Collect all state ───────────────────────────────────────────
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isLocationAvailable by viewModel.isLocationAvailable.collectAsStateWithLifecycle()

    // ── Local UI state ──────────────────────────────────────────────
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var showSuggestions by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Auto-focus search field on entry
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // ── Filter bottom sheet ─────────────────────────────────────────
    if (showFilterSheet) {
        FilterBottomSheet(
            sheetState = filterSheetState,
            filterState = filterState,
            categories = viewModel.categories,
            isLocationAvailable = isLocationAvailable,
            onSortChanged = viewModel::setSortOption,
            onCategoryToggle = viewModel::toggleCategory,
            onRatingChanged = viewModel::setMinRating,
            onPriceRangeChanged = viewModel::setPriceRange,
            onAvailabilityChanged = viewModel::setAvailability,
            onDistanceChanged = viewModel::setMaxDistance,
            onClearFilters = viewModel::clearFilters,
            onDismiss = { showFilterSheet = false }
        )
    }

    // ── Main layout ─────────────────────────────────────────────────
    Column(modifier = Modifier.fillMaxSize()) {
        // 1. Search bar
        SearchBar(
            query = query,
            onQueryChanged = { value ->
                viewModel.onQueryChanged(value)
                showSuggestions = true
            },
            onSearch = {
                viewModel.onSearchSubmitted()
                showSuggestions = false
                focusManager.clearFocus()
            },
            onBack = onNavigateBack,
            onFilterClick = { showFilterSheet = true },
            hasActiveFilters = filterState.hasActiveFilters,
            focusRequester = focusRequester
        )

        // 2. Suggestions dropdown (shown when focused and has suggestions)
        SearchSuggestionsDropdown(
            suggestions = suggestions,
            onSuggestionClick = { suggestion ->
                viewModel.onSuggestionSelected(suggestion)
                showSuggestions = false
                focusManager.clearFocus()
            },
            onRemove = viewModel::removeRecentSearch,
            onClearAll = viewModel::clearRecentSearches,
            visible = showSuggestions && query.isBlank()
        )

        // 3. Active filter chips
        val activeFilters = filterState.activeFilterLabels()
        ActiveFilterChips(
            activeFilters = activeFilters,
            onRemoveFilter = viewModel::removeActiveFilter,
            onClearAll = viewModel::clearFilters
        )

        // 4. Content area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when {
                // ── Loading ─────────────────────────────────────────
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // ── Empty query state ───────────────────────────────
                query.isBlank() && !filterState.hasActiveFilters -> {
                    EmptySearchState()
                }

                // ── No results ──────────────────────────────────────
                results.isEmpty() -> {
                    NoResultsState(query)
                }

                // ── Results list ────────────────────────────────────
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Result count header
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${results.size} result${if (results.size != 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Sorted by: ${filterState.sortOption.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // Result items
                        items(
                            items = results,
                            key = { it.id }
                        ) { item ->
                            SearchResultItem(
                                item = item,
                                onClick = { onItemClick(item.id) },
                                modifier = Modifier.animateItem()
                            )
                        }

                        // Bottom spacer for navigation bar
                        item {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

// ── Empty states ────────────────────────────────────────────────────

/**
 * Shown when search bar is empty and no filters are active.
 */
@Composable
private fun EmptySearchState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.TravelExplore,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            )
            Text(
                text = "Discover something new",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Search by name, category, or description\nor use filters to narrow down results",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Shown when the search returns zero results.
 */
@Composable
private fun NoResultsState(query: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                text = "No results found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (query.isNotBlank())
                    "No matches for \"$query\"\nTry a different term or adjust your filters"
                else
                    "No items match your current filters\nTry removing some filters",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}
