package com.bibliatraduzida

import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.swipe
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose)

    private fun capture(name: String) = compose.capture(name)

    private fun waitFor(text: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performClick()
    }

    private fun choose(grid: String, tag: String) = compose.choose(grid, tag)

    private fun swipe(start: Float, end: Float, endY: Float = .52f) {
        compose.onNodeWithTag("chapter").performTouchInput {
            swipe(Offset(width * start, height * .52f), Offset(width * end, height * endY), 420)
        }
    }

    @Before
    fun open() {
        waitFor("Capítulo 1")
    }

    @Test
    fun gesturesRespectThresholdsAndDoNotWrap() {
        swipe(.2f, .8f)
        swipe(.6f, .5f)
        swipe(.98f, .15f)
        swipe(.75f, .4f, .85f)
        waitFor("Capítulo 1")
        swipe(.83f, .18f)
        waitFor("Capítulo 2")
        capture("22-virada")
        swipe(.16f, .85f)
        waitFor("Capítulo 1")
    }

    @Test
    fun deliberateReversalCancelsAndShortFlingAdvances() {
        val chapter = compose.onNodeWithTag("chapter")
        chapter.performTouchInput {
            down(Offset(width * .84f, height * .52f))
            moveTo(Offset(width * .14f, height * .52f), delayMillis = 150)
            moveTo(Offset(width * .48f, height * .52f), delayMillis = 140)
            advanceEventTime(120)
            up()
        }
        waitFor("Capítulo 1")
        chapter.performTouchInput {
            swipe(Offset(width * .83f, height * .52f), Offset(width * .58f, height * .52f), 95)
        }
        waitFor("Capítulo 2")
    }

    @Test
    fun selectingTextAndUsingTwoFingersDoNotTurnPages() {
        compose.onNodeWithTag("verse-1", useUnmergedTree = true).performTouchInput {
            longClick(Offset(width * .4f, height * .25f))
        }
        swipe(.85f, .15f)
        waitFor("Capítulo 1")
        compose.onNodeWithTag("chapter").performTouchInput {
            down(0, Offset(width * .8f, height * .52f))
            down(1, Offset(width * .7f, height * .56f))
            moveTo(0, Offset(width * .25f, height * .52f))
            up(1)
            up(0)
        }
        waitFor("Capítulo 1")
        swipe(.85f, .15f)
        waitFor("Capítulo 2")
    }

    @Test
    fun editionSwitchKeepsFirstVisibleVerse() {
        compose.onNodeWithTag("chapter").performScrollToIndex(12)
        compose.onNodeWithTag("verse-12", useUnmergedTree = true).assertIsDisplayed()
        capture("verso-1950")
        tap("open-editions")
        tap("edition-vulgata")
        waitFor("Vulgata Clementina")
        compose.onNodeWithTag("verse-12", useUnmergedTree = true).assertIsDisplayed()
        capture("verso-vulgata")
    }

    @Test
    fun longNoteLabelsRemainReadableAndNotesBlockPageTurns() {
        tap("open-books")
        tap("testament-new")
        choose("book-list", "book-apocalipse")
        choose("chapter-grid", "chapter-4")
        waitFor("Capítulo 4")
        compose.onNodeWithTag("chapter").performScrollToIndex(3)
        compose.onNodeWithTag("verse-3", useUnmergedTree = true).performFirstLinkClick()
        compose.onNodeWithText("(3) E AQUELE", substring = true).assertIsDisplayed()
        capture("nota-apocalipse")
        compose.onNodeWithTag("noteBody").performTouchInput {
            swipe(Offset(width * .85f, height * .5f), Offset(width * .15f, height * .5f), 420)
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("verse-3", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("chapter").performScrollToIndex(0)
        waitFor("Capítulo 4")
    }

    @Test
    fun lastChapterHasNoNextPage() {
        tap("open-books")
        tap("testament-new")
        choose("book-list", "book-apocalipse")
        choose("chapter-grid", "chapter-22")
        waitFor("Capítulo 22")
        swipe(.85f, .15f)
        waitFor("Capítulo 22")
        compose.onNodeWithTag("chapter").performScrollToNode(hasTestTag("previous"))
        compose.onNodeWithTag("next").assertDoesNotExist()
        capture("fim")
        tap("to-top")
        waitFor("Capítulo 22")
    }

    @Test
    fun chapterGridAndFooterCrossBookBoundary() {
        tap("open-chapters")
        compose.onNodeWithTag("chapter-1").assertIsSelected()
        capture("grade")
        choose("chapter-grid", "chapter-50")
        waitFor("Capítulo 50")
        capture("genesis-50")
        compose.onNodeWithTag("chapter").performScrollToNode(hasTestTag("next"))
        capture("rodape-genesis")
        tap("next")
        waitFor("ÊXODO")
        waitFor("Capítulo 1")
        capture("exodo-1")
        swipe(.15f, .8f)
        waitFor("GÊNESIS")
        waitFor("Capítulo 50")
    }

    @Test
    fun psalmsOpenAtCurrentNumberAndBackReturnsToBooks() {
        tap("open-books")
        capture("livros")
        choose("book-list", "book-salmos")
        compose.onNodeWithTag("chapter-grid").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("book-list").assertIsDisplayed()
        choose("book-list", "book-salmos")
        choose("chapter-grid", "chapter-118")
        waitFor("Salmo 118")
        capture("salmo-118")
        tap("open-chapters")
        compose.onNodeWithTag("chapter-118").assertIsSelected().assertIsDisplayed()
        capture("grade-salmos")
        choose("chapter-grid", "picker-books")
        tap("testament-new")
        choose("book-list", "book-judas")
        waitFor("Capítulo 1")
        waitFor("EPÍSTOLA DE S. JUDAS APÓSTOLO")
        capture("judas")
    }

    @Test
    fun editionSwitchPreservesChapter() {
        tap("open-editions")
        compose.onNodeWithTag("edition-figueiredo").assertIsSelected()
        capture("edicoes")
        tap("picker-close")
        tap("open-chapters")
        tap("chapter-2")
        waitFor("Capítulo 2")
        for ((id, name) in listOf(
            "figueiredo-original" to "Pe. Figueiredo (original)",
            "vulgata" to "Vulgata Clementina",
            "douay-rheims" to "Douay-Rheims, Challoner",
            "figueiredo" to "Pe. Figueiredo (1950)",
        )) {
            tap("open-editions")
            tap("edition-$id")
            waitFor(name)
            waitFor("Capítulo 2")
            capture(id)
        }
    }
}
