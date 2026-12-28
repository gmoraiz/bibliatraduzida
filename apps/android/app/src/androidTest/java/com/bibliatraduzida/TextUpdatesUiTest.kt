package com.bibliatraduzida

import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliatraduzida.reader.TextUpdates
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class TextUpdatesUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    private fun launch() = ActivityScenario.launch<MainActivity>(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/figueiredo/genesis/6/?v=13"),
            context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    private fun openPanel() {
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("text-updates").performScrollTo().performClick()
        compose.waitForTag("updates-close")
        compose.onNodeWithTag("updates-close").assertHeightIsAtLeast(48.dp).assertIsEnabled()
        compose.onNodeWithTag("updates-primary").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    }

    @Test
    fun closeAndBackKeepTheSelectedVerseInPlace() {
        launch().use {
            compose.waitForTag("number-13/1")
            val verse = compose.onNodeWithTag("number-13/1").assertIsSelected()
            val top = verse.getUnclippedBoundsInRoot().top
            openPanel()
            compose.capture("6-atualizacoes")
            compose.onNodeWithTag("updates-close").performClick()
            compose.onNodeWithTag("updates-primary").assertDoesNotExist()
            assertEquals(top, verse.assertIsSelected().getUnclippedBoundsInRoot().top)
            openPanel()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.onNodeWithTag("updates-close").assertDoesNotExist()
            assertEquals(top, verse.assertIsSelected().getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun offlineCheckKeepsTheLastSuccessfulCheckAndClearsTheWarningOnClose() {
        launch().use {
            compose.waitForTag("number-13/1")
            val initial = TextUpdates.progress.value
            val status = requireNotNull(initial.status)
            // Não interferir em uma atualização pendente nem iniciar uma transferência.
            assumeTrue(initial.action == null && status.pending == null && initial.error == null)
            openPanel()
            val check = compose.onNodeWithTag("updates-primary")
            check.assertIsEnabled().assertTextEquals(context.getString(R.string.text_check))
            // O Wi-Fi pode continuar ativo mesmo em modo avião.
            assumeTrue(Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1)
            assumeTrue(context.getSystemService(ConnectivityManager::class.java)?.activeNetwork == null)
            check.performClick()
            val message = context.getString(R.string.text_offline)
            compose.waitUntil(30_000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(message).assertIsDisplayed()
            check.assertIsEnabled()
            assertEquals(status, TextUpdates.progress.value.status)
            if (status.checked == 0L) {
                compose.onNodeWithText("Última verificação", substring = true).assertDoesNotExist()
            }
            compose.capture("6-atualizacoes-offline")
            compose.onNodeWithTag("updates-close").performClick()
            openPanel()
            compose.onNodeWithText(message).assertDoesNotExist()
            compose.onNodeWithText(context.getString(R.string.text_info)).assertIsDisplayed()
            compose.onNodeWithTag("updates-close").performClick()
            compose.onNodeWithTag("number-13/1").assertIsSelected().assertIsDisplayed()
        }
    }
}
