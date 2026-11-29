package com.example.modes.pc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.model.AppCategory
import com.example.data.model.AppEntry
import com.example.data.model.PerModeConfig
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PC Mode Screen:
 * Original desktop workstation & gaming launcher featuring:
 * - Left Desktop Shortcut Grid with per-mode sizing, density, and label visibility
 * - Right Active App Windows Manager / Task View panel showing open app windows & quick launch cards
 * - Interactive Start-Menu Flyout with live search, pinned apps, and power/settings controls
 * - Bottom Floating Liquid Glass Taskbar with Start button, running window indicators, and system tray
 */
@Composable
fun PCModeScreen(
    apps: List<AppEntry>,
    focusedIndex: Int = 0,
    modeConfig: PerModeConfig = PerModeConfig(modeId = "pc"),
    use24HourClock: Boolean = false,
    onGameFocused: (Int) -> Unit = {},
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isStartMenuOpen by remember { mutableStateOf(false) }
    var isTaskViewExpanded by remember { mutableStateOf(true) }
    var searchStartQuery by remember { mutableStateOf("") }

    // Track active desktop windows list (seeded with top 3 apps/games)
    val openWindowPackages = remember(apps) {
        mutableStateListOf<String>().apply {
            apps.take(3).forEach { add(it.packageName) }
        }
    }

    val timePattern = if (use24HourClock) "HH:mm\nM/d/yyyy" else "h:mm a\nM/d/yyyy"
    var currentTime by remember {
        mutableStateOf(SimpleDateFormat(timePattern, Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(use24HourClock) {
        while (true) {
            currentTime = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date())
            delay(10000L)
        }
    }

    val tileScale = modeConfig.tileSizeScale * modeConfig.density.scale
    val cornerRadius = modeConfig.cornerRadiusDp.dp

    val filteredStartApps = remember(apps, searchStartQuery) {
        if (searchStartQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchStartQuery, ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                if (isStartMenuOpen) isStartMenuOpen = false
            }
    ) {
        // 1. Desktop Workspace: Left Shortcuts Grid + Right Active App Windows List
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 54.dp, top = 12.dp, start = 20.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left: Desktop Shortcuts Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = (82 * tileScale).coerceIn(66f, 115f).dp),
                horizontalArrangement = Arrangement.spacedBy((14 * modeConfig.density.scale).dp),
                verticalArrangement = Arrangement.spacedBy((14 * modeConfig.density.scale).dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                itemsIndexed(apps.take(12), key = { _, app -> app.packageName }) { idx, app ->
                    val isFocused = idx == focusedIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isFocused) Color(0x330078D4) else Color.Transparent)
                            .border(
                                width = if (isFocused) 1.2.dp else 0.dp,
                                color = if (isFocused) ElectricCyan else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (!openWindowPackages.contains(app.packageName)) {
                                    openWindowPackages.add(0, app.packageName)
                                }
                                onGameFocused(idx)
                                onLaunchApp(app)
                            }
                            .padding(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size((46 * tileScale).coerceIn(36f, 64f).dp)
                                .shadow(6.dp, RoundedCornerShape(cornerRadius * 0.6f))
                                .clip(RoundedCornerShape(cornerRadius * 0.6f))
                                .background(Color(0x2E1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon.toBitmap(96, 96).asImageBitmap(),
                                    contentDescription = app.label,
                                    modifier = Modifier.size((38 * tileScale).coerceIn(30f, 52f).dp)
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
                        if (modeConfig.showLabels) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = app.label,
                                color = TextWhitePrimary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Right: Active App Windows List / Desktop Window Manager
            AnimatedVisibility(visible = isTaskViewExpanded) {
                Column(
                    modifier = Modifier
                        .width(305.dp)
                        .fillMaxHeight()
                        .liquidGlass(
                            shape = RoundedCornerShape(cornerRadius),
                            backgroundColor = Color(0x380B111E),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow),
                            isFocusedLens = true
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "ACTIVE APP WINDOWS",
                                color = ElectricCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "${openWindowPackages.size} Open",
                            color = TextWhiteMuted,
                            fontSize = 10.sp
                        )
                    }

                    val openApps = openWindowPackages.mapNotNull { pkg ->
                        apps.find { it.packageName == pkg }
                    }

                    if (openApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No open app windows.\nClick any shortcut to launch.",
                                color = TextWhiteMuted,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(openApps, key = { it.packageName }) { winApp ->
                                DesktopWindowCard(
                                    app = winApp,
                                    onFocusAndLaunch = { onLaunchApp(winApp) },
                                    onCloseWindow = { openWindowPackages.remove(winApp.packageName) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Start Menu Flyout
        AnimatedVisibility(
            visible = isStartMenuOpen,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(440.dp)
                    .height(310.dp)
                    .shadow(24.dp, RoundedCornerShape(18.dp))
                    .liquidGlass(
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Color(0xF2121B2C),
                        strokeColors = listOf(Color.White.copy(alpha = 0.50f), ElectricCyan.copy(alpha = 0.40f)),
                        strokeWidth = 1.4.dp,
                        showSpecularSheen = true,
                        isFocusedLens = true
                    )
                    .clickable(enabled = false) {}
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Start Menu Search Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(10.dp),
                            backgroundColor = Color(0x380A101D),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    TextField(
                        value = searchStartQuery,
                        onValueChange = { searchStartQuery = it },
                        placeholder = { Text("Search installed apps & games...", color = TextWhiteMuted, fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp)) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = ElectricCyan,
                            focusedTextColor = TextWhitePrimary,
                            unfocusedTextColor = TextWhitePrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Pinned Apps Grid inside Start Menu
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pinned Applications", color = TextWhitePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${filteredStartApps.size} items", color = TextWhiteMuted, fontSize = 10.sp)
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(155.dp)
                    ) {
                        itemsIndexed(filteredStartApps.take(8), key = { _, app -> app.packageName }) { _, app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        isStartMenuOpen = false
                                        if (!openWindowPackages.contains(app.packageName)) {
                                            openWindowPackages.add(0, app.packageName)
                                        }
                                        onLaunchApp(app)
                                    }
                                    .padding(4.dp)
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon.toBitmap(96, 96).asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(34.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = app.label,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = app.label,
                                    color = TextWhitePrimary,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Bottom User & Settings Tray
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF0078D4)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🖥️", fontSize = 13.sp)
                        }
                        Text("Desktop Operator", color = TextWhitePrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "PC Settings",
                            tint = ElectricCyan,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    isStartMenuOpen = false
                                    onOpenSettings()
                                }
                        )
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Close Start Menu",
                            tint = TextWhiteSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { isStartMenuOpen = false }
                        )
                    }
                }
            }
        }

        // 3. Bottom Desktop Taskbar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(46.dp)
                .background(Color(0xE60B111E))
                .padding(horizontal = 16.dp)
        ) {
            // Center Taskbar Buttons
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Start Menu Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isStartMenuOpen) Color(0x4D0078D4) else Color.Transparent)
                        .clickable { isStartMenuOpen = !isStartMenuOpen },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Window,
                        contentDescription = "Start Menu",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Task View / Windows List Toggle Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isTaskViewExpanded) Color(0x3300F0FF) else Color.Transparent)
                        .clickable { isTaskViewExpanded = !isTaskViewExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Toggle App Windows List",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Pinned Apps on Taskbar
                apps.take(6).forEach { app ->
                    val isRunning = openWindowPackages.contains(app.packageName)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                if (!openWindowPackages.contains(app.packageName)) {
                                    openWindowPackages.add(0, app.packageName)
                                }
                                onLaunchApp(app)
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon.toBitmap(64, 64).asImageBitmap(),
                                contentDescription = app.label,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = app.label,
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(if (isRunning) 14.dp else 6.dp)
                                .height(2.dp)
                                .background(
                                    if (isRunning) ElectricCyan else Color(0x66FFFFFF),
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // Right System Tray
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = TextWhiteSecondary, modifier = Modifier.size(14.dp))
                Icon(Icons.Default.BatteryFull, contentDescription = null, tint = TextWhiteSecondary, modifier = Modifier.size(14.dp))
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "System Settings",
                    tint = ElectricCyan,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable(onClick = onOpenSettings)
                )
                Text(
                    text = currentTime,
                    color = TextWhitePrimary,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun DesktopWindowCard(
    app: AppEntry,
    onFocusAndLaunch: () -> Unit,
    onCloseWindow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x38182438))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .clickable(onClick = onFocusAndLaunch)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Window Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ElectricCyan))
                Text(
                    text = app.label,
                    color = TextWhitePrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Launch,
                    contentDescription = "Switch to Window",
                    tint = ElectricCyan,
                    modifier = Modifier.size(13.dp)
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Window",
                    tint = TextWhiteMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onCloseWindow)
                )
            }
        }

        // Window Client Area Preview
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.toBitmap(64, 64).asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = NeonViolet,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column {
                Text(
                    text = if (app.category == AppCategory.GAME) "DirectX 12 • 120 FPS Active" else "Desktop Process • Running",
                    color = TextWhiteSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = "Click to bring window to foreground",
                    color = TextWhiteMuted,
                    fontSize = 9.sp
                )
            }
        }
    }
}
