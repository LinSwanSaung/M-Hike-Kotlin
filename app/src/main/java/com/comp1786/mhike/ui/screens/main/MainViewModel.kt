package com.comp1786.mhike.ui.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HikeFilters(
    val searchQuery: String = "",
    val locationQuery: String = "",
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val minLength: Double? = null,
    val maxLength: Double? = null,
    val selectedDifficulties: Set<String> = emptySet(),
    val parkingRequired: Boolean? = null
) {
    val hasActiveFilters: Boolean
        get() = locationQuery.isNotEmpty() ||
                dateFrom != null || dateTo != null ||
                minLength != null || maxLength != null ||
                selectedDifficulties.isNotEmpty() || parkingRequired != null

    val activeFilterCount: Int
        get() = listOfNotNull(
            if (locationQuery.isNotEmpty()) 1 else null,
            if (dateFrom != null || dateTo != null) 1 else null,
            if (minLength != null || maxLength != null) 1 else null,
            if (selectedDifficulties.isNotEmpty()) selectedDifficulties.size else null,
            if (parkingRequired != null) 1 else null
        ).sum()
}

data class MainUiState(
    val hikes: List<Hike> = emptyList(),
    val spotNames: Map<String, String> = emptyMap(), // Map of hikeId -> spotName
    val isLoading: Boolean = false,
    val error: String? = null,
    val filters: HikeFilters = HikeFilters(),
    val showFilters: Boolean = false,
    val isSearchActive: Boolean = false
)

@OptIn(FlowPreview::class)
class MainViewModel(
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState(hikes = emptyList()))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filters = MutableStateFlow(HikeFilters())
    val filters: StateFlow<HikeFilters> = _filters.asStateFlow()

    init {
        // Set initial loading state
        _uiState.value = _uiState.value.copy(isLoading = true)
        
        // Continuously observe hikes Flow and update UI when database changes
        viewModelScope.launch {
            combine(
                _searchQuery.debounce(300).distinctUntilChanged(),
                _filters
            ) { searchQuery, filters ->
                filters.copy(searchQuery = searchQuery.trim())
            }.onEach {
                // Set loading when filters/search query changes (before fetching new data)
                _uiState.value = _uiState.value.copy(isLoading = true)
            }.flatMapLatest { combinedFilters ->
                // Determine which data source to use based on filters
                if (combinedFilters.hasActiveFilters || combinedFilters.searchQuery.isNotEmpty()) {
                    hikeRepository.getFilteredHikes(
                        nameQuery = combinedFilters.searchQuery.takeIf { it.isNotEmpty() },
                        locationQuery = combinedFilters.locationQuery.takeIf { it.isNotEmpty() },
                        dateFrom = combinedFilters.dateFrom,
                        dateTo = combinedFilters.dateTo,
                        minLength = combinedFilters.minLength,
                        maxLength = combinedFilters.maxLength,
                        difficulties = combinedFilters.selectedDifficulties.takeIf { it.isNotEmpty() }?.toList(),
                        parking = combinedFilters.parkingRequired?.let { if (it) 1 else 0 }
                    )
                } else {
                    hikeRepository.getAllHikes()
                }
            }.catch { e ->
                // Handle errors in the Flow
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load hikes: ${e.message}",
                    hikes = emptyList()
                )
            }.collect { hikeList ->
                val currentFilters = _filters.value.copy(searchQuery = _searchQuery.value.trim())
                
                loadSpotNames(hikeList)
                
                val hasSearchQuery = currentFilters.searchQuery.isNotEmpty()
                val hasActiveFilters = currentFilters.hasActiveFilters
                val currentShowFilters = _uiState.value.showFilters
                val currentIsSearchActive = _uiState.value.isSearchActive
                
                _uiState.value = _uiState.value.copy(
                    hikes = hikeList,
                    isLoading = false,
                    error = null,
                    filters = currentFilters,
                    isSearchActive = hasSearchQuery || currentIsSearchActive,
                    showFilters = if (hasSearchQuery || hasActiveFilters || currentIsSearchActive) true else currentShowFilters
                )
            }
        }
    }


    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        val hasQuery = query.isNotEmpty()
        val hasActiveFilters = _filters.value.hasActiveFilters
        
        _uiState.value = _uiState.value.copy(
            isSearchActive = hasQuery,
            showFilters = if (hasQuery || hasActiveFilters) true else _uiState.value.showFilters
        )
    }

    fun updateFilters(filters: HikeFilters) {
        _filters.value = filters
        _uiState.value = _uiState.value.copy(filters = filters)
    }

    fun clearAllFilters() {
        _filters.value = HikeFilters()
        _searchQuery.value = ""
        _uiState.value = _uiState.value.copy(
            filters = HikeFilters(),
            showFilters = false,
            isSearchActive = false
        )
    }

    fun toggleFiltersVisibility() {
        _uiState.value = _uiState.value.copy(
            showFilters = !_uiState.value.showFilters
        )
    }

    fun showFilters() {
        _uiState.value = _uiState.value.copy(
            showFilters = true,
            isSearchActive = true
        )
    }

    fun hideFilters() {
        // Only hide if there are no active filters and no search query
        if (!_filters.value.hasActiveFilters && _searchQuery.value.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                showFilters = false,
                isSearchActive = false
            )
        }
    }

    fun clearDatabase() {
        viewModelScope.launch {
            try {
                hikeRepository.deleteAllHikes()
                hikeRepository.deleteAllObservations()
                // The Flow collection in init will automatically update the UI when database changes
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Failed to clear database"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /**
     * Load spot names for hikes that have coordinates
     * This creates a map of hikeId -> spotName for efficient lookup
     */
    private fun loadSpotNames(hikes: List<Hike>) {
        viewModelScope.launch {
            try {
                val spotNamesMap = mutableMapOf<String, String>()
                
                // For each hike with coordinates, find the spot name
                hikes.forEach { hike ->
                    if (hike.destLat != null && hike.destLng != null) {
                        try {
                            val spots = spotRepository.findNearby(hike.destLat, hike.destLng)
                            val spot = spots.firstOrNull()
                            spot?.name?.let { name ->
                                spotNamesMap[hike.id] = name
                            }
                        } catch (e: Exception) {
                            // Silently fail for individual spot lookups
                            // This prevents one bad lookup from breaking the entire list
                        }
                    }
                }
                
                // Update UI state with spot names
                _uiState.value = _uiState.value.copy(spotNames = spotNamesMap)
            } catch (e: Exception) {
                // Silently fail - don't break the UI if spot loading fails
                // The cards will just show the placeholder location
            }
        }
    }
}

class MainViewModelFactory(
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(hikeRepository, spotRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
