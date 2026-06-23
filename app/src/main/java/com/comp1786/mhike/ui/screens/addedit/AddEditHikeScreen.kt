package com.comp1786.mhike.ui.screens.addedit

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.comp1786.mhike.constants.HikeOptions
import com.comp1786.mhike.ui.components.FilterChip
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.ui.components.PrimaryButton
import com.comp1786.mhike.ui.components.SecondaryButton
import com.comp1786.mhike.ui.components.StarRating
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.utils.PhotoUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHikeScreen(
    hikeId: String? = null,
    onNavigateBack: () -> Unit,
    onNavigateToMapPicker: ((Double, Double, String) -> Unit) -> Unit = {},
    viewModel: AddEditHikeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tempPhotoFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoFile != null) {
            viewModel.updatePhotoUri(tempPhotoFile!!.absolutePath)
        }
        viewModel.hidePhotoOptions()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.updatePhotoUri(it.toString())
        }
        viewModel.hidePhotoOptions()
    }

    LaunchedEffect(hikeId) {
        if (hikeId != null) {
            viewModel.loadHike(hikeId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.PaddingM)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                text = if (hikeId == null) "Add New Hike" else "Edit Hike",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = Dimens.SpaceS)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceL))

        Text(
            text = "Hike Type *",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        
        var expanded by remember { mutableStateOf(false) }
        val selectedType = if (uiState.formData.isPlanned) "Planned" else "Completed"
        
        val availableHikeTypes = remember(uiState.isEditMode, uiState.wasOriginallyCompleted) {
            if (uiState.isEditMode && uiState.wasOriginallyCompleted) {
                listOf("Completed")
            } else {
                listOf("Planned", "Completed")
            }
        }
        
        ExposedDropdownMenuBox(
            expanded = expanded && (availableHikeTypes.size > 1 || !uiState.isEditMode),
            onExpandedChange = { 
                if (availableHikeTypes.size > 1 || !uiState.isEditMode) {
                    expanded = it
                }
            }
        ) {
            OutlinedTextField(
                value = selectedType,
                onValueChange = { },
                readOnly = true,
                enabled = availableHikeTypes.size > 1 || !uiState.isEditMode,
                label = { Text("Select Hike Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && (availableHikeTypes.size > 1 || !uiState.isEditMode)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            ExposedDropdownMenu(
                expanded = expanded && (availableHikeTypes.size > 1 || !uiState.isEditMode),
                onDismissRequest = { expanded = false }
            ) {
                availableHikeTypes.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type) },
                        onClick = {
                            viewModel.updateIsPlanned(type == "Planned")
                            expanded = false
                        },
                        enabled = !(uiState.isEditMode && uiState.wasOriginallyCompleted && type == "Planned")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.formData.isPlanned) 
                    MaterialTheme.colorScheme.primaryContainer 
                else 
                    MaterialTheme.colorScheme.tertiaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(Dimens.PaddingM)
            ) {
                Text(
                    text = if (uiState.formData.isPlanned) "Planned Hike" else "Completed Hike",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.formData.isPlanned)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(Dimens.SpaceXS))
                Text(
                    text = if (uiState.formData.isPlanned) 
                        "Plan your future adventure. Set the date, location, and basic details." 
                    else 
                        "Log details from your completed hike. Add weather, trail conditions, and your experience.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.formData.isPlanned)
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else
                        MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        OutlinedTextField(
            value = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(uiState.formData.date),
            onValueChange = { },
            label = { Text("Date *") },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.showDatePicker() },
            readOnly = true,
            isError = uiState.validationErrors.date != null,
            trailingIcon = {
                IconButton(onClick = { viewModel.showDatePicker() }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Select Date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )
        )
        if (uiState.validationErrors.date != null) {
            Text(
                text = uiState.validationErrors.date!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        OutlinedTextField(
            value = uiState.formData.name,
            onValueChange = viewModel::updateName,
            label = { Text("Hike Name *") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.validationErrors.name != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )
        )
        if (uiState.validationErrors.name != null) {
            Text(
                text = uiState.validationErrors.name!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        OutlinedTextField(
            value = uiState.formData.location,
            onValueChange = viewModel::updateLocation,
            label = { Text("Location *") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.validationErrors.location != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )
        )
        if (uiState.validationErrors.location != null) {
            Text(
                text = uiState.validationErrors.location!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        OutlinedTextField(
            value = uiState.formData.lengthKm,
            onValueChange = viewModel::updateLengthKm,
            label = { Text("Length (km) *") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.validationErrors.lengthKm != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )
        )
        if (uiState.validationErrors.lengthKm != null) {
            Text(
                text = uiState.validationErrors.lengthKm!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        Text(
            text = "Difficulty *",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
        ) {
            HikeDifficulty.values().forEach { difficulty ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.updateDifficulty(difficulty) },
                    color = if (uiState.formData.difficulty == difficulty)
                        MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = difficulty.displayName,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = if (uiState.formData.difficulty == difficulty)
                            MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        if (uiState.validationErrors.difficulty != null) {
            Text(
                text = uiState.validationErrors.difficulty!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Parking Available *",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Switch(
                checked = uiState.formData.parking,
                onCheckedChange = viewModel::updateParking
            )
        }
        if (uiState.validationErrors.parking != null) {
            Text(
                text = uiState.validationErrors.parking!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceM))

        OutlinedTextField(
            value = uiState.formData.description,
            onValueChange = viewModel::updateDescription,
            label = { Text("Description (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            )
        )

        if (!uiState.formData.isPlanned) {
            Spacer(modifier = Modifier.height(Dimens.SpaceL))
            
            Text(
                text = "Hike Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            Text(
                text = "Rating",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceS))

            StarRating(
                rating = uiState.formData.rating,
                onRatingChanged = viewModel::updateRating,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            @OptIn(ExperimentalLayoutApi::class)
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXS)) {
                Text(
                    text = "Weather",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                ) {
                    HikeOptions.WeatherOptions.forEach { option ->
                        FilterChip(
                            selected = uiState.formData.weather == option,
                            onClick = { 
                                viewModel.updateWeather(if (uiState.formData.weather == option) "" else option)
                            },
                            label = { Text(option) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            @OptIn(ExperimentalLayoutApi::class)
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXS)) {
                Text(
                    text = "Trail Conditions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                ) {
                    HikeOptions.TrailConditionOptions.forEach { option ->
                        FilterChip(
                            selected = uiState.formData.trailConditions == option,
                            onClick = { 
                                viewModel.updateTrailConditions(if (uiState.formData.trailConditions == option) "" else option)
                            },
                            label = { Text(option) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            @OptIn(ExperimentalLayoutApi::class)
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXS)) {
                Text(
                    text = "Companions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
                ) {
                    HikeOptions.CompanionOptions.forEach { option ->
                        FilterChip(
                            selected = uiState.formData.companions == option,
                            onClick = { 
                                viewModel.updateCompanions(if (uiState.formData.companions == option) "" else option)
                            },
                            label = { Text(option) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            OutlinedTextField(
                value = uiState.formData.elevationGain,
                onValueChange = viewModel::updateElevationGain,
                label = { Text("Elevation Gain (m)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            OutlinedTextField(
                value = uiState.formData.notes,
                onValueChange = viewModel::updateNotes,
                label = { Text("Notes") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                minLines = 4,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceL))

        Text(
            text = "Saved Location (Optional)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))

        if (uiState.formData.destLat != null && uiState.formData.destLng != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.SpaceM),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.formData.attachedSpotName ?: "Saved Location",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${String.format("%.6f", uiState.formData.destLat)}, ${String.format("%.6f", uiState.formData.destLng)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearAttachedSpot() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove Location",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Dimens.SpaceS))
        }

        SecondaryButton(
            text = if (uiState.formData.destLat != null && uiState.formData.destLng != null) "Change Saved Location" else "Attach Saved Spot",
            onClick = { 
                onNavigateToMapPicker { lat, lng, name ->
                    viewModel.setSpotLocation(lat, lng, name)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(Dimens.SpaceL))

        Text(
            text = "Photo (Optional)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(Dimens.SpaceS))

        if (uiState.formData.photoUri != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Box {
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(uiState.formData.photoUri)
                                .build()
                        ),
                        contentDescription = "Hike Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    IconButton(
                        onClick = { viewModel.updatePhotoUri(null) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove Photo",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Dimens.SpaceS))
        }

        SecondaryButton(
            text = if (uiState.formData.photoUri != null) "Change Photo" else "Add Photo",
            onClick = { viewModel.showPhotoOptions() },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(Dimens.SpaceXL))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceM)
        ) {
            SecondaryButton(
                text = "Cancel",
                onClick = onNavigateBack,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = if (hikeId == null) "Add Hike" else "Update Hike",
                onClick = { viewModel.showConfirmation() },
                loading = uiState.isSaving,
                enabled = !uiState.validationErrors.hasErrors,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (uiState.showConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.hideConfirmation() },
            title = {
                Text(text = if (hikeId == null) "Add Hike" else "Update Hike")
            },
            text = {
                Text(text = "Are you sure you want to save this hike?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveHike { success ->
                            if (success) {
                                Toast.makeText(
                                    context,
                                    if (hikeId == null) "Hike added successfully" else "Hike updated successfully",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onNavigateBack()
                            }
                        }
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideConfirmation() }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.showPhotoOptions) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { viewModel.hidePhotoOptions() }
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Dimens.CardCornerRadius),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.PaddingL)
                ) {
                    Text(
                        text = "Select Photo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceM))
                    Text(
                        text = "Choose how you'd like to add a photo",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceL))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(
                            onClick = {
                                try {
                                    tempPhotoFile = PhotoUtils.createImageFile(context)
                                    val photoUri = PhotoUtils.getUriForFile(context, tempPhotoFile!!)
                                    cameraLauncher.launch(photoUri)
                                } catch (e: Exception) {
                                    viewModel.hidePhotoOptions()
                                }
                            }
                        ) {
                            Text("Camera")
                        }
                        TextButton(
                            onClick = {
                                galleryLauncher.launch("image/*")
                            }
                        ) {
                            Text("Gallery")
                        }
                        TextButton(
                            onClick = { viewModel.hidePhotoOptions() }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(uiState.showDatePicker) {
        if (uiState.showDatePicker) {
            val calendar = java.util.Calendar.getInstance().apply {
                time = uiState.formData.date
            }
            val datePickerDialog = android.app.DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val newDate = java.util.Calendar.getInstance().apply {
                        set(year, month, dayOfMonth)
                    }.time
                    viewModel.updateDate(newDate)
                },
                calendar.get(java.util.Calendar.YEAR),
                calendar.get(java.util.Calendar.MONTH),
                calendar.get(java.util.Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.setOnDismissListener {
                viewModel.hideDatePicker()
            }
            datePickerDialog.show()
        }
    }

}
