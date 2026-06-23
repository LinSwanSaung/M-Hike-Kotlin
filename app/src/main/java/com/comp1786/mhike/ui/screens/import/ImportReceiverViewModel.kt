package com.comp1786.mhike.ui.screens.import

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Spot
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository
import com.comp1786.mhike.utils.UriParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ImportReceiverUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val spotToImport: Spot? = null,
    val hikeToImport: Hike? = null,
    val duplicates: List<Spot> = emptyList(),
    val duplicateHikes: List<Hike> = emptyList(),
    val showDuplicateDialog: Boolean = false,
    val importCompleted: Boolean = false,
    val importedSpot: Spot? = null,
    val importedHike: Hike? = null
)

class ImportReceiverViewModel(
    private val spotRepository: SpotRepository,
    private val hikeRepository: HikeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportReceiverUiState())
    val uiState: StateFlow<ImportReceiverUiState> = _uiState.asStateFlow()

    /**
     * Parse URI and extract Spot or Hike data
     */
    fun parseUri(uri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                val host = uri.host
                
                when (host) {
                    "spot" -> {
                        val spot = UriParser.parseSpotFromUri(uri)
                        if (spot != null) {
                            _uiState.value = _uiState.value.copy(
                                spotToImport = spot,
                                isLoading = false
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                error = "Invalid spot data. Required fields are missing or invalid."
                            )
                        }
                    }
                    "hike" -> {
                        val hike = UriParser.parseHikeFromUri(uri)
                        if (hike != null) {
                            _uiState.value = _uiState.value.copy(
                                hikeToImport = hike,
                                isLoading = false
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                error = "Invalid hike data. Required fields are missing or invalid."
                            )
                        }
                    }
                    else -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "Unsupported link type. Only 'spot' and 'hike' are supported."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to parse link: ${e.message}"
                )
            }
        }
    }

    /**
     * Check for duplicates before importing
     */
    fun checkForDuplicates(item: Any) {
        viewModelScope.launch {
            try {
                when (item) {
                    is Spot -> {
                        val duplicates = spotRepository.checkDuplicate(item)
                        if (duplicates.isNotEmpty()) {
                            _uiState.value = _uiState.value.copy(
                                duplicates = duplicates,
                                showDuplicateDialog = true
                            )
                        } else {
                            // No duplicates, import directly
                            importItem(replaceExisting = false)
                        }
                    }
                    is Hike -> {
                        val duplicates = hikeRepository.checkDuplicate(item)
                        if (duplicates.isNotEmpty()) {
                            _uiState.value = _uiState.value.copy(
                                duplicateHikes = duplicates,
                                showDuplicateDialog = true
                            )
                        } else {
                            // No duplicates, import directly
                            importItem(replaceExisting = false)
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to check for duplicates: ${e.message}"
                )
            }
        }
    }

    /**
     * Import the item (Spot or Hike) into the database
     */
    fun importItem(replaceExisting: Boolean) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                when {
                    _uiState.value.spotToImport != null -> {
                        val spot = _uiState.value.spotToImport!!
                        
                        if (replaceExisting && _uiState.value.duplicates.isNotEmpty()) {
                            // Replace the first duplicate
                            val duplicate = _uiState.value.duplicates.first()
                            spotRepository.deleteSpot(duplicate)
                        }
                        
                        spotRepository.insertSpot(spot)
                        
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            importCompleted = true,
                            importedSpot = spot,
                            showDuplicateDialog = false
                        )
                    }
                    _uiState.value.hikeToImport != null -> {
                        val hike = _uiState.value.hikeToImport!!
                        
                        if (replaceExisting && _uiState.value.duplicateHikes.isNotEmpty()) {
                            // Replace the first duplicate
                            val duplicate = _uiState.value.duplicateHikes.first()
                            hikeRepository.deleteHike(duplicate)
                        }
                        
                        hikeRepository.insertHike(hike)
                        
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            importCompleted = true,
                            importedHike = hike,
                            showDuplicateDialog = false
                        )
                    }
                    else -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "No item to import"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to import: ${e.message}"
                )
            }
        }
    }
}

class ImportReceiverViewModelFactory(
    private val spotRepository: SpotRepository,
    private val hikeRepository: HikeRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ImportReceiverViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ImportReceiverViewModel(spotRepository, hikeRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

