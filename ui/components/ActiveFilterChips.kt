 package com.example.searchfeature.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.searchfeature.data.model.ActiveFilter



/**
 * Horizontally scrollable row of active filter chips displayed above results.
 * Each chip shows the filter label and can be dismissed individually.
 * A "Clear all" chip appears at the end when multiple filters are active.
 *
 * @param activeFilters  List of currently active filters.
 * @param onRemoveFilter Called when user dismisses a single filter chip.
 * @param onClearAll     Called when user taps "Clear all".
 */
@Composable
fun ActiveFilterChips(
    activeFilters: List<ActiveFilter>,
    onRemoveFilter: (ActiveFilter) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeFilters.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        activeFilters.forEach { filter ->
            val containerColor by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.secondaryContainer,
                label = "chipColor"
            )

            InputChip(
                selected = true,
                onClick = { onRemoveFilter(filter) },
                label = {
                    Text(
                        text = filter.displayText,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                trailingIcon = {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove filter",
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = containerColor,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }

        // "Clear all" chip when 2+ filters are active
        if (activeFilters.size >= 2) {
            AssistChip(
                onClick = onClearAll,
                label = {
                    Text(
                        "Clear all",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                },
                border = AssistChipDefaults.assistChipBorder(
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    enabled = true
                )
            )
        }
    }
}
