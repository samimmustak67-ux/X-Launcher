package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppEntry
import com.example.data.model.AppFolder
import com.example.data.model.CompanionPosition
import com.example.data.model.IconStyle
import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LauncherModePreference
import com.example.data.model.LayoutDensity
import com.example.data.model.PerModeConfig
import com.example.data.model.ThemeMode
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import java.util.UUID

private enum class SettingsSection(val title: String) {
    MODES_AND_LAYOUT("Modes & Layout"),
    GLASS_AND_GLOBAL("Liquid Glass & Global"),
    SOUND_AND_MOTION("Sound & Animations"),
    COMPANION("3D Companion"),
    APPS_AND_FOLDERS("Apps & Folders"),
    PRESETS_AND_SYSTEM("Backup & System")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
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
    allAppsIncludingHidden: List<AppEntry> = emptyList(),
    onToggleAppHidden: (AppEntry) -> Unit = {},
    onToggleFavorite: (AppEntry) -> Unit = {},
    onMoveAppOrder: (AppEntry, Int) -> Unit = { _, _ -> },
    onAssignAppFolder: (AppEntry, String?) -> Unit = { _, _ -> },
    onSaveFolders: (List<AppFolder>) -> Unit = {},
    onExportJson: () -> String = { "{}" },
    onImportJson: (String) -> Boolean = { false },
    onResetDefaults: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSection by remember { mutableStateOf(SettingsSection.MODES_AND_LAYOUT) }
    var selectedModeForConfig by remember(currentMode) { mutableStateOf(currentMode) }
    val activeModeConfig = customization.modeConfigFor(selectedModeForConfig)
    val accentColor = Color(customization.accentColorHex)

    // Dialog states for JSON Export/Import & Folder Creation
    var jsonDialogText by remember { mutableStateOf<String?>(null) }
    var isImportDialog by remember { mutableStateOf(false) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }

    // SAF Document Export Launcher
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
                importFeedback = "Exported preset JSON successfully!"
            } catch (e: Exception) {
                importFeedback = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    // SAF Document Import Launcher
    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    val ok = onImportJson(content)
                    importFeedback = if (ok) "Preset imported and applied!" else "Invalid preset JSON format."
                }
            } catch (e: Exception) {
                importFeedback = "Import failed: ${e.localizedMessage}"
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Left Column: Category Rail + Live Preview Box
        Column(
            modifier = Modifier
                .width(240.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "CUSTOMIZATION STUDIO",
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            SettingsSection.values().forEach { section ->
                val isSelected = section == activeSection
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = if (isSelected) accentColor.copy(alpha = 0.25f) else Color(0x220B101D),
                            strokeColors = if (isSelected) listOf(accentColor, GlassWhiteHigh) else listOf(GlassWhiteHigh, GlassWhiteLow),
                            isFocusedLens = isSelected
                        )
                        .clickable { activeSection = section }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = section.title,
                        color = if (isSelected) TextWhitePrimary else TextWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Real-Time Live Preview Card
            LiveCustomizationPreviewCard(
                mode = selectedModeForConfig,
                config = activeModeConfig,
                accentColor = accentColor,
                refractionAmount = customization.glassRefractionAmount,
                tintAlpha = customization.glassTintAlpha
            )
        }

        // Right Column: Active Section Controls
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .liquidGlass(
                    shape = RoundedCornerShape(22.dp),
                    backgroundColor = Color(0x260B101D),
                    strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeSection) {
                SettingsSection.MODES_AND_LAYOUT -> {
                    Text(
                        text = "6 Launcher Modes & Per-Mode Layout",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Switch active console/desktop mode or press L2/R2/Select on your controller anytime.",
                        color = TextWhiteSecondary,
                        fontSize = 12.sp
                    )

                    // 6 Modes Grid
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LauncherConsoleMode.values().forEach { mode ->
                            val isCurrent = mode == currentMode
                            LiquidGlassCard(
                                isSelected = isCurrent,
                                onClick = {
                                    selectedModeForConfig = mode
                                    onSelectMode(mode)
                                },
                                accentColor = mode.accentColor,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(68.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${mode.iconText} ${mode.shortName}",
                                            color = TextWhitePrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isCurrent) "Active Mode" else "Tap to Switch",
                                            color = if (isCurrent) mode.accentColor else TextWhiteMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Active",
                                            tint = mode.accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Per-Mode Config Editor
                    Text(
                        text = "Per-Mode Layout Settings (${selectedModeForConfig.displayName})",
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Layout Density
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Layout Density", color = TextWhiteSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LayoutDensity.values().forEach { density ->
                                SelectableChip(
                                    label = density.label,
                                    selected = activeModeConfig.density == density,
                                    accentColor = accentColor,
                                    onClick = {
                                        onUpdateModeConfig(
                                            selectedModeForConfig,
                                            activeModeConfig.copy(density = density)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Tile Size Slider
                    LabeledSlider(
                        label = "Tile Size Scale",
                        valueText = "${(activeModeConfig.tileSizeScale * 100).toInt()}%",
                        value = activeModeConfig.tileSizeScale,
                        valueRange = 0.75f..1.35f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateModeConfig(selectedModeForConfig, activeModeConfig.copy(tileSizeScale = it))
                        }
                    )

                    // Corner Radius Slider
                    LabeledSlider(
                        label = "Tile Corner Radius",
                        valueText = "${activeModeConfig.cornerRadiusDp.toInt()} dp",
                        value = activeModeConfig.cornerRadiusDp,
                        valueRange = 6f..34f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateModeConfig(selectedModeForConfig, activeModeConfig.copy(cornerRadiusDp = it))
                        }
                    )

                    // Show Labels Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show App & Game Labels", color = TextWhiteSecondary, fontSize = 12.sp)
                        Switch(
                            checked = activeModeConfig.showLabels,
                            onCheckedChange = {
                                onUpdateModeConfig(selectedModeForConfig, activeModeConfig.copy(showLabels = it))
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }

                    // Icon Style Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Icon Frame & Filter Style", color = TextWhiteSecondary, fontSize = 12.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconStyle.values().forEach { style ->
                                SelectableChip(
                                    label = style.label,
                                    selected = activeModeConfig.iconStyle == style,
                                    accentColor = accentColor,
                                    onClick = {
                                        onUpdateModeConfig(
                                            selectedModeForConfig,
                                            activeModeConfig.copy(iconStyle = style)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                SettingsSection.GLASS_AND_GLOBAL -> {
                    Text(
                        text = "True Liquid Glass Optics & Global Theme",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Accent Color Swatches
                    val swatches = listOf(
                        0xFF00F0FFL to "Electric Cyan",
                        0xFF9D4EDDL to "Neon Violet",
                        0xFF107C10L to "Xbox Emerald",
                        0xFFE60012L to "Switch Crimson",
                        0xFFF59E0BL to "Amber Gold",
                        0xFFEC4899L to "Cyber Rose",
                        0xFF38BDF8L to "Sky Ice"
                    )
                    Text("Global Accent Color", color = TextWhiteSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        swatches.forEach { (hex, name) ->
                            val swatchColor = Color(hex)
                            val isSelected = customization.accentColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.3f),
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateAccentColor(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = name,
                                        tint = Color(0xFF0A0F1D),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Glass Blur Radius
                    LabeledSlider(
                        label = "Liquid Glass Blur Radius",
                        valueText = "${customization.glassBlurRadius.toInt()} dp",
                        value = customization.glassBlurRadius,
                        valueRange = 0f..32f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateGlassOptics(it, customization.glassRefractionAmount, customization.glassTintAlpha)
                        }
                    )

                    // SDF Edge Refraction
                    LabeledSlider(
                        label = "SDF Edge Refraction / Lensing",
                        valueText = "${(customization.glassRefractionAmount * 100).toInt()}%",
                        value = customization.glassRefractionAmount,
                        valueRange = 0f..1f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateGlassOptics(customization.glassBlurRadius, it, customization.glassTintAlpha)
                        }
                    )

                    // Adaptive Tint Alpha
                    LabeledSlider(
                        label = "Adaptive Surface Tint Opacity",
                        valueText = "${(customization.glassTintAlpha * 100).toInt()}%",
                        value = customization.glassTintAlpha,
                        valueRange = 0.05f..0.65f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateGlassOptics(customization.glassBlurRadius, customization.glassRefractionAmount, it)
                        }
                    )

                    // Theme Mode (Dark / Light / Auto)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Theme Luminance Mode", color = TextWhiteSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.values().forEach { mode ->
                                SelectableChip(
                                    label = mode.label,
                                    selected = customization.themeMode == mode,
                                    accentColor = accentColor,
                                    onClick = { onUpdateThemeMode(mode) }
                                )
                            }
                        }
                    }

                    // Font Scale
                    LabeledSlider(
                        label = "Global Typography Scale",
                        valueText = "${String.format("%.2f", customization.fontScale)}x",
                        value = customization.fontScale,
                        valueRange = 0.85f..1.25f,
                        accentColor = accentColor,
                        onValueChange = onUpdateFontScale
                    )

                    // 24-Hour Clock Format
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Use 24-Hour Clock Format (HUD & Status Bars)", color = TextWhiteSecondary, fontSize = 12.sp)
                        Switch(
                            checked = customization.use24HourClock,
                            onCheckedChange = onUpdateClockFormat,
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }
                }

                SettingsSection.SOUND_AND_MOTION -> {
                    Text(
                        text = "UI Sound Effects & Physics Animations",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Each console mode features its own synthesized SoundPool pack (PS5 chimes, Switch clicks, Xbox, Mac, PC). Background music is permanently disabled.",
                        color = TextWhiteSecondary,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("UI Sound Effects (Navigate, Select, Back, Launch, Mode, Chat)", color = TextWhiteSecondary, fontSize = 12.sp)
                        Switch(
                            checked = customization.isUiSoundEnabled,
                            onCheckedChange = {
                                onUpdateAudioSettings(it, customization.uiSoundVolume, customization.isControllerHapticsEnabled)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }

                    LabeledSlider(
                        label = "UI Effects Volume",
                        valueText = "${(customization.uiSoundVolume * 100).toInt()}%",
                        value = customization.uiSoundVolume,
                        valueRange = 0f..1f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateAudioSettings(customization.isUiSoundEnabled, it, customization.isControllerHapticsEnabled)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Controller & Tactile Haptics", color = TextWhiteSecondary, fontSize = 12.sp)
                        Switch(
                            checked = customization.isControllerHapticsEnabled,
                            onCheckedChange = {
                                onUpdateAudioSettings(customization.isUiSoundEnabled, customization.uiSoundVolume, it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }

                    LabeledSlider(
                        label = "UI Animation Speed Multiplier",
                        valueText = "${String.format("%.1f", customization.animationSpeedMultiplier)}x",
                        value = customization.animationSpeedMultiplier,
                        valueRange = 0.5f..2.0f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateAnimationSettings(it, customization.reduceMotion)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Reduce Motion", color = TextWhitePrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Tones down parallax tilt, staggered entrances, and companion sway", color = TextWhiteMuted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = customization.reduceMotion,
                            onCheckedChange = {
                                onUpdateAnimationSettings(customization.animationSpeedMultiplier, it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }
                }

                SettingsSection.COMPANION -> {
                    Text(
                        text = "3D Companion (\"Kira\") Customization",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show 3D Companion on Dashboard", color = TextWhiteSecondary, fontSize = 12.sp)
                        Switch(
                            checked = customization.companionVisible,
                            onCheckedChange = {
                                onUpdateCompanionSettings(
                                    it,
                                    customization.companionScale,
                                    customization.companionPosition,
                                    customization.companionIdleIntensity
                                )
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                        )
                    }

                    LabeledSlider(
                        label = "Companion Window Size",
                        valueText = "${(customization.companionScale * 100).toInt()}%",
                        value = customization.companionScale,
                        valueRange = 0.65f..1.35f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateCompanionSettings(
                                customization.companionVisible,
                                it,
                                customization.companionPosition,
                                customization.companionIdleIntensity
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Screen Anchor Position", color = TextWhiteSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompanionPosition.values().forEach { pos ->
                                SelectableChip(
                                    label = pos.label,
                                    selected = customization.companionPosition == pos,
                                    accentColor = accentColor,
                                    onClick = {
                                        onUpdateCompanionSettings(
                                            customization.companionVisible,
                                            customization.companionScale,
                                            pos,
                                            customization.companionIdleIntensity
                                        )
                                    }
                                )
                            }
                        }
                    }

                    LabeledSlider(
                        label = "Idle Breathing & Micro-Animation Intensity",
                        valueText = "${(customization.companionIdleIntensity * 100).toInt()}%",
                        value = customization.companionIdleIntensity,
                        valueRange = 0f..1.5f,
                        accentColor = accentColor,
                        onValueChange = {
                            onUpdateCompanionSettings(
                                customization.companionVisible,
                                customization.companionScale,
                                customization.companionPosition,
                                it
                            )
                        }
                    )
                }

                SettingsSection.APPS_AND_FOLDERS -> {
                    Text(
                        text = "Reorder, Hide Apps, Favorites & Folders",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    // Create Folder Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = { Text("New folder name (e.g. RPGs, Emulators)", fontSize = 12.sp, color = TextWhiteMuted) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassButton(
                            onClick = {
                                val trimmed = newFolderName.trim()
                                if (trimmed.isNotEmpty()) {
                                    val updated = customization.folders + AppFolder(
                                        id = "folder_${UUID.randomUUID().toString().take(6)}",
                                        name = trimmed
                                    )
                                    onSaveFolders(updated)
                                    newFolderName = ""
                                }
                            },
                            isPrimary = true,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0A0F1D), modifier = Modifier.size(16.dp))
                                Text("Add Folder", color = Color(0xFF0A0F1D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Existing Folders Chips
                    if (customization.folders.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customization.folders.forEach { folder ->
                                Row(
                                    modifier = Modifier
                                        .liquidGlass(
                                            shape = RoundedCornerShape(12.dp),
                                            backgroundColor = Color(0x331E293B),
                                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                                    Text(folder.name, color = TextWhitePrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Folder",
                                        tint = TextWhiteMuted,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                onSaveFolders(customization.folders.filterNot { it.id == folder.id })
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // Apps Management List
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allAppsIncludingHidden.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(
                                        shape = RoundedCornerShape(14.dp),
                                        backgroundColor = if (app.isHidden) Color(0x18000000) else Color(0x281E293B),
                                        strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        color = if (app.isHidden) TextWhiteMuted else TextWhitePrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val folderTitle = customization.folders.firstOrNull { it.id == app.folderId }?.name
                                    Text(
                                        text = buildString {
                                            append(if (app.isHidden) "Hidden" else "Visible")
                                            if (folderTitle != null) append(" • 📁 $folderTitle")
                                        },
                                        color = accentColor,
                                        fontSize = 10.sp
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    // Cycle Folder assignment
                                    if (customization.folders.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                val currentIdx = customization.folders.indexOfFirst { it.id == app.folderId }
                                                val nextFolderId = if (currentIdx == -1) {
                                                    customization.folders.first().id
                                                } else if (currentIdx + 1 < customization.folders.size) {
                                                    customization.folders[currentIdx + 1].id
                                                } else {
                                                    null
                                                }
                                                onAssignAppFolder(app, nextFolderId)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = "Assign Folder",
                                                tint = if (app.folderId != null) NeonViolet else TextWhiteMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onMoveAppOrder(app, -1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = TextWhiteSecondary, modifier = Modifier.size(16.dp))
                                    }

                                    IconButton(
                                        onClick = { onMoveAppOrder(app, 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = TextWhiteSecondary, modifier = Modifier.size(16.dp))
                                    }

                                    IconButton(
                                        onClick = { onToggleFavorite(app) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (app.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (app.isFavorite) Color(0xFFE50914) else TextWhiteMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleAppHidden(app) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (app.isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle Hide",
                                            tint = if (app.isHidden) TextWhiteMuted else accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.PRESETS_AND_SYSTEM -> {
                    Text(
                        text = "JSON Preset Export/Import & System",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    if (importFeedback != null) {
                        Text(
                            text = importFeedback!!,
                            color = accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LiquidGlassButton(
                            onClick = {
                                exportDocumentLauncher.launch("x_launcher_preset.json")
                            },
                            isPrimary = true,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, tint = Color(0xFF0A0F1D), modifier = Modifier.size(16.dp))
                                Text("Export JSON File", color = Color(0xFF0A0F1D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        LiquidGlassButton(
                            onClick = {
                                importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            isPrimary = false,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, tint = TextWhitePrimary, modifier = Modifier.size(16.dp))
                                Text("Import JSON File", color = TextWhitePrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        LiquidGlassButton(
                            onClick = {
                                isImportDialog = false
                                jsonDialogText = onExportJson()
                            },
                            isPrimary = false,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("View / Paste JSON", color = TextWhitePrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        LiquidGlassButton(
                            onClick = {
                                onResetDefaults()
                                importFeedback = "Reset all settings to factory defaults."
                            },
                            isPrimary = false,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(16.dp))
                                Text("Reset Defaults", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Default Home Launcher Action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = Color(0x220B101D),
                                strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                            )
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                            Column {
                                Text("Set as Default Console Home", color = TextWhitePrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Locked to sensorLandscape • Android API ${Build.VERSION.SDK_INT}", color = TextWhiteMuted, fontSize = 11.sp)
                            }
                        }

                        LiquidGlassButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                            isPrimary = true,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Set Default", color = Color(0xFF0A0F1D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // JSON View / Paste Modal Dialog
    if (jsonDialogText != null) {
        AlertDialog(
            onDismissRequest = { jsonDialogText = null },
            title = {
                Text(
                    text = if (isImportDialog) "Paste Customization JSON" else "Customization Preset JSON",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = jsonDialogText ?: "",
                    onValueChange = { jsonDialogText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val text = jsonDialogText ?: ""
                        val ok = onImportJson(text)
                        importFeedback = if (ok) "Applied JSON preset!" else "Invalid JSON."
                        jsonDialogText = null
                    }
                ) {
                    Text("Apply JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { jsonDialogText = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LiveCustomizationPreviewCard(
    mode: LauncherConsoleMode,
    config: PerModeConfig,
    accentColor: Color,
    refractionAmount: Float,
    tintAlpha: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                shape = RoundedCornerShape(18.dp),
                backgroundColor = Color(0xFF0F172A).copy(alpha = tintAlpha),
                strokeColors = listOf(accentColor, GlassWhiteHigh, GlassWhiteLow),
                isFocusedLens = true
            )
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIVE PREVIEW",
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "${mode.iconText} ${mode.shortName}",
                color = TextWhiteSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Simulated Tile inside Preview
        val previewSize = (64f * config.tileSizeScale).coerceIn(48f, 86f).dp
        Box(
            modifier = Modifier
                .size(previewSize)
                .liquidGlass(
                    shape = RoundedCornerShape(config.cornerRadiusDp.dp),
                    backgroundColor = accentColor.copy(alpha = 0.22f),
                    strokeColors = listOf(Color.White, accentColor),
                    isFocusedLens = refractionAmount > 0.3f
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((previewSize.value * 0.45f).dp)
            )
        }

        if (config.showLabels) {
            Text(
                text = "Sample Tile",
                color = TextWhitePrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "${config.density.label} • ${config.iconStyle.label}",
            color = TextWhiteMuted,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .liquidGlass(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (selected) accentColor.copy(alpha = 0.3f) else Color(0x221E293B),
                strokeColors = if (selected) listOf(accentColor, Color.White) else listOf(GlassWhiteHigh, GlassWhiteLow),
                isFocusedLens = selected
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) TextWhitePrimary else TextWhiteSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextWhiteSecondary, fontSize = 12.sp)
            Text(valueText, color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}
