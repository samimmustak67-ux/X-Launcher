package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    @Query("SELECT * FROM game_metadata")
    fun getAllGameMetadata(): Flow<List<GameMetadataEntity>>

    @Query("SELECT * FROM game_metadata WHERE packageName = :packageName")
    suspend fun getGameMetadata(packageName: String): GameMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateMetadata(metadata: GameMetadataEntity)

    @Query("UPDATE game_metadata SET customBannerUri = :bannerUri WHERE packageName = :packageName")
    suspend fun updateCustomBanner(packageName: String, bannerUri: String?)

    @Query("UPDATE game_metadata SET isFavorite = :isFavorite WHERE packageName = :packageName")
    suspend fun updateFavorite(packageName: String, isFavorite: Boolean)

    @Query("UPDATE game_metadata SET isHidden = :isHidden WHERE packageName = :packageName")
    suspend fun updateHidden(packageName: String, isHidden: Boolean)

    @Query("UPDATE game_metadata SET sortOrder = :sortOrder WHERE packageName = :packageName")
    suspend fun updateSortOrder(packageName: String, sortOrder: Int)

    @Query("UPDATE game_metadata SET folderId = :folderId WHERE packageName = :packageName")
    suspend fun updateFolderId(packageName: String, folderId: String?)

    @Query("UPDATE game_metadata SET lastPlayedTimestamp = :timestamp, playTimeMinutes = playTimeMinutes + 1 WHERE packageName = :packageName")
    suspend fun recordPlay(packageName: String, timestamp: Long)

    @Query("SELECT * FROM launcher_preferences WHERE `key` = :key")
    fun getPreference(key: String): Flow<LauncherPreferencesEntity?>

    @Query("SELECT * FROM launcher_preferences WHERE `key` = :key")
    suspend fun getPreferenceDirect(key: String): LauncherPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPreference(preference: LauncherPreferencesEntity)
}
