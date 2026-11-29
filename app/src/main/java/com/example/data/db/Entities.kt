package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_metadata")
data class GameMetadataEntity(
    @PrimaryKey
    val packageName: String,
    val customBannerUri: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val sortOrder: Int = 0,
    val folderId: String? = null,
    val playTimeMinutes: Long = 0L,
    val lastPlayedTimestamp: Long = 0L,
    val customTitle: String? = null
)

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val avatarEmoji: String = "🎮",
    val statusText: String = "Ready to play",
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "launcher_preferences")
data class LauncherPreferencesEntity(
    @PrimaryKey
    val key: String,
    val value: String
)
