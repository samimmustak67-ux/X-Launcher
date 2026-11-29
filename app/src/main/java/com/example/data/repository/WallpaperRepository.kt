package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.db.LauncherDao
import com.example.data.db.LauncherPreferencesEntity
import com.example.data.model.LauncherModePreference
import com.example.data.model.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class WallpaperRepository(
    private val context: Context,
    private val launcherDao: LauncherDao
) {
    companion object {
        const val KEY_GLOBAL_WALLPAPER_URI = "global_wallpaper_uri"
        const val KEY_LANDSCAPE_WALLPAPER_URI = "landscape_wallpaper_uri"
        const val KEY_SELECTED_PRESET_ID = "selected_preset_id"
        const val KEY_BLUR_INTENSITY = "blur_intensity"
        const val KEY_VIGNETTE_INTENSITY = "vignette_intensity"
        const val KEY_MODE_PREFERENCE = "launcher_mode_preference"

        val DEFAULT_PRESETS = listOf(
            WallpaperPreset(
                id = "ps5_cosmic",
                title = "PS5 Cosmic Horizon",
                subtitle = "Signature PlayStation deep cobalt & cyan wave",
                primaryColorHex = 0xFF002244L,
                secondaryColorHex = 0xFF00439CL,
                tertiaryColorHex = 0xFF00F0FFL
            ),
            WallpaperPreset(
                id = "cyberpunk_neon",
                title = "Cyberpunk Neo-Tokyo",
                subtitle = "High contrast magenta, violet & obsidian",
                primaryColorHex = 0xFF120324L,
                secondaryColorHex = 0xFF7928CAL,
                tertiaryColorHex = 0xFFFF007FL
            ),
            WallpaperPreset(
                id = "liquid_aurora",
                title = "Liquid Aurora Glass",
                subtitle = "Apple visionOS translucent glassmorphic refraction",
                primaryColorHex = 0xFF041C24L,
                secondaryColorHex = 0xFF00758FL,
                tertiaryColorHex = 0xFF2DE2E6L
            ),
            WallpaperPreset(
                id = "obsidian_stealth",
                title = "Obsidian Carbon",
                subtitle = "Minimalist console dark titanium & emerald accents",
                primaryColorHex = 0xFF07090EL,
                secondaryColorHex = 0xFF141A26L,
                tertiaryColorHex = 0xFF10B981L
            ),
            WallpaperPreset(
                id = "synthwave_sunset",
                title = "Solar Horizon",
                subtitle = "Retro wave amber glow & electric purple",
                primaryColorHex = 0xFF1B0B1EL,
                secondaryColorHex = 0xFF831843L,
                tertiaryColorHex = 0xFFF59E0BL
            )
        )
    }

    val globalWallpaperUriFlow: Flow<String?> = launcherDao.getPreference(KEY_GLOBAL_WALLPAPER_URI)
        .map { it?.value }

    val landscapeWallpaperUriFlow: Flow<String?> = launcherDao.getPreference(KEY_LANDSCAPE_WALLPAPER_URI)
        .map { it?.value }

    val selectedPresetIdFlow: Flow<String> = launcherDao.getPreference(KEY_SELECTED_PRESET_ID)
        .map { it?.value ?: DEFAULT_PRESETS.first().id }

    val blurIntensityFlow: Flow<Float> = launcherDao.getPreference(KEY_BLUR_INTENSITY)
        .map { it?.value?.toFloatOrNull() ?: 16f }

    val vignetteIntensityFlow: Flow<Float> = launcherDao.getPreference(KEY_VIGNETTE_INTENSITY)
        .map { it?.value?.toFloatOrNull() ?: 0.65f }

    val modePreferenceFlow: Flow<LauncherModePreference> = launcherDao.getPreference(KEY_MODE_PREFERENCE)
        .map { entity ->
            val value = entity?.value
            LauncherModePreference.values().find { it.name == value } ?: LauncherModePreference.FORCE_CONSOLE
        }

    suspend fun setGlobalWallpaper(uri: Uri?) = withContext(Dispatchers.IO) {
        persistUri(uri)
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_GLOBAL_WALLPAPER_URI, uri?.toString().orEmpty())
        )
    }

    suspend fun setLandscapeWallpaper(uri: Uri?) = withContext(Dispatchers.IO) {
        persistUri(uri)
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_LANDSCAPE_WALLPAPER_URI, uri?.toString().orEmpty())
        )
    }

    private fun persistUri(uri: Uri?) {
        if (uri != null) {
            try {
                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (e: Exception) {
                // Ignore in sandbox or test runner
            }
        }
    }

    suspend fun setModePreference(pref: LauncherModePreference) = withContext(Dispatchers.IO) {
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_MODE_PREFERENCE, pref.name)
        )
    }

    suspend fun setSelectedPreset(presetId: String) = withContext(Dispatchers.IO) {
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_SELECTED_PRESET_ID, presetId)
        )
    }

    suspend fun setBlurIntensity(blur: Float) = withContext(Dispatchers.IO) {
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_BLUR_INTENSITY, blur.toString())
        )
    }

    suspend fun setVignetteIntensity(vignette: Float) = withContext(Dispatchers.IO) {
        launcherDao.setPreference(
            LauncherPreferencesEntity(KEY_VIGNETTE_INTENSITY, vignette.toString())
        )
    }

    fun getPresets(): List<WallpaperPreset> = DEFAULT_PRESETS
}
