package me.weishu.kernelsu.ui.component

import android.app.Application
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import me.weishu.kernelsu.ui.util.CustomWallpaperCrop
import me.weishu.kernelsu.ui.util.FULL_CUSTOM_WALLPAPER_CROP
import me.weishu.kernelsu.ui.util.StartupAnimationScaleMode
import me.weishu.kernelsu.ui.util.StartupAnimationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 34], manifest = Config.NONE, application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class StartupAnimationImageViewTest {
    private val settings = StartupAnimationSettings(
        portraitCrop = FULL_CUSTOM_WALLPAPER_CROP,
        landscapeCrop = FULL_CUSTOM_WALLPAPER_CROP,
    )

    @Test
    fun defaultSavedCropIsPreservedAndCentered() {
        val view = createView()
        view.update(SizedDrawable(240, 240), StartupAnimationSettings())

        layout(view, 1264, 2780)

        // The existing default selects 10%-90%; do not change users' crops to
        // make positioning tests pass. The selected region must be centered.
        assertBounds(view, RectF(0f, 758f, 1264f, 2022f), RectF(24f, 24f, 216f, 216f))
    }

    @Test
    fun aPlainMatrixViewDoesNotRetryATransformThatRanBeforeLayout() {
        val drawable = SizedDrawable(240, 240)
        val view = ImageView(RuntimeEnvironment.getApplication()).apply {
            scaleType = ImageView.ScaleType.MATRIX
            setImageDrawable(drawable)
        }
        // Reproduce the old posted-task ordering: the calculation runs at 0x0,
        // then the native view is laid out without another Compose update.
        val transform = Class.forName("me.weishu.kernelsu.ui.component.StartupAnimationOverlayKt")
            .getDeclaredMethod(
                "applyStartupImageMatrix", ImageView::class.java, Drawable::class.java,
                StartupAnimationSettings::class.java,
            )
        transform.isAccessible = true
        transform.invoke(null, view, drawable, settings)

        layout(view, 1264, 2780)

        val bounds = RectF(0f, 0f, 240f, 240f)
        view.imageMatrix.mapRect(bounds)
        assertEquals(RectF(0f, 0f, 240f, 240f), bounds)
    }

    @Test
    fun firstFrameIsCenteredEvenWhenTheQueueRunsBeforeMeasurement() {
        val view = createView()
        val drawable = SizedDrawable(240, 240)
        view.update(drawable, settings)
        ShadowLooper.idleMainLooper()

        layout(view, 1264, 2780)

        // Check immediately after layout, without another posted task or Compose update.
        assertBounds(view, RectF(0f, 758f, 1264f, 2022f))
    }

    @Test
    fun asyncImageLoadedAfterLayoutIsPositionedImmediately() {
        val view = createView()
        layout(view, 1264, 2780)

        view.update(SizedDrawable(400, 800), settings)

        assertBounds(view, RectF(0f, 126f, 1264f, 2654f))
    }

    @Test
    fun rotationRepositionsTheSameDrawableWithoutRecomposition() {
        val view = createView()
        val drawable = SizedDrawable(240, 240)
        view.update(drawable, settings)
        layout(view, 1264, 2780)

        layout(view, 2780, 1264)

        assertSame(drawable, view.drawable)
        assertBounds(view, RectF(758f, 0f, 2022f, 1264f))
    }

    @Test
    fun smallWindowResizeRecalculatesFromTheWindowNotDisplaySize() {
        val view = createView()
        view.update(SizedDrawable(240, 240), settings)
        layout(view, 2780, 1264)

        layout(view, 320, 480)
        assertBounds(view, RectF(0f, 80f, 320f, 400f))

        layout(view, 600, 320)
        assertBounds(view, RectF(140f, 0f, 460f, 320f))
    }

    @Test
    fun fillStillUsesTheEntireViewport() {
        val view = createView()
        view.update(SizedDrawable(240, 240), settings.copy(scaleMode = StartupAnimationScaleMode.Fill))

        layout(view, 1264, 2780)

        assertBounds(view, RectF(0f, 0f, 1264f, 2780f))
    }

    @Test
    fun cropStillCentersAndCoversTheViewport() {
        val view = createView()
        view.update(SizedDrawable(240, 240), settings.copy(scaleMode = StartupAnimationScaleMode.Crop))

        layout(view, 1264, 2780)

        assertBounds(view, RectF(-758f, 0f, 2022f, 2780f))
    }

    @Test
    fun settingsChangesApplyWithoutWaitingForAnotherLayout() {
        val view = createView()
        val drawable = SizedDrawable(240, 240)
        view.update(drawable, settings)
        layout(view, 320, 480)

        view.update(drawable, settings.copy(scaleMode = StartupAnimationScaleMode.Fill))

        assertBounds(view, RectF(0f, 0f, 320f, 480f))
    }

    @Test
    fun replacingTheDrawableDoesNotReuseTheOldIntrinsicDimensions() {
        val view = createView()
        view.update(SizedDrawable(240, 240), settings)
        layout(view, 320, 480)

        view.update(SizedDrawable(400, 800), settings)

        assertBounds(view, RectF(40f, 0f, 280f, 480f))
    }

    @Test
    fun customCropFocusStaysCenteredAndUsesCurrentOrientation() {
        val view = createView()
        view.update(
            SizedDrawable(1000, 1000),
            settings.copy(
                portraitCrop = CustomWallpaperCrop(0f, 0f, 0.5f, 1f),
                landscapeCrop = CustomWallpaperCrop(0.5f, 0f, 1f, 1f),
            ),
        )

        layout(view, 320, 640)
        assertBounds(view, RectF(0f, 0f, 320f, 640f), RectF(0f, 0f, 500f, 1000f))

        layout(view, 640, 320)
        assertBounds(view, RectF(240f, 0f, 400f, 320f), RectF(500f, 0f, 1000f, 1000f))
    }

    @Test
    fun aZeroSizedIntermediateLayoutRecoversOnTheNextLayout() {
        val view = createView()
        view.update(SizedDrawable(240, 240), settings)
        layout(view, 0, 0)
        ShadowLooper.idleMainLooper()

        layout(view, 320, 480)

        assertBounds(view, RectF(0f, 80f, 320f, 400f))
    }

    @Test
    fun nativeViewExplicitlyFillsItsComposeHost() {
        val view = createView()

        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, view.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT, view.layoutParams.height)
    }

    private fun createView() = StartupAnimationImageView(RuntimeEnvironment.getApplication())

    private fun layout(view: View, width: Int, height: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
    }

    private fun assertBounds(
        view: StartupAnimationImageView,
        expected: RectF,
        source: RectF = RectF(0f, 0f, view.drawable.intrinsicWidth.toFloat(), view.drawable.intrinsicHeight.toFloat()),
    ) {
        view.imageMatrix.mapRect(source)
        assertEquals("left", expected.left, source.left, 0.01f)
        assertEquals("top", expected.top, source.top, 0.01f)
        assertEquals("right", expected.right, source.right, 0.01f)
        assertEquals("bottom", expected.bottom, source.bottom, 0.01f)
    }

    private class SizedDrawable(private val width: Int, private val height: Int) : Drawable() {
        override fun getIntrinsicWidth() = width
        override fun getIntrinsicHeight() = height
        override fun draw(canvas: Canvas) = Unit
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSPARENT
    }
}
