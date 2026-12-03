package me.weishu.kernelsu.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme

fun ColorScheme.amoledBackground(amoled: Boolean): ColorScheme =
    if (!amoled) this
    else copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color.Black,
        surfaceContainer = Color.Black,
        surfaceContainerHigh = Color.Black,
        surfaceContainerHighest = Color.Black,
    )

internal fun ColorScheme.withMonetSurfaceOpacity(opacity: Float): ColorScheme {
    val safeOpacity = sanitizeMonetSurfaceOpacity(opacity)
    if (safeOpacity >= 1f) return this
    fun Color.withOpacity() = copy(alpha = safeOpacity)
    return copy(
        surface = surface.withOpacity(),
        surfaceDim = surfaceDim.withOpacity(),
        surfaceBright = surfaceBright.withOpacity(),
        surfaceContainerLowest = surfaceContainerLowest.withOpacity(),
        surfaceContainerLow = surfaceContainerLow.withOpacity(),
        surfaceContainer = surfaceContainer.withOpacity(),
        surfaceContainerHigh = surfaceContainerHigh.withOpacity(),
        surfaceContainerHighest = surfaceContainerHighest.withOpacity(),
        surfaceVariant = surfaceVariant.withOpacity(),
    )
}

@Composable
fun rememberKernelSUColorScheme(
    seedColor: Color,
    isDark: Boolean,
    isAmoled: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ColorSpec.SpecVersion,
): ColorScheme {
    val context = LocalContext.current
    val seed = if (seedColor == Color.Unspecified) {
        (if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).primary
    } else {
        seedColor
    }
    return rememberDynamicColorScheme(
        seedColor = seed,
        isDark = isDark,
        isAmoled = isAmoled,
        style = paletteStyle,
        specVersion = colorSpec.effectiveFor(paletteStyle),
    ).amoledBackground(isAmoled)
}

@Composable
fun ColorScheme.animateAsState(): ColorScheme {
    val motion = me.weishu.kernelsu.ui.component.motion.LocalMotionSettings.current
    @Composable
    fun animateColor(color: Color): Color = animateColorAsState(
        targetValue = color,
        animationSpec = tween(motion.duration(220), easing = me.weishu.kernelsu.ui.component.motion.UiMotion.Easing),
        label = "theme_color_animation"
    ).value

    return ColorScheme(
        primary = animateColor(primary),
        onPrimary = animateColor(onPrimary),
        primaryContainer = animateColor(primaryContainer),
        onPrimaryContainer = animateColor(onPrimaryContainer),
        inversePrimary = animateColor(inversePrimary),
        secondary = animateColor(secondary),
        onSecondary = animateColor(onSecondary),
        secondaryContainer = animateColor(secondaryContainer),
        onSecondaryContainer = animateColor(onSecondaryContainer),
        tertiary = animateColor(tertiary),
        onTertiary = animateColor(onTertiary),
        tertiaryContainer = animateColor(tertiaryContainer),
        onTertiaryContainer = animateColor(onTertiaryContainer),
        background = animateColor(background),
        onBackground = animateColor(onBackground),
        surface = animateColor(surface),
        onSurface = animateColor(onSurface),
        surfaceVariant = animateColor(surfaceVariant),
        onSurfaceVariant = animateColor(onSurfaceVariant),
        surfaceTint = animateColor(surfaceTint),
        inverseSurface = animateColor(inverseSurface),
        inverseOnSurface = animateColor(inverseOnSurface),
        error = animateColor(error),
        onError = animateColor(onError),
        errorContainer = animateColor(errorContainer),
        onErrorContainer = animateColor(onErrorContainer),
        outline = animateColor(outline),
        outlineVariant = animateColor(outlineVariant),
        scrim = animateColor(scrim),
        surfaceBright = animateColor(surfaceBright),
        surfaceDim = animateColor(surfaceDim),
        surfaceContainer = animateColor(surfaceContainer),
        surfaceContainerHigh = animateColor(surfaceContainerHigh),
        surfaceContainerHighest = animateColor(surfaceContainerHighest),
        surfaceContainerLow = animateColor(surfaceContainerLow),
        surfaceContainerLowest = animateColor(surfaceContainerLowest),

        primaryFixed = animateColor(primaryFixed),
        primaryFixedDim = animateColor(primaryFixedDim),
        onPrimaryFixed = animateColor(onPrimaryFixed),
        onPrimaryFixedVariant = animateColor(onPrimaryFixedVariant),
        secondaryFixed = animateColor(secondaryFixed),
        secondaryFixedDim = animateColor(secondaryFixedDim),
        onSecondaryFixed = animateColor(onSecondaryFixed),
        onSecondaryFixedVariant = animateColor(onSecondaryFixedVariant),
        tertiaryFixed = animateColor(tertiaryFixed),
        tertiaryFixedDim = animateColor(tertiaryFixedDim),
        onTertiaryFixed = animateColor(onTertiaryFixed),
        onTertiaryFixedVariant = animateColor(onTertiaryFixedVariant)
    )
}

/** Keep Miuix, embedded Material controls and day/night chrome on the same clock. */
@Composable
fun top.yukonga.miuix.kmp.theme.Colors.animateAsState(): top.yukonga.miuix.kmp.theme.Colors {
    val motion = me.weishu.kernelsu.ui.component.motion.LocalMotionSettings.current
    @Composable
    fun animate(color: Color): Color = animateColorAsState(
        targetValue = color,
        animationSpec = tween(motion.duration(220), easing = me.weishu.kernelsu.ui.component.motion.UiMotion.Easing),
        label = "miuixThemeColor",
    ).value
    return copy(
        primary = animate(primary),
        onPrimary = animate(onPrimary),
        primaryVariant = animate(primaryVariant),
        onPrimaryVariant = animate(onPrimaryVariant),
        error = animate(error),
        onError = animate(onError),
        errorContainer = animate(errorContainer),
        onErrorContainer = animate(onErrorContainer),
        disabledPrimary = animate(disabledPrimary),
        disabledOnPrimary = animate(disabledOnPrimary),
        disabledPrimaryButton = animate(disabledPrimaryButton),
        disabledOnPrimaryButton = animate(disabledOnPrimaryButton),
        disabledPrimarySlider = animate(disabledPrimarySlider),
        primaryContainer = animate(primaryContainer),
        onPrimaryContainer = animate(onPrimaryContainer),
        secondary = animate(secondary),
        onSecondary = animate(onSecondary),
        secondaryVariant = animate(secondaryVariant),
        onSecondaryVariant = animate(onSecondaryVariant),
        disabledSecondary = animate(disabledSecondary),
        disabledOnSecondary = animate(disabledOnSecondary),
        disabledSecondaryVariant = animate(disabledSecondaryVariant),
        disabledOnSecondaryVariant = animate(disabledOnSecondaryVariant),
        secondaryContainer = animate(secondaryContainer),
        onSecondaryContainer = animate(onSecondaryContainer),
        secondaryContainerVariant = animate(secondaryContainerVariant),
        onSecondaryContainerVariant = animate(onSecondaryContainerVariant),
        tertiaryContainer = animate(tertiaryContainer),
        onTertiaryContainer = animate(onTertiaryContainer),
        tertiaryContainerVariant = animate(tertiaryContainerVariant),
        background = animate(background),
        onBackground = animate(onBackground),
        onBackgroundVariant = animate(onBackgroundVariant),
        surface = animate(surface),
        onSurface = animate(onSurface),
        surfaceVariant = animate(surfaceVariant),
        onSurfaceSecondary = animate(onSurfaceSecondary),
        onSurfaceVariantSummary = animate(onSurfaceVariantSummary),
        onSurfaceVariantActions = animate(onSurfaceVariantActions),
        disabledOnSurface = animate(disabledOnSurface),
        surfaceContainer = animate(surfaceContainer),
        onSurfaceContainer = animate(onSurfaceContainer),
        onSurfaceContainerVariant = animate(onSurfaceContainerVariant),
        surfaceContainerHigh = animate(surfaceContainerHigh),
        onSurfaceContainerHigh = animate(onSurfaceContainerHigh),
        surfaceContainerHighest = animate(surfaceContainerHighest),
        onSurfaceContainerHighest = animate(onSurfaceContainerHighest),
        outline = animate(outline),
        dividerLine = animate(dividerLine),
        windowDimming = animate(windowDimming),
        sliderKeyPoint = animate(sliderKeyPoint),
        sliderKeyPointForeground = animate(sliderKeyPointForeground),
        sliderBackground = animate(sliderBackground),
    )
}
