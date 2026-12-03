package me.weishu.kernelsu.ui.screen.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarHomeStatusTest {
    private val screen = File("src/main/java/me/weishu/kernelsu/ui/screen/home/HomeSidebarStatus.kt")
        .readText().replace("\r\n", "\n")

    @Test
    fun metricCountsAreHiddenUntilRootPagesAreAvailable() {
        assertEquals("—", sidebarHomeMetricValue(available = false, count = 21))
        assertEquals("—", sidebarHomeMetricValue(available = true, count = -1))
        assertEquals("0", sidebarHomeMetricValue(available = true, count = 0))
        assertEquals("21", sidebarHomeMetricValue(available = true, count = 21))
    }

    @Test
    fun metricRowsDoNotPaintARectangularInteractionOverlayOverTheWallpaper() {
        val row = screen.substringAfter("private fun SidebarMetricRow(").substringBefore("\n@Composable")
        assertTrue(row.contains(".clickable("))
        assertTrue(row.contains("interactionSource = null"))
        assertTrue(row.contains("indication = null"))
        assertTrue(row.contains("enabled = enabled"))
        assertTrue(row.contains("onClick = onClick"))
        assertFalse(row.contains(".background("))
        assertFalse(row.contains(".border("))
        assertFalse(row.contains(".alpha("))
    }

    @Test
    fun bothMetricsKeepTheirOwnNavigationInsideTheSharedWallpaperCard() {
        val metrics = screen.substringAfter("private fun SidebarMetricsCard(")
            .substringBefore("private fun SidebarMetricRow(")
        assertTrue(metrics.contains("SidebarHomeCard(SidebarHomeCardId.StatusMetrics, colors)"))
        assertEquals(2, Regex("SidebarMetricRow\\(").findAll(metrics).count())
        assertTrue(metrics.contains("onClick = actions.onSuperuserClick"))
        assertTrue(metrics.contains("onClick = actions.onModuleClick"))
    }
}
