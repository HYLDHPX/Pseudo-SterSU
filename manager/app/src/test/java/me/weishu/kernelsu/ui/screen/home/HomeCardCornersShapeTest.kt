package me.weishu.kernelsu.ui.screen.home

import android.app.Application
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import me.weishu.kernelsu.ui.util.HomeCardCorners
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 34], manifest = Config.NONE, application = Application::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class HomeCardCornersShapeTest {
    @Test
    fun physicalCornersDoNotSwapInRtlAndScaleWithDensity() {
        for (direction in LayoutDirection.entries) for (density in listOf(1f, 2f, 3f)) {
            val outline = HomeCardCorners(0, 8, 16, 32).toShape()
                .createOutline(Size(600f, 600f), direction, Density(density)) as Outline.Rounded
            with(outline.roundRect) {
                assertEquals(0f, topLeftCornerRadius.x, 0f)
                assertEquals(8f * density, topRightCornerRadius.x, 0f)
                assertEquals(16f * density, bottomRightCornerRadius.x, 0f)
                assertEquals(32f * density, bottomLeftCornerRadius.x, 0f)
            }
        }
    }

    @Test
    fun zeroRadiiProduceASquareInsteadOfFallingBackToThemeCorners() {
        val outline = HomeCardCorners(0, 0, 0, 0).toShape()
            .createOutline(Size(300f, 180f), LayoutDirection.Ltr, Density(1f))
        assertTrue(outline is Outline.Rectangle)
    }

    @Test
    fun oversizedCornersStayWithinSmallWindowCardBounds() {
        for (size in listOf(Size(40f, 24f), Size(120f, 800f), Size(800f, 80f))) {
            val outline = HomeCardCorners(1000, 1000, 1000, 1000).toShape()
                .createOutline(size, LayoutDirection.Ltr, Density(3f)) as Outline.Rounded
            val radius = outline.roundRect.topLeftCornerRadius.x
            assertTrue(radius >= 0f && radius <= size.minDimension / 2f)
        }
    }
}
