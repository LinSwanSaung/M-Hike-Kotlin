package com.comp1786.mhike.data.database.dao

import androidx.room.*
import com.comp1786.mhike.data.database.entities.Observation
import kotlinx.coroutines.flow.Flow

@Dao
interface ObservationDao {

    @Query("SELECT * FROM observations WHERE hike_id = :hikeId ORDER BY timestamp_iso DESC")
    fun getObservationsForHike(hikeId: String): Flow<List<Observation>>

    @Query("SELECT * FROM observations WHERE id = :id")
    suspend fun getObservationById(id: String): Observation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObservation(observation: Observation)

    @Update
    suspend fun updateObservation(observation: Observation)

    @Delete
    suspend fun deleteObservation(observation: Observation)

    @Query("DELETE FROM observations WHERE hike_id = :hikeId")
    suspend fun deleteObservationsForHike(hikeId: String)

    @Query("DELETE FROM observations")
    suspend fun deleteAllObservations()
}
