package com.example.engine.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LauncherConsoleMode
import com.example.ui.components.liquidGlass
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.TextWhiteMuted
import com.example.ui.theme.TextWhitePrimary

@Composable
fun ModeSwitcherPill(
    currentMode: LauncherConsoleMode,
    onModeSelected: (LauncherConsoleMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = Color(0x380F172A),
                strokeColors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.12f),
                    currentMode.accentColor.copy(alpha = 0.35f),
                    Color.White.copy(alpha = 0.20f)
                ),
                strokeWidth = 1.3.dp,
                showSpecularSheen = true
            )
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LauncherConsoleMode.values().forEach { mode ->
                val isSelected = mode == currentMode
                ModeItemChip(
                    mode = mode,
                    isSelected = isSelected,
                    onClick = { onModeSelected(mode) }
                )
            }
        }
    }
}

@Composable
private fun ModeItemChip(
    mode: LauncherConsoleMode,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else if (isHovered) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_scale"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) mode.accentColor.copy(alpha = 0.30f) else Color.Transparent,
        label = "chip_bg"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) TextWhitePrimary else TextWhiteMuted,
        label = "chip_text"
    )

    Row(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = mode.iconText,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.width(5.dp))

        Text(
            text = mode.shortName,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
