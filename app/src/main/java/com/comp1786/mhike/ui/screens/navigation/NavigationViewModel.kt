package com.comp1786.mhike.ui.screens.navigation

import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.utils.OSRMRouting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

data class NavigationUiState(
    val currentLocation: Location? = null,
    val route: OSRMRouting.RouteResult? = null,
    val isLoadingRoute: Boolean = false,
    val error: String? = null
)

class NavigationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState.asStateFlow()
    
    private var locationManager: LocationManager? = null
    private var locationListener: LocationListener? = null
    
    fun requestLocationUpdates(context: Context) {
        locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        
        locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                _uiState.value = _uiState.value.copy(currentLocation = location)
            }
            
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        
        try {
            locationManager?.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L, // 1 second
                10f,   // 10 meters
                locationListener!!
            )
            
            // Get last known location immediately
            locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { location ->
                _uiState.value = _uiState.value.copy(currentLocation = location)
            }
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }
    
    fun loadRoute(context: Context, destination: GeoPoint, destinationName: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingRoute = true,
                error = null
            )
            
            // Wait for location to be available (with timeout)
            var startPoint: GeoPoint? = null
            var attempts = 0
            val maxAttempts = 10 // Wait up to 10 seconds
            
            while (startPoint == null && attempts < maxAttempts) {
                _uiState.value.currentLocation?.let { location ->
                    startPoint = GeoPoint(location.latitude, location.longitude)
                }
                
                if (startPoint == null) {
                    kotlinx.coroutines.delay(1000) // Wait 1 second
                    attempts++
                }
            }
            
            // If still no location, show error
            if (startPoint == null) {
                _uiState.value = _uiState.value.copy(
                    isLoadingRoute = false,
                    error = "Unable to get current location. Please enable GPS and try again."
                )
                return@launch
            }
            
            // Get route from OSRM
            val route = OSRMRouting.getRoute(
                context = context,
                from = startPoint!!,
                to = destination,
                profile = OSRMRouting.Profile.FOOT // Use foot profile for hiking
            )
            
            if (route != null) {
                _uiState.value = _uiState.value.copy(
                    route = route,
                    isLoadingRoute = false,
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoadingRoute = false,
                    error = "Unable to calculate route. Please check your internet connection."
                )
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        locationListener?.let { listener ->
            locationManager?.removeUpdates(listener)
        }
    }
}

class NavigationViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NavigationViewModel::class.java)) {
            return NavigationViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

