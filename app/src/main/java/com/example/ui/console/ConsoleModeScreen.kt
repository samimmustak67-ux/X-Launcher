package com.example.ui.console

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.TopNavBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.screens.UserSelectionScreen

@Composable
fun ConsoleModeScreen(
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
    modePreference: LauncherModePreference = LauncherModePreference.FORCE_CONSOLE,
    onSetModePreference: (LauncherModePreference) -> Unit = {},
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
    val accentColor = Color(customization.accentColorHex)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // PS5 Frosted Top Navigation Bar
            TopNavBar(
                selectedTab = activeTab,
                onTabSelected = onTabSelected,
                activeProfile = activeProfile,
                onProfileClick = onOpenProfilePicker,
                isGamepadConnected = true,
                batteryPercent = 95,
                isCharging = false,
                use24HourClock = customization.use24HourClock,
                accentColor = accentColor
            )

            // Screen Switcher
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    LauncherTab.HOME -> {
                        HomeScreen(
                            games = allApps,
                            focusedIndex = focusedIndex,
                            onGameFocused = onGameFocused,
                            onLaunchGame = onLaunchGame,
                            onToggleFavorite = onToggleFavorite,
                            onSetCustomGameBanner = onSetCustomGameBanner,
                            modeConfig = customization.modeConfigFor(LauncherConsoleMode.PS5),
                            folders = customization.folders,
                            onHideApp = onToggleAppHidden,
                            onMoveAppOrder = onMoveAppOrder,
                            onAssignFolder = onAssignAppFolder,
                            accentColor = accentColor,
                            reduceMotion = customization.reduceMotion,
                            animationSpeed = customization.animationSpeedMultiplier
                        )
                    }
                    LauncherTab.LIBRARY -> {
                        LibraryScreen(
                            apps = filteredApps,
                            searchQuery = searchQuery,
                            onSearchQueryChange = onSearchQueryChange,
                            selectedFilter = selectedFilter,
                            onFilterChange = onFilterChange,
                            onLaunchApp = onLaunchGame
                        )
                    }
                    LauncherTab.THEMES -> {
                        ThemesScreen(
                            presets = wallpaperPresets,
                            selectedPresetId = selectedPresetId,
                            globalWallpaperUri = globalWallpaperUri,
                            blurRadius = blurRadius,
                            vignetteIntensity = vignetteIntensity,
                            onSelectPreset = onSelectPreset,
                            onSetGlobalWallpaper = onSetGlobalWallpaper,
                            onSetBlurRadius = onSetBlurRadius,
                            onSetVignetteIntensity = onSetVignetteIntensity,
                            liveWallpaperType = customization.liveWallpaperType,
                            onSelectLiveWallpaper = onSelectLiveWallpaper,
                            liveWallpaperSpeed = customization.liveWallpaperSpeed,
                            onSetLiveWallpaperSpeed = onSetLiveWallpaperSpeed,
                            liveWallpaperIntensity = customization.liveWallpaperIntensity,
                            onSetLiveWallpaperIntensity = onSetLiveWallpaperIntensity
                        )
                    }
                    LauncherTab.SETTINGS -> {
                        SettingsScreen(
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
                            allAppsIncludingHidden = allAppsIncludingHidden,
                            onToggleAppHidden = onToggleAppHidden,
                            onToggleFavorite = onToggleFavorite,
                            onMoveAppOrder = onMoveAppOrder,
                            onAssignAppFolder = onAssignAppFolder,
                            onSaveFolders = onSaveFolders,
                            onExportJson = onExportJson,
                            onImportJson = onImportJson,
                            onResetDefaults = onResetDefaults
                        )
                    }
                }
            }
        }

        // Floating Profile Selector Modal
        AnimatedVisibility(
            visible = showProfilePicker,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            UserSelectionScreen(
                profiles = profiles,
                activeProfileId = activeProfile?.id,
                onSelectProfile = onSelectProfile,
                onCreateProfile = onCreateProfile,
                onDismiss = onCloseProfilePicker
            )
        }
    }
}
