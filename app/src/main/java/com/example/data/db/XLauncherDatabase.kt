package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameMetadataEntity::class,
        UserProfileEntity::class,
        LauncherPreferencesEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class XLauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var INSTANCE: XLauncherDatabase? = null

        fun getDatabase(context: Context): XLauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    XLauncherDatabase::class.java,
                    "xlauncher_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
