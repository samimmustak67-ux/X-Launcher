package com.example.modes.pad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.data.model.AppEntry
import com.example.data.model.AppFolder
import com.example.data.model.IconStyle
import com.example.data.model.PerModeConfig
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDockContainer
import com.example.ui.components.LiquidGlassWidgetContainer
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pad (Tablet) Mode Screen:
 * Original landscape tablet dashboard featuring:
 * - Top status bar with date, time, connectivity, and Settings quick button
 * - Left interactive Liquid Glass Widgets column (Atmosphere & Weather, System Telemetry & Battery, Quick Folder Hub)
 * - Right adaptive squircle App Grid with staggered entrance, spring focus scaling, and per-mode density/size support
 * - Bottom floating True Liquid Glass Dock with pinned favorites and recent apps
 */
@Composable
fun PadModeScreen(
    apps: List<AppEntry>,
    focusedIndex: Int,
    modeConfig: PerModeConfig,
    folders: List<AppFolder>,
    use24HourClock: Boolean,
    onGameFocused: (Int) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassState = LocalLiquidGlassBackdrop.current
    val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
    var currentTime by remember {
        mutableStateOf(SimpleDateFormat(timePattern, Locale.getDefault()).format(Date()))
    }
    var currentDate by remember {
        mutableStateOf(SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(use24HourClock) {
        while (true) {
            val now = Date()
            currentTime = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
            currentDate = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(now)
            delay(10000L)
        }
    }

    val tileScale = modeConfig.tileSizeScale * modeConfig.density.scale
    val minCellSize = (86f * tileScale).coerceIn(68f, 128f).dp
    val iconShape = when (modeConfig.iconStyle) {
        IconStyle.CIRCLE -> CircleShape
        IconStyle.SHARP -> RoundedCornerShape(6.dp)
        IconStyle.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(modeConfig.cornerRadiusDp.dp)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Tablet Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = currentTime,
                        color = TextWhitePrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentDate,
                        color = TextWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "Wi-Fi",
                        tint = TextWhitePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "96%",
                            color = TextWhitePrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = "Battery",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pad Settings",
                            tint = TextWhitePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. Center Split: Left Widgets Area + Right App Grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Left Column: Liquid Glass Tablet Widgets Area
                Column(
                    modifier = Modifier
                        .width(250.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Weather & Environment Glass Widget
                    LiquidGlassWidgetContainer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NEO-TOKYO",
                                        color = glassState.accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "72°",
                                        color = TextWhitePrimary,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Clear Sky • AQI 18", color = TextWhiteSecondary, fontSize = 11.sp)
                                Text("H:76° L:61°", color = TextWhiteMuted, fontSize = 10.sp)
                            }
                        }
                    }

                    // Hardware Performance & Battery Ring Glass Widget
                    LiquidGlassWidgetContainer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "PAD TELEMETRY",
                                    color = TextWhitePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("GPU Shader Load", color = TextWhiteSecondary, fontSize = 10.sp)
                                    Text("34% • 120Hz", color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { 0.34f },
                                    color = ElectricCyan,
                                    trackColor = Color(0x33FFFFFF),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Gamepad P1: 92%", color = TextWhiteMuted, fontSize = 10.sp)
                                Text("Folders: ${folders.size}", color = NeonViolet, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Right Area: Pad Home App Grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCellSize),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy((16 * modeConfig.density.scale).dp),
                    verticalArrangement = Arrangement.spacedBy((14 * modeConfig.density.scale).dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                        val isFocused = index == focusedIndex
                        PadAppTile(
                            app = app,
                            isFocused = isFocused,
                            iconShape = iconShape,
                            showLabel = modeConfig.showLabels,
                            tileScale = tileScale,
                            onClick = {
                                if (isFocused) onLaunchApp(app) else onGameFocused(index)
                            }
                        )
                    }
                }
            }

            // 3. Bottom Floating Liquid Glass Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassDockContainer(
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dockApps = apps.filter { it.isFavorite }.ifEmpty { apps.take(5) }.take(6)
                        dockApps.forEach { app ->
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .shadow(8.dp, iconShape, spotColor = Color(app.ambientColorLong))
                                    .clip(iconShape)
                                    .background(Color(0x381E293B))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), iconShape)
                                    .clickable { onLaunchApp(app) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (app.customBannerUri != null) {
                                    AsyncImage(
                                        model = app.customBannerUri,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon.toBitmap(96, 96).asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(36.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = app.label,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // Divider between pinned apps and system settings shortcut
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(Color.White.copy(alpha = 0.24f))
                        )

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(iconShape)
                                .background(Color(0x3300F0FF))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.6f), iconShape)
                                .clickable(onClick = onOpenSettings),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = ElectricCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PadAppTile(
    app: AppEntry,
    isFocused: Boolean,
    iconShape: androidx.compose.ui.graphics.Shape,
    showLabel: Boolean,
    tileScale: Float,
    onClick: () -> Unit
) {
    val iconSize = (56f * tileScale).coerceIn(44f, 82f).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(2.dp)
    ) {
        LiquidGlassCard(
            isSelected = isFocused,
            onClick = onClick,
            shape = iconShape,
            accentColor = Color(app.ambientColorLong),
            modifier = Modifier.size(iconSize)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (app.customBannerUri != null) {
                    AsyncImage(
                        model = app.customBannerUri,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (app.icon != null) {
                    Image(
                        bitmap = app.icon.toBitmap(112, 112).asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSize * 0.76f)
                            .clip(iconShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = app.label,
                        tint = ElectricCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = if (isFocused) TextWhitePrimary else TextWhiteSecondary,
                fontSize = 11.sp,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
