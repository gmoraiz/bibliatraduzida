package com.bibliatraduzida

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontStyle
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class IndexUiTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = isolatedReader(compose)

    @Before
    fun open() {
        compose.waitForTag("chapter")
        compose.onNodeWithText("GÊNESIS").assertIsDisplayed()
        compose.onNodeWithText("Capítulo 1").assertIsDisplayed()
        compose.onNodeWithText("Pe. Figueiredo (1950)").assertIsDisplayed()
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performClick()
    }

    private fun back() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    private fun menu(action: String) {
        tap("open-menu")
        tap(action)
    }

    private fun openCurrentEdition() {
        menu("go-edition")
        compose.waitForTag("edition-list")
    }

    private fun openEdition(id: String, captureCards: Boolean = false) {
        menu("go-editions")
        compose.waitForTag("card-figueiredo")
        if (captureCards) compose.capture("22-cartoes")
        tap("card-$id")
        compose.waitForTag("edition-list")
    }

    private fun openBook(id: String) {
        compose.choose("edition-list", "edition-book-$id")
        compose.waitForTag("book-index")
    }

    @Test
    fun editionTestamentSurvivesRecreationAndReturnFromBook() {
        openCurrentEdition()
        compose.onNodeWithTag("testament-old").assertIsSelected()
        compose.capture("22-edicao-at")
        compose.choose("edition-list", "testament-new")
        compose.capture("22-edicao-nt")
        compose.activityRule.scenario.recreate()
        compose.waitForTag("edition-list")
        compose.onNodeWithTag("testament-new").assertIsSelected()
        openBook("judas")
        back()
        compose.waitForTag("edition-book-judas")
        compose.onNodeWithTag("testament-new").assertIsSelected()
        compose.choose("edition-list", "testament-old")
        compose.onNodeWithTag("edition-book-genesis").assertIsDisplayed()
    }

    @Test
    fun eachEditionOpensGenesisAndReturnsToItsIndex() {
        for ((id, name) in listOf(
            "figueiredo" to "Pe. Figueiredo (1950)",
            "figueiredo-original" to "Pe. Figueiredo (original)",
            "vulgata" to "Vulgata Clementina",
            "douay-rheims" to "Douay-Rheims, Challoner",
        )) {
            openEdition(id, captureCards = id == "figueiredo")
            compose.capture("22-edicao-$id")
            compose.choose("edition-list", "start-reading")
            compose.waitForTag("chapter")
            compose.onNodeWithText(name).assertIsDisplayed()
            compose.onNodeWithText("Capítulo 1").assertIsDisplayed()
            back()
            compose.waitForTag("edition-list")
            tap("index-reader")
            compose.waitForTag("chapter")
            compose.onNodeWithText(name).assertIsDisplayed()
        }
    }

    @Test
    fun menuShortcutsReachSourceAndSingleChapterIndex() {
        openCurrentEdition()
        compose.onNodeWithTag("edition-list").performScrollToNode(hasTestTag("source"))
        compose.onNodeWithText("Coleção de 1950 na Alexandria Católica").assertIsDisplayed()
        compose.capture("22-fonte")
        compose.choose("edition-list", "testament-new")
        openBook("judas")
        compose.onNodeWithTag("numbers").assertDoesNotExist()
        compose.onNodeWithText("Ler capítulo único").assertIsDisplayed()
        compose.capture("22-judas")
        tap("chapter-1")
        compose.waitForTag("chapter")
        compose.onNodeWithText("EPÍSTOLA DE S. JUDAS APÓSTOLO").assertIsDisplayed()
        back()
        compose.waitForTag("book-index")
        back()
        compose.waitForTag("edition-list")
        back()
        compose.waitForTag("chapter")
        compose.onNodeWithText("EPÍSTOLA DE S. JUDAS APÓSTOLO").assertIsDisplayed()
        openCurrentEdition()
        compose.onNodeWithTag("testament-new").assertIsSelected()
        menu("go-reader")
        compose.waitForTag("chapter")
        compose.onNodeWithText("EPÍSTOLA DE S. JUDAS APÓSTOLO").assertIsDisplayed()
    }

    @Test
    fun menuThemeFollowsNavigationIntoAnotherEdition() {
        val light = compose.onNodeWithContentDescription("Ativar tema claro")
        val dark = compose.onNodeWithContentDescription("Ativar tema escuro")
        tap("open-menu")
        compose.capture("22-menu")
        val wasDark = light.isDisplayed()
        if (wasDark) back() else dark.performClick()
        compose.capture("22-escuro-leitor")
        compose.onNodeWithTag("verse-1", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("noteBody")
        compose.capture("22-escuro-nota")
        back()
        tap("open-chapters")
        compose.waitForTag("chapter-grid")
        compose.capture("22-escuro-grade")
        back()
        openEdition("figueiredo-original")
        compose.capture("22-edicao-escuro")
        openBook("genesis")
        compose.onNodeWithText("Criação do Ceo", substring = true).assertIsDisplayed()
        compose.capture("22-sumarios-escuro")
        tap("open-menu")
        light.assertIsDisplayed()
        if (wasDark) back() else light.performClick()
    }

    @Test
    fun introductionAndNumberGridSurviveReadingAndRecreation() {
        menu("go-book")
        compose.waitForTag("book-index")
        compose.capture("22-sumarios")
        compose.choose("book-index", "introduction")
        compose.waitForTag("intro-text-0")
        val paragraph = compose.onNodeWithTag("intro-text-1", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().config[SemanticsProperties.Text].single()
        assertTrue(paragraph.spanStyles.any {
            it.item.fontStyle == FontStyle.Italic && "Berechith" in paragraph.text.substring(it.start, it.end)
        })
        compose.capture("22-introducao")
        compose.choose("book-index", "intro-jump")
        compose.choose("book-index", "numbers")
        compose.onNodeWithTag("summary-1", useUnmergedTree = true).assertDoesNotExist()
        compose.capture("22-numeros")
        compose.activityRule.scenario.recreate()
        compose.waitForTag("book-index")
        compose.onNodeWithTag("numbers").assertIsSelected()
        compose.choose("book-index", "chapter-21")
        compose.waitForTag("chapter")
        compose.onNodeWithText("Capítulo 21").assertIsDisplayed()
        back()
        compose.waitForTag("book-index")
        compose.onNodeWithTag("chapter-21").assertIsDisplayed()
        compose.choose("book-index", "summaries")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("intro-text-0"))
        compose.onNodeWithTag("intro-text-0").assertIsDisplayed()
        back()
        compose.waitForTag("chapter")
        compose.onNodeWithText("Capítulo 21").assertIsDisplayed()
    }

    @Test
    fun summaryNotesUseTheirOwnChapterAndSection() {
        openCurrentEdition()
        openBook("levitico")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("chapter-4"))
        val fourth = compose.onNodeWithTag("summary-4", useUnmergedTree = true)
        val position = fourth.performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot().top
        fourth.assertTextContains("(1)", substring = true).performFirstLinkClick()
        compose.onNodeWithText("SACRIFÍCIO PELOS PECADOS").assertIsDisplayed()
        compose.capture("22-nota-levitico")
        back()
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        assertEquals(position, fourth.getUnclippedBoundsInRoot().top)
        back()
        compose.waitForTag("edition-list")
        openBook("salmos")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("chapter-9"))
        val section = compose.onNodeWithTag("section-9", useUnmergedTree = true)
        section.performScrollTo().assertTextContains("Segundo os hebreus", substring = true)
        // O capítulo seguinte também anuncia "Salmo 10". Conferir a seção impressa dentro do Salmo 9.
        compose.onNode(hasText("Salmo 10") and hasAnyAncestor(hasTestTag("chapter-9")),
            useUnmergedTree = true).assertIsDisplayed()
        compose.capture("22-salmo-9")
        section.performFirstLinkClick()
        compose.onNodeWithText("(1) SEGUNDO OS HEBREUS").assertIsDisplayed()
        compose.capture("22-nota-salmo-9")
        back()
        tap("chapter-9")
        compose.waitForTag("chapter")
        compose.onNodeWithText("Salmo 9").assertIsDisplayed()
    }

    @Test
    fun otherEditionsPreserveTheBookAndLeaveMissingSummariesEmpty() {
        menu("go-book")
        compose.waitForTag("book-index")
        compose.choose("book-index", "alternative-vulgata")
        compose.waitForTag("book-index")
        compose.onNodeWithTag("introduction").assertDoesNotExist()
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("chapter-21"))
        compose.onNodeWithText("Visitavit autem Dominus", substring = true).assertDoesNotExist()
        compose.capture("22-vulgata-21")
        tap("chapter-21")
        compose.waitForTag("chapter")
        compose.onNodeWithText("Visitavit autem Dominus", substring = true).assertIsDisplayed()
        openCurrentEdition()
        openBook("josue")
        compose.waitForTag("chapter-1")
        compose.onNodeWithTag("summaries").assertDoesNotExist()
        compose.onNodeWithTag("numbers").assertDoesNotExist()
        menu("go-reader")
        compose.waitForTag("chapter")
        compose.onNodeWithText("Visitavit autem Dominus", substring = true).assertIsDisplayed()
    }

    @Test
    fun chapterSheetOpensIndexAndIntroductionAndBackReturnsToReader() {
        tap("open-chapters")
        compose.waitForTag("picker-index")
        compose.capture("22-grade-inicial")
        tap("picker-index")
        compose.waitForTag("book-index")
        compose.choose("book-index", "chapter-1")
        compose.waitForTag("chapter")
        compose.capture("22-leitor")
        compose.onNodeWithTag("verse-1", useUnmergedTree = true).performFirstLinkClick()
        compose.waitForTag("noteBody")
        compose.capture("22-leitor-nota")
        back()
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        compose.waitForTag("open-chapters")
        tap("open-chapters")
        tap("picker-intro")
        compose.waitForTag("intro-text-0")
        back()
        compose.waitForTag("chapter")
        compose.onNodeWithTag("chapter-grid").assertDoesNotExist()
        menu("go-book")
        compose.waitForTag("book-index")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("alternative-douay-rheims"))
        compose.capture("22-alternativas")
        back()
        compose.waitForTag("chapter")
    }

    @Test
    fun internalIntroductionLinksLeadToFootnoteAndVerse() {
        openCurrentEdition()
        openBook("ezequiel")
        compose.choose("book-index", "introduction")
        compose.onNodeWithTag("book-index").performScrollToNode(hasTestTag("intro-text-1"))
        compose.onNodeWithTag("intro-text-1", useUnmergedTree = true).performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == "#nota-editorial-autor"
        }
        val note = compose.onNodeWithText("Nota editorial. A última letra", substring = true, useUnmergedTree = true)
        note.assertIsDisplayed().performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == "/figueiredo/genesis/10/#v-22"
        }
        compose.waitForTag("chapter")
        compose.onNodeWithTag("verse-22", useUnmergedTree = true).assertIsDisplayed()
        back()
        compose.waitForTag("book-index")
        note.assertIsDisplayed()
    }
}
