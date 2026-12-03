package me.weishu.kernelsu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun homePaneCount(contentWidthDp: Float, fontScale: Float): Int =
    if (contentWidthDp / fontScale.coerceAtLeast(1f) >= 840f) 2 else 1

internal fun homePaneWidthPx(
    contentWidthPx: Int,
    gutterPx: Int,
    columns: Int,
    primaryFraction: Float = 0.5f,
): Int = if (columns == 1) contentWidthPx.coerceAtLeast(0) else
    ((contentWidthPx - gutterPx).coerceAtLeast(0) * primaryFraction.coerceIn(0.4f, 0.6f)).toInt()

internal fun homeSupportingY(primaryHeight: Int, detailHeight: Int, spacing: Int, columns: Int): Int =
    if (columns == 2) primaryHeight + spacing else primaryHeight + detailHeight + spacing * 2

/** Measure the available page pane, not the display behind the navigation rail. */
@Composable
internal fun AdaptiveHomeLayout(
    spacing: Dp = 12.dp,
    dualPane: Boolean = true,
    primaryFraction: Float = 0.5f,
    supporting: @Composable ColumnScope.() -> Unit = {},
    primary: @Composable ColumnScope.() -> Unit,
    detail: @Composable ColumnScope.() -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            // Stable slots preserve dialogs/drafts across rotation. No intrinsic probes.
            Column(verticalArrangement = Arrangement.spacedBy(spacing), content = primary)
            Column(verticalArrangement = Arrangement.spacedBy(spacing), content = detail)
            Column(verticalArrangement = Arrangement.spacedBy(spacing), content = supporting)
        },
    ) { measurables, constraints ->
        val columns = if (dualPane) homePaneCount(constraints.maxWidth.toDp().value, fontScale) else 1
        val gutter = if (columns == 2) 24.dp.roundToPx() else 0
        val gap = spacing.roundToPx()
        val primaryWidth = homePaneWidthPx(constraints.maxWidth, gutter, columns, primaryFraction)
        val detailWidth = if (columns == 2) constraints.maxWidth - primaryWidth - gutter else primaryWidth
        fun childConstraints(width: Int) = Constraints(minWidth = width, maxWidth = width)
        val primaryPane = measurables[0].measure(childConstraints(primaryWidth))
        val detailPane = measurables[1].measure(childConstraints(detailWidth))
        val supportingPane = measurables[2].measure(childConstraints(primaryWidth))
        val supportingY = homeSupportingY(primaryPane.height, detailPane.height, gap, columns)
        val height = if (columns == 2) {
            maxOf(primaryPane.height, detailPane.height,
                if (supportingPane.height > 0) supportingY + supportingPane.height else 0)
        } else {
            primaryPane.height + gap + detailPane.height +
                if (supportingPane.height > 0) gap + supportingPane.height else 0
        }
        layout(constraints.maxWidth, constraints.constrainHeight(height)) {
            primaryPane.placeRelative(0, 0)
            detailPane.placeRelative(if (columns == 2) primaryWidth + gutter else 0,
                if (columns == 2) 0 else primaryPane.height + gap)
            supportingPane.placeRelative(0, supportingY)
        }
    }
}
