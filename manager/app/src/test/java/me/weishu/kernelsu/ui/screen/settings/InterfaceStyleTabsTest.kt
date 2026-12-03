package me.weishu.kernelsu.ui.screen.settings

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source contracts supplement selection tests; native rendering still needs device coverage. */
class InterfaceStyleTabsTest {
    private val source = File(
        "src/main/java/me/weishu/kernelsu/ui/screen/settings/InterfaceStylesScreen.kt",
    ).readText().replace("\r\n", "\n")
    private val tabs = source.substringAfter("private fun InterfaceStyleTabs(")
        .substringBefore("@Composable")

    @Test
    fun animatedCatalogKeepsDetailSiblingsInTheirOwnColumn() {
        val catalog = source.substringAfter("if (activeTab == 1) {")
            .substringBefore("} else if")
        assertTrue(catalog.contains("Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {"))
        assertTrue(catalog.indexOf("Column(") < catalog.indexOf("InterfaceStyleStoreContent("))
        assertTrue(catalog.contains("selectedStyleId = selectedStyleId"))
        assertTrue(catalog.contains("stacked = true"))
    }

    @Test
    fun styleNavigationUsesTheNativeInsetSelectorWithoutConnectedBorders() {
        assertTrue(tabs.contains("TabRowWithContour("))
        assertTrue(tabs.contains("indication = ripple()"))
        assertTrue(tabs.contains("Modifier.clip(RoundedCornerShape(16.dp))"))
        assertFalse(tabs.contains("ConnectedTabRow("))
        assertFalse(tabs.contains(".border("))
    }

    @Test
    fun labelsKeepTheirFullLocalizedNamesAndOriginalSelectionCallbacks() {
        assertTrue(tabs.contains("R.string.interface_styles_mine"))
        assertTrue(tabs.contains("R.string.interface_style_store_title"))
        assertTrue(tabs.contains("selectedTabIndex = selectedTab"))
        assertTrue(tabs.contains("onTabSelected = onSelected"))
        assertTrue(source.contains("InterfaceStyleTabs(tab) { tab = it }"))
        assertTrue(source.contains("rememberSaveable(initialStore)"))
    }

    @Test
    fun narrowWindowsAndLargeFontsMeasureTheNativeBoldLabelBeforeSizing() {
        assertTrue(tabs.contains("MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Bold)"))
        assertTrue(tabs.contains("textMeasurer.measure(label, style = labelStyle, maxLines = 1, softWrap = false)"))
        assertTrue(tabs.contains("labelSizes.maxOf { it.width }.toDp()"))
        assertTrue(tabs.contains("labelSizes.maxOf { it.height }.toDp()"))
        assertTrue(tabs.contains("minWidth = tabWidth"))
        assertTrue(tabs.contains("maxWidth = tabWidth"))
        // The native contour uses 5 dp on each side, leaving 48 dp touch height.
        assertTrue(tabs.contains("coerceAtLeast(58.dp)"))
        assertTrue(tabs.contains("height = tabHeight"))
    }

    @Test
    fun dayNightAndWallpaperColorsDoNotFadeTheWholeControl() {
        assertTrue(tabs.contains("MaterialTheme.colorScheme"))
        assertTrue(tabs.contains("backgroundColor = immersiveSurfaceColor(colors.surfaceContainerHigh)"))
        assertTrue(tabs.contains("selectedBackgroundColor = colors.surfaceContainer.copy(alpha = 1f)"))
        assertTrue(tabs.contains("if (passthrough.enabled) passthrough.textOpacity else 1f"))
        assertTrue(tabs.contains("contentColor = colors.onSurfaceVariant.withUiOpacity(textOpacity)"))
        assertTrue(tabs.contains("selectedContentColor = colors.primary.withUiOpacity(textOpacity)"))
        assertFalse(tabs.contains(".alpha("))
        assertFalse(tabs.contains("Color.White"))
        assertFalse(tabs.contains("Color.Black"))
    }
}
