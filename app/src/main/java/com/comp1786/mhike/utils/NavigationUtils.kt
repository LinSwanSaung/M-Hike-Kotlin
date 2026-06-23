package com.comp1786.mhike.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object NavigationUtils {
    /**
     * Open navigation to the specified coordinates using the default navigation app
     * Tries multiple navigation URI schemes for maximum compatibility:
     * 1. Google Maps navigation (if installed)
     * 2. Generic geo URI (works with most navigation apps including OSM-based apps)
     * 3. Google Maps web as fallback
     */
    fun openNavigation(context: Context, latitude: Double, longitude: Double, label: String? = null) {
        try {
            // First, try Google Maps navigation (most common)
            if (tryGoogleMapsNavigation(context, latitude, longitude)) {
                return
            }
            
            // Second, try Waze navigation (if installed)
            if (tryWazeNavigation(context, latitude, longitude)) {
                return
            }
            
            // Third, try geo URI (works with many map apps including OSM-based apps like OsmAnd)
            // Most apps will allow user to start navigation from the location view
            if (tryGeoUri(context, latitude, longitude, label)) {
                return
            }
            
            // Last resort: Google Maps web with directions
            openGoogleMapsWeb(context, latitude, longitude, label)
        } catch (e: Exception) {
            // If all else fails, try web fallback
            openGoogleMapsWeb(context, latitude, longitude, label)
        }
    }
    
    /**
     * Try to open Google Maps app with turn-by-turn navigation
     */
    private fun tryGoogleMapsNavigation(context: Context, latitude: Double, longitude: Double): Boolean {
        return try {
            val uri = Uri.parse("google.navigation:q=$latitude,$longitude")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.google.android.apps.maps")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Try Waze navigation (if installed)
     */
    private fun tryWazeNavigation(context: Context, latitude: Double, longitude: Double): Boolean {
        return try {
            val uri = Uri.parse("waze://?ll=$latitude,$longitude&navigate=yes")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Try geo URI (works with many map apps, may open in viewing mode)
     */
    private fun tryGeoUri(context: Context, latitude: Double, longitude: Double, label: String?): Boolean {
        return try {
            val geoUri = if (label != null) {
                // Encode label properly
                Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
            } else {
                Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
            }
            
            val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Fallback to Google Maps web with directions
     */
    private fun openGoogleMapsWeb(context: Context, latitude: Double, longitude: Double, label: String?) {
        try {
            // Use Google Maps directions API in web browser
            val encodedLabel = if (label != null) {
                Uri.encode(label)
            } else {
                ""
            }
            
            val url = if (encodedLabel.isNotEmpty()) {
                "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude&destination_place_id=$encodedLabel"
            } else {
                "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"
            }
            
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                Toast.makeText(
                    context,
                    "No navigation app available. Please install a maps app.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Unable to open navigation",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    /**
     * Open the location in a map viewer (not navigation)
     */
    fun openMap(context: Context, latitude: Double, longitude: Double, label: String? = null) {
        try {
            val uri = if (label != null) {
                Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
            } else {
                Uri.parse("geo:$latitude,$longitude")
            }
            
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                // Fallback to Google Maps web
                val url = "https://www.google.com/maps?q=$latitude,$longitude"
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Unable to open maps",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

