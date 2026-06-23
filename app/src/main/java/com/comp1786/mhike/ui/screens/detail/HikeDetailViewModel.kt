package com.comp1786.mhike.ui.screens.detail

import android.app.Application
import android.location.Location
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Observation
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.comp1786.mhike.utils.DateUtils

data class HikeDetailUiState(
    val hike: Hike? = null,
    val observations: List<Observation> = emptyList(),
    val spotName: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val showingDeleteConfirmation: Boolean = false,
    val isTracking: Boolean = false,
    val trackedDistanceKm: Double = 0.0,
    val trackedDurationSeconds: Long = 0L,
    val showManualPrompt: Boolean = false,
    val isSavingManualDetails: Boolean = false
)

class HikeDetailViewModel(
    application: Application,
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository,
    private val hikeId: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HikeDetailUiState())
    val uiState: StateFlow<HikeDetailUiState> = _uiState.asStateFlow()

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)
    private val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
        .setMinUpdateDistanceMeters(5f)
        .build()
    private var locationCallback: LocationCallback? = null
    private var lastLocation: Location? = null
    private var sessionStartMillis: Long? = null
    private var accumulatedDistanceKm: Double = 0.0

    init {
        observeHikeDetails()
        loadObservations()
    }

    /**
     * Observe hike details as a Flow
     * This automatically updates when the hike is modified in the database
     */
    private fun observeHikeDetails() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                hikeRepository.observeHikeById(hikeId)
                    .catch { e ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = e.message ?: "Failed to load hike details"
                        )
                    }
                    .onStart {
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    }
                    .collect { hike ->
                        _uiState.value = _uiState.value.copy(
                            hike = hike,
                            isLoading = false,
                            error = if (hike == null) "Hike not found" else null
                        ).let { current ->
                            if (!current.isTracking && hike != null) {
                                current.copy(
                                    trackedDistanceKm = hike.trackedDistance ?: 0.0,
                                    trackedDurationSeconds = hike.trackedDuration ?: 0L
                                )
                            } else {
                                current
                            }
                        }
                        
                        if (hike?.destLat != null && hike.destLng != null) {
                            loadSpotName(hike.destLat, hike.destLng)
                        } else {
                            _uiState.value = _uiState.value.copy(spotName = null)
                        }
                    }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to observe hike details"
                )
            }
        }
    }

    private fun loadSpotName(lat: Double, lng: Double) {
        viewModelScope.launch {
            try {
                val spots = spotRepository.findNearby(lat, lng)
                val spot = spots.firstOrNull()
                _uiState.value = _uiState.value.copy(
                    spotName = spot?.name
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(spotName = null)
            }
        }
    }

    fun refreshHike() {
    }

    private fun loadObservations() {
        viewModelScope.launch {
            try {
                hikeRepository.getObservationsForHike(hikeId).collect { observations ->
                    _uiState.value = _uiState.value.copy(observations = observations)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to load observations"
                )
            }
        }
    }

    fun startTracking() {
        val currentHike = _uiState.value.hike ?: return
        if (_uiState.value.isTracking) return

        viewModelScope.launch {
            try {
                val startIso = DateUtils.getCurrentDateTimeIso()
                val updatedHike = currentHike.copy(
                    startTimeIso = startIso,
                    isTracked = true,
                    trackedDistance = currentHike.trackedDistance ?: 0.0,
                    trackedDuration = currentHike.trackedDuration ?: 0
                )
                hikeRepository.updateHike(updatedHike)

                accumulatedDistanceKm = updatedHike.trackedDistance ?: 0.0
                sessionStartMillis = System.currentTimeMillis()
                lastLocation = null
                startLocationUpdates()

                _uiState.value = _uiState.value.copy(
                    hike = updatedHike,
                    isTracking = true,
                    trackedDistanceKm = accumulatedDistanceKm,
                    trackedDurationSeconds = updatedHike.trackedDuration ?: 0L
                )
            } catch (e: SecurityException) {
                _uiState.value = _uiState.value.copy(
                    error = "Location permission is required to start tracking"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to start tracking"
                )
            }
        }
    }

    fun finishTracking(triggerManualPrompt: Boolean = true) {
        val currentHike = _uiState.value.hike ?: return

        viewModelScope.launch {
            try {
                val durationSeconds = when {
                    sessionStartMillis != null -> ((System.currentTimeMillis() - (sessionStartMillis ?: System.currentTimeMillis())) / 1000)
                    else -> _uiState.value.trackedDurationSeconds
                }

                stopLocationUpdates()

                val updatedHike = currentHike.copy(
                    endTimeIso = DateUtils.getCurrentDateTimeIso(),
                    trackedDistance = accumulatedDistanceKm.takeIf { it > 0.0 } ?: _uiState.value.trackedDistanceKm,
                    trackedDuration = durationSeconds,
                    dateIso = DateUtils.getCurrentDateIso(),
                    isTracked = true
                )

                hikeRepository.updateHike(updatedHike)

                _uiState.value = _uiState.value.copy(
                    hike = updatedHike,
                    isTracking = false,
                    trackedDistanceKm = updatedHike.trackedDistance ?: 0.0,
                    trackedDurationSeconds = updatedHike.trackedDuration ?: 0L,
                    showManualPrompt = triggerManualPrompt
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to finish hike"
                )
            }
        }
    }

    fun showManualPrompt() {
        _uiState.value = _uiState.value.copy(showManualPrompt = true)
    }

    fun dismissManualPrompt() {
        _uiState.value = _uiState.value.copy(showManualPrompt = false)
    }

    fun saveManualDetails(
        weather: String?,
        trailConditions: String?,
        companions: String?,
        elevationGain: Double?,
        notes: String?,
        rating: Float?,
        distanceKm: Double?
    ) {
        val currentHike = _uiState.value.hike ?: return

        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSavingManualDetails = true)
                val updatedHike = currentHike.copy(
                    weather = weather?.takeIf { it.isNotBlank() },
                    trailConditions = trailConditions?.takeIf { it.isNotBlank() },
                    companions = companions?.takeIf { it.isNotBlank() },
                    elevationGain = elevationGain,
                    notes = notes?.takeIf { it.isNotBlank() },
                    rating = rating ?: currentHike.rating,
                    trackedDistance = distanceKm ?: currentHike.trackedDistance
                )

                hikeRepository.updateHike(updatedHike)

                _uiState.value = _uiState.value.copy(
                    hike = updatedHike,
                    showManualPrompt = false,
                    isSavingManualDetails = false,
                    trackedDistanceKm = updatedHike.trackedDistance ?: _uiState.value.trackedDistanceKm
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSavingManualDetails = false,
                    error = e.message ?: "Failed to save hike details"
                )
            }
        }
    }

    private fun startLocationUpdates() {
        if (locationCallback != null) return

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { handleLocationUpdate(it) }
            }
        }

        locationCallback?.let { callback ->
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )
        }
    }

    private fun handleLocationUpdate(location: Location) {
        val last = lastLocation
        if (last != null) {
            val results = FloatArray(1)
            Location.distanceBetween(
                last.latitude,
                last.longitude,
                location.latitude,
                location.longitude,
                results
            )
            val deltaKm = (results[0] / 1000.0).coerceAtLeast(0.0)
            accumulatedDistanceKm += deltaKm
        }
        lastLocation = location

        val durationSeconds = sessionStartMillis?.let { start ->
            ((System.currentTimeMillis() - start) / 1000)
        } ?: _uiState.value.trackedDurationSeconds

        _uiState.value = _uiState.value.copy(
            trackedDistanceKm = accumulatedDistanceKm,
            trackedDurationSeconds = durationSeconds
        )
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
        lastLocation = null
        sessionStartMillis = null
    }

    fun deleteObservation(observation: Observation) {
        viewModelScope.launch {
            try {
                hikeRepository.deleteObservation(observation)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to delete observation"
                )
            }
        }
    }

    fun showDeleteConfirmation() {
        _uiState.value = _uiState.value.copy(showingDeleteConfirmation = true)
    }

    fun hideDeleteConfirmation() {
        _uiState.value = _uiState.value.copy(showingDeleteConfirmation = false)
    }

    fun deleteHike(hikeId: String) {
        viewModelScope.launch {
            try {
                val hike = _uiState.value.hike
                if (hike != null) {
                    hikeRepository.deleteObservationsForHike(hikeId)
                    hikeRepository.deleteHike(hike)
                    _uiState.value = _uiState.value.copy(showingDeleteConfirmation = false)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to delete hike",
                    showingDeleteConfirmation = false
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /**
     * Get the share link for the current hike
     */
    fun getShareLink(): String? {
        val hike = _uiState.value.hike ?: return null
        return com.comp1786.mhike.utils.ShareUtils.generateHikeShareLink(hike)
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
    }
}

class HikeDetailViewModelFactory(
    private val application: Application,
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository,
    private val hikeId: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HikeDetailViewModel::class.java)) {
            return HikeDetailViewModel(application, hikeRepository, spotRepository, hikeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
