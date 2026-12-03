package me.weishu.kernelsu.ui.component.bottombar

import androidx.compose.ui.geometry.Rect
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SidebarSelectionTest {
    @Test fun indicatorRetainsActualLocalCoordinatesIncludingPartiallyScrolledTargets() {
        val rect = Rect(18f, -12f, 60f, 30f)
        assertEquals(rect, validSidebarSelectionBounds(rect))
        assertEquals(42f, validSidebarSelectionBounds(rect)!!.height, 0f)
    }

    @Test fun invalidOrDetachedSizeCannotReplaceTheSelectionPlate() {
        for (rect in listOf(Rect.Zero, Rect(1f, 2f, 0f, 3f), Rect(0f, Float.NaN, 42f, 42f),
            Rect(0f, 0f, Float.POSITIVE_INFINITY, 42f))) assertNull(validSidebarSelectionBounds(rect))
    }

    @Test fun compactAndNormalRailsShareOnePlateAndKeepImmediateInstallation() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/component/bottombar/SidebarWidgetRail.kt").readText()
        assertEquals(2, Regex("SidebarNavigationGroup\\(").findAll(source).count())
        assertTrue(source.contains("onClick = { mainPagerState.moduleInstallAction?.invoke() }"))
        assertTrue(source.contains(".sidebarSelectionTarget(selected)"))
        val plate = File("src/main/java/me/weishu/kernelsu/ui/component/bottombar/SidebarSelection.kt").readText()
        assertFalse(plate.contains("delay("))
        assertFalse(plate.contains("clickable("))
        assertTrue(plate.contains("clipBounds = false"))
    }
}
