package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai_companion.Waifu3DCompanionView
import com.example.ai_companion.WaifuChatSheet
import com.example.data.db.XLauncherDatabase
import com.example.data.model.AppEntry
import com.example.data.model.CompanionPosition
import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherTab
import com.example.data.repository.AppRepository
import com.example.data.repository.CustomizationStore
import com.example.data.repository.ProfileRepository
import com.example.data.repository.WallpaperRepository
import com.example.diagnostics.CrashReporter
import com.example.engine.components.ModeSwitcherPill
import com.example.modes.macos.MacOSModeScreen
import com.example.modes.pad.PadModeScreen
import com.example.modes.pc.PCModeScreen
import com.example.modes.ps5.PS5ModeScreen
import com.example.modes.switch_mode.SwitchModeScreen
import com.example.modes.xbox.XboxModeScreen
import com.example.ui.components.CrashReportDialog
import com.example.ui.components.DynamicWallpaperBackground
import com.example.ui.components.LiquidGlassBackdropState
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.handleGamepadInput
import com.example.ui.components.liquidGlass
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.XLauncherTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.ui.viewmodel.LauncherViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        val database = XLauncherDatabase.getDatabase(applicationContext)
        val appRepo = AppRepository(applicationContext, database.launcherDao())
        val wallpaperRepo = WallpaperRepository(applicationContext, database.launcherDao())
        val profileRepo = ProfileRepository(database.profileDao())
        val customizationStore = CustomizationStore(applicationContext)
        LauncherViewModelFactory(applicationContext, appRepo, wallpaperRepo, profileRepo, customizationStore)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Strictly lock launcher to sensor landscape orientation
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()

        setContent {
            XLauncherTheme {
                XLauncherApp(viewModel = viewModel)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.audioManager.release()
    }
}

@Composable
fun XLauncherApp(viewModel: LauncherViewModel) {
    val consoleMode by viewModel.consoleMode.collectAsStateWithLifecycle()
    val customization by viewModel.customizationSettings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val allAppsIncludingHidden by viewModel.allAppsIncludingHidden.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val focusedIndex by viewModel.focusedGameIndex.collectAsStateWithLifecycle()
    val focusedGame by viewModel.focusedGame.collectAsStateWithLifecycle()
    val launchingApp by viewModel.launchingApp.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val showProfilePicker by viewModel.showProfilePicker.collectAsStateWithLifecycle()
    val modePref by viewModel.modePreference.collectAsStateWithLifecycle()

    val companionState by viewModel.companionState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSheetOpen by viewModel.isChatSheetOpen.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()

    val globalWallpaperUri by viewModel.globalWallpaperUri.collectAsStateWithLifecycle()
    val landscapeWallpaperUri by viewModel.landscapeWallpaperUri.collectAsStateWithLifecycle()
    val selectedPresetId by viewModel.selectedPresetId.collectAsStateWithLifecycle()
    val blurRadius by viewModel.blurIntensity.collectAsStateWithLifecycle()
    val vignetteIntensity by viewModel.vignetteIntensity.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val pendingCrashReport by CrashReporter.pendingReport.collectAsStateWithLifecycle()

    var showSettingsModalInOtherMode by remember { mutableStateOf(false) }

    val activePreset = viewModel.wallpaperPresets.firstOrNull { it.id == selectedPresetId }
        ?: viewModel.wallpaperPresets.first()

    val resolvedWallpaperUri = landscapeWallpaperUri ?: globalWallpaperUri
    val rootFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        rootFocusRequester.requestFocus()
    }

    val baseDensity = LocalDensity.current
    val customDensity = remember(baseDensity, customization.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * customization.fontScale.coerceIn(0.85f, 1.25f)
        )
    }

    val backdropState = remember(
        customization.glassBlurRadius,
        customization.glassRefractionAmount,
        customization.glassTintAlpha,
        customization.accentColorHex,
        customization.reduceMotion
    ) {
        LiquidGlassBackdropState(
            blurRadius = customization.glassBlurRadius,
            refractionStrength = customization.glassRefractionAmount,
            tintAlpha = customization.glassTintAlpha,
            accentColor = Color(customization.accentColorHex),
            reduceMotion = customization.reduceMotion
        )
    }

    // Hardware Back handling
    BackHandler(
        enabled = isChatSheetOpen || showProfilePicker || showSettingsModalInOtherMode ||
            (consoleMode == LauncherConsoleMode.PS5 && activeTab != LauncherTab.HOME)
    ) {
        when {
            isChatSheetOpen -> viewModel.closeChatSheet()
            showProfilePicker -> viewModel.closeProfilePicker()
            showSettingsModalInOtherMode -> showSettingsModalInOtherMode = false
            consoleMode == LauncherConsoleMode.PS5 && activeTab != LauncherTab.HOME -> {
                viewModel.setActiveTab(LauncherTab.HOME)
            }
        }
    }

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        LocalLiquidGlassBackdrop provides backdropState
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(rootFocusRequester)
                .focusable()
                .handleGamepadInput(
                    onDpadLeft = { viewModel.selectPreviousGame() },
                    onDpadRight = { viewModel.selectNextGame() },
                    onButtonA = { viewModel.launchFocusedGame() },
                    onButtonB = {
                        when {
                            isChatSheetOpen -> viewModel.closeChatSheet()
                            showProfilePicker -> viewModel.closeProfilePicker()
                            showSettingsModalInOtherMode -> showSettingsModalInOtherMode = false
                            consoleMode == LauncherConsoleMode.PS5 && activeTab != LauncherTab.HOME -> {
                                viewModel.setActiveTab(LauncherTab.HOME)
                            }
                        }
                    },
                    onButtonX = {
                        focusedGame?.let { viewModel.toggleFavorite(it) }
                    },
                    onButtonY = {
                        viewModel.openChatSheet()
                    },
                    onShoulderL1 = {
                        if (consoleMode == LauncherConsoleMode.PS5) {
                            viewModel.previousTab()
                        } else {
                            viewModel.toggleMode()
                        }
                    },
                    onShoulderR1 = {
                        if (consoleMode == LauncherConsoleMode.PS5) {
                            viewModel.nextTab()
                        } else {
                            viewModel.toggleMode()
                        }
                    },
                    onSwitchMode = {
                        viewModel.toggleMode()
                    }
                )
        ) {
            // Fullscreen Dynamic Crossfading Live Shader / Photo Wallpaper Layer
            DynamicWallpaperBackground(
                focusedGame = if (consoleMode == LauncherConsoleMode.PS5 && activeTab == LauncherTab.HOME) focusedGame else null,
                globalWallpaperUri = resolvedWallpaperUri,
                activePreset = activePreset,
                liveWallpaperType = customization.liveWallpaperType,
                wallpaperSpeed = customization.liveWallpaperSpeed,
                wallpaperIntensity = customization.liveWallpaperIntensity,
                blurRadius = blurRadius,
                vignetteAlpha = vignetteIntensity,
                reduceMotion = customization.reduceMotion
            )

            // Main Landscape Multi-Mode Dashboard
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Top Floating Mode Switcher Pill Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ModeSwitcherPill(
                        currentMode = consoleMode,
                        onModeSelected = { selected ->
                            showSettingsModalInOtherMode = false
                            viewModel.setConsoleMode(selected)
                        }
                    )
                }

                // Animated Mode Transition Container (6 Modes)
                val transitionDuration = if (customization.reduceMotion) {
                    80
                } else {
                    (320 / customization.animationSpeedMultiplier.coerceAtLeast(0.5f)).toInt()
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = consoleMode,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(transitionDuration)) +
                                scaleIn(initialScale = if (customization.reduceMotion) 1f else 0.95f, animationSpec = tween(transitionDuration)))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(transitionDuration / 2)) +
                                        scaleOut(targetScale = if (customization.reduceMotion) 1f else 1.03f, animationSpec = tween(transitionDuration / 2))
                                )
                        },
                        label = "mode_transition"
                    ) { targetMode ->
                        when (targetMode) {
                            LauncherConsoleMode.PS5 -> {
                                PS5ModeScreen(
                                    activeTab = activeTab,
                                    onTabSelected = { viewModel.setActiveTab(it) },
                                    allApps = allApps,
                                    allAppsIncludingHidden = allAppsIncludingHidden,
                                    filteredApps = filteredApps,
                                    focusedIndex = focusedIndex,
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchGame = { viewModel.launchGame(it.packageName) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onSetCustomGameBanner = { pkg, uri ->
                                        viewModel.setCustomGameBanner(pkg, uri)
                                    },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                    selectedFilter = selectedFilter,
                                    onFilterChange = { viewModel.setSelectedFilter(it) },
                                    wallpaperPresets = viewModel.wallpaperPresets,
                                    selectedPresetId = selectedPresetId,
                                    onSelectPreset = { viewModel.setSelectedPreset(it) },
                                    globalWallpaperUri = resolvedWallpaperUri,
                                    onSetGlobalWallpaper = { viewModel.setGlobalWallpaper(it) },
                                    blurRadius = blurRadius,
                                    onSetBlurRadius = { viewModel.setBlurIntensity(it) },
                                    vignetteIntensity = vignetteIntensity,
                                    onSetVignetteIntensity = { viewModel.setVignetteIntensity(it) },
                                    profiles = profiles,
                                    activeProfile = activeProfile,
                                    showProfilePicker = showProfilePicker,
                                    onOpenProfilePicker = { viewModel.openProfilePicker() },
                                    onCloseProfilePicker = { viewModel.closeProfilePicker() },
                                    onSelectProfile = { viewModel.selectProfile(it) },
                                    onCreateProfile = { name, emoji -> viewModel.createProfile(name, emoji) },
                                    modePreference = modePref,
                                    onSetModePreference = { viewModel.setModePreference(it) },
                                    customization = customization,
                                    currentMode = consoleMode,
                                    onSelectMode = { viewModel.setConsoleMode(it) },
                                    onUpdateModeConfig = { m, cfg -> viewModel.updateModeConfig(m, cfg) },
                                    onUpdateAccentColor = { viewModel.updateAccentColor(it) },
                                    onUpdateGlassOptics = { b, r, t -> viewModel.updateGlassOptics(b, r, t) },
                                    onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                                    onUpdateFontScale = { viewModel.updateFontScale(it) },
                                    onUpdateClockFormat = { viewModel.updateClockFormat(it) },
                                    onUpdateAudioSettings = { en, vol, hap -> viewModel.updateAudioSettings(en, vol, hap) },
                                    onUpdateAnimationSettings = { spd, red -> viewModel.updateAnimationSettings(spd, red) },
                                    onUpdateCompanionSettings = { vis, sc, pos, idl ->
                                        viewModel.updateCompanionSettings(vis, sc, pos, idl)
                                    },
                                    onSelectLiveWallpaper = { viewModel.selectLiveWallpaper(it) },
                                    onSetLiveWallpaperSpeed = { viewModel.setLiveWallpaperSpeed(it) },
                                    onSetLiveWallpaperIntensity = { viewModel.setLiveWallpaperIntensity(it) },
                                    onToggleAppHidden = { viewModel.toggleAppHidden(it) },
                                    onMoveAppOrder = { app, delta -> viewModel.moveAppOrder(app, delta) },
                                    onAssignAppFolder = { app, fId -> viewModel.assignAppFolder(app, fId) },
                                    onSaveFolders = { viewModel.saveFolders(it) },
                                    onExportJson = { viewModel.exportCustomizationJson() },
                                    onImportJson = { viewModel.importCustomizationJson(it) },
                                    onResetDefaults = { viewModel.resetCustomizationDefaults() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherConsoleMode.PAD -> {
                                PadModeScreen(
                                    apps = allApps,
                                    focusedIndex = focusedIndex,
                                    modeConfig = customization.modeConfigFor(LauncherConsoleMode.PAD),
                                    folders = customization.folders,
                                    use24HourClock = customization.use24HourClock,
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchApp = { viewModel.launchGame(it.packageName) },
                                    onOpenSettings = { showSettingsModalInOtherMode = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherConsoleMode.XBOX -> {
                                XboxModeScreen(
                                    games = allApps,
                                    focusedIndex = focusedIndex,
                                    modeConfig = customization.modeConfigFor(LauncherConsoleMode.XBOX),
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchGame = { viewModel.launchGame(it.packageName) },
                                    onOpenSettings = { showSettingsModalInOtherMode = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherConsoleMode.SWITCH -> {
                                SwitchModeScreen(
                                    games = allApps,
                                    focusedIndex = focusedIndex,
                                    activeProfile = activeProfile,
                                    modeConfig = customization.modeConfigFor(LauncherConsoleMode.SWITCH),
                                    use24HourClock = customization.use24HourClock,
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchGame = { viewModel.launchGame(it.packageName) },
                                    onOpenSettings = { showSettingsModalInOtherMode = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherConsoleMode.MACOS -> {
                                MacOSModeScreen(
                                    apps = allApps,
                                    focusedIndex = focusedIndex,
                                    modeConfig = customization.modeConfigFor(LauncherConsoleMode.MACOS),
                                    use24HourClock = customization.use24HourClock,
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchApp = { viewModel.launchGame(it.packageName) },
                                    onOpenSettings = { showSettingsModalInOtherMode = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherConsoleMode.PC -> {
                                PCModeScreen(
                                    apps = allApps,
                                    focusedIndex = focusedIndex,
                                    modeConfig = customization.modeConfigFor(LauncherConsoleMode.PC),
                                    use24HourClock = customization.use24HourClock,
                                    onGameFocused = { viewModel.setFocusedGameIndex(it) },
                                    onLaunchApp = { viewModel.launchGame(it.packageName) },
                                    onOpenSettings = { showSettingsModalInOtherMode = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            // In-Place Settings Overlay Modal when opened from Pad / Xbox / Switch / Mac / PC modes
            AnimatedVisibility(
                visible = showSettingsModalInOtherMode,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xD9060913))
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "X Launcher Customization Studio (${consoleMode.displayName})",
                                color = TextWhitePrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .liquidGlass(
                                        shape = CircleShape,
                                        backgroundColor = Color(0x33FFFFFF),
                                        strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                                    )
                                    .clickable { showSettingsModalInOtherMode = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Settings", tint = TextWhitePrimary, modifier = Modifier.size(18.dp))
                            }
                        }

                        SettingsScreen(
                            modePreference = modePref,
                            onSetModePreference = { viewModel.setModePreference(it) },
                            customization = customization,
                            currentMode = consoleMode,
                            onSelectMode = { viewModel.setConsoleMode(it) },
                            onUpdateModeConfig = { m, cfg -> viewModel.updateModeConfig(m, cfg) },
                            onUpdateAccentColor = { viewModel.updateAccentColor(it) },
                            onUpdateGlassOptics = { b, r, t -> viewModel.updateGlassOptics(b, r, t) },
                            onUpdateThemeMode = { viewModel.updateThemeMode(it) },
                            onUpdateFontScale = { viewModel.updateFontScale(it) },
                            onUpdateClockFormat = { viewModel.updateClockFormat(it) },
                            onUpdateAudioSettings = { en, vol, hap -> viewModel.updateAudioSettings(en, vol, hap) },
                            onUpdateAnimationSettings = { spd, red -> viewModel.updateAnimationSettings(spd, red) },
                            onUpdateCompanionSettings = { vis, sc, pos, idl ->
                                viewModel.updateCompanionSettings(vis, sc, pos, idl)
                            },
                            allAppsIncludingHidden = allAppsIncludingHidden,
                            onToggleAppHidden = { viewModel.toggleAppHidden(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onMoveAppOrder = { app, delta -> viewModel.moveAppOrder(app, delta) },
                            onAssignAppFolder = { app, fId -> viewModel.assignAppFolder(app, fId) },
                            onSaveFolders = { viewModel.saveFolders(it) },
                            onExportJson = { viewModel.exportCustomizationJson() },
                            onImportJson = { viewModel.importCustomizationJson(it) },
                            onResetDefaults = { viewModel.resetCustomizationDefaults() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Shared-Element / Zoom Launch Transition Overlay from Tile to App
            AnimatedVisibility(
                visible = launchingApp != null,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.65f, animationSpec = tween(220)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 1.25f, animationSpec = tween(180))
            ) {
                launchingApp?.let { app ->
                    AppLaunchZoomOverlay(app = app, accentColor = Color(customization.accentColorHex))
                }
            }

            // Floating 3D Anime Assistant ("Kira") positioned by customization.companionPosition
            if (companionState.isVisible && customization.companionVisible) {
                LaunchedEffect(customization.companionPosition) {
                    CrashReporter.logBreadcrumb(
                        "3D_INIT",
                        "Mounting 3D Companion host (position=${customization.companionPosition.name}, scale=${customization.companionScale})"
                    )
                }
                val companionAlignment = when (customization.companionPosition) {
                    CompanionPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                    CompanionPosition.BOTTOM_LEFT -> Alignment.BottomStart
                    CompanionPosition.TOP_RIGHT -> Alignment.TopEnd
                }
                Box(
                    modifier = Modifier
                        .align(companionAlignment)
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = if (customization.companionPosition == CompanionPosition.TOP_RIGHT) 58.dp else 20.dp,
                            bottom = 24.dp
                        )
                ) {
                    Waifu3DCompanionView(
                        state = companionState,
                        onTapAvatar = { viewModel.tapWaifu() },
                        onOpenChat = { viewModel.openChatSheet() },
                        onDismiss = { viewModel.toggleWaifuVisibility(false) },
                        companionScale = customization.companionScale,
                        idleIntensity = customization.companionIdleIntensity,
                        reduceMotion = customization.reduceMotion
                    )
                }
            }

            // Slide-out Liquid Glass AI Chat Sheet
            AnimatedVisibility(
                visible = isChatSheetOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                WaifuChatSheet(
                    messages = chatMessages,
                    isLoading = isChatLoading,
                    onSendMessage = { viewModel.sendWaifuMessage(it) },
                    onClose = { viewModel.closeChatSheet() }
                )
            }

            // Previous-Session Crash Report Dialog (Selectable text + Copy button)
            pendingCrashReport?.let { report ->
                CrashReportDialog(
                    reportText = report,
                    onDismiss = { CrashReporter.dismissPendingReport() }
                )
            }
        }
    }
}

@Composable
private fun AppLaunchZoomOverlay(
    app: AppEntry,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060913)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(32.dp),
                    backgroundColor = Color(0x440F172A),
                    strokeColors = listOf(Color.White, accentColor),
                    isFocusedLens = true
                )
                .padding(horizontal = 42.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.toBitmap(144, 144).asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(accentColor.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = app.label,
                color = TextWhitePrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Launching...",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
