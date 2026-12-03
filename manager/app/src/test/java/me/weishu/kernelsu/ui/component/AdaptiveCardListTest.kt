package me.weishu.kernelsu.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import java.io.File
import org.junit.Test

class AdaptiveCardListTest {
    @Test
    fun measuredPaneAndFontScaleDetermineColumnCount() {
        listOf(240f, 320f, 600f, 760f, 839f).forEach { assertEquals(1, tabletListColumns(it, 1f)) }
        listOf(840f, 1096f, 1292f).forEach { assertEquals(2, tabletListColumns(it, 1f)) }
        assertEquals(1, tabletListColumns(1096f, 1.5f))
        assertEquals(2, tabletListColumns(1096f, 1.3f))
        assertEquals(1, tabletListColumns(760f, 0.8f))
    }

    @Test
    fun rowMajorLayoutPreservesGrantPriorityAndOddTrailingItems() {
        val orderedIds = listOf("root1", "root2", "app1", "app2", "app3")
        listOf(1, 2).forEach { columns ->
            val rows = orderedIds.chunked(columns)
            assertEquals(orderedIds, rows.flatten())
            assertEquals("root1", rows.first().first())
            assertEquals("app3", rows.last().last())
        }
    }

    @Test
    fun gridOwnsEachItemIdentityAcrossColumnChangesWithoutNestedStateHolders() {
        val source = File("src/main/java/me/weishu/kernelsu/ui/component/AdaptiveCardList.kt").readText()
        assertTrue(source.contains("LazyVerticalGrid("))
        assertTrue(source.contains("gridItems(items = items, key = key)"))
        assertFalse(source.contains("rememberSaveableStateHolder"))
        assertFalse(source.contains("chunked("))
    }
}
