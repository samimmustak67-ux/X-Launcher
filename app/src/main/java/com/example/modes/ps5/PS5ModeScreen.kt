package com.example.modes.ps5

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.model.AppEntry
import com.example.data.model.AppFolder
import com.example.data.model.CompanionPosition
import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LauncherModePreference
import com.example.data.model.LauncherTab
import com.example.data.model.LiveWallpaperType
import com.example.data.model.PerModeConfig
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WallpaperPreset
import com.example.ui.console.ConsoleModeScreen

@Composable
fun PS5ModeScreen(
    activeTab: LauncherTab,
    onTabSelected: (LauncherTab) -> Unit,
    allApps: List<AppEntry>,
    allAppsIncludingHidden: List<AppEntry> = allApps,
    filteredApps: List<AppEntry>,
    focusedIndex: Int,
    onGameFocused: (Int) -> Unit,
    onLaunchGame: (AppEntry) -> Unit,
    onToggleFavorite: (AppEntry) -> Unit,
    onSetCustomGameBanner: (packageName: String, uri: Uri?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    wallpaperPresets: List<WallpaperPreset>,
    selectedPresetId: String,
    onSelectPreset: (String) -> Unit,
    globalWallpaperUri: String?,
    onSetGlobalWallpaper: (Uri?) -> Unit,
    blurRadius: Float,
    onSetBlurRadius: (Float) -> Unit,
    vignetteIntensity: Float,
    onSetVignetteIntensity: (Float) -> Unit,
    profiles: List<UserProfile>,
    activeProfile: UserProfile?,
    showProfilePicker: Boolean,
    onOpenProfilePicker: () -> Unit,
    onCloseProfilePicker: () -> Unit,
    onSelectProfile: (UserProfile) -> Unit,
    onCreateProfile: (name: String, emoji: String) -> Unit,
    modePreference: LauncherModePreference,
    onSetModePreference: (LauncherModePreference) -> Unit,
    customization: LauncherCustomizationSettings = LauncherCustomizationSettings(),
    currentMode: LauncherConsoleMode = LauncherConsoleMode.PS5,
    onSelectMode: (LauncherConsoleMode) -> Unit = {},
    onUpdateModeConfig: (LauncherConsoleMode, PerModeConfig) -> Unit = { _, _ -> },
    onUpdateAccentColor: (Long) -> Unit = {},
    onUpdateGlassOptics: (blur: Float, refraction: Float, tint: Float) -> Unit = { _, _, _ -> },
    onUpdateThemeMode: (ThemeMode) -> Unit = {},
    onUpdateFontScale: (Float) -> Unit = {},
    onUpdateClockFormat: (Boolean) -> Unit = {},
    onUpdateAudioSettings: (soundEnabled: Boolean, volume: Float, haptics: Boolean) -> Unit = { _, _, _ -> },
    onUpdateAnimationSettings: (speed: Float, reduceMotion: Boolean) -> Unit = { _, _ -> },
    onUpdateCompanionSettings: (visible: Boolean, scale: Float, pos: CompanionPosition, idleIntensity: Float) -> Unit = { _, _, _, _ -> },
    onSelectLiveWallpaper: (LiveWallpaperType) -> Unit = {},
    onSetLiveWallpaperSpeed: (Float) -> Unit = {},
    onSetLiveWallpaperIntensity: (Float) -> Unit = {},
    onToggleAppHidden: (AppEntry) -> Unit = {},
    onMoveAppOrder: (AppEntry, Int) -> Unit = { _, _ -> },
    onAssignAppFolder: (AppEntry, String?) -> Unit = { _, _ -> },
    onSaveFolders: (List<AppFolder>) -> Unit = {},
    onExportJson: () -> String = { "{}" },
    onImportJson: (String) -> Boolean = { false },
    onResetDefaults: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ConsoleModeScreen(
        activeTab = activeTab,
        onTabSelected = onTabSelected,
        allApps = allApps,
        allAppsIncludingHidden = allAppsIncludingHidden,
        filteredApps = filteredApps,
        focusedIndex = focusedIndex,
        onGameFocused = onGameFocused,
        onLaunchGame = onLaunchGame,
        onToggleFavorite = onToggleFavorite,
        onSetCustomGameBanner = onSetCustomGameBanner,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        selectedFilter = selectedFilter,
        onFilterChange = onFilterChange,
        wallpaperPresets = wallpaperPresets,
        selectedPresetId = selectedPresetId,
        onSelectPreset = onSelectPreset,
        globalWallpaperUri = globalWallpaperUri,
        onSetGlobalWallpaper = onSetGlobalWallpaper,
        blurRadius = blurRadius,
        onSetBlurRadius = onSetBlurRadius,
        vignetteIntensity = vignetteIntensity,
        onSetVignetteIntensity = onSetVignetteIntensity,
        profiles = profiles,
        activeProfile = activeProfile,
        showProfilePicker = showProfilePicker,
        onOpenProfilePicker = onOpenProfilePicker,
        onCloseProfilePicker = onCloseProfilePicker,
        onSelectProfile = onSelectProfile,
        onCreateProfile = onCreateProfile,
        modePreference = modePreference,
        onSetModePreference = onSetModePreference,
        customization = customization,
        currentMode = currentMode,
        onSelectMode = onSelectMode,
        onUpdateModeConfig = onUpdateModeConfig,
        onUpdateAccentColor = onUpdateAccentColor,
        onUpdateGlassOptics = onUpdateGlassOptics,
        onUpdateThemeMode = onUpdateThemeMode,
        onUpdateFontScale = onUpdateFontScale,
        onUpdateClockFormat = onUpdateClockFormat,
        onUpdateAudioSettings = onUpdateAudioSettings,
        onUpdateAnimationSettings = onUpdateAnimationSettings,
        onUpdateCompanionSettings = onUpdateCompanionSettings,
        onSelectLiveWallpaper = onSelectLiveWallpaper,
        onSetLiveWallpaperSpeed = onSetLiveWallpaperSpeed,
        onSetLiveWallpaperIntensity = onSetLiveWallpaperIntensity,
        onToggleAppHidden = onToggleAppHidden,
        onMoveAppOrder = onMoveAppOrder,
        onAssignAppFolder = onAssignAppFolder,
        onSaveFolders = onSaveFolders,
        onExportJson = onExportJson,
        onImportJson = onImportJson,
        onResetDefaults = onResetDefaults,
        modifier = modifier
    )
}
