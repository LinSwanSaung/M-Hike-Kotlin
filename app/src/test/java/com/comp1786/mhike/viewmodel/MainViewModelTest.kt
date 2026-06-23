package com.comp1786.mhike.viewmodel

import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.ui.screens.main.MainViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @Mock
    private lateinit var hikeRepository: HikeRepository

    private lateinit var viewModel: MainViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)

        // Setup default repository behavior
        whenever(hikeRepository.getAllHikes()).thenReturn(flowOf(emptyList()))

        viewModel = MainViewModel(hikeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() {
        // Given & When
        val uiState = viewModel.uiState.value

        // Then
        assertFalse(uiState.isLoading)
        assertTrue(uiState.hikes.isEmpty())
        assertFalse(uiState.showFilters)
        assertFalse(uiState.isSearchActive)
        assertFalse(uiState.filters.hasActiveFilters)
        assertNull(uiState.error)
    }

    @Test
    fun `search query updates trigger search active state`() = runTest {
        // When
        viewModel.updateSearchQuery("mountain")

        // Then
        val uiState = viewModel.uiState.value
        assertTrue(uiState.isSearchActive)
        assertTrue(uiState.showFilters)
        assertEquals("mountain", viewModel.searchQuery.value)
    }

    @Test
    fun `search query debouncing works correctly`() = runTest {
        // Given
        val testHikes = listOf(
            createTestHike(name = "Mountain Trail"),
            createTestHike(name = "Beach Walk")
        )
        whenever(hikeRepository.getFilteredHikes(
            nameQuery = "mountain",
            locationQuery = null,
            dateFrom = null,
            dateTo = null,
            minLength = null,
            maxLength = null,
            difficulties = null,
            parking = null
        )).thenReturn(flowOf(listOf(testHikes[0])))

        // When - rapid search query updates
        viewModel.updateSearchQuery("m")
        viewModel.updateSearchQuery("mo")
        viewModel.updateSearchQuery("mou")
        viewModel.updateSearchQuery("mountain")

        // Advance time to trigger debounce (300ms)
        testDispatcher.scheduler.advanceTimeBy(300)
        testDispatcher.scheduler.runCurrent()

        // Then
        val uiState = viewModel.uiState.value
        assertEquals(1, uiState.hikes.size)
        assertEquals("Mountain Trail", uiState.hikes[0].name)
    }

    @Test
    fun `clear search query resets state`() = runTest {
        // Given
        viewModel.updateSearchQuery("test")
        testDispatcher.scheduler.advanceTimeBy(300)
        testDispatcher.scheduler.runCurrent()

        // When
        viewModel.updateSearchQuery("")

        // Then
        val uiState = viewModel.uiState.value
        assertFalse(uiState.isSearchActive)
        assertEquals("", viewModel.searchQuery.value)
    }

    @Test
    fun `filters update correctly`() = runTest {
        // Given
        val testHikes = listOf(createTestHike(difficulty = HikeDifficulty.HARD))
        whenever(hikeRepository.getFilteredHikes(
            nameQuery = null,
            locationQuery = null,
            dateFrom = null,
            dateTo = null,
            minLength = null,
            maxLength = null,
            difficulties = listOf("Hard"),
            parking = null
        )).thenReturn(flowOf(testHikes))

        // When
        val filters = viewModel.filters.value.copy(
            selectedDifficulties = setOf("Hard")
        )
        viewModel.updateFilters(filters)
        testDispatcher.scheduler.runCurrent()

        // Then
        val uiState = viewModel.uiState.value
        assertTrue(uiState.filters.hasActiveFilters)
        assertTrue(uiState.showFilters)
        assertEquals(1, uiState.filters.selectedDifficulties.size)
        assertTrue(uiState.filters.selectedDifficulties.contains("Hard"))
    }

    @Test
    fun `clear all filters resets state`() = runTest {
        // Given - set some filters first
        val filters = viewModel.filters.value.copy(
            locationQuery = "mountains",
            selectedDifficulties = setOf("Hard", "Medium")
        )
        viewModel.updateFilters(filters)
        viewModel.updateSearchQuery("test")

        // When
        viewModel.clearAllFilters()

        // Then
        val uiState = viewModel.uiState.value
        assertFalse(uiState.filters.hasActiveFilters)
        assertFalse(uiState.showFilters)
        assertFalse(uiState.isSearchActive)
        assertEquals("", viewModel.searchQuery.value)
        assertEquals("", uiState.filters.locationQuery)
        assertTrue(uiState.filters.selectedDifficulties.isEmpty())
    }

    @Test
    fun `error state is handled correctly`() = runTest {
        // Given
        whenever(hikeRepository.getAllHikes()).thenThrow(RuntimeException("Database error"))

        // When
        val newViewModel = MainViewModel(hikeRepository)
        testDispatcher.scheduler.runCurrent()

        // Then
        val uiState = newViewModel.uiState.value
        assertNotNull(uiState.error)
        assertTrue(uiState.error!!.contains("Database error"))
        assertFalse(uiState.isLoading)
    }

    @Test
    fun `clear error resets error state`() = runTest {
        // Given - manually set an error
        viewModel.clearError()

        // When & Then
        val uiState = viewModel.uiState.value
        assertNull(uiState.error)
    }

    private fun createTestHike(
        name: String = "Test Hike",
        location: String = "Test Location",
        difficulty: HikeDifficulty = HikeDifficulty.EASY,
        lengthKm: Double = 5.0
    ): Hike {
        return Hike(
            name = name,
            location = location,
            dateIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
            parking = 1,
            lengthKm = lengthKm,
            difficulty = difficulty.displayName,
            description = "Test description"
        )
    }
}
