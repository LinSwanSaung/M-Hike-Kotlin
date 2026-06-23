package com.comp1786.mhike.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.ui.screens.main.HikeFilters
import com.comp1786.mhike.ui.theme.Dimens

@Composable
fun FilterSection(
    filters: HikeFilters,
    onFiltersChange: (HikeFilters) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.CardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Dimens.PaddingM)
        ) {
            // Filter header with expand/collapse
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filters",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )

                    if (filters.activeFilterCount > 0) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceS))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = filters.activeFilterCount.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row {
                    if (filters.hasActiveFilters) {
                        TextButton(
                            onClick = onClearFilters
                        ) {
                            Text(
                                text = "Clear",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { isExpanded = !isExpanded }
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse filters" else "Expand filters",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Active filters chips (always visible when present)
            if (filters.hasActiveFilters) {
                Spacer(modifier = Modifier.height(Dimens.SpaceS))
                ActiveFiltersRow(
                    filters = filters,
                    onFiltersChange = onFiltersChange
                )
            }

            // Expandable filter controls
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    // Location filter
                    OutlinedTextField(
                        value = filters.locationQuery,
                        onValueChange = { value ->
                            onFiltersChange(filters.copy(locationQuery = value))
                        },
                        label = { Text("Location") },
                        placeholder = { Text("Filter by location...") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    // Difficulty filter
                    Text(
                        text = "Difficulty",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpaceS))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                    ) {
                        HikeDifficulty.values().forEach { difficulty ->
                            FilterChip(
                                text = difficulty.displayName,
                                selected = filters.selectedDifficulties.contains(difficulty.displayName),
                                onSelectionChanged = { selected ->
                                    val newDifficulties = if (selected) {
                                        filters.selectedDifficulties + difficulty.displayName
                                    } else {
                                        filters.selectedDifficulties - difficulty.displayName
                                    }
                                    onFiltersChange(filters.copy(selectedDifficulties = newDifficulties))
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    // Length range filter
                    Text(
                        text = "Length Range (km)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpaceS))

                    RangeSlider(
                        values = (filters.minLength ?: 0.0).toFloat()..(filters.maxLength ?: 50.0).toFloat(),
                        onValueChange = { range ->
                            onFiltersChange(
                                filters.copy(
                                    minLength = if (range.start > 0f) range.start.toDouble() else null,
                                    maxLength = if (range.endInclusive < 50f) range.endInclusive.toDouble() else null
                                )
                            )
                        },
                        valueRange = 0f..50f,
                        formatValue = { "${it.toInt()} km" },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    // Parking filter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parking Available",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                        ) {
                            FilterChip(
                                text = "Yes",
                                selected = filters.parkingRequired == true,
                                onSelectionChanged = { selected ->
                                    onFiltersChange(
                                        filters.copy(
                                            parkingRequired = if (selected) true else null
                                        )
                                    )
                                }
                            )
                            FilterChip(
                                text = "No",
                                selected = filters.parkingRequired == false,
                                onSelectionChanged = { selected ->
                                    onFiltersChange(
                                        filters.copy(
                                            parkingRequired = if (selected) false else null
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveFiltersRow(
    filters: HikeFilters,
    onFiltersChange: (HikeFilters) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        val activeFilters = mutableListOf<@Composable () -> Unit>()

        // Location filter chip
        if (filters.locationQuery.isNotEmpty()) {
            activeFilters.add {
                ActiveFilterChip(
                    text = "Location: ${filters.locationQuery}",
                    onRemove = { onFiltersChange(filters.copy(locationQuery = "")) }
                )
            }
        }

        // Difficulty filter chips
        filters.selectedDifficulties.forEach { difficulty ->
            activeFilters.add {
                ActiveFilterChip(
                    text = difficulty,
                    onRemove = {
                        onFiltersChange(
                            filters.copy(
                                selectedDifficulties = filters.selectedDifficulties - difficulty
                            )
                        )
                    }
                )
            }
        }

        // Length range filter chip
        if (filters.minLength != null || filters.maxLength != null) {
            val lengthText = when {
                filters.minLength != null && filters.maxLength != null -> {
                    val minFormatted = String.format("%.1f", filters.minLength)
                    val maxFormatted = String.format("%.1f", filters.maxLength)
                    "$minFormatted km to $maxFormatted km"
                }
                filters.minLength != null -> {
                    val minFormatted = String.format("%.1f", filters.minLength)
                    "$minFormatted km+"
                }
                filters.maxLength != null -> {
                    val maxFormatted = String.format("%.1f", filters.maxLength)
                    "≤$maxFormatted km"
                }
                else -> ""
            }
            activeFilters.add {
                ActiveFilterChip(
                    text = lengthText,
                    onRemove = {
                        onFiltersChange(filters.copy(minLength = null, maxLength = null))
                    }
                )
            }
        }

        // Parking filter chip
        if (filters.parkingRequired != null) {
            activeFilters.add {
                ActiveFilterChip(
                    text = "Parking: ${if (filters.parkingRequired == true) "Yes" else "No"}",
                    onRemove = { onFiltersChange(filters.copy(parkingRequired = null)) }
                )
            }
        }

        // Display chips in a flow layout
        if (activeFilters.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                modifier = Modifier.fillMaxWidth()
            ) {
                activeFilters.take(3).forEach { chip -> chip() }
            }

            if (activeFilters.size > 3) {
                Spacer(modifier = Modifier.height(Dimens.SpaceS))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    activeFilters.drop(3).forEach { chip -> chip() }
                }
            }
        }
    }
}
