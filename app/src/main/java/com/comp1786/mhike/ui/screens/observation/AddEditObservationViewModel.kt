package com.comp1786.mhike.ui.screens.observation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Observation
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

data class ObservationFormData(
    val text: String = "",
    val timestamp: Date = Date(),
    val comments: String = "",
    val photoPath: String? = null
)

data class ObservationValidationErrors(
    val text: String? = null
) {
    val hasErrors: Boolean get() = text != null
}

data class AddEditObservationUiState(
    val formData: ObservationFormData = ObservationFormData(),
    val validationErrors: ObservationValidationErrors = ObservationValidationErrors(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isEditMode: Boolean = false,
    val showDateTimePicker: Boolean = false,
    val showImagePicker: Boolean = false
)

class AddEditObservationViewModel(
    private val hikeRepository: HikeRepository,
    private val hikeId: String,
    private val observationId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditObservationUiState())
    val uiState: StateFlow<AddEditObservationUiState> = _uiState.asStateFlow()

    init {
        if (observationId != null) {
            loadObservation(observationId)
        }
    }

    private fun loadObservation(id: String) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, isEditMode = true)

                val observation = hikeRepository.getObservationById(id)
                if (observation != null) {
                    val timestamp = DateUtils.parseIsoDateTime(observation.timestampIso) ?: Date()

                    val formData = ObservationFormData(
                        text = observation.text,
                        timestamp = timestamp,
                        comments = observation.comments ?: "",
                        photoPath = observation.photoPath
                    )
                    _uiState.value = _uiState.value.copy(
                        formData = formData,
                        isLoading = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "Observation not found",
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to load observation",
                    isLoading = false
                )
            }
        }
    }

    fun updateText(text: String) {
        val newFormData = _uiState.value.formData.copy(text = text)
        _uiState.value = _uiState.value.copy(
            formData = newFormData,
            validationErrors = validateForm(newFormData)
        )
    }

    fun updateTimestamp(timestamp: Date) {
        val newFormData = _uiState.value.formData.copy(timestamp = timestamp)
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun updateComments(comments: String) {
        val newFormData = _uiState.value.formData.copy(comments = comments)
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun updatePhotoPath(photoPath: String?) {
        val newFormData = _uiState.value.formData.copy(photoPath = photoPath)
        _uiState.value = _uiState.value.copy(formData = newFormData)
    }

    fun showDateTimePicker() {
        _uiState.value = _uiState.value.copy(showDateTimePicker = true)
    }

    fun hideDateTimePicker() {
        _uiState.value = _uiState.value.copy(showDateTimePicker = false)
    }

    fun showImagePicker() {
        _uiState.value = _uiState.value.copy(showImagePicker = true)
    }

    fun hideImagePicker() {
        _uiState.value = _uiState.value.copy(showImagePicker = false)
    }

    fun saveObservation(onSuccess: () -> Unit) {
        val formData = _uiState.value.formData
        val errors = validateForm(formData)

        if (errors.hasErrors) {
            _uiState.value = _uiState.value.copy(validationErrors = errors)
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSaving = true)

                val observation = if (_uiState.value.isEditMode && observationId != null) {
                    Observation(
                        id = observationId,
                        hikeId = hikeId,
                        text = formData.text.trim(),
                        timestampIso = DateUtils.formatDateTimeToIso(formData.timestamp),
                        comments = formData.comments.trim().takeIf { it.isNotEmpty() },
                        photoPath = formData.photoPath
                    )
                } else {
                    Observation(
                        hikeId = hikeId,
                        text = formData.text.trim(),
                        timestampIso = DateUtils.formatDateTimeToIso(formData.timestamp),
                        comments = formData.comments.trim().takeIf { it.isNotEmpty() },
                        photoPath = formData.photoPath
                    )
                }

                if (_uiState.value.isEditMode) {
                    hikeRepository.updateObservation(observation)
                } else {
                    hikeRepository.insertObservation(observation)
                }
                _uiState.value = _uiState.value.copy(isSaving = false)
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = e.message ?: "Failed to save observation"
                )
            }
        }
    }

    private fun validateForm(formData: ObservationFormData): ObservationValidationErrors {
        return ObservationValidationErrors(
            text = when {
                formData.text.isBlank() -> "Observation is required"
                formData.text.length < 3 -> "Observation must be at least 3 characters"
                formData.text.length > 500 -> "Observation must be less than 500 characters"
                else -> null
            }
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}

class AddEditObservationViewModelFactory(
    private val hikeRepository: HikeRepository,
    private val hikeId: String,
    private val observationId: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AddEditObservationViewModel::class.java)) {
            return AddEditObservationViewModel(hikeRepository, hikeId, observationId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
