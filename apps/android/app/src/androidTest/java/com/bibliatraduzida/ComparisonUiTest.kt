package com.bibliatraduzida

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ComparisonUiTest {
    private val compose = createEmptyComposeRule()
    @get:Rule val reader = isolatedReader(compose)

    private fun launch(path: String, edition: String = "figueiredo") = ActivityScenario.launch<MainActivity>(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://bibliatraduzida.com/$edition/$path"),
            InstrumentationRegistry.getInstrumentation().targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    private fun tap(tag: String) {
        compose.waitForTag(tag)
        compose.onNodeWithTag(tag).performClick()
    }

    // Uma linha pode ser mais alta que a tela. Rolar até a célula da edição pedida.
    private fun cell(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
        .performScrollTo().assertIsDisplayed()

    @Test
    fun menuSelectsOneThenAllAndBackToOneWithoutLosingTheVerse() {
        launch("genesis/1/").use {
            compose.waitForTag("chapter")
            compose.onNodeWithTag("compare-count").assertDoesNotExist()
            tap("open-menu")
            compose.capture("4-menu")
            tap("compare")
            compose.waitForTag("compare-all")
            compose.onNodeWithTag("compare-all").assertIsOff()
            tap("compare-vulgata")
            compose.onNodeWithTag("compare-vulgata").assertIsOn()
            assertEquals(ToggleableState.Indeterminate,
                compose.onNodeWithTag("compare-all").fetchSemanticsNode().config[SemanticsProperties.ToggleableState])
            compose.capture("4-selecao-parcial")
            tap("compare-done")
            compose.waitForTag("compare-count")
            compose.onNodeWithTag("compare-count").assertTextEquals("+1")
            compose.waitForTag("chapter")
            compose.capture("4-duas")
            compose.onNodeWithTag("chapter").performScrollToIndex(13)
            compose.waitForTag("comparison-13/1")
            cell("verse-13").performTouchInput { click(Offset(width * .2f, height * .25f)) }
            compose.onNodeWithTag("number-13/1").assertIsSelected()
            compose.onNodeWithTag("vulgata-number-13/1").assertIsSelected()
            compose.onNodeWithTag("share-sheet").assertDoesNotExist()

            tap("compare-count")
            tap("compare-all")
            compose.onNodeWithTag("compare-all").assertIsOn()
            compose.onNodeWithTag("compare-figueiredo-original").assertIsOn()
            compose.onNodeWithTag("compare-douay-rheims").assertIsOn()
            compose.capture("4-selecao-todas")
            tap("compare-done")
            compose.waitForTag("comparison-13/1")
            compose.onNodeWithTag("compare-count").assertTextEquals("+3")
            compose.onNodeWithTag("douay-rheims-number-13/1").assertIsSelected()
            compose.capture("4-quatro")

            tap("compare-count")
            tap("compare-figueiredo-original")
            tap("compare-douay-rheims")
            tap("compare-done")
            compose.waitForTag("comparison-13/1")
            compose.onNodeWithTag("vulgata-number-13/1").assertExists()
            compose.onNodeWithTag("douay-rheims-number-13/1").assertDoesNotExist()
            tap("compare-count")
            compose.waitForTag("compare-all")
            compose.onNodeWithTag("compare-stop").performScrollTo().performClick()
            compose.waitForTag("number-13/1")
            compose.onNodeWithTag("compare-count").assertDoesNotExist()
            compose.onNodeWithTag("comparison-13/1").assertDoesNotExist()
            compose.capture("4-individual")
        }
    }

    @Test
    fun originalFootnoteReturnsToItsOwnCell() {
        launch("genesis/1/?compare=figueiredo-original&v=1").use {
            compose.waitForTag("comparison-1/1")
            val original = cell("figueiredo-original-verse-1")
            val top = original.getUnclippedBoundsInRoot().top
            compose.capture("4-genesis-original")
            original.performFirstLinkClick()
            compose.waitForTag("noteBody")
            compose.onNodeWithText("(a) No princípio.").assertIsDisplayed()
            compose.capture("4-nota-original")
            compose.onNodeWithContentDescription("Fechar nota").performClick()
            compose.onNodeWithTag("noteBody").assertDoesNotExist()
            assertEquals(top, original.assertIsDisplayed().getUnclippedBoundsInRoot().top)
        }
    }

    @Test
    fun comparedPsalmSharesLatinTextWithTheOriginalComparisonLink() {
        launch("salmos/9/?compare=all&v=22").use {
            compose.waitForTag("comparison-22/1")
            compose.onNodeWithTag("number-22/1").assertIsSelected()
            compose.onNodeWithText("Salmo 10", substring = true).assertIsDisplayed()
            compose.capture("4-salmo9")
            cell("vulgata-number-22/1").assertIsSelected().performClick()
            compose.waitForTag("share-sheet")
            compose.onNodeWithTag("share-reference", useUnmergedTree = true).assertTextEquals("Liber Psalmorum 9, 22")
            compose.onNode(hasText("Ut quid, Domine", substring = true) and hasAnyAncestor(hasTestTag("share-sheet")))
                .assertIsDisplayed()
            compose.capture("4-vulgata-citacao")
            tap("share-link")
            compose.onNodeWithTag("share-url").assertTextEquals(
                "https://bibliatraduzida.com/figueiredo/salmos/9/?compare=figueiredo-original%2Cvulgata%2Cdouay-rheims&v=22",
            )
            compose.capture("4-vulgata-link")
            tap("share-close")
            compose.waitForTag("comparison-22/1")
        }
    }

    @Test
    fun changingTheMainEditionKeepsTheOtherSelectionsAcrossChapters() {
        launch("genesis/1/?compare=all&v=13").use {
            compose.waitForTag("comparison-13/1")
            tap("open-editions")
            tap("edition-vulgata")
            compose.waitForTag("comparison-13/1")
            compose.onNodeWithTag("verse-13", useUnmergedTree = true)
                .assertTextEquals("Et factum est vespere et mane, dies tertius.")
            tap("compare-count")
            compose.waitForTag("compare-figueiredo")
            compose.onNodeWithTag("compare-figueiredo").assertIsOff()
            compose.onNodeWithTag("compare-figueiredo-original").assertIsOn()
            compose.onNodeWithTag("compare-douay-rheims").assertIsOn()
            tap("compare-done")
            tap("open-chapters")
            tap("chapter-2")
            compose.waitForTag("chapter")
            compose.onNodeWithTag("chapter").performScrollToIndex(1)
            compose.waitForTag("comparison-1/1")
            compose.onNodeWithTag("verse-1", useUnmergedTree = true)
                .assertTextEquals("Igitur perfecti sunt cæli et terra, et omnis ornatus eorum.")
            compose.onNodeWithTag("figueiredo-original-number-1/1").assertExists()
            compose.onNodeWithTag("douay-rheims-number-1/1").assertExists()
            compose.capture("4-mudanca-capitulo")
        }
    }

    @Test
    fun secondaryCallsAndSelectionRemainInTheChosenEdition() {
        launch("1-samuel/13/?compare=figueiredo-original&v=1").use { scenario ->
            compose.waitForTag("comparison-1/1")
            val original = cell("figueiredo-original-verse-1")
            for ((sign, title) in listOf(
                "(a)" to "(a) Era Saul filho d’hum anno, &c.",
                "(b)" to "(b) E reinou dous annos sobre Israel.",
            )) {
                val layouts = mutableListOf<TextLayoutResult>()
                original.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                val index = layout.layoutInput.text.text.indexOf(sign)
                original.performTouchInput { click(layout.getBoundingBox(index + 1).center) }
                compose.waitForTag("noteBody")
                compose.onNodeWithText(title).assertIsDisplayed()
                compose.capture("4-samuel-${sign[1]}")
                if (sign == "(b)") {
                    scenario.recreate()
                    compose.waitForTag("noteBody")
                    compose.onNodeWithText(title).assertIsDisplayed()
                }
                compose.onNodeWithContentDescription("Fechar nota").performClick()
                compose.onNodeWithTag("noteBody").assertDoesNotExist()
                compose.onNodeWithTag("number-1/1").assertIsSelected()
            }
            val layouts = mutableListOf<TextLayoutResult>()
            original.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            val word = layout.layoutInput.text.text.indexOf("Saul")
            original.performTouchInput { longClick(layout.getBoundingBox(word + 1).center) }
            compose.capture("4-samuel-selecao")
            assertTrue(SemanticsProperties.TextSelectionRange in original.fetchSemanticsNode().config)
            assertFalse(SemanticsProperties.TextSelectionRange in
                compose.onNodeWithTag("verse-1", true).fetchSemanticsNode().config)
        }
    }

    @Test
    fun editionIndexAndPageTurnPreserveThePair() {
        launch("").use {
            compose.waitForTag("edition-list")
            tap("start-comparison")
            compose.waitForTag("comparison-1/1")
            compose.onNodeWithTag("figueiredo-original-verse-1", true).assertIsDisplayed()
            compose.onNodeWithTag("chapter").performTouchInput {
                swipe(Offset(width * .8f, height * .51f), Offset(width * .18f, height * .51f), 440)
            }
            compose.waitForTag("comparison-1/1")
            compose.onNodeWithText("Capítulo 2").assertIsDisplayed()
            compose.onNodeWithTag("figueiredo-original-number-1/1").assertExists()
            tap("open-editions")
            tap("picker-compare")
            compose.onNodeWithTag("compare-figueiredo-original").assertIsOn()
            tap("compare-figueiredo-original")
            tap("compare-done")
            compose.waitForTag("chapter")
            compose.onNodeWithTag("compare-count").assertDoesNotExist()
        }
    }

    @Test
    fun removingOnlyEditionWithTheMarkedVerseKeepsTheNextVerseVisible() {
        launch("deuteronomio/21/?compare=figueiredo&v=20", "figueiredo-original").use {
            compose.waitForTag("comparison-20/1")
            compose.onNodeWithTag("figueiredo-number-20/1").assertIsSelected()
            tap("compare-count")
            compose.onNodeWithTag("compare-stop").performScrollTo().performClick()
            compose.waitForTag("number-21/1")
            compose.onNodeWithTag("number-1/1").assertDoesNotExist()
            compose.onNodeWithTag("compare-count").assertDoesNotExist()
            compose.capture("4-lacuna-retorno")
        }
    }
}
