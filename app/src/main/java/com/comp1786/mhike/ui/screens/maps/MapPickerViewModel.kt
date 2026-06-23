package com.comp1786.mhike.ui.screens.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Spot
import com.comp1786.mhike.data.repository.SpotRepository
import com.comp1786.mhike.utils.DateUtils
import com.comp1786.mhike.utils.ReverseGeocoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import android.content.Context

data class MapPickerUiState(
    val selectedGeoPoint: GeoPoint? = null,
    val spotName: String = "",
    val spotNote: String = "",
    val showSpotDialog: Boolean = false,
    val isSaving: Boolean = false,
    val showSnackbar: Boolean = false,
    val snackbarMessage: String = "",
    val reverseGeocodingName: String? = null,
    val isLoadingReverseGeocode: Boolean = false,
    val spotSaved: Boolean = false,
    val savedSpotLat: Double? = null,
    val savedSpotLng: Double? = null,
    val savedSpotName: String? = null
)

class MapPickerViewModel(
    private val spotRepository: SpotRepository,
    private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapPickerUiState())
    val uiState: StateFlow<MapPickerUiState> = _uiState.asStateFlow()

    fun onMapLongPress(geoPoint: GeoPoint) {
        _uiState.value = _uiState.value.copy(
            selectedGeoPoint = geoPoint,
            showSpotDialog = true,
            spotName = "",
            spotNote = "",
            reverseGeocodingName = null,
            isLoadingReverseGeocode = true
        )

        // Try to reverse geocode for prefilling name
        viewModelScope.launch {
            try {
                val name = ReverseGeocoder.reverseGeocode(
                    context,
                    geoPoint.latitude,
                    geoPoint.longitude
                )
                _uiState.value = _uiState.value.copy(
                    spotName = name ?: "",
                    reverseGeocodingName = name,
                    isLoadingReverseGeocode = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingReverseGeocode = false
                )
            }
        }
    }

    fun updateSpotName(name: String) {
        _uiState.value = _uiState.value.copy(spotName = name)
    }

    fun updateSpotNote(note: String) {
        _uiState.value = _uiState.value.copy(spotNote = note)
    }

    fun dismissSpotDialog() {
        _uiState.value = _uiState.value.copy(
            showSpotDialog = false,
            selectedGeoPoint = null,
            spotName = "",
            spotNote = "",
            reverseGeocodingName = null
        )
    }

    fun saveSpot(onSaved: ((Double, Double, String) -> Unit)? = null) {
        val geoPoint = _uiState.value.selectedGeoPoint ?: return
        val name = _uiState.value.spotName.trim()

        if (name.isEmpty()) {
            showSnackbar("Please enter a spot name")
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSaving = true)

                val spot = Spot(
                    name = name,
                    note = _uiState.value.spotNote.trim().takeIf { it.isNotEmpty() },
                    lat = geoPoint.latitude,
                    lng = geoPoint.longitude,
                    photoPath = null,
                    createdIso = DateUtils.getCurrentDateTimeIso()
                )

                spotRepository.insertSpot(spot)

                val lat = geoPoint.latitude
                val lng = geoPoint.longitude
                
                // Update state
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    showSpotDialog = false,
                    selectedGeoPoint = null,
                    spotName = "",
                    spotNote = "",
                    reverseGeocodingName = null,
                    spotSaved = true,
                    savedSpotLat = lat,
                    savedSpotLng = lng,
                    savedSpotName = name
                )
                
                // Call the callback on main thread after spot is saved
                // This ensures the state is updated in the previous screen
                withContext(Dispatchers.Main) {
                    onSaved?.invoke(lat, lng, name)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false
                )
                showSnackbar("Failed to save spot: ${e.message}")
            }
        }
    }

    private fun showSnackbar(message: String) {
        _uiState.value = _uiState.value.copy(
            showSnackbar = true,
            snackbarMessage = message
        )
    }

    fun dismissSnackbar() {
        _uiState.value = _uiState.value.copy(showSnackbar = false)
    }
}

