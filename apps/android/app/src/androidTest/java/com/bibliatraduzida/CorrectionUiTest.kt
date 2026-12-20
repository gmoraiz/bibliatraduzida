package com.bibliatraduzida

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CorrectionUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose)

    private fun waitFor(text: String) {
        compose.waitUntil(15_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun key(code: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        compose.waitForIdle()
    }

    @Before
    fun originalEdition() {
        compose.waitForTag("chapter")
        compose.onNodeWithTag("open-editions").performClick()
        compose.onNodeWithTag("edition-figueiredo-original").performClick()
        waitFor("Pe. Figueiredo (original)")
    }

    private fun open(book: String, chapter: Int, newTestament: Boolean = false) {
        compose.onNodeWithTag("open-books").performClick()
        if (newTestament) compose.onNodeWithTag("testament-new").performClick()
        compose.choose("book-list", "book-$book")
        compose.choose("chapter-grid", "chapter-$chapter")
        waitFor("Capítulo $chapter")
    }

    @Test
    fun threeDirectCallsUseDifferentDetailsAndLeaveReadingInPlace() {
        open("romanos", 6, newTestament = true)
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        val verse = compose.onNodeWithTag("verse-1", useUnmergedTree = true)
        val position = verse.getUnclippedBoundsInRoot().top
        for ((i, marker) in listOf("[Que diremos p]", "[ceremos no]", "[que abunde]").withIndex()) {
            val actions = verse.fetchSemanticsNode().config[SemanticsActions.CustomActions]
            val action = actions.single { it.label == "Ver trecho danificado $marker" }
            compose.runOnIdle { assertTrue(action.action()) }
            compose.waitForTag("correction-detail")
            compose.onNodeWithText(marker).assertIsDisplayed()
            compose.onNodeWithText("Trecho da página 309 em torno de «${marker.drop(1).dropLast(1)}».").assertExists()
            compose.onNodeWithTag("show-photo").assertExists()
            compose.onNodeWithTag("photo").assertDoesNotExist()
            compose.capture("3-rm6-1${'a' + i}")
            key(KeyEvent.KEYCODE_BACK)
            compose.onNodeWithTag("noteBody").assertDoesNotExist()
            assertEquals(position, verse.getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun backAndEscapeReturnToNestedCallAtSameScrollPosition() {
        open("romanos", 6, newTestament = true)
        compose.onNodeWithTag("chapter").performScrollToIndex(14)
        compose.onNodeWithTag("verse-14", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("noteBody")
        val body = compose.onNodeWithTag("noteBody")
        fun offset() = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        body.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 48f) }
        val before = offset()
        assertTrue(before > 0f)
        compose.capture("3-rm6-14-nota")
        for (code in listOf(KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE)) {
            compose.onNodeWithTag("note-text", useUnmergedTree = true).performFirstLinkClick()
            compose.waitForTag("correction-detail")
            compose.onNodeWithText("[o]").assertIsDisplayed()
            if (code == KeyEvent.KEYCODE_BACK) compose.capture("3-rm6-14-detalhe")
            key(code)
            compose.onNodeWithTag("correction-detail").assertDoesNotExist()
            assertEquals(before, offset(), 1f)
        }
        key(KeyEvent.KEYCODE_BACK)
        body.assertDoesNotExist()
        compose.onNodeWithTag("verse-14", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun summaryCorrectionInBookIndexKeepsIndexOpen() {
        open("romanos", 6, newTestament = true)
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-book").performClick()
        compose.waitForTag("book-index")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("chapter-6"))
        compose.onNodeWithTag("summary-6", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("correction-detail")
        compose.onNodeWithText("[Por ser a graça mais abun]").assertIsDisplayed()
        compose.capture("3-rm6-sumario")
        key(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("book-index").assertIsDisplayed()
    }

    @Test
    fun repeatedGapsInOneNoteHaveDistinctAccessibleDestinations() {
        open("daniel", 13)
        compose.onNodeWithTag("chapter").performScrollToIndex(17)
        compose.onNodeWithTag("verse-17", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("noteBody")
        val note = compose.onNodeWithTag("note-text", useUnmergedTree = true)
        for ((i, anchor) in listOf("«mulheres» e «banho»", "Após «se lhes»").withIndex()) {
            val actions = note.fetchSemanticsNode().config[SemanticsActions.CustomActions]
            val action = actions.single { it.label == "Ver trecho danificado [trecho apagado], ocorrência ${i + 1} de 2" }
            compose.runOnIdle { assertTrue(action.action()) }
            compose.waitForTag("correction-detail")
            compose.onNodeWithText("Trecho apagado").assertIsDisplayed()
            compose.onNodeWithText(anchor, substring = true).assertIsDisplayed()
            compose.capture("3-dn13-17-${i + 1}")
            key(KeyEvent.KEYCODE_BACK)
            note.assertIsDisplayed()
        }
    }

    @Test
    fun marginalDateOpensDirectlyOrInsideThePrintedCall() {
        open("1-cronicas", 27)
        compose.onNodeWithTag("chapter").performScrollToIndex(24)
        val verse = compose.onNodeWithTag("verse-24", useUnmergedTree = true)
        compose.onNodeWithText("298[7]", substring = true, useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("correction-detail")
        compose.onNodeWithText("[7]").assertIsDisplayed()
        compose.capture("3-1cr27-24-direta")
        key(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        verse.performFirstLinkClick()
        compose.waitForTag("noteBody")
        compose.onNodeWithTag("note-text", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("correction-detail")
        compose.onNodeWithText("[7]").assertIsDisplayed()
        compose.capture("3-1cr27-24-detalhe")
        key(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithText("Nota editorial à data marginal").assertIsDisplayed()
        key(KeyEvent.KEYCODE_BACK)
        verse.assertIsDisplayed()
    }
}
