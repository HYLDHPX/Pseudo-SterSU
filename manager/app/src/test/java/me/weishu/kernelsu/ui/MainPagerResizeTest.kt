package me.weishu.kernelsu.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import me.weishu.kernelsu.ui.component.bottombar.MainDestination
import me.weishu.kernelsu.ui.component.bottombar.MainPagerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MainPagerResizeTest {
    @Test
    fun narrowingTheContentPaneClearsTheOldOffsetWithoutLeavingModules() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2, offset = 0.3f)
            state.onViewportWidthChanged(1200)
            state.onViewportWidthChanged(650)

            assertAligned(state, MainDestination.Module, 2)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun wideningTheContentPaneClearsANegativeOffset() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 1, offset = -0.25f)
            state.onViewportWidthChanged(650)
            state.onViewportWidthChanged(1200)

            assertAligned(state, MainDestination.SuperUser, 1)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun firstMeasurementDoesNotResetRestoredPositionOrInterruptNavigation() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2, offset = 0.3f)
            state.animateToPage(3)
            val navigation = scope.coroutineContext.job.children.single()
            state.onViewportWidthChanged(650)

            assertEquals(0.3f, state.pagerState.currentPageOffsetFraction, 0f)
            assertEquals(3, state.selectedPage)
            assertTrue(navigation.isActive)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun sameWidthAndTransientZeroMeasurementsDoNotRestartNavigation() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope)
            state.onViewportWidthChanged(650)
            state.animateToPage(2)
            val navigation = scope.coroutineContext.job.children.single()

            listOf(650, 0, -1, 650).forEach(state::onViewportWidthChanged)

            assertSame(navigation, scope.coroutineContext.job.children.single())
            assertTrue(navigation.isActive)
            assertTrue(state.isNavigating)
            assertEquals(2, state.selectedPage)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun zeroBeforeTheFirstMeasurementDoesNotTriggerAlignment() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2, offset = 0.3f)
            state.onViewportWidthChanged(0)
            state.onViewportWidthChanged(650)

            assertEquals(0.3f, state.pagerState.currentPageOffsetFraction, 0f)
            state.onViewportWidthChanged(900)
            assertAligned(state, MainDestination.Module, 2)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun heightOnlyRemeasureDoesNotDiscardASwipeOffset() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2, offset = 0.3f)
            state.onViewportWidthChanged(650)
            state.onViewportWidthChanged(650)

            assertEquals(0.3f, state.pagerState.currentPageOffsetFraction, 0f)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun resizeCancelsAnOlderNavigationAndPreservesTheChosenDestination() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope)
            state.onViewportWidthChanged(650)
            state.animateToPage(2)
            val navigation = scope.coroutineContext.job.children.single()

            state.onViewportWidthChanged(900)
            yield()

            assertTrue(navigation.isCancelled)
            assertFalse(state.isNavigating)
            assertAligned(state, MainDestination.Module, 2)
            assertEquals(MainDestination.Module, state.syncSettledPage())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun resizeDuringKpmInsertionKeepsModulesRatherThanItsOldPageIndex() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2)
            state.onViewportWidthChanged(650)
            state.updateKpmAvailability(true)
            val reconfiguration = scope.coroutineContext.job.children.single()

            state.onViewportWidthChanged(900)
            yield()

            assertTrue(reconfiguration.isCancelled)
            assertAligned(state, MainDestination.Module, 3)
            assertEquals(MainDestination.Module, state.syncSettledPage())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun anOldSettledCallbackCannotUndoTheDestinationAfterResize() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope)
            state.onViewportWidthChanged(650)
            state.animateToPage(2)
            state.onViewportWidthChanged(900)

            assertEquals(MainDestination.Module, state.syncSettledPage(0))
            assertAligned(state, MainDestination.Module, 2)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun resizeDuringStealthModeChangeUsesTheRemainingHomeDestination() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 3)
            state.onViewportWidthChanged(900)
            state.updateStealthMode(true)

            state.onViewportWidthChanged(650)
            yield()

            assertAligned(state, MainDestination.Home, 0)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun resizeDuringKpmRemovalKeepsSettingsAtItsNewIndex() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope)
            state.updateKpmAvailability(true)
            state.animateTo(MainDestination.Settings)
            state.onViewportWidthChanged(900)
            state.onViewportWidthChanged(650)
            assertAligned(state, MainDestination.Settings, 4)

            state.updateKpmAvailability(false)
            state.onViewportWidthChanged(900)
            yield()

            assertAligned(state, MainDestination.Settings, 3)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repeatedWindowResizesStayAlignedToTheSameDestination() = runBlocking {
        val scope = testScope()
        try {
            val state = createState(scope, page = 2, offset = 0.3f)
            listOf(1200, 650, 720, 0, 680, 1200, 650).forEach(state::onViewportWidthChanged)

            assertAligned(state, MainDestination.Module, 2)
        } finally {
            scope.cancel()
        }
    }

    private fun CoroutineScope.testScope() =
        CoroutineScope(coroutineContext + SupervisorJob(coroutineContext.job))

    private fun createState(scope: CoroutineScope, page: Int = 0, offset: Float = 0f): MainPagerState {
        val count = mutableIntStateOf(4)
        val pager = object : PagerState(currentPage = page, currentPageOffsetFraction = offset) {
            override val pageCount: Int get() = count.intValue
        }
        return MainPagerState(pager, scope, count).also { it.updateFeatureAvailability(true) }
    }

    private fun assertAligned(state: MainPagerState, destination: MainDestination, page: Int) {
        assertEquals(destination, state.destinationForPage())
        assertEquals(page, state.selectedPage)
        assertEquals(page, state.pagerState.currentPage)
        assertEquals(0f, state.pagerState.currentPageOffsetFraction, 0f)
    }
}
