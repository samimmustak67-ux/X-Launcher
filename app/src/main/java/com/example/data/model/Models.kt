package com.example.data.model

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class AppCategory {
    GAME,
    APP
}

data class AppEntry(
    val packageName: String,
    val activityName: String = "",
    val label: String,
    val icon: Drawable? = null,
    val customBannerUri: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val sortOrder: Int = 0,
    val folderId: String? = null,
    val category: AppCategory = AppCategory.GAME,
    val playTimeMinutes: Long = 0L,
    val lastPlayedTimestamp: Long = 0L,
    val ambientColorLong: Long = 0xFF0070D1L,
    val unreadNotifications: Int = 0
)

enum class LauncherTab(val title: String) {
    HOME("Home"),
    LIBRARY("Library"),
    THEMES("Themes"),
    SETTINGS("Settings")
}

/**
 * 6 Landscape Multi-Console & Desktop Launcher Modes
 */
enum class LauncherConsoleMode(
    val id: String,
    val displayName: String,
    val shortName: String,
    val primaryAccentHex: Long,
    val iconText: String
) {
    PS5("ps5", "PlayStation 5", "PS5", 0xFF0070D1L, "🎮"),
    PAD("pad", "Pad Dashboard", "Pad", 0xFF38BDF8L, "📟"),
    XBOX("xbox", "Xbox Series X", "Xbox", 0xFF107C10L, "🟢"),
    SWITCH("switch", "Nintendo Switch", "Switch", 0xFFE60012L, "🔴"),
    MACOS("macos", "MacBook Pro", "Mac", 0xFF00F0FFL, "💻"),
    PC("pc", "Desktop PC", "PC", 0xFF0078D4L, "🖥️");

    val accentColor: Color
        get() = Color(primaryAccentHex)
}

enum class LauncherModePreference(val label: String) {
    FORCE_CONSOLE("Landscape Console Mode")
}

enum class ActiveMode {
    CONSOLE
}

enum class LiveWallpaperType(
    val id: String,
    val title: String,
    val subtitle: String
) {
    AURORA("aurora", "Aurora Flow", "Silk harmonic ribbons with polar luminescence"),
    STARFIELD("starfield", "Starfield Drift", "Deep-space parallax stars & nebula dust"),
    RAIN_GLASS("rain_glass", "Rain on Glass", "Refractive droplets trailing down frosted glass"),
    BOKEH("bokeh", "Floating Bokeh", "Soft bioluminescent depth-of-field orbs"),
    GRADIENT_MESH("gradient_mesh", "Animated Gradient Mesh", "Fluid multi-node shader color interpolation"),
    STATIC_PRESET("static_preset", "Static Color Mesh", "Battery-zero static atmospheric gradient")
}

enum class LayoutDensity(val label: String, val scale: Float) {
    COMPACT("Compact", 0.85f),
    COMFORTABLE("Comfortable", 1.0f),
    SPACIOUS("Spacious", 1.18f)
}

enum class IconStyle(val label: String) {
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    CIRCLE("Circle"),
    SHARP("Sharp Tile"),
    NEON_TINT("Neon Tint"),
    MONOCHROME("Monochrome")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AUTO("Auto")
}

enum class CompanionPosition(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_LEFT("Bottom Left"),
    TOP_RIGHT("Top Right")
}

data class PerModeConfig(
    val modeId: String = "ps5",
    val density: LayoutDensity = LayoutDensity.COMFORTABLE,
    val tileSizeScale: Float = 1.0f,
    val cornerRadiusDp: Float = 20f,
    val showLabels: Boolean = true,
    val iconStyle: IconStyle = IconStyle.SQUIRCLE
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("modeId", modeId)
        put("density", density.name)
        put("tileSizeScale", tileSizeScale.toDouble())
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("showLabels", showLabels)
        put("iconStyle", iconStyle.name)
    }

    companion object {
        fun fromJson(json: JSONObject): PerModeConfig {
            val modeId = json.optString("modeId", "ps5")
            return PerModeConfig(
                modeId = modeId,
                density = LayoutDensity.entries.find { it.name == json.optString("density") } ?: LayoutDensity.COMFORTABLE,
                tileSizeScale = json.optDouble("tileSizeScale", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                cornerRadiusDp = json.optDouble("cornerRadiusDp", 20.0).toFloat().coerceIn(4f, 36f),
                showLabels = json.optBoolean("showLabels", true),
                iconStyle = IconStyle.entries.find { it.name == json.optString("iconStyle") } ?: IconStyle.SQUIRCLE
            )
        }
    }
}

data class AppFolder(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList(),
    val accentHex: Long = 0xFF00F0FFL
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("accentHex", accentHex)
        put("packageNames", JSONArray(packageNames))
    }

    companion object {
        fun fromJson(json: JSONObject): AppFolder {
            val pkgArr = json.optJSONArray("packageNames") ?: JSONArray()
            val pkgs = mutableListOf<String>()
            for (i in 0 until pkgArr.length()) {
                pkgs.add(pkgArr.optString(i))
            }
            return AppFolder(
                id = json.optString("id", "folder_${System.currentTimeMillis()}"),
                name = json.optString("name", "Folder"),
                packageNames = pkgs,
                accentHex = json.optLong("accentHex", 0xFF00F0FFL)
            )
        }
    }
}

data class LauncherCustomizationSettings(
    val lastConsoleMode: LauncherConsoleMode = LauncherConsoleMode.PS5,
    // Global Visuals & Optics
    val accentColorHex: Long = 0xFF00F0FFL,
    val glassBlurRadius: Float = 16f,
    val glassRefractionStrength: Float = 0.65f,
    val glassTintAlpha: Float = 0.24f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val fontScale: Float = 1.0f,
    val use24HourClock: Boolean = false,
    // Wallpaper settings
    val liveWallpaperType: LiveWallpaperType = LiveWallpaperType.AURORA,
    val wallpaperSpeed: Float = 1.0f,
    val wallpaperIntensity: Float = 0.85f,
    val wallpaperDimAmount: Float = 0.45f,
    val wallpaperBlurAmount: Float = 0f,
    // UI Sound Effects
    val uiSoundEnabled: Boolean = true,
    val uiSoundVolume: Float = 0.80f,
    val controllerHapticsEnabled: Boolean = true,
    // Animations & Motion
    val animationSpeedMultiplier: Float = 1.0f,
    val reduceMotion: Boolean = false,
    // Companion customization
    val companionVisible: Boolean = true,
    val companionScale: Float = 1.0f,
    val companionPosition: CompanionPosition = CompanionPosition.BOTTOM_RIGHT,
    val companionIdleIntensity: Float = 1.0f,
    // Per-Mode Configurations
    val perModeConfigs: Map<String, PerModeConfig> = LauncherConsoleMode.entries.associate {
        it.id to PerModeConfig(modeId = it.id)
    },
    // Folders
    val folders: List<AppFolder> = listOf(
        AppFolder(id = "favorites_folder", name = "Featured", packageNames = emptyList(), accentHex = 0xFF00F0FFL),
        AppFolder(id = "media_folder", name = "Media & Tools", packageNames = emptyList(), accentHex = 0xFFC084FC)
    )
) {
    val glassRefractionAmount: Float get() = glassRefractionStrength
    val liveWallpaperSpeed: Float get() = wallpaperSpeed
    val liveWallpaperIntensity: Float get() = wallpaperIntensity
    val isUiSoundEnabled: Boolean get() = uiSoundEnabled
    val isControllerHapticsEnabled: Boolean get() = controllerHapticsEnabled

    fun configFor(mode: LauncherConsoleMode): PerModeConfig {
        return perModeConfigs[mode.id] ?: PerModeConfig(modeId = mode.id)
    }

    fun modeConfigFor(mode: LauncherConsoleMode): PerModeConfig = configFor(mode)

    fun toExportJson(): String {
        val root = JSONObject()
        root.put("lastConsoleMode", lastConsoleMode.name)
        root.put("accentColorHex", accentColorHex)
        root.put("glassBlurRadius", glassBlurRadius.toDouble())
        root.put("glassRefractionStrength", glassRefractionStrength.toDouble())
        root.put("glassTintAlpha", glassTintAlpha.toDouble())
        root.put("themeMode", themeMode.name)
        root.put("fontScale", fontScale.toDouble())
        root.put("use24HourClock", use24HourClock)
        root.put("liveWallpaperType", liveWallpaperType.name)
        root.put("wallpaperSpeed", wallpaperSpeed.toDouble())
        root.put("wallpaperIntensity", wallpaperIntensity.toDouble())
        root.put("wallpaperDimAmount", wallpaperDimAmount.toDouble())
        root.put("wallpaperBlurAmount", wallpaperBlurAmount.toDouble())
        root.put("uiSoundEnabled", uiSoundEnabled)
        root.put("uiSoundVolume", uiSoundVolume.toDouble())
        root.put("controllerHapticsEnabled", controllerHapticsEnabled)
        root.put("animationSpeedMultiplier", animationSpeedMultiplier.toDouble())
        root.put("reduceMotion", reduceMotion)
        root.put("companionVisible", companionVisible)
        root.put("companionScale", companionScale.toDouble())
        root.put("companionPosition", companionPosition.name)
        root.put("companionIdleIntensity", companionIdleIntensity.toDouble())

        val modesObj = JSONObject()
        perModeConfigs.forEach { (k, v) -> modesObj.put(k, v.toJson()) }
        root.put("perModeConfigs", modesObj)

        val foldersArr = JSONArray()
        folders.forEach { foldersArr.put(it.toJson()) }
        root.put("folders", foldersArr)

        return root.toString(2)
    }

    companion object {
        fun fromImportJson(jsonStr: String): LauncherCustomizationSettings? {
            return try {
                val root = JSONObject(jsonStr)
                val modesObj = root.optJSONObject("perModeConfigs")
                val parsedModes = mutableMapOf<String, PerModeConfig>()
                LauncherConsoleMode.entries.forEach { m ->
                    val mJson = modesObj?.optJSONObject(m.id)
                    parsedModes[m.id] = if (mJson != null) PerModeConfig.fromJson(mJson) else PerModeConfig(modeId = m.id)
                }

                val foldersArr = root.optJSONArray("folders")
                val parsedFolders = mutableListOf<AppFolder>()
                if (foldersArr != null) {
                    for (i in 0 until foldersArr.length()) {
                        foldersArr.optJSONObject(i)?.let { parsedFolders.add(AppFolder.fromJson(it)) }
                    }
                }

                LauncherCustomizationSettings(
                    lastConsoleMode = LauncherConsoleMode.entries.find { it.name == root.optString("lastConsoleMode") } ?: LauncherConsoleMode.PS5,
                    accentColorHex = root.optLong("accentColorHex", 0xFF00F0FFL),
                    glassBlurRadius = root.optDouble("glassBlurRadius", 16.0).toFloat().coerceIn(0f, 36f),
                    glassRefractionStrength = root.optDouble("glassRefractionStrength", 0.65).toFloat().coerceIn(0f, 1f),
                    glassTintAlpha = root.optDouble("glassTintAlpha", 0.24).toFloat().coerceIn(0.05f, 0.85f),
                    themeMode = ThemeMode.entries.find { it.name == root.optString("themeMode") } ?: ThemeMode.DARK,
                    fontScale = root.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.3f),
                    use24HourClock = root.optBoolean("use24HourClock", false),
                    liveWallpaperType = LiveWallpaperType.entries.find { it.name == root.optString("liveWallpaperType") } ?: LiveWallpaperType.AURORA,
                    wallpaperSpeed = root.optDouble("wallpaperSpeed", 1.0).toFloat().coerceIn(0.2f, 2.5f),
                    wallpaperIntensity = root.optDouble("wallpaperIntensity", 0.85).toFloat().coerceIn(0.2f, 1.0f),
                    wallpaperDimAmount = root.optDouble("wallpaperDimAmount", 0.45).toFloat().coerceIn(0f, 0.9f),
                    wallpaperBlurAmount = root.optDouble("wallpaperBlurAmount", 0.0).toFloat().coerceIn(0f, 32f),
                    uiSoundEnabled = root.optBoolean("uiSoundEnabled", true),
                    uiSoundVolume = root.optDouble("uiSoundVolume", 0.80).toFloat().coerceIn(0f, 1f),
                    controllerHapticsEnabled = root.optBoolean("controllerHapticsEnabled", true),
                    animationSpeedMultiplier = root.optDouble("animationSpeedMultiplier", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    reduceMotion = root.optBoolean("reduceMotion", false),
                    companionVisible = root.optBoolean("companionVisible", true),
                    companionScale = root.optDouble("companionScale", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                    companionPosition = CompanionPosition.entries.find { it.name == root.optString("companionPosition") } ?: CompanionPosition.BOTTOM_RIGHT,
                    companionIdleIntensity = root.optDouble("companionIdleIntensity", 1.0).toFloat().coerceIn(0f, 1.5f),
                    perModeConfigs = parsedModes,
                    folders = if (parsedFolders.isNotEmpty()) parsedFolders else LauncherCustomizationSettings().folders
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class UserProfile(
    val id: String,
    val name: String,
    val avatarEmoji: String = "🎮",
    val statusText: String = "Ready to play",
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)

data class WallpaperPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val tertiaryColorHex: Long
)

// AI 3D Companion Models
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String,
    val text: String,
    val isAi: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

enum class WaifuMood {
    IDLE,
    HAPPY,
    TALKING,
    THINKING,
    EXCITED,
    WAVING
}

data class CompanionState(
    val isVisible: Boolean = true,
    val name: String = "Kira",
    val mood: WaifuMood = WaifuMood.IDLE,
    val gazeX: Float = 0f,
    val gazeY: Float = 0f,
    val isSpeaking: Boolean = false,
    val currentSpeech: String = "Konnichiwa, Senpai! Which world are we exploring today? ✨"
)
