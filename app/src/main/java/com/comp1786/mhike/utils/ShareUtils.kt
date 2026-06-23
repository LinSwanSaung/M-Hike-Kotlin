package com.comp1786.mhike.utils

import android.net.Uri
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Spot

/**
 * Utility functions for generating share links for Spots and Hikes
 */
object ShareUtils {
    
    private const val SCHEME = "mhike"
    private const val HOST_SPOT = "spot"
    private const val HOST_HIKE = "hike"
    
    /**
     * Generate a shareable deep link for a Spot
     * Excludes photo_path and other sensitive data
     */
    fun generateSpotShareLink(spot: Spot): String {
        val uri = Uri.Builder()
            .scheme(SCHEME)
            .authority(HOST_SPOT)
            .appendQueryParameter("name", spot.name)
            .appendQueryParameter("lat", spot.lat.toString())
            .appendQueryParameter("lng", spot.lng.toString())
        
        // Only include note if it exists and is not empty
        spot.note?.takeIf { it.isNotBlank() }?.let { note ->
            uri.appendQueryParameter("note", note)
        }
        
        return uri.build().toString()
    }
    
    /**
     * Generate a shareable deep link for a Hike
     * Excludes photo_uri, observations, and other sensitive data
     */
    fun generateHikeShareLink(hike: Hike): String {
        val uri = Uri.Builder()
            .scheme(SCHEME)
            .authority(HOST_HIKE)
            .appendQueryParameter("name", hike.name)
            .appendQueryParameter("location", hike.location)
            .appendQueryParameter("date", hike.dateIso)
            .appendQueryParameter("length", hike.lengthKm.toString())
            .appendQueryParameter("difficulty", hike.difficulty)
            .appendQueryParameter("parking", hike.parking.toString())
            .appendQueryParameter("rating", hike.rating.toString())
        
        // Optional fields - only include if they exist and are not empty
        hike.description?.takeIf { it.isNotBlank() }?.let { desc ->
            uri.appendQueryParameter("description", desc)
        }
        
        hike.terrainType?.takeIf { it.isNotBlank() }?.let { terrain ->
            uri.appendQueryParameter("terrain", terrain)
        }
        
        hike.estimatedDuration?.takeIf { it.isNotBlank() }?.let { duration ->
            uri.appendQueryParameter("duration", duration)
        }
        
        // Destination coordinates (if available)
        hike.destLat?.let { lat ->
            uri.appendQueryParameter("destLat", lat.toString())
        }
        
        hike.destLng?.let { lng ->
            uri.appendQueryParameter("destLng", lng.toString())
        }
        
        return uri.build().toString()
    }
    
    /**
     * Validate that a share link is properly formatted
     */
    fun isValidShareLink(uriString: String): Boolean {
        return try {
            val uri = Uri.parse(uriString)
            uri.scheme == SCHEME && (uri.host == HOST_SPOT || uri.host == HOST_HIKE)
        } catch (e: Exception) {
            false
        }
    }
}

