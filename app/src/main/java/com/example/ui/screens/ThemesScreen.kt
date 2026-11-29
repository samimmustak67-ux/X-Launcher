package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LiveWallpaperType
import com.example.data.model.WallpaperPreset
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary

@Composable
fun ThemesScreen(
    presets: List<WallpaperPreset>,
    selectedPresetId: String,
    globalWallpaperUri: String?,
    blurRadius: Float,
    vignetteIntensity: Float,
    onSelectPreset: (String) -> Unit,
    onSetGlobalWallpaper: (Uri?) -> Unit,
    onSetBlurRadius: (Float) -> Unit,
    onSetVignetteIntensity: (Float) -> Unit,
    liveWallpaperType: LiveWallpaperType = LiveWallpaperType.AURORA,
    onSelectLiveWallpaper: (LiveWallpaperType) -> Unit = {},
    liveWallpaperSpeed: Float = 1.0f,
    onSetLiveWallpaperSpeed: (Float) -> Unit = {},
    liveWallpaperIntensity: Float = 0.8f,
    onSetLiveWallpaperIntensity: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (_: Exception) {
            }
            onSetGlobalWallpaper(uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 32.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section 1: Header & Custom Photo Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "5 LIVE SHADER WALLPAPERS & PHOTO ENGINE",
                    color = ElectricCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Live Wallpapers & Optics",
                    color = TextWhitePrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    isPrimary = true,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = Color(0xFF0A0F1D),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Pick Custom Photo",
                            color = Color(0xFF0A0F1D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (globalWallpaperUri != null) {
                    LiquidGlassButton(
                        onClick = { onSetGlobalWallpaper(null) },
                        isPrimary = false,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = TextWhitePrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Use Live Shader",
                                color = TextWhitePrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Active Status Pill
        LiquidGlassPill(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (globalWallpaperUri != null) {
                        "Active Source: Custom Photo Picker Wallpaper"
                    } else {
                        "Active Source: ${liveWallpaperType.title} (${liveWallpaperType.subtitle})"
                    },
                    color = TextWhiteSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "30 FPS Battery-Friendly Cap",
                    color = ElectricCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Section 2: 5 Built-in Live Wallpapers + Static Mode
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Live Wallpapers (Select to Cross-Fade)",
                    color = TextWhitePrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(end = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LiveWallpaperType.values(), key = { it.name }) { wpType ->
                    val isSelected = wpType == liveWallpaperType && globalWallpaperUri == null
                    LiveWallpaperTypeCard(
                        type = wpType,
                        isSelected = isSelected,
                        onClick = {
                            onSelectLiveWallpaper(wpType)
                            if (globalWallpaperUri != null) {
                                onSetGlobalWallpaper(null)
                            }
                        }
                    )
                }
            }
        }

        // Section 3: Color Palette Meshes
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Ambient Color Palette Meshes",
                color = TextWhitePrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(end = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets, key = { it.id }) { preset ->
                    val isSelected = preset.id == selectedPresetId
                    PresetCard(
                        preset = preset,
                        isSelected = isSelected,
                        onClick = {
                            onSelectPreset(preset.id)
                        }
                    )
                }
            }
        }

        // Section 4: Live Wallpaper Speed, Intensity, Dim & Blur Sliders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = Color(0x220B101D),
                    strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Live Shader Motion & Backdrop Controls",
                color = TextWhitePrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            // Live Wallpaper Speed Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Live Wallpaper Speed", color = TextWhiteSecondary, fontSize = 12.sp)
                    Text("${String.format("%.1f", liveWallpaperSpeed)}x", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = liveWallpaperSpeed,
                    onValueChange = onSetLiveWallpaperSpeed,
                    valueRange = 0.2f..2.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    )
                )
            }

            // Live Wallpaper Intensity Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Live Shader Intensity & Density", color = TextWhiteSecondary, fontSize = 12.sp)
                    Text("${(liveWallpaperIntensity * 100).toInt()}%", color = NeonViolet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = liveWallpaperIntensity,
                    onValueChange = onSetLiveWallpaperIntensity,
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonViolet,
                        activeTrackColor = NeonViolet,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    )
                )
            }

            // Blur Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wallpaper Blur Amount", color = TextWhiteSecondary, fontSize = 12.sp)
                    Text("${blurRadius.toInt()} dp", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = blurRadius,
                    onValueChange = onSetBlurRadius,
                    valueRange = 0f..32f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    )
                )
            }

            // Dim / Vignette Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Wallpaper Dim / Vignette Amount", color = TextWhiteSecondary, fontSize = 12.sp)
                    Text("${(vignetteIntensity * 100).toInt()}%", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = vignetteIntensity,
                    onValueChange = onSetVignetteIntensity,
                    valueRange = 0.15f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = Color(0x33FFFFFF)
                    )
                )
            }
        }
    }
}

@Composable
private fun LiveWallpaperTypeCard(
    type: LiveWallpaperType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val previewBrush = when (type) {
        LiveWallpaperType.AURORA -> Brush.linearGradient(listOf(Color(0xFF062C43), Color(0xFF059669), Color(0xFF7C3AED)))
        LiveWallpaperType.STARFIELD -> Brush.linearGradient(listOf(Color(0xFF040711), Color(0xFF1E1B4B), Color(0xFF0284C7)))
        LiveWallpaperType.RAIN_GLASS -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF38BDF8)))
        LiveWallpaperType.BOKEH -> Brush.linearGradient(listOf(Color(0xFF2E1065), Color(0xFFDB2777), Color(0xFFF59E0B)))
        LiveWallpaperType.GRADIENT_MESH -> Brush.linearGradient(listOf(Color(0xFF0B132B), Color(0xFF3A0CA3), Color(0xFF4CC9F0)))
        LiveWallpaperType.STATIC_PRESET -> Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFF1F2937), Color(0xFF374151)))
    }

    LiquidGlassCard(
        isSelected = isSelected,
        onClick = onClick,
        accentColor = ElectricCyan,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(168.dp)
            .height(96.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(previewBrush)
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = type.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = type.subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF0A0F1D),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: WallpaperPreset,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val gradientColors = listOf(
        Color(preset.primaryColorHex),
        Color(preset.secondaryColorHex),
        Color(preset.tertiaryColorHex)
    )

    LiquidGlassCard(
        isSelected = isSelected,
        onClick = onClick,
        accentColor = Color(preset.tertiaryColorHex),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(172.dp)
            .height(104.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Text(
                    text = preset.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = preset.subtitle,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF0A0F1D),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
