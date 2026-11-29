package com.example.ui.components

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.AppEntry
import com.example.data.model.LiveWallpaperType
import com.example.data.model.WallpaperPreset
import com.example.diagnostics.CrashReporter
import com.example.ui.theme.ConsoleObsidian
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@RequiresApi(Build.VERSION_CODES.S)
private fun applyApi31BlurModifier(radiusDp: Float): Modifier = Modifier.blur(radiusDp.dp)

/**
 * Battery-friendly (30 FPS capped, lifecycle-paused when launcher is not visible)
 * Dynamic & Live Wallpaper Engine supporting:
 * - Photo Picker custom wallpapers & per-game hero banners
 * - 5 Built-in Live Wallpapers (Aurora Flow, Starfield Drift, Rain on Glass, Floating Bokeh, Animated Gradient Mesh)
 * - Static Color Mesh presets
 * - Configurable speed, intensity, dim amount, blur amount (API 31+ with plain translucent fallback below API 31),
 *   and smooth cross-fade transitions.
 */
@Composable
fun DynamicWallpaperBackground(
    focusedGame: AppEntry?,
    globalWallpaperUri: String?,
    activePreset: WallpaperPreset,
    liveWallpaperType: LiveWallpaperType = LiveWallpaperType.AURORA,
    wallpaperSpeed: Float = 1.0f,
    wallpaperIntensity: Float = 0.85f,
    blurRadius: Float = 0f,
    vignetteAlpha: Float = 0.55f,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause live shader loop when launcher is stopped/backgrounded
    var isVisible by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isVisible = event.targetState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 30 FPS capped animation clock (~33ms step)
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isVisible, liveWallpaperType, wallpaperSpeed, reduceMotion) {
        if (!isVisible || reduceMotion || liveWallpaperType == LiveWallpaperType.STATIC_PRESET) {
            return@LaunchedEffect
        }
        while (true) {
            delay(33L) // Strictly capped at 30 FPS for battery efficiency
            animTime += 0.033f * wallpaperSpeed.coerceIn(0.2f, 2.5f)
        }
    }

    val activeImageUri = focusedGame?.customBannerUri?.takeIf { it.isNotBlank() }
        ?: globalWallpaperUri?.takeIf { it.isNotBlank() }

    val primaryColor = Color(activePreset.primaryColorHex)
    val secondaryColor = focusedGame?.let { Color(it.ambientColorLong) }
        ?: Color(activePreset.secondaryColorHex)
    val tertiaryColor = Color(activePreset.tertiaryColorHex)

    val backgroundKey = activeImageUri
        ?: "${liveWallpaperType.id}_${activePreset.id}_${focusedGame?.packageName ?: "home"}"

    LaunchedEffect(liveWallpaperType, activePreset.id, activeImageUri != null) {
        CrashReporter.logBreadcrumb(
            "WALLPAPER",
            "Init live=${liveWallpaperType.id} preset=${activePreset.id} customPhoto=${activeImageUri != null} blur=${blurRadius.toInt()}dp sdk=${Build.VERSION.SDK_INT}"
        )
    }

    // Strictly guard Modifier.blur for Android 12+ (API 31+); below API 31 use a plain translucent fallback overlay.
    val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurModifier = if (supportsNativeBlur && blurRadius > 0.5f) {
        applyApi31BlurModifier(blurRadius)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize().background(ConsoleObsidian)) {
        // Smooth Crossfade between any live or static wallpaper change
        Crossfade(
            targetState = backgroundKey,
            animationSpec = tween(durationMillis = if (reduceMotion) 150 else 650),
            label = "wallpaper_crossfade"
        ) { _ ->
            if (activeImageUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(activeImageUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Console Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                ) {
                    when (liveWallpaperType) {
                        LiveWallpaperType.AURORA -> drawAuroraFlow(
                            time = animTime,
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                        LiveWallpaperType.STARFIELD -> drawStarfieldDrift(
                            time = animTime,
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                        LiveWallpaperType.RAIN_GLASS -> drawRainOnGlass(
                            time = animTime,
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                        LiveWallpaperType.BOKEH -> drawFloatingBokeh(
                            time = animTime,
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                        LiveWallpaperType.GRADIENT_MESH -> drawAnimatedGradientMesh(
                            time = animTime,
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                        LiveWallpaperType.STATIC_PRESET -> drawStaticPresetMesh(
                            primary = primaryColor,
                            secondary = secondaryColor,
                            tertiary = tertiaryColor,
                            intensity = wallpaperIntensity
                        )
                    }
                }
            }
        }

        // Plain translucent fallback below Android 12 (API 31) when blur is requested
        if (!supportsNativeBlur && blurRadius > 0.5f) {
            val fallbackScrimAlpha = ((blurRadius / 32f) * 0.48f).coerceIn(0.08f, 0.48f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0F1D).copy(alpha = fallbackScrimAlpha))
            )
        }

        // Dim & Readability Vignette Layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dim = vignetteAlpha.coerceIn(0.05f, 0.92f)

            // Top bar readability protection
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = (dim * 0.85f).coerceAtMost(0.88f)),
                        Color.Black.copy(alpha = dim * 0.35f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.28f
                )
            )

            // Bottom details & dock readability protection
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = dim * 0.50f),
                        Color.Black.copy(alpha = (dim * 0.95f).coerceAtMost(0.94f))
                    ),
                    startY = h * 0.48f,
                    endY = h
                )
            )

            // Radial atmospheric dim
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = dim * 0.20f),
                        Color.Black.copy(alpha = dim * 0.55f),
                        Color.Black.copy(alpha = dim * 0.88f)
                    ),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.78f
                )
            )
        }
    }
}

/**
 * 1. AURORA FLOW: Flowing silk harmonic ribbons with polar luminescence.
 */
private fun DrawScope.drawAuroraFlow(
    time: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    // Deep night sky base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF030611), primary.copy(alpha = 0.85f), Color(0xFF040710))
        )
    )

    // 3 flowing harmonic aurora curtains
    for (ribbon in 0..2) {
        val phase = time * (0.45f + ribbon * 0.18f) + ribbon * 1.7f
        val ribbonColor = when (ribbon) {
            0 -> tertiary.copy(alpha = 0.34f * intensity)
            1 -> secondary.copy(alpha = 0.38f * intensity)
            else -> Color(0xFF38BDF8).copy(alpha = 0.26f * intensity)
        }

        val path = Path()
        val baseY = h * (0.28f + ribbon * 0.16f)
        path.moveTo(0f, baseY)

        val steps = 16
        for (s in 0..steps) {
            val x = (w / steps) * s
            val normalizedX = s.toFloat() / steps
            val waveY = baseY +
                sin(normalizedX * 4.2f + phase) * (h * 0.12f) +
                cos(normalizedX * 2.3f - phase * 0.7f) * (h * 0.06f)
            path.lineTo(x, waveY)
        }
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(ribbonColor, ribbonColor.copy(alpha = 0.08f), Color.Transparent),
                startY = baseY - h * 0.15f,
                endY = h * 0.92f
            )
        )
    }
}

/**
 * 2. STARFIELD WITH DRIFT: Multi-layer parallax starfield with slow cosmic nebula drift.
 */
private fun DrawScope.drawStarfieldDrift(
    time: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawRect(Color(0xFF03050C))

    // Drifting Nebula Clouds
    val nebulaX = w * (0.5f + 0.22f * cos(time * 0.25f))
    val nebulaY = h * (0.45f + 0.18f * sin(time * 0.20f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.32f * intensity), primary.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(nebulaX, nebulaY),
            radius = w * 0.55f
        )
    )

    // 48 deterministic parallax stars across 3 depth layers
    for (i in 0 until 48) {
        val layer = (i % 3) + 1
        val speed = layer * 14f
        val seedX = ((i * 73 + 19) % 100) / 100f
        val seedY = ((i * 41 + 7) % 100) / 100f

        val rawX = (seedX * w + time * speed) % w
        val rawY = (seedY * h + sin(time * 0.4f + i) * 6f + h) % h
        val twinkle = 0.45f + 0.55f * kotlin.math.abs(sin(time * 1.6f + i * 0.9f))
        val starRadius = (1.1f + layer * 0.75f)
        val starColor = if (i % 5 == 0) tertiary else Color.White

        drawCircle(
            color = starColor.copy(alpha = (twinkle * intensity).coerceIn(0.15f, 0.95f)),
            radius = starRadius,
            center = Offset(rawX, rawY)
        )
    }
}

/**
 * 3. RAIN ON GLASS: Moody cyber-noir backdrop with refractive rain streaks & droplets.
 */
private fun DrawScope.drawRainOnGlass(
    time: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    // Out-of-focus city neon bokeh behind wet glass
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF050811), primary, secondary.copy(alpha = 0.55f), Color(0xFF060A14)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    for (orb in 0..5) {
        val ox = w * ((orb * 19 + 11) % 100) / 100f
        val oy = h * (0.3f + 0.4f * ((orb * 31) % 10) / 10f)
        val orbColor = if (orb % 2 == 0) tertiary else secondary
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbColor.copy(alpha = 0.25f * intensity), Color.Transparent),
                center = Offset(ox, oy),
                radius = w * 0.18f
            )
        )
    }

    // 36 Refractive Rain Streaks & Specular Droplets
    for (i in 0 until 36) {
        val seedX = ((i * 67 + 13) % 100) / 100f
        val fallSpeed = 140f + (i % 5) * 45f
        val dropY = ((i * 53f + time * fallSpeed) % (h + 80f)) - 40f
        val dropX = (seedX * w + sin(dropY * 0.015f + i) * 4f).coerceIn(0f, w)
        val streakLen = 18f + (i % 4) * 10f

        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.32f * intensity),
                    tertiary.copy(alpha = 0.50f * intensity)
                ),
                startY = dropY - streakLen,
                endY = dropY
            ),
            start = Offset(dropX, dropY - streakLen),
            end = Offset(dropX, dropY),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )

        // Bright refractive droplet head
        drawCircle(
            color = Color.White.copy(alpha = 0.55f * intensity),
            radius = 2.4f,
            center = Offset(dropX, dropY)
        )
    }
}

/**
 * 4. FLOATING PARTICLES / BOKEH: Soft depth-of-field bioluminescent orbs gently rising.
 */
private fun DrawScope.drawFloatingBokeh(
    time: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(primary, Color(0xFF060913)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = w * 0.85f
        )
    )

    for (i in 0 until 22) {
        val seedX = ((i * 59 + 23) % 100) / 100f
        val seedY = ((i * 83 + 17) % 100) / 100f
        val radius = (18f + (i % 6) * 16f)
        val driftX = (seedX * w + sin(time * 0.5f + i) * 32f + w) % w
        val driftY = (seedY * h - time * (16f + (i % 4) * 6f) % h + h) % h

        val orbColor = when (i % 3) {
            0 -> tertiary
            1 -> secondary
            else -> Color.White
        }
        val alpha = (0.12f + (i % 4) * 0.06f) * intensity

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    orbColor.copy(alpha = alpha * 1.2f),
                    orbColor.copy(alpha = alpha * 0.4f),
                    Color.Transparent
                ),
                center = Offset(driftX, driftY),
                radius = radius * 1.5f
            ),
            radius = radius * 1.5f,
            center = Offset(driftX, driftY)
        )

        // Crisp bokeh aperture ring
        drawCircle(
            color = orbColor.copy(alpha = alpha * 0.7f),
            radius = radius,
            center = Offset(driftX, driftY),
            style = Stroke(width = 1.2f)
        )
    }
}

/**
 * 5. ANIMATED GRADIENT MESH: Fluid multi-node orbital color mesh.
 */
private fun DrawScope.drawAnimatedGradientMesh(
    time: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawRect(Color(0xFF05070E))

    val p1 = Offset(
        w * (0.28f + 0.22f * cos(time * 0.55f)),
        h * (0.35f + 0.25f * sin(time * 0.45f))
    )
    val p2 = Offset(
        w * (0.72f + 0.20f * sin(time * 0.50f + 1.2f)),
        h * (0.62f + 0.22f * cos(time * 0.40f + 0.8f))
    )
    val p3 = Offset(
        w * (0.50f + 0.28f * sin(time * 0.35f + 2.5f)),
        h * (0.28f + 0.24f * cos(time * 0.60f + 1.9f))
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.62f * intensity), Color.Transparent),
            center = p1,
            radius = w * 0.62f
        ),
        radius = w * 0.62f,
        center = p1
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tertiary.copy(alpha = 0.52f * intensity), Color.Transparent),
            center = p2,
            radius = w * 0.58f
        ),
        radius = w * 0.58f,
        center = p2
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primary.copy(alpha = 0.75f * intensity), Color.Transparent),
            center = p3,
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = p3
    )
}

/**
 * Static Color Mesh Preset (Zero battery overhead).
 */
private fun DrawScope.drawStaticPresetMesh(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                secondary.copy(alpha = 0.50f * intensity),
                primary,
                Color(0xFF04060A)
            ),
            center = Offset(w * 0.7f, h * 0.35f),
            radius = w * 0.85f
        )
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tertiary.copy(alpha = 0.32f * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.18f, h * 0.78f),
            radius = w * 0.48f
        )
    )
}
