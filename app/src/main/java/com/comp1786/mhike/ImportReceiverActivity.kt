package com.comp1786.mhike

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Spot
import com.comp1786.mhike.ui.components.DuplicateHandlingDialog
import com.comp1786.mhike.ui.components.ImportConfirmationDialog
import com.comp1786.mhike.ui.theme.AppTheme
import com.comp1786.mhike.utils.UriParser
import com.comp1786.mhike.ui.screens.import.ImportReceiverViewModel
import com.comp1786.mhike.ui.screens.import.ImportReceiverViewModelFactory

/**
 * Activity to handle deep link imports of Spots and Hikes
 * Opens when user clicks on a shared mhike:// link
 */
class ImportReceiverActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val application = application as MHikeApplication
        val uri = intent.data
        
        if (uri == null) {
            // No URI provided, finish activity
            finish()
            return
        }
        
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ImportReceiverScreen(
                        uri = uri,
                        application = application,
                        onFinish = { finish() }
                    )
                }
            }
        }
    }
    
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Handle new intent if activity is already running
        setIntent(intent)
        recreate()
    }
}

@Composable
fun ImportReceiverScreen(
    uri: Uri,
    application: MHikeApplication,
    onFinish: () -> Unit
) {
    val viewModel: ImportReceiverViewModel = viewModel(
        factory = ImportReceiverViewModelFactory(
            application.spotRepository,
            application.hikeRepository
        )
    )
    
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Parse URI when screen is first displayed
    LaunchedEffect(uri) {
        viewModel.parseUri(uri)
    }
    
    // Handle import completion
    LaunchedEffect(uiState.importCompleted) {
        if (uiState.importCompleted) {
            // Small delay to show success message
            kotlinx.coroutines.delay(1500)
            onFinish()
        }
    }
    
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator()
            }
            uiState.error != null -> {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Import Error",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = uiState.error ?: "Unknown error",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onFinish) {
                        Text("Close")
                    }
                }
            }
            uiState.showDuplicateDialog -> {
                // Show duplicate handling dialog
                val itemName = uiState.spotToImport?.name ?: uiState.hikeToImport?.name ?: "Unknown"
                val itemType = if (uiState.spotToImport != null) "Spot" else "Hike"
                
                DuplicateHandlingDialog(
                    itemName = itemName,
                    itemType = itemType,
                    onReplace = {
                        viewModel.importItem(replaceExisting = true)
                    },
                    onSkip = {
                        onFinish()
                    },
                    onDuplicate = {
                        viewModel.importItem(replaceExisting = false)
                    },
                    onDismiss = {
                        onFinish()
                    }
                )
            }
            uiState.spotToImport != null -> {
                // Show spot import confirmation
                ImportConfirmationDialog(
                    spot = uiState.spotToImport,
                    onConfirm = {
                        viewModel.checkForDuplicates(uiState.spotToImport!!)
                    },
                    onDismiss = {
                        onFinish()
                    }
                )
            }
            uiState.hikeToImport != null -> {
                // Show hike import confirmation
                ImportConfirmationDialog(
                    hike = uiState.hikeToImport,
                    onConfirm = {
                        viewModel.checkForDuplicates(uiState.hikeToImport!!)
                    },
                    onDismiss = {
                        onFinish()
                    }
                )
            }
            uiState.importCompleted -> {
                // Show success message
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Import Successful!",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "The ${if (uiState.importedSpot != null) "spot" else "hike"} has been added to your collection.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            else -> {
                // Invalid or unsupported URI
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Invalid Link",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "This link is not valid or is not supported.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onFinish) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

