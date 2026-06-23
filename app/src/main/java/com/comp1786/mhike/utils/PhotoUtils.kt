package com.comp1786.mhike.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object PhotoUtils {

    /**
     * Create a temporary file for capturing photos
     */
    fun createImageFile(context: Context): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val imageFileName = "HIKE_${timeStamp}_"
        val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(imageFileName, ".jpg", storageDir)
    }

    /**
     * Get URI for a file using FileProvider
     */
    fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Create intent for capturing photo with camera
     */
    fun createCameraIntent(context: Context, outputFileUri: Uri): Intent {
        return Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, outputFileUri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
    }

    /**
     * Create intent for selecting photo from gallery
     */
    fun createGalleryIntent(): Intent {
        return Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
    }

    /**
     * Check if camera intent can be resolved
     */
    fun isCameraAvailable(context: Context): Boolean {
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        return cameraIntent.resolveActivity(context.packageManager) != null
    }

    /**
     * Check if gallery intent can be resolved
     */
    fun isGalleryAvailable(context: Context): Boolean {
        val galleryIntent = createGalleryIntent()
        return galleryIntent.resolveActivity(context.packageManager) != null
    }

    /**
     * Delete a file safely
     */
    fun deleteFile(file: File): Boolean {
        return try {
            if (file.exists()) {
                file.delete()
            } else {
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Delete a file by URI
     */
    fun deleteFile(context: Context, uri: Uri): Boolean {
        return try {
            val file = File(uri.path ?: return false)
            deleteFile(file)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Get file size in bytes
     */
    fun getFileSize(file: File): Long {
        return if (file.exists()) file.length() else 0L
    }

    /**
     * Get file size in a human-readable format
     */
    fun getFileSizeFormatted(file: File): String {
        val bytes = getFileSize(file)
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "${bytes / (1024 * 1024)} MB"
        }
    }

    /**
     * Check if file exists and is a valid image
     */
    fun isValidImageFile(file: File): Boolean {
        if (!file.exists() || !file.isFile) return false

        val validExtensions = listOf("jpg", "jpeg", "png", "webp")
        val extension = file.extension.lowercase()
        return extension in validExtensions
    }

    /**
     * Check if URI points to a valid image
     */
    fun isValidImageUri(context: Context, uri: Uri): Boolean {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            inputStream?.use { true } ?: false
        } catch (e: Exception) {
            false
        }
    }
}
