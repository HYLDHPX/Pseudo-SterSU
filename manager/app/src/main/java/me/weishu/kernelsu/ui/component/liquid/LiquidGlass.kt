package me.weishu.kernelsu.ui.component.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CardDefaults as MaterialCardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import android.os.Build
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.ui.InterfaceStyle
import me.weishu.kernelsu.ui.LocalInterfaceStyle
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.theme.LocalBlurIntensity
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.component.motion.surfaceTouchLight
import me.weishu.kernelsu.ui.util.InterfaceStylePalette
import me.weishu.kernelsu.ui.util.LocalInterfaceStyleTheme
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalLiquidGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalGlassChromePainted = staticCompositionLocalOf { false }
val LocalFrostedFloatingBlurRequested = staticCompositionLocalOf { true }

enum class FrostedGlassCardStyle {
    Mist,
    Ice,
    Pearl,
}

object FrostedGlassTokens {
    val Background = Color(0xFFEDF2F6)
    val Surface = Color(0xFFFAFCFE)
    val SurfaceTint = Color(0xFFF4F8FC)
    val Frost = Color(0xFFEBF2F8)
    val Ice = Color(0xFFCDE6EE)
    val Pearl = Color(0xFFE6DFEC)
    val Stroke = Color.White
    val SubtleStroke = Color(0xFFC7D4DE)
    val PressedOverlay = Color(0xFFE7EDF1)
    val Shadow = Color(0xFF6D7D89)
    val DarkBackground = Color(0xFF101720)
    val DarkSurface = Color(0xFF222C38)
    val DarkSurfaceTint = Color(0xFF283442)
    val DarkFrost = Color(0xFF2C3948)
    val DarkIce = Color(0xFF294752)
    val DarkPearl = Color(0xFF443B4C)
    val DarkStroke = Color(0xFFDDEBF2)
    val DarkSubtleStroke = Color(0xFF65788D)
    val DarkShadow = Color(0xFF05080A)
}

@Composable
@ReadOnlyComposable
fun isLiquidGlassTheme(): Boolean {
    return LocalInterfaceStyle.current == InterfaceStyle.LiquidGlass.value
}

@Composable
@ReadOnlyComposable
fun liquidGlassBackdropColor(): Color {
    return if (isLiquidGlassTheme()) {
        val theme = LocalInterfaceStyleTheme.current
        val palette = theme?.let { if (isInDarkTheme() || it.forceDark) it.darkPalette else it.lightPalette }
        palette?.let { Color(it.background) }
            ?: if (isInDarkTheme()) FrostedGlassTokens.DarkBackground else FrostedGlassTokens.Background
    } else {
        if (LocalUiMode.current == UiMode.Material) {
            MaterialTheme.colorScheme.surface
        } else {
            MiuixTheme.colorScheme.surface
        }
    }
}

@Composable
@ReadOnlyComposable
fun liquidGlassSurfaceColor(): Color {
    val theme = LocalInterfaceStyleTheme.current
    val palette = theme?.let { if (isInDarkTheme() || it.forceDark) it.darkPalette else it.lightPalette }
    return palette?.let { Color(it.surface) }
        ?: if (isInDarkTheme()) FrostedGlassTokens.DarkSurface else FrostedGlassTokens.Surface
}

fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    shape: Shape,
    surfaceColor: Color = FrostedGlassTokens.Surface,
    surfaceAlpha: Float = 0.86f,
    blurRadius: Dp = 16.dp,
    enableRefraction: Boolean = false,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 10.dp,
    chromaticAberration: Float = 0.22f,
    strokeAlpha: Float = 0.14f,
    darkMode: Boolean = false,
    cardStyle: FrostedGlassCardStyle = FrostedGlassCardStyle.Mist,
    themePalette: InterfaceStylePalette? = null,
): Modifier {
    // Without a blurred backdrop, transparency exposes sharp text beneath cards.
    val hasBlurredBackdrop = backdrop != null && blurRadius > 0.dp
    val boundedAlpha = frostedSurfaceAlpha(surfaceAlpha, hasBlurredBackdrop)
    val glassBase = surfaceColor.copy(alpha = boundedAlpha)
    val sheen = themePalette?.let { Color(it.surfaceAlt) }
        ?: if (darkMode) FrostedGlassTokens.DarkSurfaceTint else FrostedGlassTokens.SurfaceTint
    val frost = themePalette?.let { Color(it.surfaceAlt) }
        ?: if (darkMode) FrostedGlassTokens.DarkFrost else FrostedGlassTokens.Frost
    val stroke = themePalette?.let { Color(it.highlight) }
        ?: if (darkMode) FrostedGlassTokens.DarkStroke else FrostedGlassTokens.Stroke
    val subtleStroke = themePalette?.let { Color(it.outline) }
        ?: if (darkMode) FrostedGlassTokens.DarkSubtleStroke else FrostedGlassTokens.SubtleStroke
    val shadow = themePalette?.let { Color(it.shadow) }
        ?: if (darkMode) FrostedGlassTokens.DarkShadow else FrostedGlassTokens.Shadow
    val styleTint = when (cardStyle) {
        FrostedGlassCardStyle.Mist -> frost
        FrostedGlassCardStyle.Ice -> themePalette?.let { Color(it.primary) }
            ?: if (darkMode) FrostedGlassTokens.DarkIce else FrostedGlassTokens.Ice
        FrostedGlassCardStyle.Pearl -> themePalette?.let { Color(it.secondary) }
            ?: if (darkMode) FrostedGlassTokens.DarkPearl else FrostedGlassTokens.Pearl
    }
    val frostSheen = Brush.verticalGradient(
        listOf(
            stroke.copy(alpha = if (darkMode) 0.025f else 0.12f),
            sheen.copy(alpha = 0.03f),
            styleTint.copy(alpha = if (darkMode) 0.035f else 0.025f),
        )
    )
    val material = if (backdrop != null && hasBlurredBackdrop) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(blurRadius.toPx(), blurRadius.toPx())
                if (enableRefraction) {
                    lens(
                        refractionHeight = refractionHeight.toPx(),
                        refractionAmount = refractionAmount.toPx(),
                        depthEffect = true,
                        chromaticAberration = chromaticAberration,
                    )
                }
            },
            onDrawSurface = {
                drawRect(glassBase)
                drawRect(frostSheen)
            },
        )
    } else {
        Modifier
            .background(glassBase, shape)
            .background(frostSheen, shape)
    }

    return this
        .shadow(
            elevation = 1.dp,
            shape = shape,
            clip = false,
            ambientColor = shadow.copy(alpha = if (darkMode) 0.12f else 0.04f),
            spotColor = shadow.copy(alpha = if (darkMode) 0.16f else 0.06f),
        )
        .clip(shape)
        .then(material)
        .border(
            0.5.dp,
            subtleStroke.copy(alpha = frostedStrokeAlpha(strokeAlpha, darkMode)),
            shape,
        )
}

@Composable
fun Modifier.globalLiquidGlassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color = Color.Unspecified,
    surfaceAlpha: Float = 0.86f,
    blurRadius: Dp = 16.dp,
    enableRefraction: Boolean = false,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 10.dp,
    chromaticAberration: Float = 0.22f,
    strokeAlpha: Float = 0.14f,
    cardStyle: FrostedGlassCardStyle = FrostedGlassCardStyle.Mist,
    minimumSurfaceAlpha: Float = 0f,
    enableBlur: Boolean = true,
    role: FrostedGlassRole = FrostedGlassRole.Card,
    touchLight: Boolean = true,
    showcaseParallax: Boolean = false,
    surfaceAlphaOverride: Float? = null,
): Modifier {
    if (!isLiquidGlassTheme()) return this
    val blurIntensity = LocalBlurIntensity.current
    val interfaceTheme = LocalInterfaceStyleTheme.current?.takeIf { it.engine == InterfaceStyle.LiquidGlass.value }
    val darkMode = isInDarkTheme() || interfaceTheme?.forceDark == true
    val glass = interfaceTheme?.glass
    val passthrough = me.weishu.kernelsu.ui.theme.LocalUiPassthroughSettings.current
    val themePalette = interfaceTheme?.let { if (darkMode || it.forceDark) it.darkPalette else it.lightPalette }
    val resolvedSurfaceColor = if (surfaceColor == Color.Unspecified) {
        liquidGlassSurfaceColor()
    } else {
        surfaceColor
    }
    val effectiveBlurRadius = frostedBlurDp(
        requestedDp = (glass?.blurDp ?: blurRadius.value) * role.blurScale,
        intensity = if (enableBlur) blurIntensity else 0f,
    ).dp
    val motion = me.weishu.kernelsu.ui.component.motion.LocalMotionSettings.current
    val animatedSurface by androidx.compose.animation.animateColorAsState(resolvedSurfaceColor,
        androidx.compose.animation.core.tween(motion.duration(me.weishu.kernelsu.ui.component.motion.UiMotion.State)), label = "glassTint")
    return liquidGlassSurface(
        backdrop = LocalLiquidGlassBackdrop.current,
        shape = shape,
        surfaceColor = animatedSurface,
        surfaceAlpha = frostedMaterialAlpha(glass?.surfaceAlpha ?: surfaceAlpha,
            maxOf(minimumSurfaceAlpha, role.minimumTint), surfaceAlphaOverride ?:
                passthrough.surfaceOpacity.takeIf { passthrough.enabled }),
        blurRadius = effectiveBlurRadius,
        enableRefraction = Build.VERSION.SDK_INT >= 34 && (glass?.refraction ?: enableRefraction),
        refractionHeight = glass?.refractionHeightDp?.dp ?: refractionHeight,
        refractionAmount = (glass?.refractionAmountDp?.dp ?: refractionAmount).coerceAtMost(3.dp),
        chromaticAberration = 0f,
        strokeAlpha = (glass?.strokeAlpha ?: strokeAlpha) * role.edgeScale,
        darkMode = darkMode,
        cardStyle = cardStyle,
        themePalette = themePalette,
    ).surfaceTouchLight(
        color = if (darkMode) FrostedGlassTokens.DarkStroke else FrostedGlassTokens.Stroke,
        enabled = touchLight && role == FrostedGlassRole.Card,
        parallax = showcaseParallax,
    )
}

@Composable
fun liquidGlassMiuixCardColors(
    color: Color = MiuixTheme.colorScheme.surfaceContainer,
) = MiuixCardDefaults.defaultColors(
    color = if (isLiquidGlassTheme()) Color.Transparent else
        me.weishu.kernelsu.ui.theme.uiPassthroughSurfaceColor(color)
)

@Composable
fun liquidGlassMaterialCardColors(
    containerColor: Color,
) = MaterialCardDefaults.cardColors(
    containerColor = if (isLiquidGlassTheme()) Color.Transparent else
        me.weishu.kernelsu.ui.theme.uiPassthroughSurfaceColor(containerColor)
)

@Composable
fun Modifier.globalLiquidGlassButton(): Modifier {
    return globalLiquidGlassSurface(
        shape = CircleShape,
        surfaceAlpha = 0.52f,
        blurRadius = 12.dp,
        strokeAlpha = 0.58f,
        cardStyle = FrostedGlassCardStyle.Pearl,
    )
}
