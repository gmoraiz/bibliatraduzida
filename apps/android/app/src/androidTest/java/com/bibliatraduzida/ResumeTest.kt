package com.bibliatraduzida

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ResumeTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)

    @Test
    fun newActivityRestoresPassageAndScrollWithinVerse() {
        fun verseTop() = compose.onNodeWithTag("verse-9", useUnmergedTree = true)
            .assertIsDisplayed().getUnclippedBoundsInRoot().top

        val before = ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForTag("chapter")
            compose.onNodeWithTag("open-books").performClick()
            compose.choose("book-list", "book-deuteronomio")
            compose.choose("chapter-grid", "chapter-3")
            compose.onNodeWithText("Capítulo 3").assertIsDisplayed()
            compose.onNodeWithTag("chapter").performScrollToIndex(8)
                .performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> scroll(0f, 45f) }
            verseTop()
        }

        // Um novo ViewModel precisa restaurar a posição apenas com os dados locais.
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForTag("chapter")
            compose.onNodeWithText("Deuteronômio 3").assertIsDisplayed()
            compose.onNodeWithTag("books-hint").assertDoesNotExist()
            assertEquals(before, verseTop())
        }
    }
}
