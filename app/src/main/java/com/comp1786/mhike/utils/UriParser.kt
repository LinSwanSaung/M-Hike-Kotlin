package com.comp1786.mhike.utils

import android.net.Uri
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.HikeDifficulty
import com.comp1786.mhike.data.database.entities.Spot
import java.net.URLDecoder

/**
 * Safe URI parameter parsing for deep links
 * Validates and parses parameters from mhike:// URIs
 */
object UriParser {
    
    private const val MAX_STRING_LENGTH = 500
    private const val MIN_LAT = -90.0
    private const val MAX_LAT = 90.0
    private const val MIN_LNG = -180.0
    private const val MAX_LNG = 180.0
    private const val MIN_LENGTH = 0.0
    private const val MAX_LENGTH = 10000.0
    private const val MIN_RATING = 0.0f
    private const val MAX_RATING = 5.0f
    
    /**
     * Parse a Spot from URI parameters
     * Returns null if required parameters are missing or invalid
     */
    fun parseSpotFromUri(uri: Uri): Spot? {
        return try {
            val name = decodeParameter(uri.getQueryParameter("name"))
                ?: return null
            
            if (name.isBlank() || name.length > MAX_STRING_LENGTH) {
                return null
            }
            
            val lat = parseDouble(uri.getQueryParameter("lat"))
                ?: return null
            
            if (lat < MIN_LAT || lat > MAX_LAT) {
                return null
            }
            
            val lng = parseDouble(uri.getQueryParameter("lng"))
                ?: return null
            
            if (lng < MIN_LNG || lng > MAX_LNG) {
                return null
            }
            
            val note = decodeParameter(uri.getQueryParameter("note"))
                ?.takeIf { it.isNotBlank() && it.length <= MAX_STRING_LENGTH }
            
            // Create spot with current timestamp
            Spot(
                name = name,
                lat = lat,
                lng = lng,
                note = note,
                createdIso = DateUtils.getCurrentDateTimeIso()
            )
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Parse a Hike from URI parameters
     * Returns null if required parameters are missing or invalid
     */
    fun parseHikeFromUri(uri: Uri): Hike? {
        return try {
            val name = decodeParameter(uri.getQueryParameter("name"))
                ?: return null
            
            if (name.isBlank() || name.length > MAX_STRING_LENGTH) {
                return null
            }
            
            val location = decodeParameter(uri.getQueryParameter("location"))
                ?: return null
            
            if (location.isBlank() || location.length > MAX_STRING_LENGTH) {
                return null
            }
            
            val date = decodeParameter(uri.getQueryParameter("date"))
                ?: return null
            
            // Validate date format (yyyy-MM-dd)
            if (!isValidDate(date)) {
                return null
            }
            
            val length = parseDouble(uri.getQueryParameter("length"))
                ?: return null
            
            if (length < MIN_LENGTH || length > MAX_LENGTH) {
                return null
            }
            
            val difficulty = decodeParameter(uri.getQueryParameter("difficulty"))
                ?: return null
            
            // Validate difficulty
            val hikeDifficulty = when (difficulty) {
                "Easy" -> HikeDifficulty.EASY
                "Medium" -> HikeDifficulty.MEDIUM
                "Hard" -> HikeDifficulty.HARD
                else -> return null
            }
            
            val parking = parseInt(uri.getQueryParameter("parking")) ?: 0
            if (parking != 0 && parking != 1) {
                return null
            }
            
            val rating = parseFloat(uri.getQueryParameter("rating")) ?: 0f
            if (rating < MIN_RATING || rating > MAX_RATING) {
                return null
            }
            
            // Optional fields
            val description = decodeParameter(uri.getQueryParameter("description"))
                ?.takeIf { it.isNotBlank() && it.length <= MAX_STRING_LENGTH }
            
            val terrainType = decodeParameter(uri.getQueryParameter("terrain"))
                ?.takeIf { it.isNotBlank() && it.length <= MAX_STRING_LENGTH }
            
            val estimatedDuration = decodeParameter(uri.getQueryParameter("duration"))
                ?.takeIf { it.isNotBlank() && it.length <= MAX_STRING_LENGTH }
            
            val destLat = parseDouble(uri.getQueryParameter("destLat"))
                ?.takeIf { it >= MIN_LAT && it <= MAX_LAT }
            
            val destLng = parseDouble(uri.getQueryParameter("destLng"))
                ?.takeIf { it >= MIN_LNG && it <= MAX_LNG }
            
            Hike(
                name = name,
                location = location,
                dateIso = date,
                parking = parking,
                lengthKm = length,
                difficulty = hikeDifficulty.displayName,
                rating = rating,
                description = description,
                terrainType = terrainType,
                estimatedDuration = estimatedDuration,
                photoUri = null, // Never share photos
                destLat = destLat,
                destLng = destLng
            )
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Safely decode URL-encoded parameter
     */
    private fun decodeParameter(encoded: String?): String? {
        if (encoded == null) return null
        return try {
            URLDecoder.decode(encoded, "UTF-8")
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Safely parse double from string
     */
    private fun parseDouble(value: String?): Double? {
        if (value == null) return null
        return value.toDoubleOrNull()
    }
    
    /**
     * Safely parse float from string
     */
    private fun parseFloat(value: String?): Float? {
        if (value == null) return null
        return value.toFloatOrNull()
    }
    
    /**
     * Safely parse int from string
     */
    private fun parseInt(value: String?): Int? {
        if (value == null) return null
        return value.toIntOrNull()
    }
    
    /**
     * Validate date format (yyyy-MM-dd)
     */
    private fun isValidDate(date: String): Boolean {
        return try {
            val parts = date.split("-")
            if (parts.size != 3) return false
            
            val year = parts[0].toIntOrNull() ?: return false
            val month = parts[1].toIntOrNull() ?: return false
            val day = parts[2].toIntOrNull() ?: return false
            
            // Basic validation
            year in 1900..2100 && month in 1..12 && day in 1..31
        } catch (e: Exception) {
            false
        }
    }
}

