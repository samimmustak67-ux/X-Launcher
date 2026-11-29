package com.example.modes.macos

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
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
import com.example.data.model.PerModeConfig
import com.example.ui.components.LiquidGlassDockContainer
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * MacBook Mode Screen:
 * Original desktop-class launcher featuring:
 * - Translucent top menu bar with active app menus, system status tray, and clock
 * - Centered Launchpad-style grid with search pill and page dots
 * - Bottom magnifying True Liquid Glass Dock with neighbor magnification physics
 */
@Composable
fun MacOSModeScreen(
    apps: List<AppEntry>,
    focusedIndex: Int = 0,
    modeConfig: PerModeConfig = PerModeConfig(modeId = "macos"),
    use24HourClock: Boolean = false,
    onGameFocused: (Int) -> Unit = {},
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val timePattern = if (use24HourClock) "EEE MMM d  HH:mm" else "EEE MMM d  h:mm a"
    var currentTime by remember {
        mutableStateOf(SimpleDateFormat(timePattern, Locale.getDefault()).format(Date()))
    }
    var hoveredDockIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(use24HourClock) {
        while (true) {
            currentTime = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date())
            delay(10000L)
        }
    }

    val tileScale = modeConfig.tileSizeScale * modeConfig.density.scale
    val minCellWidth = (92f * tileScale).coerceIn(74f, 130f).dp
    val iconShape = RoundedCornerShape(modeConfig.cornerRadiusDp.dp)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Menu Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(Color(0x660B101D))
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("❖", color = ElectricCyan, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("Launchpad", color = TextWhitePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("File", color = TextWhiteSecondary, fontSize = 11.sp)
                    Text("Edit", color = TextWhiteSecondary, fontSize = 11.sp)
                    Text("View", color = TextWhiteSecondary, fontSize = 11.sp)
                    Text("Window", color = TextWhiteSecondary, fontSize = 11.sp)
                    Text(
                        text = "Preferences",
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.BatteryFull, contentDescription = null, tint = TextWhitePrimary, modifier = Modifier.size(14.dp))
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = TextWhitePrimary, modifier = Modifier.size(14.dp))
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "System Preferences",
                        tint = TextWhitePrimary,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable(onClick = onOpenSettings)
                    )
                    Text(currentTime, color = TextWhitePrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // 2. Launchpad Header Search Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = Color(0x301E293B),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        )
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextWhiteSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Launchpad • ${apps.size} Applications",
                        color = TextWhiteSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 3. Full Centered Launchpad Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = minCellWidth),
                contentPadding = PaddingValues(horizontal = 42.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy((20 * modeConfig.density.scale).dp),
                verticalArrangement = Arrangement.spacedBy((16 * modeConfig.density.scale).dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 64.dp)
            ) {
                itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                    val isFocused = index == focusedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (isFocused) 1.10f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "launchpad_item_scale"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .scale(scale)
                            .clickable {
                                if (isFocused) onLaunchApp(app) else onGameFocused(index)
                            }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size((54 * tileScale).coerceIn(42f, 72f).dp)
                                .shadow(if (isFocused) 14.dp else 6.dp, iconShape, spotColor = Color(app.ambientColorLong))
                                .clip(iconShape)
                                .background(Color(0x381E293B))
                                .border(
                                    width = if (isFocused) 2.dp else 1.dp,
                                    color = if (isFocused) ElectricCyan else Color.White.copy(alpha = 0.25f),
                                    shape = iconShape
                                ),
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
                                    modifier = Modifier.size((44 * tileScale).coerceIn(34f, 60f).dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = app.label,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        if (modeConfig.showLabels) {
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
            }
        }

        // 4. Bottom Magnifying True Liquid Glass Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            LiquidGlassDockContainer(
                shape = RoundedCornerShape(26.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val dockItems = apps.take(7)
                    dockItems.forEachIndexed { idx, app ->
                        val distance = if (hoveredDockIndex >= 0) abs(idx - hoveredDockIndex) else 99
                        val neighborScale = when (distance) {
                            0 -> 1.28f
                            1 -> 1.12f
                            else -> 1.0f
                        }
                        MacDockItem(
                            app = app,
                            iconShape = iconShape,
                            externalScale = neighborScale,
                            onHoverChanged = { hovered ->
                                hoveredDockIndex = if (hovered) idx else -1
                            },
                            onClick = { onLaunchApp(app) }
                        )
                    }

                    // System Settings Dock Icon
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                            .align(Alignment.CenterVertically)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(iconShape)
                                .background(Color(0x3800F0FF))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.6f), iconShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ElectricCyan))
                    }
                }
            }
        }
    }
}

@Composable
private fun MacDockItem(
    app: AppEntry,
    iconShape: androidx.compose.ui.graphics.Shape,
    externalScale: Float,
    onHoverChanged: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    LaunchedEffect(isHovered, isFocused) {
        onHoverChanged(isHovered || isFocused)
    }

    val scale by animateFloatAsState(
        targetValue = if (isHovered || isFocused) 1.28f else externalScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dock_magnification"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(8.dp, iconShape)
                .clip(iconShape)
                .background(Color(0x381E293B))
                .border(1.dp, Color.White.copy(alpha = 0.30f), iconShape),
            contentAlignment = Alignment.Center
        ) {
            if (app.customBannerUri != null) {
                AsyncImage(model = app.customBannerUri, contentDescription = app.label, modifier = Modifier.fillMaxSize())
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
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(Color(0xCCFFFFFF))
        )
    }
}
