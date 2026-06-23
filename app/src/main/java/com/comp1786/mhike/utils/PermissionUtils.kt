package com.comp1786.mhike.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object PermissionUtils {

    // Camera permissions
    const val CAMERA_PERMISSION = Manifest.permission.CAMERA

    // Storage permissions - different for different Android versions
    val STORAGE_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
    }

    /**
     * Check if camera permission is granted
     */
    fun isCameraPermissionGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            CAMERA_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Check if storage permissions are granted
     */
    fun isStoragePermissionGranted(context: Context): Boolean {
        return STORAGE_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Get all required permissions for photo capture and storage
     */
    fun getPhotoPermissions(): Array<String> {
        return arrayOf(CAMERA_PERMISSION) + STORAGE_PERMISSIONS
    }

    /**
     * Check if all photo-related permissions are granted
     */
    fun arePhotoPermissionsGranted(context: Context): Boolean {
        return isCameraPermissionGranted(context) && isStoragePermissionGranted(context)
    }

    /**
     * Get missing permissions from a list of required permissions
     */
    fun getMissingPermissions(context: Context, permissions: Array<String>): List<String> {
        return permissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Check if we should show rationale for any of the given permissions
     */
    fun shouldShowRationale(
        activity: androidx.activity.ComponentActivity,
        permissions: Array<String>
    ): Boolean {
        return permissions.any { permission ->
            activity.shouldShowRequestPermissionRationale(permission)
        }
    }
}
