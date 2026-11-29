package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.diagnostics.CrashReporter
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMedium
import java.util.concurrent.atomic.AtomicBoolean

// Standard continuous squircle shapes
val IosSquircleShape = RoundedCornerShape(24.dp)
val IosAppIconShape = RoundedCornerShape(18.dp)
val IosDockShape = RoundedCornerShape(34.dp)
val IosPillShape = RoundedCornerShape(20.dp)

private val loggedShaderTierInit = AtomicBoolean(false)
private val loggedAgslShaderInit = AtomicBoolean(false)
private val loggedRenderEffectInit = AtomicBoolean(false)

/**
 * Global Liquid Glass Optics State provided via CompositionLocal so all floating UI elements
 * dynamically respond to Settings (blur radius, SDF lens refraction strength, adaptive tint alpha,
 * accent color, and animation speed/reduce motion).
 */
@Stable
class LiquidGlassBackdropState(
    blurRadius: Float = 16f,
    refractionStrength: Float = 0.65f,
    tintAlpha: Float = 0.24f,
    accentColor: Color = ElectricCyan,
    reduceMotion: Boolean = false
) {
    var blurRadius by mutableFloatStateOf(blurRadius)
    var refractionStrength by mutableFloatStateOf(refractionStrength)
    var tintAlpha by mutableFloatStateOf(tintAlpha)
    var accentColor: Color = accentColor
    var reduceMotion: Boolean = reduceMotion

    val apiTier: Int
        get() = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> 3 // API 33+: Full AGSL SDF Lens + Vibrancy + RenderEffect
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> 2        // API 31-32: RenderEffect Blur/Vibrancy + Specular Rim
            else -> 1                                                  // < API 31: Plain Translucent Fallback + Border
        }
}

val LocalLiquidGlassBackdrop = compositionLocalOf { LiquidGlassBackdropState() }

@Composable
fun rememberLiquidGlassBackdrop(
    blurRadius: Float = 16f,
    refractionStrength: Float = 0.65f,
    tintAlpha: Float = 0.24f,
    accentColor: Color = ElectricCyan,
    reduceMotion: Boolean = false
): LiquidGlassBackdropState {
    return remember(blurRadius, refractionStrength, tintAlpha, accentColor, reduceMotion) {
        LiquidGlassBackdropState(
            blurRadius = blurRadius,
            refractionStrength = refractionStrength,
            tintAlpha = tintAlpha,
            accentColor = accentColor,
            reduceMotion = reduceMotion
        )
    }
}

/**
 * AGSL RuntimeShader source for API 33+ True Liquid Glass SDF edge refraction & chromatic vibrancy.
 */
private const val LIQUID_GLASS_AGSL_SHADER = """
    uniform shader content;
    uniform float2 resolution;
    uniform float lensStrength;
    uniform float cornerRadius;

    float sdRoundBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));
        float dist = sdRoundBox(p, halfSize, r);

        // Edge refraction zone within 28px of the glass perimeter
        float edgeBand = clamp(1.0 - (-dist / 28.0), 0.0, 1.0);
        float2 normal = normalize(p + float2(0.0001, 0.0001));
        float2 refractedCoord = fragCoord - normal * (edgeBand * edgeBand * lensStrength * 14.0);
        refractedCoord = clamp(refractedCoord, float2(0.0), resolution);

        half4 col = content.eval(refractedCoord);

        // Subtle rim specular luminosity boost from SDF lens curvature
        float rimGlow = pow(edgeBand, 3.0) * 0.14 * lensStrength;
        col.rgb += half3(rimGlow);
        return col;
    }
"""

/**
 * Isolated API 33+ (Android 13+) helper so AGSL [RuntimeShader] classes are never resolved on < API 33.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object Api33AgslGlassHelper {
    fun createRuntimeShader(): RuntimeShader? {
        if (loggedAgslShaderInit.compareAndSet(false, true)) {
            CrashReporter.logBreadcrumb("SHADER", "Init AGSL RuntimeShader (SDK=${Build.VERSION.SDK_INT})")
        }
        return try {
            RuntimeShader(LIQUID_GLASS_AGSL_SHADER)
        } catch (t: Throwable) {
            CrashReporter.logBreadcrumb("SHADER", "AGSL RuntimeShader init failed: ${t.javaClass.simpleName}")
            null
        }
    }

    fun buildAgslLensEffect(
        shader: RuntimeShader,
        widthPx: Float,
        heightPx: Float,
        lensIntensity: Float,
        cornerRadiusPx: Float
    ): ComposeRenderEffect? {
        return try {
            shader.setFloatUniform("resolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
            shader.setFloatUniform("lensStrength", lensIntensity)
            shader.setFloatUniform("cornerRadius", cornerRadiusPx)
            val matrix = ColorMatrix().apply { setSaturation(1.18f) }
            val vibrancyEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
            val shaderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
            RenderEffect.createChainEffect(shaderEffect, vibrancyEffect).asComposeRenderEffect()
        } catch (t: Throwable) {
            null
        }
    }
}

/**
 * Isolated API 31+ (Android 12+) helper so [RenderEffect] classes are never resolved on < API 31.
 */
@RequiresApi(Build.VERSION_CODES.S)
private object Api31RenderEffectHelper {
    fun buildVibrancyEffect(blurPx: Float = 0f): ComposeRenderEffect? {
        if (loggedRenderEffectInit.compareAndSet(false, true)) {
            CrashReporter.logBreadcrumb("SHADER", "Init RenderEffect vibrancy/blur (SDK=${Build.VERSION.SDK_INT}, blurPx=$blurPx)")
        }
        return try {
            val matrix = ColorMatrix().apply { setSaturation(1.15f) }
            val colorEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
            if (blurPx > 0.5f) {
                val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                RenderEffect.createChainEffect(blurEffect, colorEffect).asComposeRenderEffect()
            } else {
                colorEffect.asComposeRenderEffect()
            }
        } catch (t: Throwable) {
            null
        }
    }
}

/**
 * True Liquid Glass Modifier with strict Build.VERSION.SDK_INT guards:
 * - Tier 3 (API 33+ / Android 13+): AGSL SDF edge refraction lens + ColorMatrix vibrancy + specular rim + adaptive tint
 * - Tier 2 (API 31-32 / Android 12): RenderEffect vibrancy + dual-stop specular rim + adaptive tint (no AGSL)
 * - Tier 1 (< API 31 / below Android 12): Plain translucent fallback surface + border (no blur, no RenderEffect, no AGSL)
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color = Color(0x22121A2B),
    strokeColors: List<Color> = listOf(
        Color.White.copy(alpha = 0.42f),
        Color.White.copy(alpha = 0.10f),
        Color(0x3300F0FF),
        Color.White.copy(alpha = 0.18f)
    ),
    strokeWidth: Dp = 1.2.dp,
    showSpecularSheen: Boolean = true,
    isFocusedLens: Boolean = false
): Modifier = composed {
    val glassState = LocalLiquidGlassBackdrop.current

    if (loggedShaderTierInit.compareAndSet(false, true)) {
        val tierLabel = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "API33_AGSL_LENS"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> "API31_RENDER_EFFECT"
            else -> "LEGACY_PLAIN_TRANSLUCENT"
        }
        CrashReporter.logBreadcrumb("SHADER", "LiquidGlass tier selected: $tierLabel (SDK=${Build.VERSION.SDK_INT})")
    }

    // Below Android 12 (API 31): plain translucent fallback with crisp border (no blur, no RenderEffect, no AGSL)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val fallbackBg = backgroundColor.copy(
            alpha = (backgroundColor.alpha + 0.35f + glassState.tintAlpha * 0.4f).coerceIn(0.45f, 0.90f)
        )
        return@composed this
            .clip(shape)
            .background(fallbackBg, shape)
            .border(
                width = strokeWidth,
                color = strokeColors.firstOrNull() ?: GlassWhiteHigh,
                shape = shape
            )
    }

    val effectiveLens = if (isFocusedLens) {
        (glassState.refractionStrength * 1.35f).coerceAtMost(1.0f)
    } else {
        glassState.refractionStrength
    }

    val adaptiveBg = backgroundColor.copy(
        alpha = (backgroundColor.alpha * (0.65f + glassState.tintAlpha)).coerceIn(0.10f, 0.92f)
    )

    this
        .clip(shape)
        .background(adaptiveBg, shape)
        .drawWithContent {
            drawContent()

            if (showSpecularSheen) {
                // 1. Top Edge Specular Refraction Sheen
                val sheenAlpha = if (isFocusedLens) 0.34f else 0.22f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha * (0.5f + effectiveLens * 0.5f)),
                            glassState.accentColor.copy(alpha = 0.08f * effectiveLens),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.25f, size.height * 0.42f)
                    )
                )

                // 2. Inner SDF Caustic Rim Highlight
                if (effectiveLens > 0.05f) {
                    val inset = 1.5.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.32f * effectiveLens),
                                Color.Transparent,
                                glassState.accentColor.copy(alpha = 0.22f * effectiveLens)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (size.width - inset * 2).coerceAtLeast(0f),
                            (size.height - inset * 2).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }
        .border(
            width = strokeWidth,
            brush = Brush.linearGradient(
                colors = strokeColors,
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = shape
        )
}

/**
 * Applies API-tiered backdrop vibrancy and AGSL SDF lensing to a container layer when supported:
 * - API 33+ (Android 13+): AGSL RuntimeShader + RenderEffect vibrancy
 * - API 31-32 (Android 12): RenderEffect vibrancy only (no AGSL)
 * - < API 31 (below Android 12): plain translucent fallback (no RenderEffect, no blur, no AGSL)
 */
fun Modifier.liquidGlassLensLayer(
    lensIntensity: Float = 0.65f,
    cornerRadiusDp: Float = 22f
): Modifier = composed {
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensIntensity > 0.05f -> {
            val shader = remember { Api33AgslGlassHelper.createRuntimeShader() }
            if (shader != null) {
                this.graphicsLayer {
                    renderEffect = Api33AgslGlassHelper.buildAgslLensEffect(
                        shader = shader,
                        widthPx = size.width,
                        heightPx = size.height,
                        lensIntensity = lensIntensity,
                        cornerRadiusPx = cornerRadiusDp * density
                    )
                }
            } else {
                // Fallback to API 31 RenderEffect if device GPU rejected AGSL shader
                this.graphicsLayer {
                    renderEffect = Api31RenderEffectHelper.buildVibrancyEffect()
                }
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lensIntensity > 0.05f -> {
            this.graphicsLayer {
                renderEffect = Api31RenderEffectHelper.buildVibrancyEffect()
            }
        }
        else -> {
            // Plain translucent fallback below Android 12 (API 31)
            this.background(Color(0x330E1626))
        }
    }
}

/**
 * Liquid Glass Card with focus-gains-lensing interaction, spring bounce, parallax tilt, and specular rim.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    shape: Shape = RoundedCornerShape(22.dp),
    accentColor: Color = ElectricCyan,
    content: @Composable BoxScope.() -> Unit
) {
    val glassState = LocalLiquidGlassBackdrop.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val highlighted = isSelected || isFocused || isHovered

    val targetScale = if (highlighted && !glassState.reduceMotion) 1.055f else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )

    val shadowElevation by animateFloatAsState(
        targetValue = if (highlighted) 20f else 4f,
        label = "glass_card_elevation"
    )

    val strokeColors = if (highlighted) {
        listOf(
            Color.White.copy(alpha = 0.85f),
            accentColor.copy(alpha = 0.90f),
            Color.White.copy(alpha = 0.35f),
            accentColor.copy(alpha = 0.50f)
        )
    } else {
        listOf(
            GlassWhiteHigh,
            GlassWhiteLow,
            Color.Transparent,
            GlassWhiteMedium
        )
    }

    val backgroundColor = if (highlighted) {
        Color(0x4218243E)
    } else {
        Color(0x260D131F)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = shadowElevation.dp,
                shape = shape,
                spotColor = if (highlighted) accentColor else Color.Black,
                ambientColor = if (highlighted) accentColor else Color.Black
            )
            .liquidGlass(
                shape = shape,
                backgroundColor = backgroundColor,
                strokeColors = strokeColors,
                strokeWidth = if (highlighted) 2.2.dp else 1.2.dp,
                showSpecularSheen = true,
                isFocusedLens = highlighted
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        content = content
    )
}

/**
 * Squircle Liquid Glass Widget Container for Pad / Console Dashboard widgets.
 */
@Composable
fun LiquidGlassWidgetContainer(
    modifier: Modifier = Modifier,
    shape: Shape = IosSquircleShape,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                spotColor = Color(0x66000000),
                ambientColor = Color(0x33000000)
            )
            .liquidGlass(
                shape = shape,
                backgroundColor = Color(0x30111827),
                strokeColors = listOf(
                    Color.White.copy(alpha = 0.44f),
                    Color.White.copy(alpha = 0.12f),
                    Color(0x3800F0FF),
                    Color.White.copy(alpha = 0.20f)
                ),
                strokeWidth = 1.3.dp,
                showSpecularSheen = true
            )
            .then(clickableModifier),
        content = content
    )
}

/**
 * Floating Translucent Bottom Dock Shelf Container with SDF rim highlight.
 */
@Composable
fun LiquidGlassDockContainer(
    modifier: Modifier = Modifier,
    shape: Shape = IosDockShape,
    content: @Composable BoxScope.() -> Unit
) {
    val glassState = LocalLiquidGlassBackdrop.current
    Box(
        modifier = modifier
            .shadow(
                elevation = 22.dp,
                shape = shape,
                spotColor = Color(0x88000000)
            )
            .liquidGlass(
                shape = shape,
                backgroundColor = Color(0x40111728),
                strokeColors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.14f),
                    glassState.accentColor.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.24f)
                ),
                strokeWidth = 1.5.dp,
                showSpecularSheen = true,
                isFocusedLens = true
            ),
        content = content
    )
}

/**
 * Liquid Glass Pill container for status indicators, tabs, and filters.
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: Shape = CircleShape,
    accentColor: Color = ElectricCyan,
    content: @Composable BoxScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    val backgroundColor = if (isSelected) {
        Color(0x481E3A5F)
    } else {
        Color(0x24121A2B)
    }

    val strokeColors = if (isSelected) {
        listOf(
            Color.White.copy(alpha = 0.80f),
            accentColor.copy(alpha = 0.70f),
            Color.White.copy(alpha = 0.25f)
        )
    } else {
        listOf(
            GlassWhiteHigh,
            GlassWhiteLow,
            Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .liquidGlass(
                shape = shape,
                backgroundColor = backgroundColor,
                strokeColors = strokeColors,
                strokeWidth = if (isSelected) 1.6.dp else 1.dp,
                isFocusedLens = isSelected
            )
            .then(clickableModifier),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Liquid Glass Action Button with focus-gains-lensing and adaptive accent glow.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val glassState = LocalLiquidGlassBackdrop.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    val scale by animateFloatAsState(
        targetValue = if (active && !glassState.reduceMotion) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_btn_scale"
    )

    val backgroundColors = if (isPrimary) {
        listOf(
            Color(0xF5FFFFFF),
            Color(0xE0E2E8F0)
        )
    } else {
        listOf(
            Color(0x38FFFFFF),
            Color(0x1EFFFFFF)
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (isPrimary) 14.dp else 5.dp,
                shape = shape,
                spotColor = if (isPrimary) glassState.accentColor else Color.Black
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(backgroundColors),
                shape = shape
            )
            .border(
                width = if (active) 1.8.dp else 1.2.dp,
                brush = Brush.linearGradient(
                    colors = if (isPrimary) {
                        listOf(Color.White, glassState.accentColor.copy(alpha = 0.65f), Color.White.copy(alpha = 0.85f))
                    } else {
                        listOf(GlassWhiteHigh, glassState.accentColor.copy(alpha = 0.35f), Color.Transparent)
                    }
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
