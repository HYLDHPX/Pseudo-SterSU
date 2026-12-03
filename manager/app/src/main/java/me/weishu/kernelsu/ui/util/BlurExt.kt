package me.weishu.kernelsu.ui.util

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.ui.InterfaceStyle
import me.weishu.kernelsu.ui.LocalInterfaceStyle
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.theme.LocalBlurIntensity
import me.weishu.kernelsu.ui.theme.LocalImmersiveBackgroundActive
import me.weishu.kernelsu.ui.component.liquid.liquidGlassBackdropColor
import me.weishu.kernelsu.ui.component.liquid.liquidGlassSurfaceColor
import me.weishu.kernelsu.ui.component.liquid.globalLiquidGlassSurface
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.shader.isRenderEffectSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRenderEffectSupported()) return null
    val surfaceColor = liquidGlassBackdropColor()
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = true,
    backgroundOpacity: Float? = null,
    content: @Composable () -> Unit,
) {
    val isLiquidGlass = LocalInterfaceStyle.current == InterfaceStyle.LiquidGlass.value
    val immersiveBackgroundActive = LocalImmersiveBackgroundActive.current
    val blurIntensity = LocalBlurIntensity.current
    val liquidShape = remember { RoundedCornerShape(0.dp) }
    val passthrough = me.weishu.kernelsu.ui.theme.LocalUiPassthroughSettings.current
    val surfaceColor = when {
        isLiquidGlass -> liquidGlassSurfaceColor()
        LocalUiMode.current == UiMode.Material -> MaterialTheme.colorScheme.surface
        else -> MiuixTheme.colorScheme.surface
    }
    Box(
        modifier = when {
            isLiquidGlass -> Modifier.globalLiquidGlassSurface(
                shape = liquidShape,
                role = me.weishu.kernelsu.ui.component.liquid.FrostedGlassRole.Chrome,
                enableBlur = blurActive,
                touchLight = false,
                surfaceAlphaOverride = backgroundOpacity ?: passthrough.topBarOpacity.takeIf { passthrough.enabled },
            )
            immersiveBackgroundActive -> Modifier

            blurActive && backdrop != null -> {
                Modifier.textureBlur(
                    backdrop = backdrop,
                    shape = RectangleShape,
                    blurRadius = 25f * blurIntensity,
                    colors = BlurColors(
                        blendColors = listOf(
                            BlendColorEntry(color = surfaceColor.copy(0.87f)),
                        ),
                    ),
                )
            }

            else -> Modifier
        },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            me.weishu.kernelsu.ui.component.liquid.LocalGlassChromePainted provides isLiquidGlass,
        ) { content() }
    }
}
