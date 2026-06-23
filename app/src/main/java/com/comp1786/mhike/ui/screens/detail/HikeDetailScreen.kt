package com.comp1786.mhike.ui.screens.detail

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Observation
import com.comp1786.mhike.ui.components.DisplayStarRating
import com.comp1786.mhike.ui.components.HikeCard
import com.comp1786.mhike.ui.components.ObservationCard
import com.comp1786.mhike.ui.components.PrimaryButton
import com.comp1786.mhike.ui.components.SecondaryButton
import com.comp1786.mhike.ui.components.StarRating
import com.comp1786.mhike.ui.navigation.Screen
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.utils.NavigationUtils
import com.comp1786.mhike.utils.DateUtils
import com.comp1786.mhike.constants.HikeOptions
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HikeDetailScreen(
    hikeId: String,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit,
    onNavigateToAddObservation: (String) -> Unit,
    onNavigateToEditObservation: (String, String) -> Unit,
    onNavigateToNavigation: (Double, Double, String?) -> Unit = { _, _, _ -> },
    viewModel: HikeDetailViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hike = uiState.hike

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startTracking()
        } else {
            Toast.makeText(
                context,
                "Location permission is required to track hikes",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    var weather by remember { mutableStateOf("") }
    var trailConditions by remember { mutableStateOf("") }
    var companions by remember { mutableStateOf("") }
    var elevationGain by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var distanceInput by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(0f) }

    LaunchedEffect(uiState.showManualPrompt, hike) {
        if (uiState.showManualPrompt) {
            weather = hike?.weather.orEmpty()
            trailConditions = hike?.trailConditions.orEmpty()
            companions = hike?.companions.orEmpty()
            elevationGain = hike?.elevationGain?.toString().orEmpty()
            notes = hike?.notes.orEmpty()
            val distanceValue = hike?.trackedDistance ?: uiState.trackedDistanceKm
            distanceInput = if (distanceValue > 0) {
                String.format(Locale.getDefault(), "%.2f", distanceValue)
            } else {
                ""
            }
            rating = hike?.rating ?: 0f
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.PaddingM),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Hike Details",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = Dimens.SpaceS)
                )
            }

            if (hike != null) {
                Row {
                    IconButton(onClick = {
                        val shareLink = viewModel.getShareLink()
                        if (shareLink != null) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareLink)
                                putExtra(Intent.EXTRA_SUBJECT, "Shared Hike: ${hike.name}")
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Hike"))
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Hike",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onNavigateToEdit(hikeId) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Hike",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.showDeleteConfirmation() }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Hike",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            uiState.error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Dimens.PaddingM),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "⚠️",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceM))
                    Text(
                        text = uiState.error!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceL))
                    PrimaryButton(
                        text = "Dismiss",
                        onClick = viewModel::clearError
                    )
                }
            }
            hike != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Dimens.PaddingM)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(Dimens.SpaceM))

                        val status = remember(hike.startTimeIso, hike.endTimeIso, hike.dateIso) {
                            determineDetailStatus(hike)
                        }
                        val statusMeta = remember(status) { detailStatusMeta(status) }
                        val distanceText = formatDistance(uiState.trackedDistanceKm)
                        val durationText = formatDuration(uiState.trackedDurationSeconds)
                        val isPastHike = isDateInPast(hike.dateIso)

                        HikeCard(
                            hike = hike,
                            onHikeClick = { /* No action needed in detail view */ }
                        )

                        Spacer(modifier = Modifier.height(Dimens.SpaceM))

                        StatusSummaryCard(
                            status = status,
                            statusMeta = statusMeta,
                            distanceText = distanceText,
                            durationText = durationText,
                            isTracking = uiState.isTracking,
                            hike = hike
                        )

                        Spacer(modifier = Modifier.height(Dimens.SpaceM))

                        when (status) {
                            DetailHikeStatus.PLANNED -> {
                                PrimaryButton(
                                    text = "Start Hike",
                                    onClick = {
                                        if (hasLocationPermission) {
                                            viewModel.startTracking()
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (isPastHike) {
                                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                                    SecondaryButton(
                                        text = "Add Manual Details",
                                        onClick = { viewModel.showManualPrompt() },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            DetailHikeStatus.ACTIVE -> {
                                PrimaryButton(
                                    text = "Finish Hike",
                                    onClick = { viewModel.finishTracking() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            DetailHikeStatus.COMPLETED -> {
                                SecondaryButton(
                                    text = "Add Details",
                                    onClick = { viewModel.showManualPrompt() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(Dimens.SpaceL))

                        if (hike.destLat != null && hike.destLng != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.PaddingM)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = "Location",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(Dimens.SpaceS))
                                            Text(
                                                text = "Saved Location",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        
                                        IconButton(
                                            onClick = {
                                                onNavigateToNavigation(
                                                    hike.destLat!!,
                                                    hike.destLng!!,
                                                    uiState.spotName ?: hike.name
                                                )
                                            },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Directions,
                                                contentDescription = "Navigate",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                                    if (!uiState.spotName.isNullOrBlank()) {
                                        Text(
                                            text = uiState.spotName!!,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                                        Text(
                                            text = "${String.format("%.6f", hike.destLat)}, ${String.format("%.6f", hike.destLng)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = "${String.format("%.6f", hike.destLat)}, ${String.format("%.6f", hike.destLng)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(Dimens.SpaceL))
                        }

                        if (!hike.description.isNullOrBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.PaddingM)
                                ) {
                                    Text(
                                        text = "Description",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                                    Text(
                                        text = hike.description!!,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(Dimens.SpaceL))
                        }

                        if (status == DetailHikeStatus.COMPLETED && hike.rating > 0) {
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.PaddingM)
                                ) {
                                    Text(
                                        text = "Rating",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                                    DisplayStarRating(
                                        rating = hike.rating,
                                        starSize = 24.dp,
                                        showRatingText = true
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(Dimens.SpaceL))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Observations (${uiState.observations.size})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            FloatingActionButton(
                                onClick = { onNavigateToAddObservation(hikeId) },
                                modifier = Modifier.size(40.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add observation",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(Dimens.SpaceM))
                    }

                    if (uiState.observations.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(Dimens.PaddingL),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "📝",
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.SpaceM))
                                    Text(
                                        text = "No observations yet",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.SpaceS))
                                    Text(
                                        text = "Record your observations during the hike - wildlife sightings, weather conditions, trail notes, and more!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(Dimens.SpaceL))
                                    PrimaryButton(
                                        text = "Add First Observation",
                                        onClick = { onNavigateToAddObservation(hikeId) }
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.observations,
                            key = { it.id }
                        ) { observation ->
                            ObservationCard(
                                observation = observation,
                                onEditClick = { obs ->
                                    onNavigateToEditObservation(hikeId, obs.id)
                                },
                                onDeleteClick = { obs ->
                                    viewModel.deleteObservation(obs)
                                }
                            )
                            Spacer(modifier = Modifier.height(Dimens.SpaceM))
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(Dimens.SpaceXL))
                    }
                }
            }
        }

        if (uiState.showManualPrompt) {
            ManualEntryDialog(
                weather = weather,
                onWeatherSelected = { selection -> weather = if (weather == selection) "" else selection },
                trailConditions = trailConditions,
                onTrailSelected = { selection -> trailConditions = if (trailConditions == selection) "" else selection },
                companions = companions,
                onCompanionsSelected = { selection -> companions = if (companions == selection) "" else selection },
                elevationGain = elevationGain,
                onElevationChange = { elevationGain = it },
                notes = notes,
                onNotesChange = { notes = it },
                distance = distanceInput,
                onDistanceChange = { distanceInput = it },
                rating = rating,
                onRatingChange = { rating = it },
                saving = uiState.isSavingManualDetails,
                onSave = {
                    val ratingValue = rating.takeIf { it > 0f }
                    viewModel.saveManualDetails(
                        weather = weather,
                        trailConditions = trailConditions,
                        companions = companions,
                        elevationGain = elevationGain.toDoubleOrNull(),
                        notes = notes,
                        rating = ratingValue,
                        distanceKm = distanceInput.toDoubleOrNull()
                    )
                },
                onSkip = {
                    if (!uiState.isSavingManualDetails) {
                        viewModel.dismissManualPrompt()
                    }
                }
            )
        }

        if (uiState.showingDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { viewModel.hideDeleteConfirmation() },
                title = { Text("Delete Hike") },
                text = { Text("Are you sure you want to delete this hike? This action cannot be undone.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteHike(hikeId)
                            onNavigateBack()
                        }
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.hideDeleteConfirmation() }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun StatusSummaryCard(
    status: DetailHikeStatus,
    statusMeta: DetailStatusMeta,
    distanceText: String,
    durationText: String,
    isTracking: Boolean,
    hike: Hike
) {
    val (containerColor, contentColor) = when (status) {
        DetailHikeStatus.ACTIVE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        DetailHikeStatus.COMPLETED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        DetailHikeStatus.PLANNED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.PaddingM),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
        ) {
            Text(
                text = statusMeta.label,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = statusMeta.description + if (isTracking && statusMeta.label == "Active") " • Tracking in progress" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceS))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Distance",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Duration",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            
            if (status == DetailHikeStatus.COMPLETED) {
                Spacer(modifier = Modifier.height(Dimens.SpaceM))
                Divider(color = contentColor.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(Dimens.SpaceM))
                
                if (!hike.weather.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "Weather: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = hike.weather,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor
                        )
                    }
                }
                
                if (!hike.trailConditions.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "Trail Conditions: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = hike.trailConditions,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor
                        )
                    }
                }
                
                if (!hike.companions.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "Companions: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = hike.companions,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor
                        )
                    }
                }
                
                if (hike.elevationGain != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "Elevation Gain: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${hike.elevationGain} m",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor
                        )
                    }
                }
                
                if (!hike.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                    Column {
                        Text(
                            text = "Notes:",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                        Text(
                            text = hike.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualEntryDialog(
    weather: String,
    onWeatherSelected: (String) -> Unit,
    trailConditions: String,
    onTrailSelected: (String) -> Unit,
    companions: String,
    onCompanionsSelected: (String) -> Unit,
    elevationGain: String,
    onElevationChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    distance: String,
    onDistanceChange: (String) -> Unit,
    rating: Float,
    onRatingChange: (Float) -> Unit,
    saving: Boolean,
    onSave: () -> Unit,
    onSkip: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!saving) onSkip() }
    ) {
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.PaddingM),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Log Hike Details",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Capture the conditions while it’s still fresh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { if (!saving) onSkip() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close"
                        )
                    }
                }

                ManualChipGroup(
                    title = "Weather",
                    options = HikeOptions.WeatherOptions,
                    selected = weather,
                    onSelected = onWeatherSelected
                )

                ManualChipGroup(
                    title = "Trail Conditions",
                    options = HikeOptions.TrailConditionOptions,
                    selected = trailConditions,
                    onSelected = onTrailSelected
                )

                ManualChipGroup(
                    title = "Companions",
                    options = HikeOptions.CompanionOptions,
                    selected = companions,
                    onSelected = onCompanionsSelected
                )

                OutlinedTextField(
                    value = elevationGain,
                    onValueChange = onElevationChange,
                    label = { Text("Elevation Gain (m)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = distance,
                    onValueChange = onDistanceChange,
                    label = { Text("Distance Travelled (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text("Notes") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )

                Column {
                    Text(
                        text = "Rating",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                    StarRating(
                        rating = rating,
                        onRatingChanged = onRatingChange,
                        starSize = 32.dp,
                        showRatingText = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                ) {
                    SecondaryButton(
                        text = "Skip",
                        onClick = onSkip,
                        modifier = Modifier.weight(1f),
                        enabled = !saving
                    )
                    PrimaryButton(
                        text = if (saving) "Saving..." else "Save",
                        onClick = onSave,
                        modifier = Modifier.weight(1f),
                        enabled = !saving
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualChipGroup(
    title: String,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXS)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelected(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}

enum class DetailHikeStatus {
    PLANNED, ACTIVE, COMPLETED
}

data class DetailStatusMeta(
    val label: String,
    val description: String
)

fun determineDetailStatus(hike: Hike): DetailHikeStatus {
    val isActive = !hike.startTimeIso.isNullOrBlank() && hike.endTimeIso.isNullOrBlank()
    if (isActive) return DetailHikeStatus.ACTIVE
    val hasEnded = !hike.endTimeIso.isNullOrBlank()
    return if (hasEnded || isDateInPast(hike.dateIso)) DetailHikeStatus.COMPLETED else DetailHikeStatus.PLANNED
}

fun detailStatusMeta(status: DetailHikeStatus): DetailStatusMeta {
    return when (status) {
        DetailHikeStatus.ACTIVE -> DetailStatusMeta(
            label = "Active",
            description = "Tracking distance and time in real-time."
        )
        DetailHikeStatus.COMPLETED -> DetailStatusMeta(
            label = "Completed",
            description = "Great work! Add reflections while they're fresh."
        )
        DetailHikeStatus.PLANNED -> DetailStatusMeta(
            label = "Planned",
            description = "Ready to start whenever you arrive at the trailhead."
        )
    }
}

fun formatDistance(distanceKm: Double): String {
    return if (distanceKm > 0) {
        String.format(Locale.getDefault(), "%.2f km", distanceKm)
    } else {
        "0.00 km"
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "00:00"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
    }
}

fun isDateInPast(dateIso: String): Boolean {
    val hikeDate = DateUtils.parseIsoDate(dateIso) ?: return false
    val today = Date()
    val calendar = Calendar.getInstance().apply {
        time = today
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return hikeDate.before(calendar.time)
}
