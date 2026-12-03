package me.weishu.kernelsu.ui.screen.flash

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashCompletionUiTest {
    private fun source(name: String): String =
        File("src/main/java/me/weishu/kernelsu/ui/screen/flash/$name.kt").readText()

    @Test
    fun completionStateStartsWithNoPendingAction() {
        val state = FlashUiState("done", false, FlashingStatus.SUCCESS, false, 0)
        assertFalse(state.actionInProgress)
        assertFalse(state.showRebootAction)
    }

    @Test
    fun closeActionDoesNotRunReboot() {
        var closeCalls = 0
        var rebootCalls = 0
        val actions = FlashScreenActions(
            onBack = {}, onSaveLog = {}, onReboot = { rebootCalls++ },
            onClose = { closeCalls++ }, onConfirmJailbreakWarning = {},
            onDismissJailbreakWarning = {},
        )
        actions.onClose()
        assertEquals(1, closeCalls)
        assertEquals(0, rebootCalls)
    }

    @Test
    fun bothThemesOfferCloseAfterSuccessfulNonRebootOperations() {
        for (theme in listOf("FlashMaterial", "FlashMiuix")) {
            val code = source(theme)
            assertTrue(theme, code.contains("if (state.flashingStatus == FlashingStatus.SUCCESS)"))
            assertTrue(theme, code.contains("if (isRebootAction) actions.onReboot() else actions.onClose()"))
            assertTrue(theme, code.contains("if (!state.actionInProgress)"))
            assertTrue(theme, code.contains("R.string.close"))
        }
    }

    @Test
    fun syncPreservesRetainedFlashExecutionAndCustomSurfaces() {
        val screen = source("FlashScreen")
        assertTrue(screen.contains("viewModel<FlashViewModel>()"))
        assertTrue(screen.contains("flashViewModel.start(flashIt"))
        assertTrue(screen.contains("actionInProgress = true"))
        assertTrue(screen.contains("onClose = dropUnlessResumed { if (!flashInProgress) navigator.pop() }"))
        assertTrue(source("FlashMiuix").contains("globalLiquidGlassSurface("))
        assertTrue(source("FlashMaterial").contains("passthrough.MaterialIcon as Icon"))
    }
}
