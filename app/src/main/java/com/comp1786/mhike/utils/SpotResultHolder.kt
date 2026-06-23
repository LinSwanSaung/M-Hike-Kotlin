package com.comp1786.mhike.utils

object SpotResultHolder {
    var onSpotSavedCallback: ((Double, Double, String) -> Unit)? = null
    
    fun setCallback(callback: (Double, Double, String) -> Unit) {
        onSpotSavedCallback = callback
    }
    
    fun clearCallback() {
        onSpotSavedCallback = null
    }
    
    fun invokeCallback(lat: Double, lng: Double, name: String) {
        // Invoke the callback if it exists
        // This will update the ViewModel in the previous screen
        val callback = onSpotSavedCallback
        if (callback != null) {
            try {
                println("M-Hike: SpotResultHolder invoking callback - lat: $lat, lng: $lng, name: $name")
                callback(lat, lng, name)
                println("M-Hike: SpotResultHolder callback invoked successfully")
            } catch (e: Exception) {
                // Log error but don't crash
                println("M-Hike: Error invoking spot saved callback: ${e.message}")
                e.printStackTrace()
            } finally {
                // Always clear the callback after invoking to prevent reuse
                clearCallback()
            }
        } else {
            println("M-Hike: SpotResultHolder callback is null - cannot invoke")
        }
    }
}

