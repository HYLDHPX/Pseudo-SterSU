package me.weishu.kernelsu.ui.component.motion

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SurfaceLightTest {
    @Test fun touchTiltIsSubtleAndCentered() {
        assertEquals(0f, surfaceTilt(50f, 100f), 0f)
        assertEquals(-1.8f, surfaceTilt(0f, 100f), 0f)
        assertEquals(1.8f, surfaceTilt(100f, 100f), 0f)
        assertEquals(1.8f, surfaceTilt(1000f, 100f), 0f)
    }

    @Test fun invalidBoundsNeverRotate() {
        for (extent in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertEquals(0f, surfaceTilt(20f, extent), 0f)
        }
        assertEquals(0f, surfaceTilt(Float.NaN, 100f), 0f)
    }

    @Test fun observationCannotConsumeInputAndPausesWithTheApp() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/component/motion/SurfaceLight.kt").readText()
        assertTrue(source.contains("PointerEventPass.Initial"))
        assertTrue(source.contains("!motion.ambientEnabled"))
        assertFalse(source.contains(".consume("))
        assertFalse(source.contains("detectTapGestures"))
        assertFalse(source.contains("delay("))
        assertFalse(source.contains("scaleX ="))
    }
}
