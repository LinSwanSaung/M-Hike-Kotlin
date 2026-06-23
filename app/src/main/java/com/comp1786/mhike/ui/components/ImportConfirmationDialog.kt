package com.comp1786.mhike.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Spot
import com.comp1786.mhike.ui.theme.Dimens

/**
 * Dialog for confirming import of a shared Spot or Hike
 */
@Composable
fun ImportConfirmationDialog(
    spot: Spot? = null,
    hike: Hike? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import ${if (spot != null) "Spot" else "Hike"}?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
            ) {
                if (spot != null) {
                    Text(
                        text = "Name: ${spot.name}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Location: ${String.format("%.6f", spot.lat)}, ${String.format("%.6f", spot.lng)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    spot.note?.takeIf { it.isNotBlank() }?.let { note ->
                        Text(
                            text = "Note: $note",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (hike != null) {
                    Text(
                        text = "Name: ${hike.name}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Location: ${hike.location}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Date: ${hike.dateIso}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Length: ${hike.lengthKm} km",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Difficulty: ${hike.difficulty}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    hike.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Text(
                            text = "Description: $desc",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3
                        )
                    }
                    if (hike.destLat != null && hike.destLng != null) {
                        Text(
                            text = "Destination: ${String.format("%.6f", hike.destLat)}, ${String.format("%.6f", hike.destLng)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = modifier
    )
}

/**
 * Dialog for handling duplicate entries when importing
 */
@Composable
fun DuplicateHandlingDialog(
    itemName: String,
    itemType: String, // "Spot" or "Hike"
    onReplace: () -> Unit,
    onSkip: () -> Unit,
    onDuplicate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Duplicate $itemType Found",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
            ) {
                Text(
                    text = "A $itemType with similar details already exists:",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = itemName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(Dimens.SpaceM))
                Text(
                    text = "How would you like to proceed?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceS)
            ) {
                TextButton(
                    onClick = onReplace,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Replace Existing")
                }
                TextButton(
                    onClick = onDuplicate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import as Duplicate")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        },
        modifier = modifier
    )
}

