package com.comp1786.mhike.ui.screens.observation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.comp1786.mhike.ui.components.PrimaryButton
import com.comp1786.mhike.ui.components.SecondaryButton
import com.comp1786.mhike.ui.theme.Dimens
import com.comp1786.mhike.utils.DateUtils
import com.comp1786.mhike.utils.PhotoUtils
import java.io.File
import java.util.*

@Composable
fun AddEditObservationScreen(
    hikeId: String,
    observationId: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddEditObservationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Photo capture state
    var tempPhotoFile by remember { mutableStateOf<File?>(null) }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoFile != null) {
            viewModel.updatePhotoPath(tempPhotoFile!!.absolutePath)
        }
        viewModel.hideImagePicker()
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.updatePhotoPath(it.toString())
        }
        viewModel.hideImagePicker()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.PaddingM)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Bar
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
                text = if (observationId == null) "Add Observation" else "Edit Observation",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = Dimens.SpaceS)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceL))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            // Observation Text Field
            OutlinedTextField(
                value = uiState.formData.text,
                onValueChange = viewModel::updateText,
                label = { Text("Observation *") },
                placeholder = { Text("Describe what you observed (animals, vegetation, weather, trail conditions, etc.)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 8,
                isError = uiState.validationErrors.text != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
            if (uiState.validationErrors.text != null) {
                Text(
                    text = uiState.validationErrors.text!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = Dimens.SpaceM, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceL))

            // Date and Time Section
            Text(
                text = "Time of Observation *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceS))

            OutlinedTextField(
                value = DateUtils.formatDateTimeForDisplay(uiState.formData.timestamp),
                onValueChange = { /* Read-only */ },
                label = { Text("Date & Time") },
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = viewModel::showDateTimePicker) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select date and time",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceM))

            // Current Time Button
            SecondaryButton(
                text = "Use Current Time",
                onClick = { viewModel.updateTimestamp(Date()) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceL))

            // Additional Comments Field
            OutlinedTextField(
                value = uiState.formData.comments,
                onValueChange = viewModel::updateComments,
                label = { Text("Additional Comments (Optional)") },
                placeholder = { Text("Any additional notes or details...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceL))

            // Photo Section
            Text(
                text = "Photo (Optional)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceS))

            // Display selected photo if available
            if (uiState.formData.photoPath != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Box {
                        Image(
                            painter = rememberAsyncImagePainter(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(uiState.formData.photoPath)
                                    .build()
                            ),
                            contentDescription = "Observation Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Remove photo button
                        IconButton(
                            onClick = { viewModel.updatePhotoPath(null) },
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

            // Add/Change Photo Button
            SecondaryButton(
                text = if (uiState.formData.photoPath != null) "Change Photo" else "Add Photo",
                onClick = { viewModel.showImagePicker() },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceXL))

            // Action Buttons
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
                    text = if (observationId == null) "Add Observation" else "Update Observation",
                    onClick = {
                        viewModel.saveObservation {
                            onNavigateBack()
                        }
                    },
                    loading = uiState.isSaving,
                    enabled = !uiState.validationErrors.hasErrors,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Error handling
    if (uiState.error != null) {
        LaunchedEffect(uiState.error) {
            // Show error message - in a real app you might show a snackbar
        }
    }

    // Show photo picker dialog
    if (uiState.showImagePicker) {
        Dialog(
            onDismissRequest = { viewModel.hideImagePicker() }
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
                                    viewModel.hideImagePicker()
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
                            onClick = { viewModel.hideImagePicker() }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}
