package com.bibliatraduzida

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.bibliatraduzida.reader.textIntent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReadingLinkUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun view(path: String) = Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/$path"),
        instrumentation.targetContext, MainActivity::class.java)

    private fun launch(path: String) = ActivityScenario.launch<MainActivity>(
        view(path).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    private fun ActivityScenario<MainActivity>.open(path: String) {
        onActivity { it.startActivity(view(path)) }
        instrumentation.waitForIdleSync()
    }

    @Test
    fun linksSelectWithoutSharingEvenWithSameChapterOrAnOpenSheet() {
        val chooser = instrumentation.addMonitor(IntentFilter(Intent.ACTION_CHOOSER),
            Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true)
        try {
            launch("figueiredo/salmos/9/?compare=all&v=22").use { scenario ->
                compose.waitForTag("number-22/1")
                compose.onNodeWithTag("number-22/1").assertIsSelected().assertHasClickAction()
                compose.onNodeWithText("Salmo 10", substring = true).assertIsDisplayed()
                compose.capture("3-salmo9")
                scenario.open("figueiredo/salmos/9/?v=1")
                compose.waitForTag("number-1/1")
                compose.onNodeWithTag("number-1/1").assertIsSelected()
                compose.onNodeWithTag("verse-1", useUnmergedTree = true).performFirstLinkClick()
                compose.waitForTag("noteBody")
                scenario.open("figueiredo-original/genesis/13/?v=5")
                compose.waitForTag("number-5/1")
                compose.onNodeWithTag("noteBody").assertDoesNotExist()
                compose.onNodeWithTag("number-5/1").assertIsSelected()
                compose.capture("3-genesis13")
                assertEquals(0, chooser.hits)
                compose.onNodeWithTag("number-6/1").performClick()
                compose.waitForTag("share-sheet")
                assertEquals(0, chooser.hits)
                compose.onNodeWithTag("share-send").performClick()
                compose.waitForIdle()
                assertEquals(1, chooser.hits)
                compose.onNodeWithTag("share-close").performClick()
                compose.onNode(isSelected()).assertDoesNotExist()
                scenario.open("figueiredo-original/genesis/")
                compose.waitForTag("book-index")
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                compose.waitForTag("number-6/1")
                compose.onNode(isSelected()).assertDoesNotExist()
                compose.onNodeWithTag("chapter").performTouchInput {
                    // A borda da tela pertence ao gesto Voltar do sistema.
                    swipe(Offset(width * .82f, height * .52f), Offset(width * .18f, height * .52f), 420)
                }
                compose.waitForTag("number-1/1")
                compose.onNodeWithText("Capítulo 14").assertIsDisplayed()
                compose.onNode(isSelected()).assertDoesNotExist()
            }
        } finally {
            instrumentation.removeMonitor(chooser)
        }
    }

    @Test
    fun rotationDoesNotReplayTheInitialLink() {
        launch("figueiredo/salmos/118/?v=100").use { scenario ->
            compose.waitForTag("number-100/1")
            compose.onNodeWithTag("number-100/1").assertIsSelected()
            compose.onNodeWithTag("chapter").performScrollToIndex(122)
            val before = compose.onNodeWithTag("verse-123").getUnclippedBoundsInRoot().top
            scenario.recreate()
            compose.waitForTag("verse-123")
            assertEquals(before, compose.onNodeWithTag("verse-123").getUnclippedBoundsInRoot().top)
            compose.onNodeWithTag("chapter").performScrollToIndex(100)
            compose.onNodeWithTag("number-100/1").assertIsSelected()
        }
    }

    @Test
    fun indexLinksKeepTheLastReadingAndGapsNeverSelectTheirNeighbor() {
        launch("figueiredo-original/deuteronomio/21/?v=20").use { scenario ->
            compose.waitForTag("chapter")
            compose.onNodeWithText("Capítulo 21").assertIsDisplayed()
            compose.onNode(isSelected()).assertDoesNotExist()
            scenario.open("figueiredo-original/deuteronomio/21/?v=21")
            compose.waitForTag("number-21/1")
            compose.onNodeWithTag("number-21/1").assertIsSelected()
            compose.capture("3-dt21")
            scenario.open("figueiredo/salmos/999/")
            compose.waitForTag("book-index")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitForTag("number-21/1")
            scenario.open("vulgata/")
            compose.waitForTag("edition-list")
            scenario.open("")
            compose.waitForTag("number-21/1")
        }
    }

    @Test
    fun sendIsPlainTextWithPublicLink() {
        val message = "1 Texto\n2 Mais texto\n\nGênesis 1, 1–2\nPe. Figueiredo (1950)\n\n" +
            "https://bibliatraduzida.com/figueiredo/genesis/1/?v=1"
        val send = textIntent("Pe. Figueiredo (1950)", message)
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("Pe. Figueiredo (1950)", send.getStringExtra(Intent.EXTRA_TITLE))
        assertEquals(message, send.getStringExtra(Intent.EXTRA_TEXT))
    }
}
