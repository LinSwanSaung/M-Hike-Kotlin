package com.comp1786.mhike.utils

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*

object DateUtils {

    private val ISO_DATE_FORMATTER = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val ISO_DATETIME_FORMATTER = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
    private val DISPLAY_DATE_FORMATTER = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val DISPLAY_DATETIME_FORMATTER = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())

    /**
     * Format Date to ISO string for database storage
     */
    fun formatDateToIso(date: Date): String {
        return ISO_DATE_FORMATTER.format(date)
    }

    /**
     * Format Date to ISO datetime string for database storage
     */
    fun formatDateTimeToIso(dateTime: Date): String {
        return ISO_DATETIME_FORMATTER.format(dateTime)
    }

    /**
     * Parse ISO date string from database to Date
     */
    fun parseIsoDate(isoString: String): Date? {
        return try {
            ISO_DATE_FORMATTER.parse(isoString)
        } catch (e: ParseException) {
            null
        }
    }

    /**
     * Parse ISO datetime string from database to Date
     */
    fun parseIsoDateTime(isoString: String): Date? {
        return try {
            ISO_DATETIME_FORMATTER.parse(isoString)
        } catch (e: ParseException) {
            null
        }
    }

    /**
     * Format Date for display to user
     */
    fun formatDateForDisplay(date: Date): String {
        return DISPLAY_DATE_FORMATTER.format(date)
    }

    /**
     * Format Date for display to user (with time)
     */
    fun formatDateTimeForDisplay(dateTime: Date): String {
        return DISPLAY_DATETIME_FORMATTER.format(dateTime)
    }

    /**
     * Get current date as ISO string
     */
    fun getCurrentDateIso(): String {
        return formatDateToIso(Date())
    }

    /**
     * Get current datetime as ISO string
     */
    fun getCurrentDateTimeIso(): String {
        return formatDateTimeToIso(Date())
    }
}
