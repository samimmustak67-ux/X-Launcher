package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppFolder
import com.example.data.model.CompanionPosition
import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LiveWallpaperType
import com.example.data.model.PerModeConfig
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.customizationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "xlauncher_customization_prefs"
)

class CustomizationStore(private val context: Context) {

    companion object {
        private val KEY_LAST_CONSOLE_MODE = stringPreferencesKey("last_console_mode")
        private val KEY_ACCENT_COLOR_HEX = longPreferencesKey("accent_color_hex")
        private val KEY_GLASS_BLUR_RADIUS = floatPreferencesKey("glass_blur_radius")
        private val KEY_GLASS_REFRACTION = floatPreferencesKey("glass_refraction")
        private val KEY_GLASS_TINT_ALPHA = floatPreferencesKey("glass_tint_alpha")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_FONT_SCALE = floatPreferencesKey("font_scale")
        private val KEY_USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")

        private val KEY_LIVE_WALLPAPER_TYPE = stringPreferencesKey("live_wallpaper_type")
        private val KEY_WALLPAPER_SPEED = floatPreferencesKey("wallpaper_speed")
        private val KEY_WALLPAPER_INTENSITY = floatPreferencesKey("wallpaper_intensity")
        private val KEY_WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        private val KEY_WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")

        private val KEY_UI_SOUND_ENABLED = booleanPreferencesKey("ui_sound_enabled")
        private val KEY_UI_SOUND_VOLUME = floatPreferencesKey("ui_sound_volume")
        private val KEY_CONTROLLER_HAPTICS = booleanPreferencesKey("controller_haptics")

        private val KEY_ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        private val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")

        private val KEY_COMPANION_VISIBLE = booleanPreferencesKey("companion_visible")
        private val KEY_COMPANION_SCALE = floatPreferencesKey("companion_scale")
        private val KEY_COMPANION_POSITION = stringPreferencesKey("companion_position")
        private val KEY_COMPANION_IDLE = floatPreferencesKey("companion_idle_intensity")

        private val KEY_PER_MODE_JSON = stringPreferencesKey("per_mode_configs_json")
        private val KEY_FOLDERS_JSON = stringPreferencesKey("folders_json")
    }

    val settingsFlow: Flow<LauncherCustomizationSettings> = context.customizationDataStore.data
        .map { prefs ->
            val defaults = LauncherCustomizationSettings()

            val modeStr = prefs[KEY_LAST_CONSOLE_MODE]
            val lastMode = LauncherConsoleMode.entries.find { it.name == modeStr } ?: defaults.lastConsoleMode

            val themeStr = prefs[KEY_THEME_MODE]
            val themeMode = ThemeMode.entries.find { it.name == themeStr } ?: defaults.themeMode

            val wpTypeStr = prefs[KEY_LIVE_WALLPAPER_TYPE]
            val wpType = LiveWallpaperType.entries.find { it.name == wpTypeStr } ?: defaults.liveWallpaperType

            val posStr = prefs[KEY_COMPANION_POSITION]
            val companionPos = CompanionPosition.entries.find { it.name == posStr } ?: defaults.companionPosition

            val perModeMap = parsePerModeJson(prefs[KEY_PER_MODE_JSON], defaults.perModeConfigs)
            val foldersList = parseFoldersJson(prefs[KEY_FOLDERS_JSON], defaults.folders)

            LauncherCustomizationSettings(
                lastConsoleMode = lastMode,
                accentColorHex = prefs[KEY_ACCENT_COLOR_HEX] ?: defaults.accentColorHex,
                glassBlurRadius = prefs[KEY_GLASS_BLUR_RADIUS] ?: defaults.glassBlurRadius,
                glassRefractionStrength = prefs[KEY_GLASS_REFRACTION] ?: defaults.glassRefractionStrength,
                glassTintAlpha = prefs[KEY_GLASS_TINT_ALPHA] ?: defaults.glassTintAlpha,
                themeMode = themeMode,
                fontScale = prefs[KEY_FONT_SCALE] ?: defaults.fontScale,
                use24HourClock = prefs[KEY_USE_24H_CLOCK] ?: defaults.use24HourClock,
                liveWallpaperType = wpType,
                wallpaperSpeed = prefs[KEY_WALLPAPER_SPEED] ?: defaults.wallpaperSpeed,
                wallpaperIntensity = prefs[KEY_WALLPAPER_INTENSITY] ?: defaults.wallpaperIntensity,
                wallpaperDimAmount = prefs[KEY_WALLPAPER_DIM] ?: defaults.wallpaperDimAmount,
                wallpaperBlurAmount = prefs[KEY_WALLPAPER_BLUR] ?: defaults.wallpaperBlurAmount,
                uiSoundEnabled = prefs[KEY_UI_SOUND_ENABLED] ?: defaults.uiSoundEnabled,
                uiSoundVolume = prefs[KEY_UI_SOUND_VOLUME] ?: defaults.uiSoundVolume,
                controllerHapticsEnabled = prefs[KEY_CONTROLLER_HAPTICS] ?: defaults.controllerHapticsEnabled,
                animationSpeedMultiplier = prefs[KEY_ANIMATION_SPEED] ?: defaults.animationSpeedMultiplier,
                reduceMotion = prefs[KEY_REDUCE_MOTION] ?: defaults.reduceMotion,
                companionVisible = prefs[KEY_COMPANION_VISIBLE] ?: defaults.companionVisible,
                companionScale = prefs[KEY_COMPANION_SCALE] ?: defaults.companionScale,
                companionPosition = companionPos,
                companionIdleIntensity = prefs[KEY_COMPANION_IDLE] ?: defaults.companionIdleIntensity,
                perModeConfigs = perModeMap,
                folders = foldersList
            )
        }

    private fun parsePerModeJson(
        rawJson: String?,
        fallback: Map<String, PerModeConfig>
    ): Map<String, PerModeConfig> {
        if (rawJson.isNullOrBlank()) return fallback
        return try {
            val obj = JSONObject(rawJson)
            val map = mutableMapOf<String, PerModeConfig>()
            LauncherConsoleMode.entries.forEach { m ->
                val mObj = obj.optJSONObject(m.id)
                map[m.id] = if (mObj != null) PerModeConfig.fromJson(mObj) else PerModeConfig(modeId = m.id)
            }
            map
        } catch (e: Exception) {
            fallback
        }
    }

    private fun parseFoldersJson(
        rawJson: String?,
        fallback: List<AppFolder>
    ): List<AppFolder> {
        if (rawJson.isNullOrBlank()) return fallback
        return try {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<AppFolder>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { list.add(AppFolder.fromJson(it)) }
            }
            if (list.isEmpty()) fallback else list
        } catch (e: Exception) {
            fallback
        }
    }

    suspend fun setLastConsoleMode(mode: LauncherConsoleMode) {
        updateSettings { it.copy(lastConsoleMode = mode) }
    }

    suspend fun updateModeConfig(mode: LauncherConsoleMode, config: PerModeConfig) {
        updateSettings { current ->
            val updatedMap = current.perModeConfigs.toMutableMap()
            updatedMap[mode.id] = config.copy(modeId = mode.id)
            current.copy(perModeConfigs = updatedMap)
        }
    }

    suspend fun updateGlobalVisuals(
        accentColorHex: Long,
        glassBlur: Float,
        glassRefraction: Float,
        glassTint: Float,
        themeMode: ThemeMode,
        fontScale: Float,
        use24HourClock: Boolean
    ) {
        updateSettings { current ->
            current.copy(
                accentColorHex = accentColorHex,
                glassBlurRadius = glassBlur,
                glassRefractionStrength = glassRefraction,
                glassTintAlpha = glassTint,
                themeMode = themeMode,
                fontScale = fontScale,
                use24HourClock = use24HourClock
            )
        }
    }

    suspend fun updateAudioSettings(soundEnabled: Boolean, volume: Float, haptics: Boolean) {
        updateSettings { current ->
            current.copy(
                uiSoundEnabled = soundEnabled,
                uiSoundVolume = volume,
                controllerHapticsEnabled = haptics
            )
        }
    }

    suspend fun updateAnimationSettings(speed: Float, reduceMotion: Boolean) {
        updateSettings { current ->
            current.copy(
                animationSpeedMultiplier = speed,
                reduceMotion = reduceMotion
            )
        }
    }

    suspend fun updateCompanionSettings(
        visible: Boolean,
        scale: Float,
        pos: CompanionPosition,
        idleIntensity: Float
    ) {
        updateSettings { current ->
            current.copy(
                companionVisible = visible,
                companionScale = scale,
                companionPosition = pos,
                companionIdleIntensity = idleIntensity
            )
        }
    }

    suspend fun updateWallpaperSettings(
        type: LiveWallpaperType,
        speed: Float,
        intensity: Float,
        dim: Float,
        blur: Float
    ) {
        updateSettings { current ->
            current.copy(
                liveWallpaperType = type,
                wallpaperSpeed = speed,
                wallpaperIntensity = intensity,
                wallpaperDimAmount = dim,
                wallpaperBlurAmount = blur
            )
        }
    }

    suspend fun saveFolders(folders: List<AppFolder>) {
        updateSettings { current ->
            current.copy(folders = folders)
        }
    }

    suspend fun applyImportedSettings(settings: LauncherCustomizationSettings) {
        replaceAllSettings(settings)
    }

    suspend fun updateSettings(transform: (LauncherCustomizationSettings) -> LauncherCustomizationSettings) {
        context.customizationDataStore.edit { prefs ->
            val current = LauncherCustomizationSettings(
                lastConsoleMode = LauncherConsoleMode.entries.find { it.name == prefs[KEY_LAST_CONSOLE_MODE] } ?: LauncherConsoleMode.PS5,
                accentColorHex = prefs[KEY_ACCENT_COLOR_HEX] ?: 0xFF00F0FFL,
                glassBlurRadius = prefs[KEY_GLASS_BLUR_RADIUS] ?: 16f,
                glassRefractionStrength = prefs[KEY_GLASS_REFRACTION] ?: 0.65f,
                glassTintAlpha = prefs[KEY_GLASS_TINT_ALPHA] ?: 0.24f,
                themeMode = ThemeMode.entries.find { it.name == prefs[KEY_THEME_MODE] } ?: ThemeMode.DARK,
                fontScale = prefs[KEY_FONT_SCALE] ?: 1.0f,
                use24HourClock = prefs[KEY_USE_24H_CLOCK] ?: false,
                liveWallpaperType = LiveWallpaperType.entries.find { it.name == prefs[KEY_LIVE_WALLPAPER_TYPE] } ?: LiveWallpaperType.AURORA,
                wallpaperSpeed = prefs[KEY_WALLPAPER_SPEED] ?: 1.0f,
                wallpaperIntensity = prefs[KEY_WALLPAPER_INTENSITY] ?: 0.85f,
                wallpaperDimAmount = prefs[KEY_WALLPAPER_DIM] ?: 0.45f,
                wallpaperBlurAmount = prefs[KEY_WALLPAPER_BLUR] ?: 0f,
                uiSoundEnabled = prefs[KEY_UI_SOUND_ENABLED] ?: true,
                uiSoundVolume = prefs[KEY_UI_SOUND_VOLUME] ?: 0.80f,
                controllerHapticsEnabled = prefs[KEY_CONTROLLER_HAPTICS] ?: true,
                animationSpeedMultiplier = prefs[KEY_ANIMATION_SPEED] ?: 1.0f,
                reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
                companionVisible = prefs[KEY_COMPANION_VISIBLE] ?: true,
                companionScale = prefs[KEY_COMPANION_SCALE] ?: 1.0f,
                companionPosition = CompanionPosition.entries.find { it.name == prefs[KEY_COMPANION_POSITION] } ?: CompanionPosition.BOTTOM_RIGHT,
                companionIdleIntensity = prefs[KEY_COMPANION_IDLE] ?: 1.0f,
                perModeConfigs = parsePerModeJson(prefs[KEY_PER_MODE_JSON], LauncherCustomizationSettings().perModeConfigs),
                folders = parseFoldersJson(prefs[KEY_FOLDERS_JSON], LauncherCustomizationSettings().folders)
            )
            val updated = transform(current)
            writeToPrefs(prefs, updated)
        }
    }

    suspend fun replaceAllSettings(newSettings: LauncherCustomizationSettings) {
        context.customizationDataStore.edit { prefs ->
            writeToPrefs(prefs, newSettings)
        }
    }

    suspend fun resetToDefaults() {
        context.customizationDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private fun writeToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        s: LauncherCustomizationSettings
    ) {
        prefs[KEY_LAST_CONSOLE_MODE] = s.lastConsoleMode.name
        prefs[KEY_ACCENT_COLOR_HEX] = s.accentColorHex
        prefs[KEY_GLASS_BLUR_RADIUS] = s.glassBlurRadius
        prefs[KEY_GLASS_REFRACTION] = s.glassRefractionStrength
        prefs[KEY_GLASS_TINT_ALPHA] = s.glassTintAlpha
        prefs[KEY_THEME_MODE] = s.themeMode.name
        prefs[KEY_FONT_SCALE] = s.fontScale
        prefs[KEY_USE_24H_CLOCK] = s.use24HourClock
        prefs[KEY_LIVE_WALLPAPER_TYPE] = s.liveWallpaperType.name
        prefs[KEY_WALLPAPER_SPEED] = s.wallpaperSpeed
        prefs[KEY_WALLPAPER_INTENSITY] = s.wallpaperIntensity
        prefs[KEY_WALLPAPER_DIM] = s.wallpaperDimAmount
        prefs[KEY_WALLPAPER_BLUR] = s.wallpaperBlurAmount
        prefs[KEY_UI_SOUND_ENABLED] = s.uiSoundEnabled
        prefs[KEY_UI_SOUND_VOLUME] = s.uiSoundVolume
        prefs[KEY_CONTROLLER_HAPTICS] = s.controllerHapticsEnabled
        prefs[KEY_ANIMATION_SPEED] = s.animationSpeedMultiplier
        prefs[KEY_REDUCE_MOTION] = s.reduceMotion
        prefs[KEY_COMPANION_VISIBLE] = s.companionVisible
        prefs[KEY_COMPANION_SCALE] = s.companionScale
        prefs[KEY_COMPANION_POSITION] = s.companionPosition.name
        prefs[KEY_COMPANION_IDLE] = s.companionIdleIntensity

        val modesObj = JSONObject()
        s.perModeConfigs.forEach { (k, v) -> modesObj.put(k, v.toJson()) }
        prefs[KEY_PER_MODE_JSON] = modesObj.toString()

        val foldersArr = JSONArray()
        s.folders.forEach { foldersArr.put(it.toJson()) }
        prefs[KEY_FOLDERS_JSON] = foldersArr.toString()
    }
}
