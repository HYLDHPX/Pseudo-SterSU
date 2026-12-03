package me.weishu.kernelsu.ui.util

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 34], manifest = Config.NONE, application = Application::class)
class HomeCardCornersPersistenceTest {
    @Test
    fun reopeningPreferencesKeepsEachCornerWithoutReplacingWallpaperOrNightSettings() {
        val context = RuntimeEnvironment.getApplication()
        sidebarWidgetPreferences(context).edit().clear().commit()
        val night = defaultSidebarHomeCardStyle(true).copy(corners = HomeCardCorners(8, 16, 24, 32))
        val photo = SidebarHomeCardStyle(imageUri = "content://photo/hero", tint = .5f,
            corners = HomeCardCorners(0, 4, 12, 64))
        val config = SidebarWidgetConfig(side = SidebarSide.Right, backgroundOpacity = .6f,
            homeCards = SidebarHomeCards().withStyle(SidebarHomeCardId.StatusHero, false, photo)
                .withStyle(SidebarHomeCardId.StatusHero, true, night))
        writeSidebarWidgetConfig(context, config)
        assertEquals(config, readSidebarWidgetConfig(context))

        val loaded = readSidebarWidgetConfig(context)
        val cleared = loaded.copy(homeCards = loaded.homeCards.withStyle(SidebarHomeCardId.StatusHero, false,
            loaded.homeCards.style(SidebarHomeCardId.StatusHero, false).copy(corners = null)))
        writeSidebarWidgetConfig(context, cleared)
        val restored = readSidebarWidgetConfig(context)
        assertEquals(cleared, restored)
        assertNull(restored.homeCards.style(SidebarHomeCardId.StatusHero, false).corners)
        assertEquals(photo.imageUri, restored.homeCards.style(SidebarHomeCardId.StatusHero, false).imageUri)
        assertEquals(night, restored.homeCards.style(SidebarHomeCardId.StatusHero, true))
    }
}
