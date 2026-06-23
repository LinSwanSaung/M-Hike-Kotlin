package com.comp1786.mhike.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.comp1786.mhike.data.database.dao.HikeDao
import com.comp1786.mhike.data.database.dao.ObservationDao
import com.comp1786.mhike.data.database.dao.SpotDao
import com.comp1786.mhike.data.database.entities.Hike
import com.comp1786.mhike.data.database.entities.Observation
import com.comp1786.mhike.data.database.entities.Spot

@Database(
    entities = [Hike::class, Observation::class, Spot::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun hikeDao(): HikeDao
    abstract fun observationDao(): ObservationDao
    abstract fun spotDao(): SpotDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mhike_database"
                )
                    .fallbackToDestructiveMigration() // Drop and recreate on version change
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
