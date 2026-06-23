@file:OptIn(ExperimentalFoundationApi::class)

package com.comp1786.mhike.ui.screens.main

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comp1786.mhike.R
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.ui.components.*
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.utils.DateUtils
import com.comp1786.mhike.utils.ThemePreferences
import java.util.Calendar

private enum class HomeTab {
    PLANNED, COMPLETED
}

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToAddHike: () -> Unit,
    onNavigateToHikeDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var showClearDatabaseDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(HomeTab.PLANNED) }
    
    var currentThemeMode by remember { mutableStateOf(ThemePreferences.getThemeMode(context)) }
    
    LaunchedEffect(showThemeDialog) {
        if (showThemeDialog) {
            currentThemeMode = ThemePreferences.getThemeMode(context)
        }
    }

    val safeHikes = uiState.hikes ?: emptyList()
    val safeSearchQuery = searchQuery ?: ""

    val tabFilteredHikes = remember(safeHikes, activeTab) {
        val todayStart = startOfTodayMillis()
        val filtered = safeHikes.filter { hike ->
            val isCompleted = hike.isCompleted(todayStart)
            when (activeTab) {
                HomeTab.PLANNED -> !isCompleted
                HomeTab.COMPLETED -> isCompleted
            }
        }
        filtered.sortedByDescending { hike ->
            val date = DateUtils.parseIsoDate(hike.dateIso)?.time ?: 0L
            val endTime = if (!hike.endTimeIso.isNullOrBlank()) {
                DateUtils.parseIsoDateTime(hike.endTimeIso)?.time ?: 0L
            } else {
                0L
            }
            maxOf(date, endTime)
        }
    }

    val currentTabLabel = if (activeTab == HomeTab.PLANNED) "Planned" else "Completed"

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val isTablet = screenWidth >= 600.dp

    val scrollState = rememberScrollState()
    
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = Dimens.PaddingM)
        ) {
            Spacer(modifier = Modifier.height(Dimens.SpaceL))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchBar(
                    query = safeSearchQuery,
                    onQueryChange = { query ->
                        try {
                            viewModel.updateSearchQuery(query ?: "")
                        } catch (e: Exception) {
                        }
                    },
                    onSearch = { },
                    onFocus = {
                        try {
                            viewModel.showFilters()
                        } catch (e: Exception) {
                        }
                    },
                    placeholder = "Search hikes by name...",
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showThemeDialog = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = when (currentThemeMode) {
                            ThemePreferences.ThemeMode.DARK -> Icons.Default.LightMode
                            else -> Icons.Default.DarkMode
                        },
                        contentDescription = "Toggle theme",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (tabFilteredHikes.isEmpty() && !uiState.isLoading) {
                        "No $currentTabLabel hikes"
                    } else {
                        "${tabFilteredHikes.size} $currentTabLabel hike${if (tabFilteredHikes.size != 1) "s" else ""}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (safeHikes.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearDatabaseDialog = true }
                        ) {
                            Text(
                                text = "Clear All",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
            ) {
                TabButton(
                    label = "Planned",
                    selected = activeTab == HomeTab.PLANNED,
                    modifier = Modifier.weight(1f)
                ) {
                    activeTab = HomeTab.PLANNED
                }
                TabButton(
                    label = "Completed",
                    selected = activeTab == HomeTab.COMPLETED,
                    modifier = Modifier.weight(1f)
                ) {
                    activeTab = HomeTab.COMPLETED
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            AnimatedVisibility(
                visible = uiState.showFilters || uiState.isSearchActive,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                try {
                                    viewModel.hideFilters()
                                } catch (e: Exception) {
                                }
                            }
                        ) {
                            Text(
                                text = "Close Filters",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilterSection(
                        filters = uiState.filters,
                        onFiltersChange = { filters ->
                            try {
                                viewModel.updateFilters(filters)
                            } catch (e: Exception) {
                            }
                        },
                        onClearFilters = {
                            try {
                                viewModel.clearAllFilters()
                            } catch (e: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(Dimens.SpaceM))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (tabFilteredHikes.isEmpty() && !uiState.isLoading) {
                                "No $currentTabLabel hikes"
                            } else {
                                "${tabFilteredHikes.size} $currentTabLabel hike${if (tabFilteredHikes.size != 1) "s" else ""}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )

                        if (safeHikes.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearDatabaseDialog = true }
                            ) {
                                Text(
                                    text = "Clear All",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                }
            }

            if (uiState.isSearchActive && !uiState.showFilters) {
                Spacer(modifier = Modifier.height(Dimens.SpaceM))

                Text(
                    text = "${tabFilteredHikes.size} $currentTabLabel hike${if (tabFilteredHikes.size != 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = Dimens.PaddingS)
                )

                Spacer(modifier = Modifier.height(Dimens.SpaceM))
            } else if (!uiState.isSearchActive && !uiState.showFilters) {
                Spacer(modifier = Modifier.height(Dimens.SpaceM))
            }

            when {
                uiState.isLoading -> {
                    LoadingContentScrollable(isTablet = isTablet)
                }
                uiState.error != null -> {
                    ErrorContent(
                        error = uiState.error ?: "Unknown error",
                        onRetry = {
                            try {
                                viewModel.clearError()
                            } catch (e: Exception) {
                            }
                        },
                        onDismiss = {
                            try {
                                viewModel.clearError()
                            } catch (e: Exception) {
                            }
                        }
                    )
                }
                tabFilteredHikes.isNotEmpty() -> {
                    HikeGridScrollable(
                        hikes = tabFilteredHikes,
                        spotNames = uiState.spotNames,
                        isTablet = isTablet,
                        onHikeClick = { hike ->
                            try {
                                onNavigateToHikeDetail(hike.id)
                            } catch (e: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                safeHikes.isNotEmpty() -> {
                    EmptyTabContent(
                        tab = activeTab,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    InitialContent(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                try {
                    onNavigateToAddHike()
                } catch (e: Exception) {
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Dimens.PaddingM),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add new hike"
            )
        }
    }

    if (showClearDatabaseDialog) {
        ConfirmationDialog(
            title = "Clear All Hikes",
            message = "Are you sure you want to delete all hikes and observations? This action cannot be undone.",
            confirmText = "Delete All",
            dismissText = "Cancel",
            onConfirm = {
                try {
                    viewModel.clearDatabase()
                    showClearDatabaseDialog = false
                } catch (e: Exception) {
                    showClearDatabaseDialog = false
                }
            },
            onDismiss = { showClearDatabaseDialog = false },
            isDestructive = true
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(context.getString(R.string.theme_dialog_title)) },
            text = {
                Column {
                    ThemePreferences.ThemeMode.values().forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentThemeMode == mode,
                                onClick = {
                                    ThemePreferences.setThemeMode(context, mode)
                                    currentThemeMode = mode
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (mode) {
                                    ThemePreferences.ThemeMode.LIGHT -> context.getString(R.string.theme_light)
                                    ThemePreferences.ThemeMode.DARK -> context.getString(R.string.theme_dark)
                                    ThemePreferences.ThemeMode.SYSTEM -> context.getString(R.string.theme_system)
                                },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(context.getString(R.string.close))
                }
            }
        )
    }
}

@Composable
private fun TabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = if (selected) {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    } else {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    }

    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Button(
        onClick = onClick,
        modifier = modifier,
        colors = colors,
        border = border
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun InitialContent(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🥾",
            style = MaterialTheme.typography.displayLarge
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceL))
        Text(
            text = "Welcome to M-Hike",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        Text(
            text = "Search for hikes or add your first adventure",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LoadingContent(
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    if (isTablet) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(Dimens.GridColumnMinWidth),
            verticalItemSpacing = Dimens.SpaceM,
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
            modifier = modifier
        ) {
            items(6) {
                SkeletonHikeCard()
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
            modifier = modifier
        ) {
            items(6) {
                SkeletonHikeCard()
            }
        }
    }
}

@Composable
private fun LoadingContentScrollable(
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    if (isTablet) {
        val rows = remember {
            (0..5).chunked(2)
        }
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            rows.forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
                ) {
                    rowIndices.forEach {
                        Box(modifier = Modifier.weight(1f)) {
                            SkeletonHikeCard()
                        }
                    }
                    if (rowIndices.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            repeat(6) {
                SkeletonHikeCard()
            }
        }
    }
}

@Composable
private fun EmptyContent(
    hasFilters: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🔍",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceL))
        Text(
            text = if (hasFilters) "No hikes match your criteria" else "No hikes found",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        Text(
            text = if (hasFilters) "Try adjusting your filters or search terms" else "Add your first hike to get started",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (hasFilters) {
            Spacer(modifier = Modifier.height(Dimens.SpaceL))
            SecondaryButton(
                text = "Clear Filters",
                onClick = onClearFilters,
                modifier = Modifier.width(160.dp)
            )
        }
    }
}

@Composable
private fun EmptyTabContent(
    tab: HomeTab,
    modifier: Modifier = Modifier
) {
    val (title, subtitle, icon) = when (tab) {
        HomeTab.PLANNED -> Triple(
            "Plan your next adventure",
            "Add a hike to start planning and tracking",
            "🗺️"
        )
        HomeTab.COMPLETED -> Triple(
            "No completed hikes yet",
            "Finish a hike and log details to see it here",
            "✅"
        )
    }

    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceL))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ErrorContent(
    error: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "⚠️",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceL))
        Text(
            text = "Something went wrong",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        Text(
            text = error,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceL))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            SecondaryButton(
                text = "Dismiss",
                onClick = onDismiss,
                modifier = Modifier.width(100.dp)
            )
            PrimaryButton(
                text = "Retry",
                onClick = onRetry,
                modifier = Modifier.width(100.dp)
            )
        }
    }
}

@Composable
private fun HikeGrid(
    hikes: List<Hike>,
    spotNames: Map<String, String>,
    isTablet: Boolean,
    onHikeClick: (Hike) -> Unit,
    modifier: Modifier = Modifier
) {
    if (isTablet) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(Dimens.GridColumnMinWidth),
            verticalItemSpacing = Dimens.SpaceM,
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
            modifier = modifier
        ) {
            items(hikes, key = { it.id }) { hike ->
                HikeCard(
                    hike = hike,
                    spotName = spotNames[hike.id],
                    onHikeClick = onHikeClick,
                    modifier = Modifier.animateItemPlacement()
                )
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM),
            modifier = modifier
        ) {
            items(hikes, key = { it.id }) { hike ->
                HikeCard(
                    hike = hike,
                    spotName = spotNames[hike.id],
                    onHikeClick = onHikeClick,
                    modifier = Modifier.animateItemPlacement()
                )
            }
        }
    }
}

@Composable
private fun HikeGridScrollable(
    hikes: List<Hike>,
    spotNames: Map<String, String>,
    isTablet: Boolean,
    onHikeClick: (Hike) -> Unit,
    modifier: Modifier = Modifier
) {
    if (isTablet) {
        val rows = remember(hikes) {
            hikes.chunked(2)
        }
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            rows.forEach { rowHikes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
                ) {
                    rowHikes.forEach { hike ->
                        Box(modifier = Modifier.weight(1f)) {
                            HikeCard(
                                hike = hike,
                                spotName = spotNames[hike.id],
                                onHikeClick = onHikeClick
                            )
                        }
                    }
                    if (rowHikes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            hikes.forEach { hike ->
                HikeCard(
                    hike = hike,
                    spotName = spotNames[hike.id],
                    onHikeClick = onHikeClick
                )
            }
        }
    }
}

private fun startOfTodayMillis(): Long {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

private fun Hike.isCompleted(referenceStartOfToday: Long): Boolean {
    if (!endTimeIso.isNullOrBlank()) return true
    val hikeDate = DateUtils.parseIsoDate(dateIso)?.time ?: referenceStartOfToday
    return hikeDate < referenceStartOfToday
}
