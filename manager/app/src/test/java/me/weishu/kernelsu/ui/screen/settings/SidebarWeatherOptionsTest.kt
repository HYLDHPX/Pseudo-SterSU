package me.weishu.kernelsu.ui.screen.settings

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.io.File
import me.weishu.kernelsu.ui.theme.sidebarColorScheme
import me.weishu.kernelsu.ui.theme.withUiPassthrough
import me.weishu.kernelsu.ui.util.UiPassthroughSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Color and wiring checks, not a replacement for device rendering tests. */
class SidebarWeatherOptionsTest {
    private val source = File("src/main/java/me/weishu/kernelsu/ui/screen/settings/SidebarWeatherOptions.kt")
        .readText().replace("\r\n", "\n")

    @Test
    fun everyWeatherInputUsesTheForegroundOutlineInsteadOfWallpaperColoredGrey() {
        assertTrue(source.contains("unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 1f)"))
        val inputCount = Regex("\\bOutlinedTextField\\(").findAll(source).count()
        assertTrue(inputCount > 0)
        assertEquals(inputCount, Regex("\\bcolors = fieldColors,").findAll(source).count())
    }

    @Test
    fun dayNightOutlinesStayOpaqueEvenWithFullyTransparentSurfaces() {
        for (dark in listOf(false, true)) {
            val base = sidebarColorScheme(if (dark) darkColorScheme() else lightColorScheme(), dark, false)
            for (opacity in listOf(0f, 0.2f, 0.6f, 1f)) {
                val colors = base.withUiPassthrough(UiPassthroughSettings(enabled = true, surfaceOpacity = opacity))
                val outline = colors.onSurface.copy(alpha = 1f)
                assertEquals(base.onSurface, outline)
                assertEquals(1f, outline.alpha, 0f)
            }
        }
    }

    @Test
    fun theOutlineNoLongerMatchesTheGreyWallpaperInTheReportedScreenshot() {
        val colors = sidebarColorScheme(darkColorScheme(), dark = true, amoled = false)
        val wallpaper = Color(0xFF969799)
        fun contrast(color: Color) = (maxOf(color.luminance(), wallpaper.luminance()) + 0.05f) /
            (minOf(color.luminance(), wallpaper.luminance()) + 0.05f)
        assertTrue(contrast(colors.outline) < 1.1f)
        assertTrue(contrast(colors.onSurface) > 2.5f)
    }

    @Test
    fun theFixKeepsNativeFocusErrorAndDisabledStatesAndTheSavedManualValues() {
        val colors = source.substringAfter("val fieldColors = OutlinedTextFieldDefaults.colors(")
            .substringBefore("\n    )")
        assertTrue(colors.contains("unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 1f)"))
        assertFalse(Regex("\\b(focusedBorderColor|errorBorderColor|disabledBorderColor)\\s*=").containsMatchIn(colors))
        assertFalse(colors.contains("ContainerColor"))
        assertTrue(source.contains("onUpdate(config.copy(weatherTemperature = it))"))
        assertTrue(source.contains("onUpdate(config.copy(weatherLabel = it))"))
    }
}
