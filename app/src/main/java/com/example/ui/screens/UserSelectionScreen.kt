package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMedium
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayStationBlue
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSelectionScreen(
    profiles: List<UserProfile>,
    activeProfileId: String?,
    onSelectProfile: (UserProfile) -> Unit,
    onCreateProfile: (name: String, emoji: String) -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showAddUserDialog by remember { mutableStateOf(false) }
    var newUserName by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("🎮") }
    val emojiOptions = listOf("🎮", "🚀", "⚡", "👑", "🛡️", "🔥", "🎯", "👾")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD906080E)),
        contentAlignment = Alignment.Center
    ) {
        // Close button if opened as switcher modal
        if (onDismiss != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .size(40.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        backgroundColor = Color(0x330B101D),
                        strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                    )
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextWhitePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Floating Liquid Glass Console Panel
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .liquidGlass(
                    shape = RoundedCornerShape(32.dp),
                    backgroundColor = Color(0x2E0F1728),
                    strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow, Color(0x4000F0FF))
                )
                .padding(horizontal = 48.dp, vertical = 36.dp)
        ) {
            // Header with custom PS5 style branding
            Text(
                text = "Welcome to X Launcher",
                color = TextWhitePrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Who is playing today?",
                color = ElectricCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Profiles list & Add User Button
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val isCurrent = profile.id == activeProfileId
                    ProfileCard(
                        profile = profile,
                        isSelected = isCurrent,
                        onClick = { onSelectProfile(profile) }
                    )
                }

                // Circular Glass "Add User" Button
                item {
                    AddUserGlassCard(
                        onClick = { showAddUserDialog = true }
                    )
                }
            }
        }

        // Add Profile Dialog
        if (showAddUserDialog) {
            BasicAlertDialog(
                onDismissRequest = { showAddUserDialog = false }
            ) {
                Column(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(24.dp),
                            backgroundColor = Color(0xF20F1626),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        )
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Create Console Profile",
                        color = TextWhitePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Gamer Name Input
                    TextField(
                        value = newUserName,
                        onValueChange = { newUserName = it },
                        placeholder = { Text("Gamer Tag / Name", color = TextWhiteMuted) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0x33FFFFFF),
                            unfocusedContainerColor = Color(0x1AFFFFFF),
                            focusedTextColor = TextWhitePrimary,
                            unfocusedTextColor = TextWhitePrimary,
                            cursorColor = ElectricCyan,
                            focusedIndicatorColor = ElectricCyan,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Emoji Selector
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        emojiOptions.forEach { emoji ->
                            val isChosen = emoji == selectedEmoji
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isChosen) ElectricCyan.copy(alpha = 0.35f) else Color.Transparent)
                                    .border(
                                        width = if (isChosen) 2.dp else 1.dp,
                                        color = if (isChosen) ElectricCyan else Color(0x33FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedEmoji = emoji },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 16.sp)
                            }
                        }
                    }

                    // Confirm button
                    LiquidGlassButton(
                        onClick = {
                            if (newUserName.isNotBlank()) {
                                onCreateProfile(newUserName, selectedEmoji)
                                showAddUserDialog = false
                                newUserName = ""
                            }
                        },
                        isPrimary = true,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Save Profile",
                            color = Color(0xFF0A0F1D),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: UserProfile,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        isSelected = isSelected,
        onClick = onClick,
        accentColor = ElectricCyan,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .size(width = 130.dp, height = 150.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Avatar Emoji in glowing orb
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0x6600F0FF),
                                Color(0x2200439C),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(Color.White, ElectricCyan)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.avatarEmoji,
                    fontSize = 28.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = profile.name,
                color = TextWhitePrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = profile.statusText,
                color = TextWhiteMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddUserGlassCard(
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 110.dp, height = 150.dp)
            .liquidGlass(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = Color(0x180D1524),
                strokeColors = listOf(GlassWhiteMedium, GlassWhiteLow)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(GlassWhiteHigh, GlassWhiteLow)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add User",
                    tint = TextWhitePrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Add User",
                color = TextWhiteSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
