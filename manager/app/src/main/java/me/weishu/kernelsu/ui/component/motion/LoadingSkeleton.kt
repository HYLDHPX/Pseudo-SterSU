package me.weishu.kernelsu.ui.component.motion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R

enum class SkeletonLayout { List, Gallery, Detail }

/** Placeholder geometry matches content; only placeholders receive the moving highlight. */
@Composable
fun LoadingSkeleton(
    modifier: Modifier = Modifier,
    layout: SkeletonLayout = SkeletonLayout.List,
) {
    val phase = rememberAmbientPhase(1800, initialValue = 0f)
    val motion = LocalMotionSettings.current
    val ink = MaterialTheme.colorScheme.onSurface
    val label = stringResource(R.string.loading)
    Canvas(modifier.fillMaxWidth().height(when (layout) {
        SkeletonLayout.List -> 320.dp
        SkeletonLayout.Gallery -> 180.dp
        SkeletonLayout.Detail -> 420.dp
    }).semantics {
        contentDescription = label
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }) {
        val radius = CornerRadius(6.dp.toPx())
        val highlightX = (phase.value * 1.8f - 0.4f) * size.width
        val paint = Brush.horizontalGradient(
            listOf(ink.copy(alpha = 0.07f), ink.copy(alpha = if (motion.ambientEnabled) 0.16f else 0.07f), ink.copy(alpha = 0.07f)),
            startX = highlightX - size.width * 0.35f,
            endX = highlightX + size.width * 0.35f,
        )
        fun block(x: Float, y: Float, width: Float, height: Float) {
            drawRoundRect(paint, Offset(x, y), Size(width.coerceAtLeast(0f), height), radius)
        }
        val inset = 16.dp.toPx()
        val gap = 12.dp.toPx()
        val available = (size.width - inset * 2).coerceAtLeast(0f)
        when (layout) {
            SkeletonLayout.List -> repeat(4) { index ->
                val y = index * 80.dp.toPx() + gap
                val icon = 44.dp.toPx()
                block(inset, y, icon, icon)
                val textX = inset + icon + gap
                val textWidth = (available - icon - gap).coerceAtLeast(0f)
                block(textX, y + 4.dp.toPx(), textWidth * 0.65f, 14.dp.toPx())
                block(textX, y + 28.dp.toPx(), textWidth * 0.9f, 10.dp.toPx())
            }
            SkeletonLayout.Gallery, SkeletonLayout.Detail -> {
                val coverHeight = if (layout == SkeletonLayout.Detail) 200.dp.toPx() else 100.dp.toPx()
                block(inset, gap, available, coverHeight)
                block(inset, coverHeight + gap * 2, available * 0.6f, 18.dp.toPx())
                block(inset, coverHeight + gap * 3 + 18.dp.toPx(), available * 0.85f, 12.dp.toPx())
                if (layout == SkeletonLayout.Detail) repeat(4) { index ->
                    block(inset, 290.dp.toPx() + index * 28.dp.toPx(), available * if (index == 3) 0.6f else 1f, 12.dp.toPx())
                }
            }
        }
    }
}
