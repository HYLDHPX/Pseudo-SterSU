package me.weishu.kernelsu.ui.component.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

internal fun surfaceTilt(position: Float, extent: Float): Float =
    if (position.isFinite() && extent.isFinite() && extent > 0f)
        ((position / extent - 0.5f) * 3.6f).coerceIn(-1.8f, 1.8f) else 0f

/** Passive observation: never consume a drag, delay a click, or scale a parent input. */
@Composable
fun Modifier.surfaceTouchLight(
    color: Color,
    enabled: Boolean = true,
    parallax: Boolean = false,
): Modifier {
    val motion = LocalMotionSettings.current
    if (!enabled || !motion.ambientEnabled) return this
    var touch by remember { mutableStateOf<Offset?>(null) }
    var lastTouch by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val strength by animateFloatAsState(if (touch != null) 1f else 0f,
        tween(if (touch != null) UiMotion.Feedback else UiMotion.Enter, easing = UiMotion.Easing), label = "surfaceLight")
    val tiltX by animateFloatAsState(if (parallax) touch?.let { -surfaceTilt(it.y, bounds.height.toFloat()) } ?: 0f else 0f,
        tween(UiMotion.State, easing = UiMotion.Easing), label = "surfaceTiltX")
    val tiltY by animateFloatAsState(if (parallax) touch?.let { surfaceTilt(it.x, bounds.width.toFloat()) } ?: 0f else 0f,
        tween(UiMotion.State, easing = UiMotion.Easing), label = "surfaceTiltY")
    return onSizeChanged { bounds = it }.pointerInput(Unit) {
        awaitPointerEventScope {
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pointer = event.changes.firstOrNull { it.pressed }
                    touch = pointer?.position
                    if (pointer != null) lastTouch = pointer.position
                }
            } finally { touch = null }
        }
    }.then(if (parallax) Modifier.graphicsLayer {
        rotationX = tiltX
        rotationY = tiltY
        cameraDistance = 24f * density
    } else Modifier).drawWithCache {
        // Geometry is read in draw; the glow lives below content, not over text/icons.
        onDrawWithContent {
            if (strength > 0.001f) {
                drawRect(Brush.radialGradient(
                    listOf(color.copy(alpha = 0.16f * strength), Color.Transparent),
                    lastTouch, (size.minDimension * 0.85f).coerceAtLeast(1f),
                ))
            }
            drawContent()
        }
    }
}
