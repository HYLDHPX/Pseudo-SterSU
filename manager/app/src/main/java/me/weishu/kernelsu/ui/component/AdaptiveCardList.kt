package me.weishu.kernelsu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

internal fun tabletListColumns(widthDp: Float, fontScale: Float): Int =
    if (widthDp / fontScale.coerceAtLeast(1f) >= 840f) 2 else 1

/** Row-major order retains granted-first sorting; stable IDs retain card state on resize. */
@Composable
internal fun <T> AdaptiveCardList(
    items: List<T>,
    key: (T) -> Any,
    state: LazyGridState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    emptyContent: @Composable () -> Unit = {},
    itemContent: @Composable (T) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val columns = tabletListColumns(maxWidth.value, LocalDensity.current.fontScale)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            overscrollEffect = null,
        ) {
            if (items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { emptyContent() }
            }
            // Let the grid own stable per-item keys and saveable state. Wrapping
            // multiple items in keyed rows duplicates active keys during resize.
            gridItems(items = items, key = key) { entry -> itemContent(entry) }
        }
    }
}
