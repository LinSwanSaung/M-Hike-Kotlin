package com.comp1786.mhike.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.comp1786.mhike.data.database.AppDatabase
import com.comp1786.mhike.data.database.dao.HikeDao
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@RunWith(AndroidJUnit4::class)
class HikeDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var hikeDao: HikeDao

    @Before
    fun createDb() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        hikeDao = database.hikeDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun insertAndGetHike() = runTest {
        // Given
        val hike = createTestHike(
            name = "Test Hike",
            location = "Test Location",
            difficulty = HikeDifficulty.MEDIUM
        )

        // When
        hikeDao.insertHike(hike)
        val retrievedHike = hikeDao.getHikeById(hike.id)

        // Then
        assertNotNull(retrievedHike)
        assertEquals(hike.name, retrievedHike!!.name)
        assertEquals(hike.location, retrievedHike.location)
        assertEquals(hike.difficulty, retrievedHike.difficulty)
        assertEquals(hike.lengthKm, retrievedHike.lengthKm, 0.01)
    }

    @Test
    fun getAllHikesOrderedByDateDesc() = runTest {
        // Given
        val hike1 = createTestHike(name = "Hike 1", date = "2024-01-01")
        val hike2 = createTestHike(name = "Hike 2", date = "2024-01-02")
        val hike3 = createTestHike(name = "Hike 3", date = "2024-01-03")

        // When
        hikeDao.insertHike(hike1)
        hikeDao.insertHike(hike3) // Insert out of order
        hikeDao.insertHike(hike2)

        val hikes = hikeDao.getAllHikes().first()

        // Then
        assertEquals(3, hikes.size)
        assertEquals("Hike 3", hikes[0].name) // Most recent first
        assertEquals("Hike 2", hikes[1].name)
        assertEquals("Hike 1", hikes[2].name)
    }

    @Test
    fun searchHikesByName() = runTest {
        // Given
        val hike1 = createTestHike(name = "Mountain Trail")
        val hike2 = createTestHike(name = "Beach Walk")
        val hike3 = createTestHike(name = "Mountain Peak")

        hikeDao.insertHike(hike1)
        hikeDao.insertHike(hike2)
        hikeDao.insertHike(hike3)

        // When
        val mountainHikes = hikeDao.searchHikesByName("Mountain").first()
        val beachHikes = hikeDao.searchHikesByName("Beach").first()
        val trailHikes = hikeDao.searchHikesByName("Trail").first()

        // Then
        assertEquals(2, mountainHikes.size)
        assertEquals(1, beachHikes.size)
        assertEquals(1, trailHikes.size)
        assertEquals("Beach Walk", beachHikes[0].name)
    }

    @Test
    fun filterHikesByDifficulty() = runTest {
        // Given
        val easyHike = createTestHike(name = "Easy Hike", difficulty = HikeDifficulty.EASY)
        val mediumHike = createTestHike(name = "Medium Hike", difficulty = HikeDifficulty.MEDIUM)
        val hardHike = createTestHike(name = "Hard Hike", difficulty = HikeDifficulty.HARD)

        hikeDao.insertHike(easyHike)
        hikeDao.insertHike(mediumHike)
        hikeDao.insertHike(hardHike)

        // When
        val easyHikes = hikeDao.getFilteredHikes(
            nameQuery = null,
            locationQuery = null,
            dateFrom = null,
            dateTo = null,
            minLength = null,
            maxLength = null,
            difficulties = listOf(HikeDifficulty.EASY.displayName),
            parking = null
        ).first()

        // Then
        assertEquals(1, easyHikes.size)
        assertEquals("Easy Hike", easyHikes[0].name)
    }

    @Test
    fun updateHike() = runTest {
        // Given
        val originalHike = createTestHike(name = "Original Name")
        hikeDao.insertHike(originalHike)

        // When
        val updatedHike = originalHike.copy(name = "Updated Name")
        hikeDao.updateHike(updatedHike)
        val retrievedHike = hikeDao.getHikeById(originalHike.id)

        // Then
        assertNotNull(retrievedHike)
        assertEquals("Updated Name", retrievedHike!!.name)
    }

    @Test
    fun deleteHike() = runTest {
        // Given
        val hike = createTestHike()
        hikeDao.insertHike(hike)

        // When
        hikeDao.deleteHike(hike)
        val retrievedHike = hikeDao.getHikeById(hike.id)

        // Then
        assertNull(retrievedHike)
    }

    @Test
    fun deleteAllHikes() = runTest {
        // Given
        val hike1 = createTestHike(name = "Hike 1")
        val hike2 = createTestHike(name = "Hike 2")
        hikeDao.insertHike(hike1)
        hikeDao.insertHike(hike2)

        // When
        hikeDao.deleteAllHikes()
        val allHikes = hikeDao.getAllHikes().first()

        // Then
        assertTrue(allHikes.isEmpty())
    }

    private fun createTestHike(
        name: String = "Test Hike",
        location: String = "Test Location",
        date: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
        difficulty: HikeDifficulty = HikeDifficulty.EASY,
        lengthKm: Double = 5.0
    ): Hike {
        return Hike(
            name = name,
            location = location,
            dateIso = date,
            parking = 1,
            lengthKm = lengthKm,
            difficulty = difficulty.displayName,
            description = "Test description",
            terrainType = "Test terrain",
            estimatedDuration = "2 hours"
        )
    }
}
