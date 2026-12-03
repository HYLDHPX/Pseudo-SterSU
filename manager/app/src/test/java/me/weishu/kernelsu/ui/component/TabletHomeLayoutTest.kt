package me.weishu.kernelsu.ui.component

import java.io.File
import me.weishu.kernelsu.ui.component.bottombar.MainDestination
import me.weishu.kernelsu.ui.mainPagerContentMaxWidth
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletHomeLayoutTest {
    @Test
    fun columnsFollowTheContentPaneNotThePhysicalTabletDisplay() {
        listOf(240f, 320f, 599f, 760f, 839f).forEach { width ->
            assertEquals(1, homePaneCount(width, 1f))
        }
        listOf(840f, 1096f, 1292f).forEach { width ->
            assertEquals(2, homePaneCount(width, 1f))
        }
        // Portrait tablet with a navigation rail: avoid two cramped columns.
        assertEquals(1, homePaneCount(914f - 82f - 24f, 1f))
    }

    @Test
    fun largeTextGetsOneColumnUntilBothPanesHaveEnoughRoom() {
        assertEquals(1, homePaneCount(1096f, 1.5f))
        assertEquals(2, homePaneCount(1096f, 1.3f))
        assertEquals(2, homePaneCount(840f, 0.85f))
        assertEquals(1, homePaneCount(600f, 0.85f))
    }

    @Test
    fun bothMiuixAndMaterialUseTheSameMeasuredPolicyWithoutReparenting() {
        val root = "src/main/java/me/weishu/kernelsu/ui/"
        listOf("HomeMiuix.kt", "HomeMaterial.kt").forEach { name ->
            assertTrue(File(root + "screen/home/" + name).readText().contains("AdaptiveHomeLayout("))
        }
        val layout = File(root + "component/AdaptiveHomeLayout.kt").readText()
        assertTrue(layout.contains("homePaneCount(constraints.maxWidth.toDp().value, fontScale)"))
        assertTrue(layout.contains("measurables[0].measure(childConstraints(primaryWidth))"))
        assertTrue(layout.contains("measurables[1].measure(childConstraints(detailWidth))"))
        assertTrue(layout.contains("measurables[2].measure(childConstraints(primaryWidth))"))
        assertFalse(layout.contains("IntrinsicSize"))
        assertFalse(layout.contains("Modifier.weight("))
        assertFalse(layout.contains("LocalConfiguration"))
    }

    @Test
    fun paneWidthsFitTheMeasuredWindowWithoutFractionalPixelOverflow() {
        listOf(240, 839, 840, 1097, 1293, 2597).forEach { width ->
            assertEquals(width, homePaneWidthPx(width, 20, 1))
            val paneWidth = homePaneWidthPx(width, 20, 2)
            val usedWidth = paneWidth * 2 + 20
            assertTrue(usedWidth <= width)
            assertTrue(width - usedWidth <= 1)
        }
        assertEquals(0, homePaneWidthPx(0, 20, 1))
        assertEquals(0, homePaneWidthPx(10, 20, 2))
    }

    @Test
    fun tabletListsStayReadableWithEitherSidebarStyle() {
        listOf(false, true).forEach { sidebar ->
            assertEquals(1120.dp, mainPagerContentMaxWidth(MainDestination.Home, sidebar))
            assertEquals(1120.dp, mainPagerContentMaxWidth(MainDestination.SuperUser, sidebar))
            assertEquals(1120.dp, mainPagerContentMaxWidth(MainDestination.Module, sidebar))
            assertEquals(1120.dp, mainPagerContentMaxWidth(MainDestination.Settings, sidebar))
        }
    }

    @Test
    fun asymmetricPanesAndSupportingLinksKeepPhoneReadingOrder() {
        val primary = homePaneWidthPx(1097, 24, 2, 0.44f)
        val detail = 1097 - 24 - primary
        assertEquals(472, primary)
        assertEquals(601, detail)
        assertEquals(1097, primary + detail + 24)
        assertEquals(320, homePaneWidthPx(320, 24, 1, 0.44f))
        assertEquals(212, homeSupportingY(200, 340, 12, 2))
        assertEquals(564, homeSupportingY(200, 340, 12, 1))
    }

    @Test
    fun settingsKeepDeviceAndActionsInStableResponsivePanes() {
        val settings = File("src/main/java/me/weishu/kernelsu/ui/screen/settings/SettingsSidebarScreen.kt").readText()
        assertTrue(settings.contains("AdaptiveHomeLayout("))
        assertTrue(settings.contains("SettingsDeviceCard(state = device)"))
        assertTrue(settings.contains("settingsShortcutColumns(maxWidth.value, LocalDensity.current.fontScale)"))
        val material = File("src/main/java/me/weishu/kernelsu/ui/screen/home/HomeMaterial.kt").readText()
        assertTrue(material.contains("dualPane = sidebarHomeLayout != SidebarHomeLayout.StatusCards"))
    }
}
