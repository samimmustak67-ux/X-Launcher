package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideogameAsset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherTab
import com.example.data.model.UserProfile
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMedium
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopNavBar(
    selectedTab: LauncherTab,
    onTabSelected: (LauncherTab) -> Unit,
    activeProfile: UserProfile?,
    onProfileClick: () -> Unit,
    isGamepadConnected: Boolean = true,
    batteryPercent: Int = 92,
    isCharging: Boolean = false,
    use24HourClock: Boolean = false,
    accentColor: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
    var currentTime by remember(use24HourClock) {
        mutableStateOf(SimpleDateFormat(pattern, Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(use24HourClock) {
        while (true) {
            currentTime = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
            delay(10000L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Branding Badge inside Liquid Glass Pill
        Row(
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color(0x330B0F19),
                    strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(accentColor, NeonViolet))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "X",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "X LAUNCHER",
                color = TextWhitePrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.8.sp,
                fontFamily = FontFamily.SansSerif
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Console Online Indicator
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }

        // Center: Navigation Tabs
        Row(
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = Color(0x280B101D),
                    strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LauncherTab.values().forEach { tab ->
                val isSelected = tab == selectedTab
                val icon = when (tab) {
                    LauncherTab.HOME -> Icons.Default.Home
                    LauncherTab.LIBRARY -> Icons.Default.VideogameAsset
                    LauncherTab.THEMES -> Icons.Default.Palette
                    LauncherTab.SETTINGS -> Icons.Default.Settings
                }

                NavTabItem(
                    tab = tab,
                    icon = icon,
                    isSelected = isSelected,
                    accentColor = accentColor,
                    onClick = { onTabSelected(tab) }
                )
            }
        }

        // Right: Console HUD (Clock, Controller status, Battery, Profile Avatar)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // HUD Pill
            Row(
                modifier = Modifier
                    .liquidGlass(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color(0x280B101D),
                        strokeColors = listOf(GlassWhiteMedium, GlassWhiteLow)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Gamepad status
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Controller Indicator",
                        tint = if (isGamepadConnected) accentColor else TextWhiteMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    if (isGamepadConnected) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "P1",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Battery status
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                        contentDescription = "Battery Indicator",
                        tint = if (batteryPercent > 20) TextWhiteSecondary else Color(0xFFFF5252),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$batteryPercent%",
                        color = TextWhiteSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Clock
                Text(
                    text = currentTime,
                    color = TextWhitePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Profile Avatar Pill
            Row(
                modifier = Modifier
                    .liquidGlass(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color(0x3B121C2F),
                        strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                    )
                    .clickable(onClick = onProfileClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = activeProfile?.avatarEmoji ?: "🎮",
                    fontSize = 16.sp
                )
                Text(
                    text = activeProfile?.name ?: "Player 1",
                    color = TextWhitePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NavTabItem(
    tab: LauncherTab,
    icon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = 0.22f) else Color.Transparent,
        label = "nav_tab_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) TextWhitePrimary else TextWhiteMuted,
        label = "nav_tab_content"
    )

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.title,
            tint = if (isSelected) accentColor else TextWhiteMuted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = tab.title,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
