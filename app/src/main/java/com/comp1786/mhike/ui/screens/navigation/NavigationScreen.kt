package com.comp1786.mhike.ui.screens.navigation

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationScreen(
    destinationLat: Double,
    destinationLng: Double,
    destinationName: String? = null,
    onNavigateBack: () -> Unit,
    viewModel: NavigationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var mapController by remember { mutableStateOf<IMapController?>(null) }
    var myLocationOverlay by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    var routePolyline by remember { mutableStateOf<Polyline?>(null) }
    var destinationMarker by remember { mutableStateOf<Marker?>(null) }
    
    val destination = GeoPoint(destinationLat, destinationLng)
    
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    
    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasLocationPermission = isGranted
        if (isGranted) {
            viewModel.requestLocationUpdates(context)
        }
    }
    
    // Request permission on first load if not granted
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            viewModel.requestLocationUpdates(context)
            // Wait a bit for location to be available, then load route
            kotlinx.coroutines.delay(1000)
            viewModel.loadRoute(context, destination, destinationName)
        }
    }
    
    // Load route when location permission is granted
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && uiState.route == null && !uiState.isLoadingRoute) {
            viewModel.requestLocationUpdates(context)
            kotlinx.coroutines.delay(1000)
            viewModel.loadRoute(context, destination, destinationName)
        }
    }
    
    // Update route on map when route is loaded
    LaunchedEffect(uiState.route) {
        uiState.route?.let { route ->
            mapView?.let { map ->
                // Remove old route polyline
                routePolyline?.let { map.overlays.remove(it) }
                
                // Create new route polyline
                val polyline = Polyline().apply {
                    setPoints(route.geometry)
                    color = android.graphics.Color.parseColor("#2196F3") // Material Blue
                    width = 12f
                }
                map.overlays.add(polyline)
                routePolyline = polyline
                
                // Fit map to show entire route
                if (route.geometry.isNotEmpty()) {
                    val bounds = org.osmdroid.util.BoundingBox.fromGeoPoints(route.geometry)
                    map.zoomToBoundingBox(bounds, false, 100)
                }
                
                map.invalidate()
            }
        }
    }
    
    // Update destination marker
    LaunchedEffect(Unit) {
        mapView?.let { map ->
            destinationMarker?.let { map.overlays.remove(it) }
            val marker = Marker(map).apply {
                position = destination
                title = destinationName ?: "Destination"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
            destinationMarker = marker
            map.invalidate()
        }
    }
    
    // Update current location on map
    LaunchedEffect(uiState.currentLocation) {
        uiState.currentLocation?.let { location ->
            mapView?.let { map ->
                if (myLocationOverlay == null && hasLocationPermission) {
                    val locationOverlay = MyLocationNewOverlay(
                        GpsMyLocationProvider(context),
                        map
                    )
                    locationOverlay.enableMyLocation()
                    map.overlays.add(locationOverlay)
                    myLocationOverlay = locationOverlay
                }
                
                // Center on current location if route is not loaded
                if (uiState.route == null) {
                    val currentPoint = GeoPoint(location.latitude, location.longitude)
                    mapController?.setCenter(currentPoint)
                    mapController?.zoomTo(15.0)
                }
                
                map.invalidate()
            }
        }
    }
    
    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = { 
                    Column {
                        Text("Navigation")
                        if (uiState.route != null) {
                            Text(
                                text = "${uiState.route!!.distanceText} • ${uiState.route!!.durationText}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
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
                        controller.setZoom(15.0)
                        controller.setCenter(destination)
                    }
                    
                    val controller = map.controller
                    mapController = controller
                    
                    // Add destination marker
                    val marker = Marker(map).apply {
                        position = destination
                        title = destinationName ?: "Destination"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    map.overlays.add(marker)
                    destinationMarker = marker
                    
                    // Initialize location overlay if permission granted
                    if (hasLocationPermission) {
                        val locationOverlay = MyLocationNewOverlay(
                            GpsMyLocationProvider(ctx),
                            map
                        )
                        locationOverlay.enableMyLocation()
                        map.overlays.add(locationOverlay)
                        myLocationOverlay = locationOverlay
                    }
                    
                    mapView = map
                    map
                },
                modifier = Modifier.fillMaxSize()
            )
            
            // Loading indicator
            if (uiState.isLoadingRoute) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    Card {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Loading route...")
                        }
                    }
                }
            }
            
            // Error message
            uiState.error?.let { error ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = error,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            
            // My Location button (if permission granted)
            if (hasLocationPermission) {
                FloatingActionButton(
                    onClick = {
                        uiState.currentLocation?.let { location ->
                            val currentPoint = GeoPoint(location.latitude, location.longitude)
                            mapController?.setCenter(currentPoint)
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
}

