package me.weishu.kernelsu.ui.component.liquid

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class WallpaperGlassTest {
    @Test fun explicitUiPassthroughWinsOverTheMaterialDefaultWithoutChangingForegrounds() {
        assertEquals(0f, frostedMaterialAlpha(0.86f, 0.82f, 0f), 0f)
        assertEquals(0.35f, frostedMaterialAlpha(0.86f, 0.82f, 0.35f), 0f)
        assertEquals(0.94f, frostedMaterialAlpha(0.86f, 0.94f, null), 0f)
        assertEquals(0.94f, frostedMaterialAlpha(0.86f, 0.94f, Float.NaN), 0f)
        assertEquals(1f, frostedSurfaceAlpha(0.35f, false), 0f)
    }

    @Test fun captureIsOptInAndAlwaysExcludesVideo() {
        assertTrue(canCaptureFrostedWallpaper(true, null, false))
        assertTrue(canCaptureFrostedWallpaper(true, "", false))
        assertFalse(canCaptureFrostedWallpaper(false, null, false))
        assertFalse(canCaptureFrostedWallpaper(true, "content://video", false))
        assertFalse(canCaptureFrostedWallpaper(true, null, true))
    }

    @Test fun materialRolesIncreaseSeparationWithoutLoudEdges() {
        assertTrue(FrostedGlassRole.Card.blurScale < FrostedGlassRole.Chrome.blurScale)
        assertTrue(FrostedGlassRole.Chrome.blurScale < FrostedGlassRole.Menu.blurScale)
        assertTrue(FrostedGlassRole.Chrome.minimumTint >= 0.8f)
        assertTrue(FrostedGlassRole.Menu.minimumTint >= FrostedGlassRole.Chrome.minimumTint)
        for (role in FrostedGlassRole.entries) assertTrue(role.edgeScale in 0f..1f)
    }

    @Test fun safeSourceIsKeptThroughTheNestedPagerProvider() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/MainActivity.kt").readText()
        assertTrue(source.contains("canCaptureFrostedWallpaper("))
        assertTrue(source.contains("LocalLiquidGlassBackdrop provides (inheritedGlassBackdrop ?: blurBackdrop)"))
        val wallpaper = File("src/main/java/me/weishu/kernelsu/ui/component/CustomWallpaperBackground.kt").readText()
        assertTrue(wallpaper.indexOf("then(backgroundLayerModifier)") < wallpaper.indexOf("UiPassthroughTheme(settings.copy"))
        assertTrue(wallpaper.contains("rememberCustomImageBitmap"))
    }

    @Test fun parallaxIsLimitedToTheOptedInStatusCard() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/screen/home/HomeMiuix.kt").readText()
        assertEquals(1, Regex("showcaseParallax = true").findAll(source).count())
        assertTrue(source.contains("showcaseParallax: Boolean = false"))
    }
}
