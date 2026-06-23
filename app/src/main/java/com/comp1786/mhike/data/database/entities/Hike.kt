package com.comp1786.mhike.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "hikes")
data class Hike(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "location")
    val location: String,

    @ColumnInfo(name = "date_iso")
    val dateIso: String,

    @ColumnInfo(name = "parking")
    val parking: Int, // 0 = No, 1 = Yes

    @ColumnInfo(name = "length_km")
    val lengthKm: Double,

    @ColumnInfo(name = "difficulty")
    val difficulty: String, // Easy, Medium, Hard

    @ColumnInfo(name = "description")
    val description: String? = null,

    @ColumnInfo(name = "terrain_type")
    val terrainType: String? = null,

    @ColumnInfo(name = "estimated_duration")
    val estimatedDuration: String? = null,

    @ColumnInfo(name = "photo_uri")
    val photoUri: String? = null,

    @ColumnInfo(name = "rating")
    val rating: Float = 0f, // 0.0 to 5.0 stars

    @ColumnInfo(name = "dest_lat")
    val destLat: Double? = null,

    @ColumnInfo(name = "dest_lng")
    val destLng: Double? = null,

    // Session tracking fields
    @ColumnInfo(name = "start_time_iso")
    val startTimeIso: String? = null,

    @ColumnInfo(name = "end_time_iso")
    val endTimeIso: String? = null,

    @ColumnInfo(name = "tracked_distance")
    val trackedDistance: Double? = null, // in kilometers

    @ColumnInfo(name = "tracked_duration")
    val trackedDuration: Long? = null, // in seconds

    @ColumnInfo(name = "is_tracked")
    val isTracked: Boolean = false,

    // Manual logbook fields
    @ColumnInfo(name = "weather")
    val weather: String? = null,

    @ColumnInfo(name = "trail_conditions")
    val trailConditions: String? = null,

    @ColumnInfo(name = "companions")
    val companions: String? = null,

    @ColumnInfo(name = "elevation_gain")
    val elevationGain: Double? = null, // meters

    @ColumnInfo(name = "notes")
    val notes: String? = null
)

enum class HikeDifficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}
