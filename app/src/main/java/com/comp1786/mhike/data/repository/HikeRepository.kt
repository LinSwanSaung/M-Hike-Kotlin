package com.comp1786.mhike.data.repository

import com.comp1786.mhike.data.database.dao.HikeDao
import com.comp1786.mhike.data.database.dao.ObservationDao
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Observation
import kotlinx.coroutines.flow.Flow

class HikeRepository(
    private val hikeDao: HikeDao,
    private val observationDao: ObservationDao
) {

    // Hike operations
    fun getAllHikes(): Flow<List<Hike>> = hikeDao.getAllHikes()

    suspend fun getHikeById(id: String): Hike? = hikeDao.getHikeById(id)

    /**
     * Observe a single hike by ID as a Flow
     * Automatically emits when the hike is updated in the database
     */
    fun observeHikeById(id: String): Flow<Hike?> = hikeDao.observeHikeById(id)

    fun searchHikesByName(query: String): Flow<List<Hike>> = hikeDao.searchHikesByName(query)

    fun getFilteredHikes(
        nameQuery: String? = null,
        locationQuery: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        minLength: Double? = null,
        maxLength: Double? = null,
        difficulties: List<String>? = null,
        parking: Int? = null
    ): Flow<List<Hike>> {
        return if (difficulties != null && difficulties.isNotEmpty()) {
            hikeDao.getFilteredHikesWithDifficulty(
                nameQuery, locationQuery, dateFrom, dateTo, minLength, maxLength, difficulties, parking
            )
        } else {
            hikeDao.getFilteredHikesWithoutDifficulty(
                nameQuery, locationQuery, dateFrom, dateTo, minLength, maxLength, parking
            )
        }
    }

    suspend fun insertHike(hike: Hike) = hikeDao.insertHike(hike)

    suspend fun updateHike(hike: Hike) = hikeDao.updateHike(hike)

    suspend fun deleteHike(hike: Hike) = hikeDao.deleteHike(hike)

    suspend fun deleteAllHikes() = hikeDao.deleteAllHikes()

    suspend fun getHikeCount(): Int = hikeDao.getHikeCount()

    // Observation operations
    fun getObservationsForHike(hikeId: String): Flow<List<Observation>> =
        observationDao.getObservationsForHike(hikeId)

    suspend fun getObservationById(id: String): Observation? = observationDao.getObservationById(id)

    suspend fun insertObservation(observation: Observation) = observationDao.insertObservation(observation)

    suspend fun updateObservation(observation: Observation) = observationDao.updateObservation(observation)

    suspend fun deleteObservation(observation: Observation) = observationDao.deleteObservation(observation)

    suspend fun deleteObservationsForHike(hikeId: String) = observationDao.deleteObservationsForHike(hikeId)

    suspend fun deleteAllObservations() = observationDao.deleteAllObservations()

    /**
     * Find hikes with destination coordinates near the given coordinates
     * Used for duplicate detection when importing shared hikes
     */
    suspend fun findNearby(lat: Double, lng: Double): List<Hike> = hikeDao.findNearby(lat, lng)

    /**
     * Find hikes by name and location
     * Used for duplicate detection when importing shared hikes
     */
    suspend fun findByNameAndLocation(name: String, location: String): List<Hike> = 
        hikeDao.findByNameAndLocation(name, location)

    /**
     * Check if a hike is a duplicate based on coordinates, name, or location
     * Returns a list of duplicate hikes found
     */
    suspend fun checkDuplicate(hike: Hike): List<Hike> {
        val duplicates = mutableListOf<Hike>()
        
        // Check by name and location (most reliable)
        val byNameAndLocation = findByNameAndLocation(hike.name, hike.location)
        duplicates.addAll(byNameAndLocation)
        
        // Check by destination coordinates if available
        if (hike.destLat != null && hike.destLng != null) {
            val nearby = findNearby(hike.destLat, hike.destLng)
            duplicates.addAll(nearby)
        }
        
        // Remove duplicates by ID and exclude the hike itself if it exists
        return duplicates.distinctBy { it.id }.filter { it.id != hike.id }
    }
}
