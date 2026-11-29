package com.example.modes.xbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.data.model.AppEntry
import com.example.data.model.PerModeConfig
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.liquidGlass
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary

val XboxGreen = Color(0xFF107C10)
val XboxNeonGreen = Color(0xFF52D68A)

/**
 * Xbox Mode Screen:
 * Original tile-based console dashboard featuring:
 * - Expandable Side Guide Menu with Quick Resume, Achievements, and System controls
 * - Featured Hero Tile with achievement progress and direct launch
 * - Pinned Favorites Row & Recent Games Row with per-mode tile sizing and corner radius
 */
@Composable
fun XboxModeScreen(
    games: List<AppEntry>,
    focusedIndex: Int,
    modeConfig: PerModeConfig = PerModeConfig(modeId = "xbox"),
    onGameFocused: (Int) -> Unit,
    onLaunchGame: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeGame = if (games.isNotEmpty() && focusedIndex in games.indices) games[focusedIndex] else games.firstOrNull()
    var isGuideExpanded by remember { mutableStateOf(false) }
    val cornerRadius = modeConfig.cornerRadiusDp.dp
    val tileScale = modeConfig.tileSizeScale * modeConfig.density.scale

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Side Guide Menu (Compact Rail + Expandable Guide Drawer)
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .liquidGlass(
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = Color(0x3D071107),
                    strokeColors = listOf(Color.White.copy(alpha = 0.40f), XboxNeonGreen.copy(alpha = 0.55f)),
                    isFocusedLens = isGuideExpanded
                )
                .padding(vertical = 14.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(46.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Nexus Guide Orb Button
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(XboxNeonGreen, XboxGreen))
                        )
                        .clickable { isGuideExpanded = !isGuideExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuOpen,
                        contentDescription = "Toggle Guide Menu",
                        tint = Color(0xFF041004),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    XboxRailItem(icon = Icons.Default.Home, isSelected = !isGuideExpanded) { isGuideExpanded = false }
                    XboxRailItem(icon = Icons.Default.Bolt, isSelected = isGuideExpanded) { isGuideExpanded = !isGuideExpanded }
                    XboxRailItem(icon = Icons.Default.EmojiEvents, isSelected = false) { isGuideExpanded = true }
                    XboxRailItem(icon = Icons.Default.PushPin, isSelected = false) { isGuideExpanded = false }
                }

                XboxRailItem(icon = Icons.Default.Settings, isSelected = false) { onOpenSettings() }
            }

            // Expandable Side Guide Panel (Quick Resume & Pinned Guide)
            AnimatedVisibility(
                visible = isGuideExpanded,
                enter = expandHorizontally() + fadeIn(),
                exit = shrinkHorizontally() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(195.dp)
                        .padding(start = 10.dp, end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "QUICK RESUME",
                            color = XboxNeonGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        games.take(3).forEach { game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x33107C10))
                                    .clickable { onLaunchGame(game) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(XboxNeonGreen)
                                )
                                Text(
                                    text = game.label,
                                    color = TextWhitePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "GAMERSCORE",
                            color = TextWhiteMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "24,850 G",
                            color = TextWhitePrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Right Main Dashboard Area: Hero Tile + Pins Row
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Featured Hero Tile
            if (activeGame != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 12.dp)
                        .shadow(16.dp, RoundedCornerShape(cornerRadius), spotColor = XboxGreen)
                        .liquidGlass(
                            shape = RoundedCornerShape(cornerRadius),
                            backgroundColor = Color(0x330B170B),
                            strokeColors = listOf(Color.White.copy(alpha = 0.55f), XboxNeonGreen.copy(alpha = 0.65f)),
                            strokeWidth = 1.6.dp,
                            isFocusedLens = true
                        )
                        .clickable { onLaunchGame(activeGame) }
                ) {
                    if (activeGame.customBannerUri != null) {
                        AsyncImage(
                            model = activeGame.customBannerUri,
                            contentDescription = activeGame.label,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE6050C05), Color(0x99050C05), Color.Transparent)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.CenterStart),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (activeGame.isFavorite) "PINNED FAVORITE" else "JUMP BACK IN",
                                    color = XboxNeonGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "•  ${activeGame.playTimeMinutes / 60}h played",
                                    color = TextWhiteSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(
                                text = activeGame.label,
                                color = TextWhitePrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.width(210.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { 0.82f },
                                    color = XboxNeonGreen,
                                    trackColor = Color(0x33FFFFFF),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                )
                                Text("82%", color = TextWhiteMuted, fontSize = 10.sp)
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            LiquidGlassButton(
                                onClick = { onLaunchGame(activeGame) },
                                isPrimary = true,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Launch Title",
                                        color = Color(0xFF0F172A),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Pinned & Recent Games Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pins & Quick Launch",
                        color = TextWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Guide Menu: Tap Top-Left Orb",
                        color = XboxNeonGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy((14 * modeConfig.density.scale).dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((102 * tileScale).coerceIn(82f, 128f).dp)
                ) {
                    itemsIndexed(games, key = { _, game -> game.packageName }) { idx, game ->
                        val isFocused = idx == focusedIndex
                        val scale by animateFloatAsState(
                            targetValue = if (isFocused) 1.07f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "xbox_scale"
                        )

                        Box(
                            modifier = Modifier
                                .scale(scale)
                                .size(
                                    width = (108 * tileScale).coerceIn(86f, 140f).dp,
                                    height = (96 * tileScale).coerceIn(76f, 122f).dp
                                )
                                .shadow(if (isFocused) 14.dp else 3.dp, RoundedCornerShape(cornerRadius), spotColor = XboxGreen)
                                .liquidGlass(
                                    shape = RoundedCornerShape(cornerRadius),
                                    backgroundColor = Color(0x380E1F0E),
                                    strokeColors = if (isFocused) listOf(XboxNeonGreen, Color.White) else listOf(GlassWhiteHigh, GlassWhiteLow),
                                    strokeWidth = if (isFocused) 2.2.dp else 1.dp,
                                    isFocusedLens = isFocused
                                )
                                .clickable {
                                    if (isFocused) onLaunchGame(game) else onGameFocused(idx)
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (game.icon != null) {
                                    Image(
                                        bitmap = game.icon.toBitmap(96, 96).asImageBitmap(),
                                        contentDescription = game.label,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = game.label,
                                        tint = XboxNeonGreen,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                if (modeConfig.showLabels) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = game.label,
                                        color = if (isFocused) TextWhitePrimary else TextWhiteSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XboxRailItem(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isSelected) XboxGreen.copy(alpha = 0.40f) else Color.Transparent)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) XboxNeonGreen else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) Color.White else TextWhiteMuted,
            modifier = Modifier.size(19.dp)
        )
    }
}
