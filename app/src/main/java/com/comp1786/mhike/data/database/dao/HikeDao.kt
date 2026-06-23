package com.comp1786.mhike.data.database.dao

import androidx.room.*
import com.comp1786.mhike.data.database.entities.Hike
import kotlinx.coroutines.flow.Flow

@Dao
interface HikeDao {

    @Query("SELECT * FROM hikes ORDER BY date_iso DESC")
    fun getAllHikes(): Flow<List<Hike>>

    @Query("SELECT * FROM hikes WHERE id = :id")
    suspend fun getHikeById(id: String): Hike?

    /**
     * Observe a single hike by ID as a Flow
     * Automatically emits when the hike is updated in the database
     */
    @Query("SELECT * FROM hikes WHERE id = :id")
    fun observeHikeById(id: String): Flow<Hike?>

    @Query("SELECT * FROM hikes WHERE name LIKE '%' || :query || '%' ORDER BY date_iso DESC")
    fun searchHikesByName(query: String): Flow<List<Hike>>

    @Query("""
        SELECT * FROM hikes 
        WHERE (:nameQuery IS NULL OR :nameQuery = '' OR name LIKE '%' || :nameQuery || '%')
        AND (:locationQuery IS NULL OR :locationQuery = '' OR location LIKE '%' || :locationQuery || '%')
        AND (:dateFrom IS NULL OR date_iso >= :dateFrom)
        AND (:dateTo IS NULL OR date_iso <= :dateTo)
        AND (:minLength IS NULL OR length_km >= :minLength)
        AND (:maxLength IS NULL OR length_km <= :maxLength)
        AND (:parking IS NULL OR parking = :parking)
        ORDER BY date_iso DESC
    """)
    fun getFilteredHikesWithoutDifficulty(
        nameQuery: String?,
        locationQuery: String?,
        dateFrom: String?,
        dateTo: String?,
        minLength: Double?,
        maxLength: Double?,
        parking: Int?
    ): Flow<List<Hike>>

    @Query("""
        SELECT * FROM hikes 
        WHERE (:nameQuery IS NULL OR :nameQuery = '' OR name LIKE '%' || :nameQuery || '%')
        AND (:locationQuery IS NULL OR :locationQuery = '' OR location LIKE '%' || :locationQuery || '%')
        AND (:dateFrom IS NULL OR date_iso >= :dateFrom)
        AND (:dateTo IS NULL OR date_iso <= :dateTo)
        AND (:minLength IS NULL OR length_km >= :minLength)
        AND (:maxLength IS NULL OR length_km <= :maxLength)
        AND difficulty IN (:difficulties)
        AND (:parking IS NULL OR parking = :parking)
        ORDER BY date_iso DESC
    """)
    fun getFilteredHikesWithDifficulty(
        nameQuery: String?,
        locationQuery: String?,
        dateFrom: String?,
        dateTo: String?,
        minLength: Double?,
        maxLength: Double?,
        difficulties: List<String>,
        parking: Int?
    ): Flow<List<Hike>>

    @Insert
    suspend fun insertHike(hike: Hike)

    @Update
    suspend fun updateHike(hike: Hike)

    @Delete
    suspend fun deleteHike(hike: Hike)

    @Query("DELETE FROM hikes")
    suspend fun deleteAllHikes()

    @Query("SELECT COUNT(*) FROM hikes")
    suspend fun getHikeCount(): Int

    /**
     * Find hikes with destination coordinates near the given coordinates (within 0.0001 degrees ~11 meters)
     * Used for duplicate detection when importing shared hikes
     */
    @Query("""
        SELECT * FROM hikes 
        WHERE dest_lat IS NOT NULL 
        AND dest_lng IS NOT NULL 
        AND ABS(dest_lat - :lat) < 0.0001 
        AND ABS(dest_lng - :lng) < 0.0001
    """)
    suspend fun findNearby(lat: Double, lng: Double): List<Hike>

    /**
     * Find hikes by name and location
     * Used for duplicate detection when importing shared hikes
     */
    @Query("SELECT * FROM hikes WHERE name = :name AND location = :location")
    suspend fun findByNameAndLocation(name: String, location: String): List<Hike>
}
