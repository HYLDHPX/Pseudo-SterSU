package me.weishu.kernelsu.ui.component.motion

import java.io.File
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class UiMotionTest {
    private fun source(path: String) = File("src/main/java/me/weishu/kernelsu/ui/$path.kt").readText()

    @Test fun disabledAnimationsHaveZeroDurationAndNoAmbientFrames() {
        val settings = MotionSettings(enabled = false)
        assertEquals(0, settings.duration(220))
        assertFalse(settings.ambientEnabled)
        assertEquals(220, MotionSettings().duration(220))
    }

    @Test fun backgroundPausesOnlyAmbientWork() {
        val settings = MotionSettings(resumed = false)
        assertFalse(settings.ambientEnabled)
        assertEquals(120, settings.duration(UiMotion.Feedback))
    }

    @Test fun badFrameTimeDoesNotAdvanceTheClock() {
        for (delta in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(0.37f, advanceAmbientPhase(0.37f, delta, 1000), 0f)
        }
        assertEquals(0.37f, advanceAmbientPhase(0.37f, 0.01, 0), 0f)
    }

    @Test fun resumedOrStalledFrameCannotTeleportTheScene() {
        assertEquals(0.42f, advanceAmbientPhase(0.37f, 10.0, 1000), 0.00001f)
    }

    @Test fun phaseUsesElapsedTimeNotFrameCount() {
        fun advance(fps: Int): Float {
            var phase = 0.1f
            repeat(fps) { phase = advanceAmbientPhase(phase, 1.0 / fps, 4000) }
            return phase
        }
        assertTrue(abs(advance(60) - advance(120)) < 0.0001f)
        assertEquals(0.35f, advance(60), 0.0001f)
    }

    @Test fun speedChangesKeepTheExistingPhase() {
        val phase = advanceAmbientPhase(0.4f, 0.02, 1000)
        assertEquals(0.43f, advanceAmbientPhase(phase, 0.02, 2000), 0.00001f)
        assertEquals(0.02f, advanceAmbientPhase(0.99f, 0.03, 1000), 0.00001f)
    }

    @Test fun exitsAreShorterAndInteractionsStayResponsive() {
        assertTrue(UiMotion.Exit < UiMotion.Enter)
        assertTrue(UiMotion.Feedback <= 150)
        assertTrue(UiMotion.Navigate <= 250)
        val code = source("component/motion/UiMotion")
        assertFalse(code.contains("delay("))
        assertTrue(code.contains("sizeTransform = null"))
        assertTrue(code.contains("if (enabled) enter else EnterTransition.None"))
    }

    @Test fun observerIsSharedAndMotionClockPausesOnLifecycleChanges() {
        val code = source("component/motion/UiMotion")
        assertTrue(code.contains("onPauseOrDispose { resumed = false }"))
        assertTrue(code.contains("LocalSystemAnimationOverride provides enabled"))
        assertTrue(source("theme/Theme").contains("motion.MotionTheme"))
        assertTrue(source("component/PageTransitionEffect").contains("LocalSystemAnimationOverride.current?.let { return it }"))
    }

    @Test fun allDecorativeFamiliesSharePausableMotion() {
        for (path in listOf("component/pixel/PixelCardMotion", "component/pixel/PixelDecor",
            "component/snow/SnowDecor", "component/GlobalRainEffect", "component/GlobalSnowEffect",
            "component/NightBackgroundEffect", "component/MediaVisualLayer")) {
            val code = source(path)
            assertTrue(path, code.contains("rememberAmbientPhase("))
            assertFalse(path, code.contains("remember { ValueAnimator.areAnimatorsEnabled() }"))
        }
    }

    @Test fun menuOpacityIsBackgroundOnlyAndWallpaperIsPreserved() {
        val code = source("component/overflow/FrostedOverflowMenu")
        assertTrue(code.contains("graphicsLayer { alpha = opacity }"))
        assertTrue(code.contains("wallpaper.bitmap"))
        assertTrue(code.contains("TransformOrigin(if (rtl) 0f else 1f, 0f)"))
        assertTrue(code.contains("drawBackdrop("))
    }

    @Test fun trueOperationStateDrivesProgressWithoutAnimatingLogs() {
        for (path in listOf("screen/flash/FlashMaterial", "screen/flash/FlashMiuix")) {
            val code = source(path)
            assertTrue(code.contains("FlashProgressHeader(state.flashingStatus)"))
            assertTrue(code.contains("scrollState.scrollTo(scrollState.maxValue)"))
            assertFalse(code.contains("scrollState.animateScrollTo(scrollState.maxValue)"))
        }
        val code = source("screen/flash/FlashProgressHeader")
        assertTrue(code.contains("if (status == FlashingStatus.FLASHING)"))
        assertFalse(code.contains("delay("))
    }

    @Test fun cachedDetailIsRetainedAndRefreshErrorsRemainVisible() {
        val code = source("screen/themestore/CloudThemeDetailScreen")
        assertTrue(code.contains("loading && currentTheme == null"))
        assertTrue(code.contains("refreshError = loadError"))
        assertTrue(code.contains("refreshing = loading"))
        assertTrue(code.contains("if (refreshError != null)"))
    }

    @Test fun webViewAndVendorBlurSafetyGatesRemainIntact() {
        assertTrue(source("component/PageTransitionEffect").contains("if (containsEmbeddedAndroidView) return PageTransitionTransform()"))
        val styles = source("UiMode")
        assertTrue(styles.contains("InterfaceStyle.normalizeValue(interfaceStyle) != InterfaceStyle.LiquidGlass.value"))
    }
}
