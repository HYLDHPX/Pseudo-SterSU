package me.weishu.kernelsu.ui.component.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.isActive
import me.weishu.kernelsu.ui.component.LocalSystemAnimationOverride
import me.weishu.kernelsu.ui.component.rememberSystemAnimationsEnabled

/** One timing vocabulary; state and callbacks are never delayed by animation. */
object UiMotion {
    const val Feedback = 120
    const val State = 180
    const val Enter = 220
    const val Exit = 150
    const val Navigate = 240
    val Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Immutable
data class MotionSettings(val enabled: Boolean = true, val resumed: Boolean = true) {
    val ambientEnabled: Boolean get() = enabled && resumed
    fun duration(millis: Int): Int = if (enabled) millis else 0
}

val LocalMotionSettings = staticCompositionLocalOf { MotionSettings() }

@Composable
fun MotionTheme(content: @Composable () -> Unit) {
    val enabled = rememberSystemAnimationsEnabled()
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    CompositionLocalProvider(
        LocalSystemAnimationOverride provides enabled,
        LocalMotionSettings provides MotionSettings(enabled, resumed),
        content = content,
    )
}

internal fun advanceAmbientPhase(phase: Float, deltaSeconds: Double, cycleMillis: Int): Float {
    if (!deltaSeconds.isFinite() || deltaSeconds <= 0.0 || cycleMillis <= 0) return phase
    return ((phase + deltaSeconds.coerceAtMost(0.05) * 1000.0 / cycleMillis) % 1.0).toFloat()
}

/** A paused clock preserves its phase. Speed changes do not recreate the animation. */
@Composable
fun rememberAmbientPhase(
    cycleMillis: Int,
    enabled: Boolean = true,
    initialValue: Float = 0.37f,
): State<Float> {
    val settings = LocalMotionSettings.current
    val systemEnabled = rememberSystemAnimationsEnabled()
    val phase = remember { mutableFloatStateOf(initialValue.coerceIn(0f, 1f)) }
    val currentCycle by rememberUpdatedState(cycleMillis)
    val running = enabled && systemEnabled && settings.ambientEnabled
    LaunchedEffect(running) {
        if (running) {
            var previous = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { now ->
                    phase.floatValue = advanceAmbientPhase(phase.floatValue, (now - previous) / 1_000_000_000.0, currentCycle)
                    previous = now
                }
            }
        }
    }
    return phase
}

/** Small in-place state changes only; never wrap a WebView, log, or entire long list. */
@Composable
fun <T> MotionContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val motion = LocalMotionSettings.current
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            ContentTransform(
                targetContentEnter = fadeIn(tween(motion.duration(UiMotion.State), easing = UiMotion.Easing)),
                initialContentExit = fadeOut(tween(motion.duration(UiMotion.Feedback))),
                sizeTransform = null,
            )
        },
        label = "contentState",
    ) { content(it) }
}

/** Retains the native click/ripple and semantics; only the visual layer responds. */
@Composable
fun Modifier.pressFeedback(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = LocalMotionSettings.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.975f else 1f,
        tween(motion.duration(UiMotion.Feedback), easing = UiMotion.Easing),
        label = "pressFeedback",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Shared disclosure behavior, including the system's live reduced-motion preference. */
@Composable
fun MotionVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(tween(UiMotion.State)) +
        expandVertically(tween(UiMotion.Enter, easing = UiMotion.Easing)),
    exit: ExitTransition = fadeOut(tween(UiMotion.Feedback)) +
        shrinkVertically(tween(UiMotion.Exit, easing = UiMotion.Easing)),
    label: String = "disclosure",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val enabled = LocalMotionSettings.current.enabled
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (enabled) enter else EnterTransition.None,
        exit = if (enabled) exit else ExitTransition.None,
        label = label,
        content = content,
    )
}

/** The dialog is usable on its first frame; no hidden content or input delay. */
@Composable
fun Modifier.dialogMotion(): Modifier {
    val motion = LocalMotionSettings.current
    val scale = remember { androidx.compose.animation.core.Animatable(0.97f) }
    LaunchedEffect(motion.enabled) {
        if (motion.enabled) scale.animateTo(1f, tween(UiMotion.Enter, easing = UiMotion.Easing))
        else scale.snapTo(1f)
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}
