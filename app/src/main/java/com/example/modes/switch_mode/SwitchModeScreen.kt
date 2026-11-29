package com.example.modes.switch_mode

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.data.model.AppEntry
import com.example.data.model.PerModeConfig
import com.example.data.model.UserProfile
import com.example.ui.components.liquidGlass
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val SwitchNeonRed = Color(0xFFFF3C28)
val SwitchNeonBlue = Color(0xFF00C3E3)

/**
 * Switch Deck Mode Screen:
 * Original handheld deck dashboard featuring:
 * - Top status bar with user profile, real-time clock, Wi-Fi, and battery indicator
 * - Horizontal row of large square game tiles with animated neon border pulse
 * - Bottom circular system icons dock (News, Store, Album, Controllers, System Settings, Sleep)
 */
@Composable
fun SwitchModeScreen(
    games: List<AppEntry>,
    focusedIndex: Int,
    activeProfile: UserProfile?,
    modeConfig: PerModeConfig = PerModeConfig(modeId = "switch"),
    use24HourClock: Boolean = false,
    onGameFocused: (Int) -> Unit,
    onLaunchGame: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val focusedGame = if (games.isNotEmpty() && focusedIndex in games.indices) games[focusedIndex] else games.firstOrNull()
    val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
    var currentTime by remember {
        mutableStateOf(SimpleDateFormat(timePattern, Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(use24HourClock) {
        while (true) {
            currentTime = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date())
            delay(10000L)
        }
    }

    LaunchedEffect(focusedIndex) {
        if (focusedIndex in games.indices) {
            listState.animateScrollToItem(maxOf(0, focusedIndex - 1))
        }
    }

    val tileScale = modeConfig.tileSizeScale * modeConfig.density.scale
    val squareSize = (146f * tileScale).coerceIn(115f, 175f).dp
    val cornerRadius = modeConfig.cornerRadiusDp.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: User Profile, Clock, Wi-Fi, Battery
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(SwitchNeonBlue, SwitchNeonRed)),
                                shape = CircleShape
                            )
                            .background(Color(0x3300C3E3)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(activeProfile?.avatarEmoji ?: "🎮", fontSize = 18.sp)
                    }

                    Text(
                        text = activeProfile?.name ?: "Player 1",
                        color = TextWhitePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = currentTime,
                        color = TextWhitePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "Wi-Fi",
                        tint = TextWhiteSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("100%", color = TextWhiteSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.BatteryFull,
                            contentDescription = "Battery",
                            tint = SwitchNeonBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Center-Bottom: Large Square Game Tiles Row
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (modeConfig.showLabels) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = focusedGame?.label ?: "Select a Title",
                            color = TextWhitePrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${(focusedIndex + 1).coerceAtMost(games.size)} / ${games.size}",
                            color = SwitchNeonBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy((16 * modeConfig.density.scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(squareSize + 20.dp)
                ) {
                    itemsIndexed(games, key = { _, game -> game.packageName }) { index, game ->
                        val isFocused = index == focusedIndex
                        SwitchSquareGameCard(
                            game = game,
                            isFocused = isFocused,
                            squareSize = squareSize,
                            cornerRadius = cornerRadius,
                            onClick = {
                                if (isFocused) {
                                    onLaunchGame(game)
                                } else {
                                    onGameFocused(index)
                                }
                            }
                        )
                    }
                }
            }

            // Bottom System Icons Tray
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(32.dp),
                            backgroundColor = Color(0x400F172A),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow),
                            isFocusedLens = true
                        )
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SwitchTrayButton(icon = Icons.Default.Newspaper, label = "News", color = SwitchNeonRed) {}
                    SwitchTrayButton(icon = Icons.Default.ShoppingBag, label = "Store", color = Color(0xFFF97316)) {}
                    SwitchTrayButton(icon = Icons.Default.Collections, label = "Gallery", color = Color(0xFF3B82F6)) {}
                    SwitchTrayButton(icon = Icons.Default.SportsEsports, label = "Controllers", color = SwitchNeonBlue) {}
                    SwitchTrayButton(icon = Icons.Default.Settings, label = "System", color = TextWhitePrimary) { onOpenSettings() }
                    SwitchTrayButton(icon = Icons.Default.PowerSettingsNew, label = "Sleep", color = Color(0xFFA855F7)) {}
                }
            }
        }
    }
}

@Composable
private fun SwitchSquareGameCard(
    game: AppEntry,
    isFocused: Boolean,
    squareSize: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "switch_square_scale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .size(squareSize)
            .shadow(
                elevation = if (isFocused) 18.dp else 4.dp,
                shape = RoundedCornerShape(cornerRadius),
                spotColor = if (isFocused) SwitchNeonBlue else Color.Black
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0x381E293B))
            .border(
                width = if (isFocused) 3.dp else 1.2.dp,
                brush = if (isFocused) {
                    Brush.horizontalGradient(listOf(SwitchNeonBlue, SwitchNeonRed))
                } else {
                    Brush.linearGradient(listOf(GlassWhiteHigh, GlassWhiteLow))
                },
                shape = RoundedCornerShape(cornerRadius)
            )
            .clickable(onClick = onClick)
    ) {
        if (game.customBannerUri != null) {
            AsyncImage(
                model = game.customBannerUri,
                contentDescription = game.label,
                modifier = Modifier.fillMaxSize()
            )
        } else if (game.icon != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(game.ambientColorLong).copy(alpha = 0.52f), Color(0xFF0F172A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = game.icon.toBitmap(128, 128).asImageBitmap(),
                    contentDescription = game.label,
                    modifier = Modifier
                        .size(squareSize * 0.48f)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = game.label,
                    tint = SwitchNeonBlue,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        if (isFocused) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xD90F172A))
                    .padding(vertical = 5.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "A  Start Software",
                    color = SwitchNeonBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SwitchTrayButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.22f))
            .border(1.2.dp, color.copy(alpha = 0.50f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(19.dp)
        )
    }
}
