package me.weishu.kernelsu.ui.component.bottombar

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import me.weishu.kernelsu.ui.component.motion.LocalMotionSettings
import me.weishu.kernelsu.ui.component.motion.UiMotion

internal class SidebarSelectionState {
    var root: LayoutCoordinates? = null
    var target by mutableStateOf<Rect?>(null)
    fun update(coordinates: LayoutCoordinates) {
        val parent = root?.takeIf { it.isAttached } ?: return
        if (!coordinates.isAttached) return
        val bounds = parent.localBoundingBoxOf(coordinates, clipBounds = false)
        validSidebarSelectionBounds(bounds)?.let { target = it }
    }
}

internal fun validSidebarSelectionBounds(bounds: Rect): Rect? = bounds.takeIf {
    it.left.isFinite() && it.top.isFinite() && it.right.isFinite() && it.bottom.isFinite() &&
        it.width > 0f && it.height > 0f
}

internal val LocalSidebarSelection = staticCompositionLocalOf<SidebarSelectionState?> { null }

/** One plate for the whole group. A new destination retargets, never queues animations. */
@Composable
internal fun SidebarNavigationGroup(
    colors: SidebarColors,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = remember { SidebarSelectionState() }
    val motion = LocalMotionSettings.current
    CompositionLocalProvider(LocalSidebarSelection provides state) {
        Box(modifier.onGloballyPositioned { state.root = it }) {
            state.target?.let { target ->
                val bounds by animateRectAsState(target,
                    tween(motion.duration(UiMotion.State), easing = UiMotion.Easing), label = "sidebarPlate")
                Canvas(Modifier.matchParentSize()) {
                    drawRoundRect(colors.selection, bounds.topLeft, bounds.size,
                        CornerRadius(bounds.height / 2f), alpha = 0.85f)
                }
            }
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = arrangement, content = content)
        }
    }
}

@Composable
internal fun Modifier.sidebarSelectionTarget(selected: Boolean): Modifier {
    val state = LocalSidebarSelection.current ?: return this
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(selected, coordinates) {
        if (selected) coordinates?.let(state::update)
    }
    return onGloballyPositioned {
        coordinates = it
        if (selected) state.update(it)
    }
}
