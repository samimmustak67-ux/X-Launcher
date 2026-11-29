package com.example.data.repository

import com.example.data.db.ProfileDao
import com.example.data.db.UserProfileEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class ProfileRepository(
    private val profileDao: ProfileDao
) {
    val profilesFlow: Flow<List<UserProfile>> = profileDao.getAllProfiles().map { entities ->
        if (entities.isEmpty()) {
            // Seed initial profiles
            seedInitialProfiles()
            listOf(
                UserProfile("p_alex", "Alex", "🎮", "Playing Spider-Man 2"),
                UserProfile("p_guest", "Guest Gamer", "🚀", "Ready to explore")
            )
        } else {
            entities.map {
                UserProfile(
                    id = it.id,
                    name = it.name,
                    avatarEmoji = it.avatarEmoji,
                    statusText = it.statusText,
                    lastActiveTimestamp = it.lastActiveTimestamp
                )
            }
        }
    }

    private suspend fun seedInitialProfiles() = withContext(Dispatchers.IO) {
        profileDao.insertOrUpdateProfile(
            UserProfileEntity(
                id = "p_alex",
                name = "Alex",
                avatarEmoji = "🎮",
                statusText = "Playing Spider-Man 2",
                lastActiveTimestamp = System.currentTimeMillis()
            )
        )
        profileDao.insertOrUpdateProfile(
            UserProfileEntity(
                id = "p_guest",
                name = "Guest Gamer",
                avatarEmoji = "🚀",
                statusText = "Ready to explore",
                lastActiveTimestamp = System.currentTimeMillis() - 86400000L
            )
        )
    }

    suspend fun createProfile(name: String, emoji: String) = withContext(Dispatchers.IO) {
        val newProfile = UserProfileEntity(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { "New Gamer" },
            avatarEmoji = emoji.ifBlank { "⚡" },
            statusText = "Online",
            lastActiveTimestamp = System.currentTimeMillis()
        )
        profileDao.insertOrUpdateProfile(newProfile)
    }

    suspend fun updateActiveTimestamp(id: String) = withContext(Dispatchers.IO) {
        // Can be refreshed when selected
    }
}
