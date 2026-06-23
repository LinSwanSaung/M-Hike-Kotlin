package com.comp1786.mhike.data.repository

import com.comp1786.mhike.data.database.dao.SpotDao
import com.comp1786.mhike.data.database.entities.Spot
import kotlinx.coroutines.flow.Flow

class SpotRepository(
    private val spotDao: SpotDao
) {
    fun getAllSpots(): Flow<List<Spot>> = spotDao.getAllSpots()

    suspend fun getSpotById(id: String): Spot? = spotDao.getSpotById(id)

    suspend fun insertSpot(spot: Spot) = spotDao.insertSpot(spot)

    suspend fun deleteSpot(spot: Spot) = spotDao.deleteSpot(spot)

    suspend fun deleteSpotById(id: String) = spotDao.deleteSpotById(id)

    suspend fun deleteAllSpots() = spotDao.deleteAllSpots()

    /**
     * Find spots near the given coordinates
     * Used for duplicate detection when importing shared spots
     */
    suspend fun findNearby(lat: Double, lng: Double): List<Spot> = spotDao.findNearby(lat, lng)

    /**
     * Find spots by exact name
     * Used for duplicate detection when importing shared spots
     */
    suspend fun findByName(name: String): List<Spot> = spotDao.findByName(name)

    /**
     * Check if a spot is a duplicate based on coordinates or name
     * Returns a list of duplicate spots found
     */
    suspend fun checkDuplicate(spot: Spot): List<Spot> {
        val nearby = findNearby(spot.lat, spot.lng)
        val byName = findByName(spot.name)
        
        // Combine and remove duplicates by ID
        val allDuplicates = (nearby + byName).distinctBy { it.id }
        return allDuplicates.filter { it.id != spot.id } // Exclude the spot itself if it exists
    }
}

