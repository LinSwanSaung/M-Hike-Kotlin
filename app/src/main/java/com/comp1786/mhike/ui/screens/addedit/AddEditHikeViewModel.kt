package com.comp1786.mhike.ui.screens.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.data.database.entities.Spot
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository
import com.comp1786.mhike.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.Calendar

data class HikeFormData(
    val name: String = "",
    val location: String = "",
    val date: Date = Date(),
    val parking: Boolean = false,
    val lengthKm: String = "",
    val difficulty: HikeDifficulty = HikeDifficulty.EASY,
    val rating: Float = 0f,
    val description: String = "",
    val terrainType: String = "",
    val estimatedDuration: String = "",
    val photoUri: String? = null,
    val destLat: Double? = null,
    val destLng: Double? = null,
    val attachedSpotName: String? = null,
    val isPlanned: Boolean = true,
    val weather: String = "",
    val trailConditions: String = "",
    val companions: String = "",
    val elevationGain: String = "",
    val notes: String = ""
)

data class ValidationErrors(
    val name: String? = null,
    val location: String? = null,
    val date: String? = null,
    val parking: String? = null,
    val lengthKm: String? = null,
    val difficulty: String? = null
) {
    val hasErrors: Boolean
        get() = name != null || location != null || date != null || parking != null || lengthKm != null || difficulty != null
}

data class AddEditUiState(
    val formData: HikeFormData = HikeFormData(),
    val validationErrors: ValidationErrors = ValidationErrors(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val showConfirmation: Boolean = false,
    val error: String? = null,
    val isEditMode: Boolean = false,
    val wasOriginallyCompleted: Boolean = false,
    val originalStartTimeIso: String? = null,
    val originalEndTimeIso: String? = null,
    val originalTrackedDistance: Double? = null,
    val originalTrackedDuration: Long? = null,
    val originalIsTracked: Boolean = false,
    val showDatePicker: Boolean = false,
    val showPhotoOptions: Boolean = false,
    val spots: List<Spot> = emptyList()
)

class AddEditHikeViewModel(
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository,
    private val hikeId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    init {
        viewModelScope.launch {
            spotRepository.getAllSpots().collect { spots ->
                val currentFormData = _uiState.value.formData
                val hasNameSet = !currentFormData.attachedSpotName.isNullOrBlank()
                
                val updatedFormData = if (currentFormData.destLat != null && 
                    currentFormData.destLng != null && 
                    !hasNameSet) {
                    val matchingSpot = spots.find {
                        kotlin.math.abs(it.lat - currentFormData.destLat!!) < 0.0001 &&
                        kotlin.math.abs(it.lng - currentFormData.destLng!!) < 0.0001
                    }
                    if (matchingSpot != null) {
                        val newLocation = if (matchingSpot.name.isNotBlank() && currentFormData.location.isBlank()) {
                            matchingSpot.name
                        } else {
                            currentFormData.location
                        }
                        currentFormData.copy(
                            attachedSpotName = matchingSpot.name,
                            location = newLocation
                        )
                    } else {
                        currentFormData
                    }
                } else {
                    currentFormData
                }
                
                if (updatedFormData != currentFormData) {
                    if (hasNameSet && updatedFormData.attachedSpotName != currentFormData.attachedSpotName) {
                        _uiState.value = _uiState.value.copy(spots = spots)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            spots = spots,
                            formData = updatedFormData
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(spots = spots)
                }
            }
        }

        if (hikeId != null) {
            loadHike(hikeId)
        }
    }

    fun loadHike(id: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, isEditMode = true)

                val hike = hikeRepository.getHikeById(id)
                if (hike != null) {
                    val date = try {
                        dateFormat.parse(hike.dateIso) ?: Date()
                    } catch (e: Exception) {
                        Date()
                    }

                    val currentFormData = _uiState.value.formData
                    val hasCoordinatesInState = currentFormData.destLat != null && 
                                                currentFormData.destLng != null
                    val hasNameInState = !currentFormData.attachedSpotName.isNullOrBlank()
                    
                    val finalDestLat = if (hasCoordinatesInState) {
                        currentFormData.destLat
                    } else {
                        hike.destLat
                    }
                    
                    val finalDestLng = if (hasCoordinatesInState) {
                        currentFormData.destLng
                    } else {
                        hike.destLng
                    }
                    
                    val finalSpotName = if (hasNameInState && hasCoordinatesInState) {
                        currentFormData.attachedSpotName
                    } else if (finalDestLat != null && finalDestLng != null) {
                        try {
                            val spots = spotRepository.getAllSpots().first()
                            val matchingSpot = spots.find { spot ->
                                kotlin.math.abs(spot.lat - finalDestLat) < 0.0001 &&
                                kotlin.math.abs(spot.lng - finalDestLng) < 0.0001
                            }
                            matchingSpot?.name
                        } catch (e: Exception) {
                            null
                        }
                    } else {
                        null
                    }

                    val hasEndTimeIso = !hike.endTimeIso.isNullOrBlank()
                    val hasStartTimeIso = !hike.startTimeIso.isNullOrBlank()
                    val isPlanned = !hasEndTimeIso && !hasStartTimeIso
                    
                    val hikeDate = com.comp1786.mhike.utils.DateUtils.parseIsoDate(hike.dateIso)
                    val isDateInPast = hikeDate?.let { date ->
                        val today = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.time
                        val hikeDateStart = Calendar.getInstance().apply {
                            time = date
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.time
                        hikeDateStart.before(today)
                    } ?: false
                    
                    val wasOriginallyCompleted = hasEndTimeIso || hasStartTimeIso || isDateInPast
                    
                    val locationToUse = if (finalSpotName != null && finalSpotName.isNotBlank()) {
                        finalSpotName
                    } else {
                        hike.location
                    }
                    
                    val formData = HikeFormData(
                        name = hike.name,
                        location = locationToUse,
                        date = date,
                        parking = hike.parking == 1,
                        lengthKm = hike.lengthKm.toString(),
                        difficulty = HikeDifficulty.values().find { it.displayName == hike.difficulty } ?: HikeDifficulty.EASY,
                        rating = hike.rating,
                        description = hike.description ?: "",
                        terrainType = hike.terrainType ?: "",
                        estimatedDuration = hike.estimatedDuration ?: "",
                        photoUri = hike.photoUri,
                        destLat = finalDestLat,
                        destLng = finalDestLng,
                        attachedSpotName = finalSpotName,
                        isPlanned = isPlanned,
                        weather = hike.weather ?: "",
                        trailConditions = hike.trailConditions ?: "",
                        companions = hike.companions ?: "",
                        elevationGain = hike.elevationGain?.toString() ?: "",
                        notes = hike.notes ?: ""
                    )
                    _uiState.value = _uiState.value.copy(
                        formData = formData,
                        isLoading = false,
                        wasOriginallyCompleted = wasOriginallyCompleted,
                        originalStartTimeIso = hike.startTimeIso,
                        originalEndTimeIso = hike.endTimeIso,
                        originalTrackedDistance = hike.trackedDistance,
                        originalTrackedDuration = hike.trackedDuration,
                        originalIsTracked = hike.isTracked
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "Hike not found",
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to load hike",
                    isLoading = false
                )
            }
        }
    }

    fun updateFormData(formData: HikeFormData) {
        _uiState.value = _uiState.value.copy(
            formData = formData,
            validationErrors = validateForm(formData)
        )
    }

    fun updateName(name: String) {
        val newFormData = _uiState.value.formData.copy(name = name)
        updateFormData(newFormData)
    }

    fun updateLocation(location: String) {
        val newFormData = _uiState.value.formData.copy(location = location)
        updateFormData(newFormData)
    }

    fun updateDate(date: Date) {
        val newFormData = _uiState.value.formData.copy(date = date)
        updateFormData(newFormData)
    }

    fun updateParking(parking: Boolean) {
        val newFormData = _uiState.value.formData.copy(parking = parking)
        updateFormData(newFormData)
    }

    fun updateLengthKm(lengthKm: String) {
        val newFormData = _uiState.value.formData.copy(lengthKm = lengthKm)
        updateFormData(newFormData)
    }

    fun updateDifficulty(difficulty: HikeDifficulty) {
        val newFormData = _uiState.value.formData.copy(difficulty = difficulty)
        updateFormData(newFormData)
    }

    fun updateDescription(description: String) {
        val newFormData = _uiState.value.formData.copy(description = description)
        updateFormData(newFormData)
    }

    fun updateTerrainType(terrainType: String) {
        val newFormData = _uiState.value.formData.copy(terrainType = terrainType)
        updateFormData(newFormData)
    }

    fun updateEstimatedDuration(duration: String) {
        val newFormData = _uiState.value.formData.copy(estimatedDuration = duration)
        updateFormData(newFormData)
    }

    fun updatePhotoUri(uri: String?) {
        val newFormData = _uiState.value.formData.copy(photoUri = uri)
        updateFormData(newFormData)
    }

    fun updateRating(rating: Float) {
        val newFormData = _uiState.value.formData.copy(rating = rating)
        updateFormData(newFormData)
    }

    fun updateIsPlanned(isPlanned: Boolean) {
        val currentState = _uiState.value
        if (currentState.isEditMode && currentState.wasOriginallyCompleted && isPlanned) {
            return
        }
        val newFormData = currentState.formData.copy(
            isPlanned = if (currentState.isEditMode && currentState.wasOriginallyCompleted) {
                false
            } else {
                isPlanned
            }
        )
        updateFormData(newFormData)
    }

    fun updateWeather(weather: String) {
        val newFormData = _uiState.value.formData.copy(weather = weather)
        updateFormData(newFormData)
    }

    fun updateTrailConditions(trailConditions: String) {
        val newFormData = _uiState.value.formData.copy(trailConditions = trailConditions)
        updateFormData(newFormData)
    }

    fun updateCompanions(companions: String) {
        val newFormData = _uiState.value.formData.copy(companions = companions)
        updateFormData(newFormData)
    }

    fun updateElevationGain(elevationGain: String) {
        val newFormData = _uiState.value.formData.copy(elevationGain = elevationGain)
        updateFormData(newFormData)
    }

    fun updateNotes(notes: String) {
        val newFormData = _uiState.value.formData.copy(notes = notes)
        updateFormData(newFormData)
    }

    fun showDatePicker() {
        _uiState.value = _uiState.value.copy(showDatePicker = true)
    }

    fun hideDatePicker() {
        _uiState.value = _uiState.value.copy(showDatePicker = false)
    }

    fun showPhotoOptions() {
        _uiState.value = _uiState.value.copy(showPhotoOptions = true)
    }

    fun hidePhotoOptions() {
        _uiState.value = _uiState.value.copy(showPhotoOptions = false)
    }

    fun selectSpot(spot: Spot) {
        val currentFormData = _uiState.value.formData
        val newLocation = if (spot.name.isNotBlank()) {
            spot.name
        } else {
            currentFormData.location
        }
        val newFormData = currentFormData.copy(
            destLat = spot.lat,
            destLng = spot.lng,
            attachedSpotName = spot.name,
            location = newLocation
        )
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun clearAttachedSpot() {
        val newFormData = _uiState.value.formData.copy(
            destLat = null,
            destLng = null,
            attachedSpotName = null
        )
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun setSpotLocation(lat: Double, lng: Double, name: String) {
        val currentFormData = _uiState.value.formData
        val newLocation = if (name.isNotBlank()) {
            name
        } else {
            currentFormData.location
        }
        val newFormData = currentFormData.copy(
            destLat = lat,
            destLng = lng,
            attachedSpotName = name,
            location = newLocation
        )
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun showConfirmation() {
        val errors = validateForm(_uiState.value.formData)
        if (!errors.hasErrors) {
            _uiState.value = _uiState.value.copy(showConfirmation = true)
        } else {
            _uiState.value = _uiState.value.copy(validationErrors = errors)
        }
    }

    fun hideConfirmation() {
        _uiState.value = _uiState.value.copy(showConfirmation = false)
    }

    fun saveHike(onComplete: (Boolean) -> Unit = {}) {
        val formData = _uiState.value.formData
        val errors = validateForm(formData)

        if (errors.hasErrors) {
            _uiState.value = _uiState.value.copy(validationErrors = errors)
            onComplete(false)
            return
        }

        val currentState = _uiState.value
        
        if (currentState.isEditMode && currentState.wasOriginallyCompleted && formData.isPlanned) {
            _uiState.value = _uiState.value.copy(
                error = "Cannot change a completed hike to planned"
            )
            onComplete(false)
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSaving = true)

                val lengthKm = formData.lengthKm.toDoubleOrNull() ?: 0.0

                val elevationGain = formData.elevationGain.toDoubleOrNull()
                
                val wasOriginallyPlanned = currentState.isEditMode && !currentState.wasOriginallyCompleted
                val changingToCompleted = wasOriginallyPlanned && !formData.isPlanned
                
                val finalStartTimeIso = if (currentState.isEditMode) {
                    currentState.originalStartTimeIso
                } else {
                    null
                }
                
                val finalEndTimeIso = if (currentState.isEditMode) {
                    if (currentState.wasOriginallyCompleted) {
                        currentState.originalEndTimeIso
                    } else if (changingToCompleted && currentState.originalEndTimeIso.isNullOrBlank()) {
                        DateUtils.getCurrentDateTimeIso()
                    } else {
                        currentState.originalEndTimeIso
                    }
                } else {
                    if (!formData.isPlanned) {
                        DateUtils.getCurrentDateTimeIso()
                    } else {
                        null
                    }
                }
                
                val hike = if (currentState.isEditMode && hikeId != null) {
                    Hike(
                        id = hikeId,
                        name = formData.name.trim(),
                        location = formData.location.trim(),
                        dateIso = dateFormat.format(formData.date),
                        parking = if (formData.parking) 1 else 0,
                        lengthKm = lengthKm,
                        difficulty = formData.difficulty.displayName,
                        rating = formData.rating,
                        description = formData.description.trim().takeIf { it.isNotEmpty() },
                        terrainType = formData.terrainType.trim().takeIf { it.isNotEmpty() },
                        estimatedDuration = formData.estimatedDuration.trim().takeIf { it.isNotEmpty() },
                        photoUri = formData.photoUri,
                        destLat = formData.destLat,
                        destLng = formData.destLng,
                        startTimeIso = finalStartTimeIso,
                        endTimeIso = finalEndTimeIso,
                        trackedDistance = currentState.originalTrackedDistance,
                        trackedDuration = currentState.originalTrackedDuration,
                        isTracked = currentState.originalIsTracked,
                        weather = formData.weather.trim().takeIf { it.isNotEmpty() },
                        trailConditions = formData.trailConditions.trim().takeIf { it.isNotEmpty() },
                        companions = formData.companions.trim().takeIf { it.isNotEmpty() },
                        elevationGain = elevationGain,
                        notes = formData.notes.trim().takeIf { it.isNotEmpty() }
                    )
                } else {
                    Hike(
                        name = formData.name.trim(),
                        location = formData.location.trim(),
                        dateIso = dateFormat.format(formData.date),
                        parking = if (formData.parking) 1 else 0,
                        lengthKm = lengthKm,
                        difficulty = formData.difficulty.displayName,
                        rating = formData.rating,
                        description = formData.description.trim().takeIf { it.isNotEmpty() },
                        terrainType = formData.terrainType.trim().takeIf { it.isNotEmpty() },
                        estimatedDuration = formData.estimatedDuration.trim().takeIf { it.isNotEmpty() },
                        photoUri = formData.photoUri,
                        destLat = formData.destLat,
                        destLng = formData.destLng,
                        startTimeIso = finalStartTimeIso,
                        endTimeIso = finalEndTimeIso,
                        trackedDistance = null,
                        trackedDuration = null,
                        isTracked = false,
                        weather = formData.weather.trim().takeIf { it.isNotEmpty() },
                        trailConditions = formData.trailConditions.trim().takeIf { it.isNotEmpty() },
                        companions = formData.companions.trim().takeIf { it.isNotEmpty() },
                        elevationGain = elevationGain,
                        notes = formData.notes.trim().takeIf { it.isNotEmpty() }
                    )
                }

                if (_uiState.value.isEditMode) {
                    hikeRepository.updateHike(hike)
                } else {
                    hikeRepository.insertHike(hike)
                }

                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    showConfirmation = false
                )
                onComplete(true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Failed to save hike"
                )
                onComplete(false)
            }
        }
    }

    private fun validateForm(formData: HikeFormData): ValidationErrors {
        return ValidationErrors(
            name = when {
                formData.name.isBlank() -> "Name is required"
                formData.name.length < 2 -> "Name must be at least 2 characters"
                formData.name.length > 100 -> "Name must be less than 100 characters"
                else -> null
            },
            location = when {
                formData.location.isBlank() -> "Location is required"
                formData.location.length < 2 -> "Location must be at least 2 characters"
                formData.location.length > 100 -> "Location must be less than 100 characters"
                else -> null
            },
            date = when {
                formData.date == null -> "Date is required"
                else -> null
            },
            parking = null,
            lengthKm = when {
                formData.lengthKm.isBlank() -> "Length is required"
                formData.lengthKm.toDoubleOrNull() == null -> "Length must be a valid number"
                formData.lengthKm.toDoubleOrNull()?.let { it <= 0 } == true -> "Length must be greater than 0"
                formData.lengthKm.toDoubleOrNull()?.let { it > 1000 } == true -> "Length must be less than 1000 km"
                else -> null
            },
            difficulty = when {
                formData.difficulty == null -> "Difficulty is required"
                else -> null
            }
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
