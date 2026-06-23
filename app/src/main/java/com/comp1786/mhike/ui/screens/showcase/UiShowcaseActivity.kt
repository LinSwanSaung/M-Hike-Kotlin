package com.comp1786.mhike.ui.screens.showcase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.ui.components.*
import com.comp1786.mhike.ui.screens.main.HikeFilters
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.ui.theme.AppTheme
import com.comp1786.mhike.utils.DateUtils
import java.util.Date

/**
 * UI Showcase Activity for previewing and testing UI components
 * This activity demonstrates all the reusable components in the M-Hike design system
 */
class UiShowcaseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UiShowcaseScreen()
                }
            }
        }
    }
}

@Composable
fun UiShowcaseScreen() {
    var searchQuery by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(HikeFilters()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.PaddingM),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceL)
    ) {
        item {
            Text(
                text = "M-Hike UI Components Showcase",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Search Bar Section
        item {
            ComponentSection(title = "Search Bar") {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onSearch = { /* Handle search */ },
                    placeholder = "Search hikes..."
                )
            }
        }

        // Buttons Section
        item {
            ComponentSection(title = "Buttons") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
                ) {
                    PrimaryButton(
                        text = "Primary Button",
                        onClick = { }
                    )
                    SecondaryButton(
                        text = "Secondary Button",
                        onClick = { }
                    )
                    PrimaryButton(
                        text = "Loading Button",
                        onClick = { },
                        loading = true
                    )
                    PrimaryButton(
                        text = "Disabled Button",
                        onClick = { },
                        enabled = false
                    )
                }
            }
        }

        // Filter Chips Section
        item {
            ComponentSection(title = "Filter Chips") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                    ) {
                        FilterChip(
                            text = "Easy",
                            selected = true,
                            onSelectionChanged = { }
                        )
                        FilterChip(
                            text = "Medium",
                            selected = false,
                            onSelectionChanged = { }
                        )
                        FilterChip(
                            text = "Hard",
                            selected = false,
                            onSelectionChanged = { }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                    ) {
                        ActiveFilterChip(
                            text = "Location: Mountains",
                            onRemove = { }
                        )
                        ActiveFilterChip(
                            text = "Length: 5-10 km",
                            onRemove = { }
                        )
                    }
                }
            }
        }

        // Range Slider Section
        item {
            ComponentSection(title = "Range Slider") {
                RangeSlider(
                    values = 5f..25f,
                    onValueChange = { },
                    valueRange = 0f..50f,
                    formatValue = { "${it.toInt()} km" }
                )
            }
        }

        // Hike Cards Section
        item {
            ComponentSection(title = "Hike Cards") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
                ) {
                    HikeCard(
                        hike = createSampleHike(
                            name = "Sunset Ridge Trail",
                            location = "Blue Mountains, NSW",
                            difficulty = HikeDifficulty.MEDIUM
                        ),
                        onHikeClick = { }
                    )

                    SkeletonHikeCard()
                }
            }
        }

        // Filter Section
        item {
            ComponentSection(title = "Filter Section") {
                FilterSection(
                    filters = filters,
                    onFiltersChange = { filters = it },
                    onClearFilters = { filters = HikeFilters() }
                )
            }
        }

        // Dialog Section
        item {
            ComponentSection(title = "Confirmation Dialog") {
                PrimaryButton(
                    text = "Show Confirmation Dialog",
                    onClick = { showDialog = true }
                )
            }
        }
    }

    if (showDialog) {
        ConfirmationDialog(
            title = "Delete Hike",
            message = "Are you sure you want to delete this hike? This action cannot be undone.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = { showDialog = false },
            onDismiss = { showDialog = false },
            isDestructive = true
        )
    }
}

@Composable
private fun ComponentSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Dimens.PaddingM)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceM))
            content()
        }
    }
}

private fun createSampleHike(
    name: String,
    location: String,
    difficulty: HikeDifficulty
): Hike {
    return Hike(
        name = name,
        location = location,
        dateIso = DateUtils.formatDateToIso(Date()),
        parking = 1,
        lengthKm = 8.5,
        difficulty = difficulty.displayName,
        description = "A sample hike for showcase purposes"
    )
}
