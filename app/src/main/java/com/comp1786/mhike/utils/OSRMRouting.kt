package com.comp1786.mhike.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * OSRM (Open Source Routing Machine) routing utility
 * Fetches routes from OSRM public API for hiking/walking navigation
 */
object OSRMRouting {
    // OSRM public server endpoint
    // Note: OSRM public server uses HTTP (cleartext traffic allowed via network security config)
    private const val OSRM_BASE_URL = "http://router.project-osrm.org/route/v1"
    private const val USER_AGENT = "M-Hike Android App"
    
    // Routing profile: foot (for hiking/walking), driving, cycling, etc.
    enum class Profile(val value: String) {
        FOOT("foot"),      // Best for hiking
        DRIVING("driving"),
        CYCLING("cycling"),
        WALKING("walking")
    }
    
    data class RouteResult(
        val distance: Double,        // Distance in meters
        val duration: Double,        // Duration in seconds
        val geometry: List<GeoPoint>, // Route geometry as GeoPoints
        val distanceText: String,    // Formatted distance (e.g., "5.2 km")
        val durationText: String     // Formatted duration (e.g., "1h 30m")
    )
    
    /**
     * Check if network is available
     */
    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    
    /**
     * Format distance in meters to readable text
     */
    private fun formatDistance(meters: Double): String {
        return when {
            meters >= 1000 -> String.format("%.1f km", meters / 1000)
            else -> String.format("%.0f m", meters)
        }
    }
    
    /**
     * Format duration in seconds to readable text
     */
    private fun formatDuration(seconds: Double): String {
        val hours = (seconds / 3600).toInt()
        val minutes = ((seconds % 3600) / 60).toInt()
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }
    
    /**
     * Get route between two points using OSRM
     * @param from Starting point
     * @param to Destination point
     * @param profile Routing profile (default: FOOT for hiking)
     * @return RouteResult with route information, or null if failed
     */
    suspend fun getRoute(
        context: Context,
        from: GeoPoint,
        to: GeoPoint,
        profile: Profile = Profile.FOOT
    ): RouteResult? = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable(context)) {
            return@withContext null
        }
        
        try {
            // OSRM API format: /route/v1/{profile}/{coordinates}?overview=full&geometries=geojson
            // Coordinates format: lon1,lat1;lon2,lat2
            val coordinates = "${from.longitude},${from.latitude};${to.longitude},${to.latitude}"
            val urlString = "$OSRM_BASE_URL/${profile.value}/$coordinates?overview=full&geometries=geojson"
            
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }
            
            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val response = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                response.append(line)
            }
            reader.close()
            connection.disconnect()
            
            // Parse JSON response
            val jsonResponse = JSONObject(response.toString())
            val routes = jsonResponse.getJSONArray("routes")
            
            if (routes.length() == 0) {
                return@withContext null
            }
            
            val route = routes.getJSONObject(0)
            val distance = route.getDouble("distance") // in meters
            val duration = route.getDouble("duration") // in seconds
            
            // Parse geometry (GeoJSON format)
            val geometry = route.getJSONObject("geometry")
            val coordinatesArray = geometry.getJSONArray("coordinates")
            val geometryPoints = mutableListOf<GeoPoint>()
            
            for (i in 0 until coordinatesArray.length()) {
                val coord = coordinatesArray.getJSONArray(i)
                val lon = coord.getDouble(0)
                val lat = coord.getDouble(1)
                geometryPoints.add(GeoPoint(lat, lon))
            }
            
            return@withContext RouteResult(
                distance = distance,
                duration = duration,
                geometry = geometryPoints,
                distanceText = formatDistance(distance),
                durationText = formatDuration(duration)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
}

