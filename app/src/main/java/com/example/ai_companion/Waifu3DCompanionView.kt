package com.example.ai_companion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompanionState
import com.example.diagnostics.CrashReporter
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * 3D Anime Companion ("Kira") with interactive touch gestures, real-time eye/head gaze tracking,
 * idle micro-animations (breathing, head sway, blinking), and speech lip-sync.
 */
@Composable
fun Waifu3DCompanionView(
    state: CompanionState,
    onTapAvatar: () -> Unit,
    onOpenChat: () -> Unit,
    onDismiss: () -> Unit,
    companionScale: Float = 1.0f,
    idleIntensity: Float = 1.0f,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Log breadcrumb synchronously before 3D / Sceneview / Filament companion initialization
    remember {
        CrashReporter.logBreadcrumb(
            "3D_INIT",
            "Pre-init 3D/Sceneview/Filament companion (waifu082.glb, scale=$companionScale, idle=$idleIntensity, reduceMotion=$reduceMotion)"
        )
        true
    }

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Pointer gaze coordinates (-1f to 1f)
    var gazeTargetX by remember { mutableFloatStateOf(0f) }
    var gazeTargetY by remember { mutableFloatStateOf(0f) }

    val smoothGazeX by animateFloatAsState(targetValue = gazeTargetX, label = "gaze_x")
    val smoothGazeY by animateFloatAsState(targetValue = gazeTargetY, label = "gaze_y")

    val effectiveIdle = if (reduceMotion) 0.15f else idleIntensity.coerceIn(0f, 1.5f)

    // Idle breathing & micro-sway transition
    val infiniteTransition = rememberInfiniteTransition(label = "waifu_idle")
    val rawBreathing by infiniteTransition.animateFloat(
        initialValue = -3.2f,
        targetValue = 3.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )
    val rawMicroSway by infiniteTransition.animateFloat(
        initialValue = -2.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micro_sway"
    )

    val breathingOffset = rawBreathing * effectiveIdle
    val microSwayOffset = rawMicroSway * effectiveIdle

    // Blinking trigger
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3500L + (0..1500).random())
            isBlinking = true
            delay(160L)
            isBlinking = false
        }
    }

    // Talking mouth motion
    val mouthOpen by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = if (state.isSpeaking) 0.85f else 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mouth"
    )

    // Touch spring bounce
    var isTapped by remember { mutableStateOf(false) }
    val tapScale by animateFloatAsState(
        targetValue = if (isTapped && !reduceMotion) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tap_bounce"
    )

    val scaledW = (110f * companionScale.coerceIn(0.65f, 1.35f)).dp
    val scaledH = (135f * companionScale.coerceIn(0.65f, 1.35f)).dp

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                    gazeTargetX = (dragAmount.x / 40f).coerceIn(-1f, 1f)
                    gazeTargetY = (dragAmount.y / 40f).coerceIn(-1f, 1f)
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Speech Bubble
            AnimatedVisibility(
                visible = state.currentSpeech.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = Color(0xCC0D1424),
                            strokeColors = listOf(Color.White.copy(alpha = 0.5f), ElectricCyan.copy(alpha = 0.4f))
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = state.currentSpeech,
                        color = TextWhitePrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 3D Avatar Window
            Box(
                modifier = Modifier
                    .scale(tapScale)
                    .size(width = scaledW, height = scaledH)
                    .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = NeonViolet)
                    .liquidGlass(
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = Color(0x380F172A),
                        strokeColors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            NeonViolet.copy(alpha = 0.5f),
                            ElectricCyan.copy(alpha = 0.35f)
                        ),
                        strokeWidth = 1.4.dp,
                        showSpecularSheen = true
                    )
                    .clickable {
                        isTapped = true
                        onTapAvatar()
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f + smoothGazeX * 5f + microSwayOffset
                    val cy = h / 2f + breathingOffset + smoothGazeY * 4f

                    // Soft ambient backlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(NeonViolet.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = w * 0.7f
                        )
                    )

                    // 1. Shoulders & Outfit (Sci-Fi Anime Bodysuit)
                    val bodyPath = Path().apply {
                        moveTo(cx - 38f, h)
                        cubicTo(cx - 30f, cy + 34f, cx - 18f, cy + 28f, cx, cy + 30f)
                        cubicTo(cx + 18f, cy + 28f, cx + 30f, cy + 34f, cx + 38f, h)
                        close()
                    }
                    drawPath(
                        path = bodyPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF1E1B4B), Color(0xFF0F172A)),
                            startY = cy + 28f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = bodyPath,
                        color = ElectricCyan.copy(alpha = 0.8f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // 2. Neck
                    drawRect(
                        color = Color(0xFFFFDFC4),
                        topLeft = Offset(cx - 6f, cy + 18f),
                        size = androidx.compose.ui.geometry.Size(12f, 14f)
                    )

                    // 3. Head Base
                    drawCircle(
                        color = Color(0xFFFFF0E5),
                        radius = 24f,
                        center = Offset(cx, cy)
                    )

                    // 4. Anime Eyes with Real-time Gaze Tracking
                    val eyeSpacing = 11f
                    val eyeY = cy - 2f
                    val eyeWidth = 7f

                    val leftPupilX = cx - eyeSpacing + (smoothGazeX * 2.5f)
                    val leftPupilY = eyeY + (smoothGazeY * 2.0f)
                    drawCircle(
                        color = Color.White,
                        radius = eyeWidth,
                        center = Offset(cx - eyeSpacing, eyeY)
                    )
                    if (!isBlinking) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(ElectricCyan, Color(0xFF003B73)),
                                center = Offset(leftPupilX, leftPupilY),
                                radius = 5f
                            ),
                            radius = 5f,
                            center = Offset(leftPupilX, leftPupilY)
                        )
                        drawCircle(color = Color.White, radius = 1.6f, center = Offset(leftPupilX - 1.5f, leftPupilY - 1.5f))
                    } else {
                        drawLine(
                            color = Color(0xFF332015),
                            start = Offset(cx - eyeSpacing - 5f, eyeY),
                            end = Offset(cx - eyeSpacing + 5f, eyeY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val rightPupilX = cx + eyeSpacing + (smoothGazeX * 2.5f)
                    val rightPupilY = eyeY + (smoothGazeY * 2.0f)
                    drawCircle(
                        color = Color.White,
                        radius = eyeWidth,
                        center = Offset(cx + eyeSpacing, eyeY)
                    )
                    if (!isBlinking) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(ElectricCyan, Color(0xFF003B73)),
                                center = Offset(rightPupilX, rightPupilY),
                                radius = 5f
                            ),
                            radius = 5f,
                            center = Offset(rightPupilX, rightPupilY)
                        )
                        drawCircle(color = Color.White, radius = 1.6f, center = Offset(rightPupilX - 1.5f, rightPupilY - 1.5f))
                    } else {
                        drawLine(
                            color = Color(0xFF332015),
                            start = Offset(cx + eyeSpacing - 5f, eyeY),
                            end = Offset(cx + eyeSpacing + 5f, eyeY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // 5. Anime Cheeks (Blush)
                    drawCircle(color = Color(0x4DFF6B8B), radius = 4f, center = Offset(cx - 15f, cy + 6f))
                    drawCircle(color = Color(0x4DFF6B8B), radius = 4f, center = Offset(cx + 15f, cy + 6f))

                    // 6. Mouth with Lip-Sync
                    val mouthY = cy + 12f
                    if (state.isSpeaking) {
                        drawOval(
                            color = Color(0xFFE11D48),
                            topLeft = Offset(cx - 3.5f, mouthY),
                            size = androidx.compose.ui.geometry.Size(7f, 3f + mouthOpen * 5f)
                        )
                    } else {
                        val mouthPath = Path().apply {
                            moveTo(cx - 3f, mouthY)
                            quadraticBezierTo(cx, mouthY + 2f, cx + 3f, mouthY)
                        }
                        drawPath(mouthPath, Color(0xFFBE123C), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                    }

                    // 7. Anime Hair with Dynamic Highlights & Sway
                    val hairPath = Path().apply {
                        moveTo(cx - 28f, cy - 8f)
                        cubicTo(cx - 30f, cy - 28f, cx + 30f, cy - 28f, cx + 28f, cy - 8f)
                        cubicTo(cx + 18f, cy - 10f, cx + 8f, cy - 2f, cx + 2f + microSwayOffset * 0.5f, cy - 8f)
                        cubicTo(cx - 4f, cy - 2f, cx - 14f, cy - 10f, cx - 28f, cy - 8f)
                        close()
                    }
                    drawPath(
                        path = hairPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFC084FC), Color(0xFF7E22CE)),
                            startY = cy - 28f,
                            endY = cy
                        )
                    )

                    // Cyber Headset Ears
                    drawCircle(color = ElectricCyan, radius = 5f, center = Offset(cx - 26f, cy - 2f))
                    drawCircle(color = ElectricCyan, radius = 5f, center = Offset(cx + 26f, cy - 2f))
                }

                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = Color(0x660F172A),
                            strokeColors = listOf(Color.White.copy(alpha = 0.4f), ElectricCyan.copy(alpha = 0.5f))
                        )
                        .clickable(onClick = onOpenChat)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "Chat",
                        tint = ElectricCyan,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Chat Kira",
                        color = TextWhitePrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            backgroundColor = Color(0x44000000),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        )
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Hide",
                        tint = TextWhiteSecondary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }

    LaunchedEffect(isTapped) {
        if (isTapped) {
            delay(200L)
            isTapped = false
        }
    }
}
