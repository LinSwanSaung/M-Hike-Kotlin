package com.comp1786.mhike.ui.screens.maps

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapPickerScreen(
    onNavigateBack: () -> Unit,
    onSpotSaved: (Double, Double, String) -> Unit,
    viewModel: MapPickerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var mapController by remember { mutableStateOf<IMapController?>(null) }
    var myLocationOverlay by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    var currentMarker by remember { mutableStateOf<Marker?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasLocationPermission = isGranted
        if (isGranted && mapView != null && myLocationOverlay == null) {
            // Initialize location overlay
            val locationOverlay = MyLocationNewOverlay(
                GpsMyLocationProvider(context),
                mapView!!
            )
            locationOverlay.enableMyLocation()
            mapView!!.overlays.add(locationOverlay)
            myLocationOverlay = locationOverlay

            // Center on current location
            locationOverlay.myLocation?.let { location ->
                val startPoint = GeoPoint(location.latitude, location.longitude)
                mapController?.setCenter(startPoint)
                mapController?.zoomTo(15.0)
            }
        }
    }

    // Request permission on first load if not granted
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Handle long-press dialog
    LaunchedEffect(uiState.showSpotDialog) {
        if (uiState.showSpotDialog && uiState.selectedGeoPoint != null) {
            // Add marker at selected location
            currentMarker?.let { mapView?.overlays?.remove(it) }
            val marker = Marker(mapView).apply {
                position = uiState.selectedGeoPoint!!
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapView?.overlays?.add(marker)
            currentMarker = marker

            // Center map on selected point
            mapController?.setCenter(uiState.selectedGeoPoint)
            mapView?.invalidate()
        }
    }

    // Handle snackbar
    LaunchedEffect(uiState.showSnackbar) {
        if (uiState.showSnackbar && !uiState.showSpotDialog) {
            snackbarHostState.showSnackbar(
                message = uiState.snackbarMessage,
                duration = SnackbarDuration.Short
            )
            viewModel.dismissSnackbar()
        }
    }

    // Note: Callback and navigation are now handled in the saveSpot callback
    // This ensures the callback is called after the spot is successfully saved

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SmallTopAppBar(
                title = { Text("Map Picker") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        // Map View
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            AndroidView(
                factory = { ctx ->
                    // Configure osmdroid
                    Configuration.getInstance().load(
                        ctx,
                        ctx.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE)
                    )
                    Configuration.getInstance().userAgentValue = "M-Hike Android App"

                    val map = MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        minZoomLevel = 3.0
                        maxZoomLevel = 20.0
                        controller.setZoom(10.0)
                        controller.setCenter(GeoPoint(-25.0, 133.0)) // Center on Australia
                    }

                    val controller = map.controller
                    mapController = controller

                    // Add long-press overlay
                    val mapEventsReceiver = object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false

                        override fun longPressHelper(p: GeoPoint?): Boolean {
                            p?.let { point ->
                                viewModel.onMapLongPress(point)
                            }
                            return true
                        }
                    }

                    val overlay = MapEventsOverlay(mapEventsReceiver)
                    map.overlays.add(overlay)

                    // Initialize location overlay if permission granted
                    if (hasLocationPermission) {
                        val locationOverlay = MyLocationNewOverlay(
                            GpsMyLocationProvider(ctx),
                            map
                        )
                        locationOverlay.enableMyLocation()
                        map.overlays.add(locationOverlay)
                        myLocationOverlay = locationOverlay

                        // Center on current location
                        locationOverlay.myLocation?.let { location ->
                            val startPoint = GeoPoint(location.latitude, location.longitude)
                            controller.setCenter(startPoint)
                            controller.zoomTo(15.0)
                        }
                    }

                    mapView = map
                    map
                },
                modifier = Modifier.fillMaxSize()
            )

            // My Location button (if permission granted)
            if (hasLocationPermission) {
                FloatingActionButton(
                    onClick = {
                        myLocationOverlay?.myLocation?.let { location ->
                            val startPoint = GeoPoint(location.latitude, location.longitude)
                            mapController?.setCenter(startPoint)
                            mapController?.zoomTo(15.0)
                            mapView?.invalidate()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = "My Location"
                    )
                }
            }
        }
    }

    // Spot Dialog
    if (uiState.showSpotDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSpotDialog() },
            title = { Text("Save Spot") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.spotName,
                        onValueChange = viewModel::updateSpotName,
                        label = { Text("Spot Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoadingReverseGeocode,
                        placeholder = {
                            if (uiState.isLoadingReverseGeocode) {
                                Text("Loading location name...")
                            } else {
                                Text("Enter spot name")
                            }
                        }
                    )

                    OutlinedTextField(
                        value = uiState.spotNote,
                        onValueChange = viewModel::updateSpotNote,
                        label = { Text("Note (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    uiState.selectedGeoPoint?.let { geoPoint ->
                        Text(
                            text = "Location: ${String.format("%.6f",  geoPoint.latitude)}, ${String.format("%.6f", geoPoint.longitude)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { 
                        // Save the spot and pass callback to be called after save completes
                        viewModel.saveSpot { lat, lng, name ->
                            println("M-Hike: MapPickerScreen - Spot saved, calling callback with lat: $lat, lng: $lng, name: $name")
                            // Call the callback to update ViewModel state in previous screen
                            onSpotSaved(lat, lng, name)
                            // Navigate back after callback is called
                            coroutineScope.launch {
                                // Small delay to ensure state update propagates
                                kotlinx.coroutines.delay(100)
                                onNavigateBack()
                            }
                        }
                    },
                    enabled = !uiState.isSaving && uiState.spotName.isNotBlank() && uiState.selectedGeoPoint != null
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text("Save")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSpotDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

