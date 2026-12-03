package me.weishu.kernelsu.ui.component.rain

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import me.weishu.kernelsu.ui.component.motion.LocalMotionSettings
import me.weishu.kernelsu.ui.component.motion.UiMotion
import kotlin.math.roundToInt

internal val LocalRainRenderSpec = staticCompositionLocalOf<RainSceneSpec?> { null }

/** One root transition for both layers. Retargeting never restarts the scene clock. */
@Composable
internal fun rememberRainRenderSpec(settings: RainSettings): RainSceneSpec {
    val target = RainSceneSpec.fromSettings(settings)
    val motion = LocalMotionSettings.current
    @Composable fun value(target: Float, label: String): Float {
        val result by animateFloatAsState(target,
            tween(motion.duration(if (settings.motion) UiMotion.Navigate else 0), easing = UiMotion.Easing), label = label)
        return result
    }
    return target.copy(
        dropCount = value(target.dropCount.toFloat(), "rainCount").roundToInt(),
        cycleMillis = value(target.cycleMillis.toFloat(), "rainVelocity").roundToInt(),
        minLengthDp = value(target.minLengthDp, "rainMinLength"),
        maxLengthDp = value(target.maxLengthDp, "rainMaxLength"),
        minStrokeDp = value(target.minStrokeDp, "rainMinStroke"),
        maxStrokeDp = value(target.maxStrokeDp, "rainMaxStroke"),
        minAlpha = value(target.minAlpha, "rainMinAlpha"),
        maxAlpha = value(target.maxAlpha, "rainMaxAlpha"),
        windRatio = value(target.windRatio, "rainDirection"),
    )
}
