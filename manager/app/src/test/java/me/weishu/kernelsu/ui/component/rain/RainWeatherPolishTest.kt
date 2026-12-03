package me.weishu.kernelsu.ui.component.rain

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class RainWeatherPolishTest {
    @Test fun cardTouchLightIsAboveItsMaterialAndBelowItsContent() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/component/rain/RainDecor.kt").readText()
        val card = source.substringAfter("val thunderAllowed = motionEnabled").substringBefore("fun rainMiuixCardColors")
        assertTrue(card.indexOf(".drawWithCache") >= 0)
        assertTrue(card.indexOf(".surfaceTouchLight") > card.indexOf(".drawWithCache"))
        val light = File("src/main/java/me/weishu/kernelsu/ui/component/motion/SurfaceLight.kt").readText()
        assertTrue(light.indexOf("drawRect(Brush.radialGradient") < light.indexOf("drawContent()"))
    }

    @Test fun changingSceneKeepsEveryExistingParticleIdentity() {
        val base = rainParticles(80, RainStyle.LightRain)
        for (scene in RainStyle.entries) assertEquals(base, rainParticles(80, scene))
    }

    @Test fun softLightningIsSlowerAndLowerWithoutChangingRainOrSound() {
        val normal = RainSettings(active = true, scene = RainStyle.Thunderstorm)
        val soft = normal.copy(softThunder = true)
        assertEquals(normal.speed, soft.speed, 0f)
        assertEquals(normal.intensity, soft.intensity, 0f)
        assertEquals(normal.soundVolume, soft.soundVolume, 0f)
        var peak = 0f
        for (frame in 0..1800) peak = maxOf(peak, rainThunderPulse(soft, 2.4f + frame / 1000f, true))
        assertEquals(0.38f, peak, 0.001f)
        assertTrue(rainThunderPulse(soft, 2.52f, true) < rainThunderPulse(normal, 2.52f, true))
        assertTrue(rainThunderPulse(soft, 4f, true) > 0f)
        assertEquals(0f, rainThunderPulse(soft, 4.4f, true), 0f)
        assertEquals(0f, rainThunderPulse(soft, 2.72f, false), 0f)
    }

    @Test fun cardBodiesQuietenNearRainButWetEdgesRemainVisible() {
        val card = RainHitSurface(Rect(10f, 10f, 210f, 210f), RainSurfaceKind.Card)
        assertEquals(0.28f, rainContentClearance(Offset(80f, 80f), listOf(card), 14f), 0f)
        assertEquals(1f, rainContentClearance(Offset(15f, 15f), listOf(card), 14f), 0f)
        assertEquals(1f, rainContentClearance(Offset(300f, 80f), listOf(card), 14f), 0f)
        assertEquals(1f, rainContentClearance(Offset(80f, 80f), listOf(card.copy(kind = RainSurfaceKind.Sidebar)), 14f), 0f)
    }

    @Test fun newProfilesUseOneThinBorderButExistingDoubleIsPreserved() {
        assertEquals(RainCardBorder.Outline, RainSettings().cardBorder)
        assertEquals(RainCardBorder.Outline, RainCardBorder.fromValue(null))
        assertEquals(RainCardBorder.Double, RainCardBorder.fromValue("double"))
    }

    @Test fun softLightningRoundTripsInEveryLayoutAndOldThemesStillImport() {
        for (layout in RainLayout.entries) {
            val settings = RainSettings(active = true, layout = layout, softThunder = true, cardBorder = RainCardBorder.Double)
            val json = settings.toRainJson()
            assertEquals(settings, parseRainSettings(JSONObject(json.toString()), layout))
            json.remove("soft_thunder")
            assertFalse(parseRainSettings(json, layout).softThunder)
        }
    }
}
