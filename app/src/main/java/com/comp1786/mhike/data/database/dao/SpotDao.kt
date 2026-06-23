package com.comp1786.mhike.data.database.dao

import androidx.room.*
import com.comp1786.mhike.data.database.entities.Spot
import kotlinx.coroutines.flow.Flow

@Dao
interface SpotDao {

    @Query("SELECT * FROM spots ORDER BY created_iso DESC")
    fun getAllSpots(): Flow<List<Spot>>

    @Query("SELECT * FROM spots WHERE id = :id")
    suspend fun getSpotById(id: String): Spot?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpot(spot: Spot)

    @Delete
    suspend fun deleteSpot(spot: Spot)

    @Query("DELETE FROM spots WHERE id = :id")
    suspend fun deleteSpotById(id: String)

    @Query("DELETE FROM spots")
    suspend fun deleteAllSpots()

    /**
     * Find spots near the given coordinates (within 0.0001 degrees ~11 meters)
     * Used for duplicate detection when importing shared spots
     */
    @Query("SELECT * FROM spots WHERE ABS(lat - :lat) < 0.0001 AND ABS(lng - :lng) < 0.0001")
    suspend fun findNearby(lat: Double, lng: Double): List<Spot>

    /**
     * Find spots by exact name
     * Used for duplicate detection when importing shared spots
     */
    @Query("SELECT * FROM spots WHERE name = :name")
    suspend fun findByName(name: String): List<Spot>
}

