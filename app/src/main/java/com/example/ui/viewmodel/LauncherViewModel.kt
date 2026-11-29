package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai_companion.GeminiWaifuService
import com.example.data.model.ActiveMode
import com.example.data.model.AppCategory
import com.example.data.model.AppEntry
import com.example.data.model.AppFolder
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionPosition
import com.example.data.model.CompanionState
import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LauncherModePreference
import com.example.data.model.LauncherTab
import com.example.data.model.LiveWallpaperType
import com.example.data.model.PerModeConfig
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WaifuMood
import com.example.data.model.WallpaperPreset
import com.example.data.repository.AppRepository
import com.example.data.repository.CustomizationStore
import com.example.data.repository.ProfileRepository
import com.example.data.repository.WallpaperRepository
import com.example.diagnostics.CrashReporter
import com.example.engine.audio.LauncherAudioManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(
    private val context: Context,
    private val appRepository: AppRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val profileRepository: ProfileRepository,
    private val customizationStore: CustomizationStore = CustomizationStore(context.applicationContext)
) : ViewModel() {

    val audioManager: LauncherAudioManager = LauncherAudioManager.getInstance(context)
    private val geminiService = GeminiWaifuService()

    // Full Customization Settings (DataStore)
    val customizationSettings: StateFlow<LauncherCustomizationSettings> = customizationStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LauncherCustomizationSettings())

    // Dynamic Multi-Console & Multi-Platform Mode (6 modes: PS5, PAD, XBOX, SWITCH, MACOS, PC)
    private val _consoleMode = MutableStateFlow(LauncherConsoleMode.PS5)
    val consoleMode: StateFlow<LauncherConsoleMode> = _consoleMode.asStateFlow()

    // Landscape Console Mode
    val modePreference: StateFlow<LauncherModePreference> = wallpaperRepository.modePreferenceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LauncherModePreference.FORCE_CONSOLE)

    val activeMode: StateFlow<ActiveMode> = MutableStateFlow(ActiveMode.CONSOLE).asStateFlow()

    // Tab Navigation for Console Mode
    private val _activeTab = MutableStateFlow(LauncherTab.HOME)
    val activeTab: StateFlow<LauncherTab> = _activeTab.asStateFlow()

    // Installed Apps & Games (including hidden for Settings manager)
    val allAppsIncludingHidden: StateFlow<List<AppEntry>> = appRepository.getInstalledAppsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Visible Apps & Games (excluding hidden apps)
    val allApps: StateFlow<List<AppEntry>> = allAppsIncludingHidden
        .map { list -> list.filterNot { it.isHidden } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search and Library Filtering
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow("All")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val filteredApps: StateFlow<List<AppEntry>> = combine(
        allApps,
        _searchQuery,
        _selectedFilter
    ) { apps, query, filter ->
        apps.filter { app ->
            val matchesQuery = query.isBlank() || app.label.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                "Games" -> app.category == AppCategory.GAME
                "Apps" -> app.category == AppCategory.APP
                "Favorites" -> app.isFavorite
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Home Carousel Focus
    private val _focusedGameIndex = MutableStateFlow(0)
    val focusedGameIndex: StateFlow<Int> = _focusedGameIndex.asStateFlow()

    val focusedGame: StateFlow<AppEntry?> = combine(allApps, _focusedGameIndex) { apps, index ->
        if (apps.isNotEmpty() && index in apps.indices) {
            apps[index]
        } else if (apps.isNotEmpty()) {
            apps.first()
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Animated Launch Overlay Target
    private val _launchingApp = MutableStateFlow<AppEntry?>(null)
    val launchingApp: StateFlow<AppEntry?> = _launchingApp.asStateFlow()

    // User Profiles
    val profiles: StateFlow<List<UserProfile>> = profileRepository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeProfile = MutableStateFlow<UserProfile?>(null)
    val activeProfile: StateFlow<UserProfile?> = _activeProfile.asStateFlow()

    private val _showProfilePicker = MutableStateFlow(false)
    val showProfilePicker: StateFlow<Boolean> = _showProfilePicker.asStateFlow()

    // Wallpapers & Ambient Themes
    val globalWallpaperUri: StateFlow<String?> = wallpaperRepository.globalWallpaperUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val landscapeWallpaperUri: StateFlow<String?> = wallpaperRepository.landscapeWallpaperUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedPresetId: StateFlow<String> = wallpaperRepository.selectedPresetIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WallpaperRepository.DEFAULT_PRESETS.first().id)

    val blurIntensity: StateFlow<Float> = wallpaperRepository.blurIntensityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 12f)

    val vignetteIntensity: StateFlow<Float> = wallpaperRepository.vignetteIntensityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.65f)

    val wallpaperPresets: List<WallpaperPreset> = wallpaperRepository.getPresets()

    // Per-game banner customization dialog target
    private val _gameForBannerCustomization = MutableStateFlow<AppEntry?>(null)
    val gameForBannerCustomization: StateFlow<AppEntry?> = _gameForBannerCustomization.asStateFlow()

    // 3D Anime Assistant & AI Chat State
    private val _companionState = MutableStateFlow(CompanionState())
    val companionState: StateFlow<CompanionState> = _companionState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                sender = "Kira",
                text = "Konnichiwa, Senpai! Ready for a gaming session? You can ask me anything or command me to switch between PS5, Pad, Xbox, Switch, MacBook, or PC modes! ✨",
                isAi = true
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatSheetOpen = MutableStateFlow(false)
    val isChatSheetOpen: StateFlow<Boolean> = _isChatSheetOpen.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    init {
        viewModelScope.launch {
            profiles.collect { list ->
                if (_activeProfile.value == null && list.isNotEmpty()) {
                    _activeProfile.value = list.first()
                }
            }
        }
        viewModelScope.launch {
            customizationSettings.collect { settings ->
                if (_consoleMode.value != settings.lastConsoleMode) {
                    CrashReporter.logBreadcrumb("MODE", "Restored saved mode: ${_consoleMode.value.name} -> ${settings.lastConsoleMode.name}")
                    _consoleMode.value = settings.lastConsoleMode
                }
                audioManager.configureAudio(
                    mode = settings.lastConsoleMode,
                    enabled = settings.isUiSoundEnabled,
                    volume = settings.uiSoundVolume,
                    haptics = settings.isControllerHapticsEnabled
                )
                _companionState.value = _companionState.value.copy(isVisible = settings.companionVisible)
            }
        }
    }

    fun setConsoleMode(mode: LauncherConsoleMode) {
        val previous = _consoleMode.value
        CrashReporter.logBreadcrumb("MODE", "Mode switch: ${previous.name} -> ${mode.name}")
        audioManager.setSoundPack(mode)
        audioManager.playSfx(LauncherAudioManager.SoundEffect.MODE_SWITCH)
        _consoleMode.value = mode
        setModePreference(LauncherModePreference.FORCE_CONSOLE)
        viewModelScope.launch {
            customizationStore.setLastConsoleMode(mode)
        }
        _companionState.value = _companionState.value.copy(
            currentSpeech = "Switched to ${mode.displayName}! Let's roll! ✨",
            mood = WaifuMood.HAPPY
        )
    }

    fun setModePreference(pref: LauncherModePreference) {
        viewModelScope.launch {
            wallpaperRepository.setModePreference(pref)
        }
    }

    fun toggleMode() {
        val modes = LauncherConsoleMode.values()
        val nextIdx = (_consoleMode.value.ordinal + 1) % modes.size
        setConsoleMode(modes[nextIdx])
    }

    fun switchToConsoleMode() {
        setConsoleMode(LauncherConsoleMode.PS5)
    }

    fun setActiveTab(tab: LauncherTab) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        _activeTab.value = tab
    }

    fun setFocusedGameIndex(index: Int) {
        val total = allApps.value.size
        if (total > 0 && index != _focusedGameIndex.value) {
            audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
            _focusedGameIndex.value = index.coerceIn(0, total - 1)
        }
    }

    fun selectNextGame() {
        val total = allApps.value.size
        if (total > 0) {
            audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
            _focusedGameIndex.value = (_focusedGameIndex.value + 1) % total
        }
    }

    fun selectPreviousGame() {
        val total = allApps.value.size
        if (total > 0) {
            audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
            _focusedGameIndex.value = if (_focusedGameIndex.value - 1 < 0) total - 1 else _focusedGameIndex.value - 1
        }
    }

    fun nextTab() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
        val tabs = LauncherTab.values()
        val nextIdx = (activeTab.value.ordinal + 1) % tabs.size
        _activeTab.value = tabs[nextIdx]
    }

    fun previousTab() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
        val tabs = LauncherTab.values()
        val prevIdx = if (activeTab.value.ordinal - 1 < 0) tabs.size - 1 else activeTab.value.ordinal - 1
        _activeTab.value = tabs[prevIdx]
    }

    fun launchFocusedGame(): Boolean {
        val target = focusedGame.value ?: return false
        launchGameWithTransition(target)
        return true
    }

    fun launchGame(packageName: String) {
        val entry = allApps.value.firstOrNull { it.packageName == packageName }
        if (entry != null) {
            launchGameWithTransition(entry)
        } else {
            audioManager.playSfx(LauncherAudioManager.SoundEffect.LAUNCH)
            viewModelScope.launch {
                appRepository.launchApp(packageName)
            }
        }
    }

    private fun launchGameWithTransition(app: AppEntry) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.LAUNCH)
        viewModelScope.launch {
            _launchingApp.value = app
            val reduceMotion = customizationSettings.value.reduceMotion
            val speed = customizationSettings.value.animationSpeedMultiplier.coerceAtLeast(0.5f)
            if (!reduceMotion) {
                delay((220L / speed).toLong())
            }
            appRepository.launchApp(app.packageName)
            delay(180L)
            _launchingApp.value = null
        }
    }

    fun toggleFavorite(game: AppEntry) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            appRepository.toggleFavorite(game.packageName, game.isFavorite)
        }
    }

    fun toggleAppHidden(game: AppEntry) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            appRepository.toggleHidden(game.packageName, game.isHidden)
        }
    }

    fun moveAppOrder(game: AppEntry, delta: Int) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.NAVIGATE)
        viewModelScope.launch {
            val currentList = allAppsIncludingHidden.value
            val idx = currentList.indexOfFirst { it.packageName == game.packageName }
            if (idx != -1) {
                val targetIdx = (idx + delta).coerceIn(0, currentList.lastIndex)
                if (targetIdx != idx) {
                    val neighbor = currentList[targetIdx]
                    appRepository.updateSortOrder(game.packageName, targetIdx)
                    appRepository.updateSortOrder(neighbor.packageName, idx)
                }
            }
        }
    }

    fun assignAppFolder(game: AppEntry, folderId: String?) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            appRepository.assignAppToFolder(game.packageName, folderId)
        }
    }

    fun saveFolders(folders: List<AppFolder>) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            customizationStore.saveFolders(folders)
        }
    }

    // Customization Store Updates
    fun updateModeConfig(mode: LauncherConsoleMode, config: PerModeConfig) {
        viewModelScope.launch {
            customizationStore.updateModeConfig(mode, config)
        }
    }

    fun updateAccentColor(colorHex: Long) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateGlobalVisuals(
                accentColorHex = colorHex,
                glassBlur = s.glassBlurRadius,
                glassRefraction = s.glassRefractionAmount,
                glassTint = s.glassTintAlpha,
                themeMode = s.themeMode,
                fontScale = s.fontScale,
                use24HourClock = s.use24HourClock
            )
        }
    }

    fun updateGlassOptics(blur: Float, refraction: Float, tint: Float) {
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateGlobalVisuals(
                accentColorHex = s.accentColorHex,
                glassBlur = blur,
                glassRefraction = refraction,
                glassTint = tint,
                themeMode = s.themeMode,
                fontScale = s.fontScale,
                use24HourClock = s.use24HourClock
            )
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateGlobalVisuals(
                accentColorHex = s.accentColorHex,
                glassBlur = s.glassBlurRadius,
                glassRefraction = s.glassRefractionAmount,
                glassTint = s.glassTintAlpha,
                themeMode = themeMode,
                fontScale = s.fontScale,
                use24HourClock = s.use24HourClock
            )
        }
    }

    fun updateFontScale(fontScale: Float) {
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateGlobalVisuals(
                accentColorHex = s.accentColorHex,
                glassBlur = s.glassBlurRadius,
                glassRefraction = s.glassRefractionAmount,
                glassTint = s.glassTintAlpha,
                themeMode = s.themeMode,
                fontScale = fontScale,
                use24HourClock = s.use24HourClock
            )
        }
    }

    fun updateClockFormat(use24Hour: Boolean) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateGlobalVisuals(
                accentColorHex = s.accentColorHex,
                glassBlur = s.glassBlurRadius,
                glassRefraction = s.glassRefractionAmount,
                glassTint = s.glassTintAlpha,
                themeMode = s.themeMode,
                fontScale = s.fontScale,
                use24HourClock = use24Hour
            )
        }
    }

    fun updateAudioSettings(soundEnabled: Boolean, volume: Float, haptics: Boolean) {
        viewModelScope.launch {
            customizationStore.updateAudioSettings(soundEnabled, volume, haptics)
        }
    }

    fun updateAnimationSettings(speed: Float, reduceMotion: Boolean) {
        viewModelScope.launch {
            customizationStore.updateAnimationSettings(speed, reduceMotion)
        }
    }

    fun updateCompanionSettings(visible: Boolean, scale: Float, pos: CompanionPosition, idleIntensity: Float) {
        viewModelScope.launch {
            customizationStore.updateCompanionSettings(visible, scale, pos, idleIntensity)
        }
    }

    fun selectLiveWallpaper(type: LiveWallpaperType) {
        CrashReporter.logBreadcrumb("WALLPAPER", "Selected live wallpaper: ${type.id}")
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateWallpaperSettings(
                type = type,
                speed = s.liveWallpaperSpeed,
                intensity = s.liveWallpaperIntensity,
                dim = s.wallpaperDimAmount,
                blur = s.wallpaperBlurAmount
            )
        }
    }

    fun setLiveWallpaperSpeed(speed: Float) {
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateWallpaperSettings(
                type = s.liveWallpaperType,
                speed = speed,
                intensity = s.liveWallpaperIntensity,
                dim = s.wallpaperDimAmount,
                blur = s.wallpaperBlurAmount
            )
        }
    }

    fun setLiveWallpaperIntensity(intensity: Float) {
        viewModelScope.launch {
            val s = customizationSettings.value
            customizationStore.updateWallpaperSettings(
                type = s.liveWallpaperType,
                speed = s.liveWallpaperSpeed,
                intensity = intensity,
                dim = s.wallpaperDimAmount,
                blur = s.wallpaperBlurAmount
            )
        }
    }

    fun exportCustomizationJson(): String {
        return customizationSettings.value.toExportJson()
    }

    fun importCustomizationJson(rawJson: String): Boolean {
        val parsed = LauncherCustomizationSettings.fromImportJson(rawJson) ?: return false
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            customizationStore.applyImportedSettings(parsed)
        }
        return true
    }

    fun resetCustomizationDefaults() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.BACK)
        viewModelScope.launch {
            customizationStore.resetToDefaults()
        }
    }

    // AI Companion Interactions
    fun tapWaifu() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.CHAT_RECEIVE)
        val happyPhrases = listOf(
            "Hehe, that tickles Senpai! (｡♥‿♥｡)",
            "Kira is always cheering for you! Let's win! ✨",
            "Target locked on happiness! 🚀💖",
            "Need a console recommendation? Just ask me! 🎮"
        )
        _companionState.value = _companionState.value.copy(
            mood = WaifuMood.HAPPY,
            currentSpeech = happyPhrases.random()
        )
    }

    fun toggleWaifuVisibility(visible: Boolean) {
        _companionState.value = _companionState.value.copy(isVisible = visible)
        val s = customizationSettings.value
        updateCompanionSettings(visible, s.companionScale, s.companionPosition, s.companionIdleIntensity)
    }

    fun openChatSheet() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        _isChatSheetOpen.value = true
    }

    fun closeChatSheet() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.BACK)
        _isChatSheetOpen.value = false
    }

    fun sendWaifuMessage(prompt: String) {
        if (prompt.isBlank()) return
        audioManager.playSfx(LauncherAudioManager.SoundEffect.CHAT_SEND)

        val userMsg = ChatMessage(sender = "User", text = prompt, isAi = false)
        _chatMessages.value = _chatMessages.value + userMsg
        _isChatLoading.value = true
        _companionState.value = _companionState.value.copy(mood = WaifuMood.THINKING)

        viewModelScope.launch {
            val replyText = geminiService.generateReply(prompt, _chatMessages.value)
            _isChatLoading.value = false
            audioManager.playSfx(LauncherAudioManager.SoundEffect.CHAT_RECEIVE)

            val aiMsg = ChatMessage(sender = "Kira", text = replyText, isAi = true)
            _chatMessages.value = _chatMessages.value + aiMsg
            _companionState.value = _companionState.value.copy(
                mood = WaifuMood.TALKING,
                currentSpeech = replyText.take(65) + if (replyText.length > 65) "..." else "",
                isSpeaking = true
            )

            // Parse commands from AI response across all 6 modes
            when {
                replyText.contains("[SWITCH_MODE: pad]") -> setConsoleMode(LauncherConsoleMode.PAD)
                replyText.contains("[SWITCH_MODE: switch]") -> setConsoleMode(LauncherConsoleMode.SWITCH)
                replyText.contains("[SWITCH_MODE: xbox]") -> setConsoleMode(LauncherConsoleMode.XBOX)
                replyText.contains("[SWITCH_MODE: ps5]") -> setConsoleMode(LauncherConsoleMode.PS5)
                replyText.contains("[SWITCH_MODE: macos]") -> setConsoleMode(LauncherConsoleMode.MACOS)
                replyText.contains("[SWITCH_MODE: pc]") -> setConsoleMode(LauncherConsoleMode.PC)
            }

            delay(3000L)
            _companionState.value = _companionState.value.copy(isSpeaking = false, mood = WaifuMood.IDLE)
        }
    }

    fun setGlobalWallpaper(uri: Uri?) {
        viewModelScope.launch {
            wallpaperRepository.setGlobalWallpaper(uri)
        }
    }

    fun setLandscapeWallpaper(uri: Uri?) {
        viewModelScope.launch {
            wallpaperRepository.setLandscapeWallpaper(uri)
        }
    }

    fun setSelectedPreset(presetId: String) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        viewModelScope.launch {
            wallpaperRepository.setSelectedPreset(presetId)
        }
    }

    fun setBlurIntensity(blur: Float) {
        viewModelScope.launch {
            wallpaperRepository.setBlurIntensity(blur)
            val s = customizationSettings.value
            customizationStore.updateWallpaperSettings(
                type = s.liveWallpaperType,
                speed = s.liveWallpaperSpeed,
                intensity = s.liveWallpaperIntensity,
                dim = s.wallpaperDimAmount,
                blur = blur
            )
        }
    }

    fun setVignetteIntensity(vignette: Float) {
        viewModelScope.launch {
            wallpaperRepository.setVignetteIntensity(vignette)
            val s = customizationSettings.value
            customizationStore.updateWallpaperSettings(
                type = s.liveWallpaperType,
                speed = s.liveWallpaperSpeed,
                intensity = s.liveWallpaperIntensity,
                dim = vignette,
                blur = s.wallpaperBlurAmount
            )
        }
    }

    fun setCustomGameBanner(packageName: String, uri: Uri?) {
        viewModelScope.launch {
            appRepository.updateCustomBanner(packageName, uri?.toString())
            _gameForBannerCustomization.value = null
        }
    }

    fun selectProfile(profile: UserProfile) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        _activeProfile.value = profile
        _showProfilePicker.value = false
    }

    fun openProfilePicker() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        _showProfilePicker.value = true
    }

    fun closeProfilePicker() {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.BACK)
        _showProfilePicker.value = false
    }

    fun createProfile(name: String, emoji: String) {
        viewModelScope.launch {
            profileRepository.createProfile(name, emoji)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedFilter(filter: String) {
        audioManager.playSfx(LauncherAudioManager.SoundEffect.SELECT)
        _selectedFilter.value = filter
    }
}

class LauncherViewModelFactory(
    private val context: Context,
    private val appRepository: AppRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val profileRepository: ProfileRepository,
    private val customizationStore: CustomizationStore = CustomizationStore(context.applicationContext)
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            return LauncherViewModel(
                context,
                appRepository,
                wallpaperRepository,
                profileRepository,
                customizationStore
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
