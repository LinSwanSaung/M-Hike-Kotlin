package com.comp1786.mhike.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object ReverseGeocoder {
    private const val NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org/reverse"
    private const val USER_AGENT = "M-Hike Android App"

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
     * Reverse geocode coordinates to address/place name
     * Returns null if network unavailable or request fails
     */
    suspend fun reverseGeocode(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable(context)) {
            return@withContext null
        }

        try {
            val url = URL("$NOMINATIM_BASE_URL?format=json&lat=$latitude&lon=$longitude&zoom=18&addressdetails=1")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                reader.close()

                val jsonResponse = JSONObject(response.toString())
                val address = jsonResponse.optJSONObject("address")
                
                // Try to get a meaningful name from the address
                val displayName = jsonResponse.optString("display_name", "")
                if (displayName.isNotEmpty()) {
                    // Extract first part of display name (usually the most relevant)
                    return@withContext displayName.split(",").firstOrNull()?.trim() ?: displayName
                }
                
                // Fallback: try to get name, road, or village from address object
                address?.let { addr ->
                    listOf("name", "road", "village", "town", "city", "county")
                        .firstOrNull { addr.has(it) }
                        ?.let { addr.getString(it) }
                        ?.let { return@withContext it }
                }
            }
            null
        } catch (e: Exception) {
            // Gracefully degrade - return null on any error
            e.printStackTrace()
            null
        }
    }
}

