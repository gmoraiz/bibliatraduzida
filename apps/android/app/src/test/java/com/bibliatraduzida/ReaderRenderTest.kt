package com.bibliatraduzida

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.inspector.WindowInspector
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import com.bibliatraduzida.reader.parseChapter
import com.bibliatraduzida.reader.liturgyToday
import com.bibliatraduzida.reader.liturgyDateLabel
import com.bibliatraduzida.reader.Library
import com.bibliatraduzida.ui.ReaderTheme
import com.bibliatraduzida.reader.Location
import com.bibliatraduzida.reader.VerseAnchor
import androidx.lifecycle.ViewModelProvider
import com.bibliatraduzida.reader.ReaderViewModel
import com.bibliatraduzida.reader.TextAction
import com.bibliatraduzida.reader.TextPackage
import com.bibliatraduzida.reader.TextProgress
import com.bibliatraduzida.reader.TextRelease
import com.bibliatraduzida.reader.TextUpdates
import com.bibliatraduzida.reader.parseNavigation
import java.io.File
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowSystemClock
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderRenderTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    @get:Rule val reader = RuleChain.outerRule(object : ExternalResource() {
        private fun preferences() = RuntimeEnvironment.getApplication()
            .getSharedPreferences("reader", Context.MODE_PRIVATE)

        override fun before() {
            check(preferences().edit().clear().putBoolean("booksHintSeen", true).commit())
        }

        // ON_PAUSE grava a última rolagem ao encerrar a Activity.
        override fun after() {
            check(preferences().edit().clear().commit())
        }
    }).around(compose)

    private fun toggleTheme(dark: Boolean) {
        compose.onNodeWithTag("open-menu").performClick()
        val label = if (dark) "Ativar tema escuro" else "Ativar tema claro"
        compose.onNodeWithContentDescription(label).performScrollTo().assertIsDisplayed().performClick()
    }

    private fun waitForTag(tag: String) {
        compose.waitUntil(30_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun choose(list: String, tag: String) {
        compose.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
    }

    @Before
    fun openReader() {
        waitForTag("chapter")
        compose.onNodeWithTag("chapter").performScrollToIndex(0)
        waitForChapter()
    }

    private fun waitForChapter() {
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Capítulo 1").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun capture(name: String) {
        // Robolectric não fornece o quadro do PixelCopy usado por captureToImage.
        // Desenhar a janela do capítulo e, quando visível, a janela da folha.
        val image = compose.runOnIdle {
            val decor = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            decor.draw(canvas)
            WindowInspector.getGlobalWindowViews().filter { it !== decor && it.isShown }.forEach { it.draw(canvas) }
            bitmap
        }
        val dir = File(requireNotNull(System.getProperty("reader.screenshots")))
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun openUpdates() {
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("text-updates").performScrollTo().performClick()
        waitForTag("updates-close")
    }

    private fun privacyMenu(name: String) {
        compose.onNodeWithTag("open-menu").performClick()
        val link = compose.onNodeWithTag("privacy-policy").performScrollTo()
        link.assertIsDisplayed().assertContentDescriptionEquals("Política de privacidade").assertHasClickAction()
        capture(name)
        link.performClick()
        compose.onNodeWithTag("privacy-policy").assertDoesNotExist()
        compose.onNodeWithTag("chapter").assertIsDisplayed()
    }

    @Test
    fun privacyPolicyOpensInBrowser() {
        val network = compose.activity.getSystemService(ConnectivityManager::class.java)
        shadowOf(network).setNetworkCapabilities(network.activeNetwork,
            shadowOf(ShadowNetworkCapabilities.newInstance()).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        privacyMenu("390-privacidade")
        val intent = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://bibliatraduzida.com/privacidade/", intent.dataString)
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun privacyOfflineTablet() {
        toggleTheme(dark = true)
        val network = compose.activity.getSystemService(ConnectivityManager::class.java)
        shadowOf(network).setNetworkCapabilities(network.activeNetwork, ShadowNetworkCapabilities.newInstance())
        privacyMenu("800-privacidade-escuro")
        assertEquals(compose.activity.getString(R.string.source_offline), ShadowToast.getTextOfLatestToast())
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun privacyLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        privacyMenu("1280-privacidade-ampliado")
    }

    private val model get() = ViewModelProvider(compose.activity)[ReaderViewModel::class.java]

    private fun statisticsChoice(width: Int, dark: Boolean) {
        // Fluxo real com destino local. O teste nunca inicializa o Firebase.
        val choice = Consentimento(File(compose.activity.cacheDir, "choice-$width").apply { delete() }) {
            object : Coletor {
                override fun registrar(evento: String, recurso: String, etapa: String, origem: String) = Unit
                override fun revogar() = Unit
            }
        }
        val reader = model
        compose.runOnIdle {
            compose.activity.setContent {
                val state = reader.state.collectAsStateWithLifecycle().value
                ReaderTheme(dark) { ComEstatisticas(choice) { Library(reader, state, dark) } }
            }
        }
        compose.onNodeWithTag("statistics-decline").assertDoesNotExist()
        compose.runOnIdle { choice.abrir() }
        waitForTag("statistics-decline")
        capture("$width-estatisticas")
        compose.onNodeWithTag("statistics-decline").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(false, choice.escolha)
        compose.onNodeWithTag("open-menu").performClick()
        val item = compose.onNodeWithTag("usage-statistics").performScrollTo().assertIsDisplayed()
        capture("$width-menu-estatisticas")
        item.performClick()
        compose.onNodeWithTag("statistics-accept").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(choice.ativo)
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("usage-statistics").performScrollTo().performClick()
        compose.onNodeWithText("Desativar estatísticas").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(false, choice.ativo)
        compose.onNodeWithTag("chapter").assertIsDisplayed()
    }

    @Test
    fun statisticsPhone() = statisticsChoice(390, false)

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun statisticsDarkTablet() = statisticsChoice(800, true)

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun statisticsLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        statisticsChoice(1280, false)
    }

    // Um novo leitor, sem a sessão salva da Activity, com as preferências da mesma instalação.
    private fun reopenReader(key: String) {
        compose.runOnIdle {
            val reader = ViewModelProvider(compose.activity)[key, ReaderViewModel::class.java]
            compose.activity.setContent {
                val state = reader.state.collectAsStateWithLifecycle().value
                ReaderTheme(false) { Library(reader, state, false) }
            }
        }
        waitForTag("chapter")
    }

    private fun liturgy(date: String) {
        compose.runOnIdle { model.openLink("https://bibliatraduzida.com/liturgia/?data=$date") }
        waitForTag("liturgy")
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
    }

    @Test
    fun liturgyInvitationAndMenuPreserveThePassage() {
        waitForTag("liturgy-invitation")
        capture("liturgia-aviso")
        compose.onNodeWithTag("liturgy-invitation").performClick()
        waitForTag("liturgy-title")
        assertTrue(!compose.activity.getSharedPreferences("reader", Context.MODE_PRIVATE).contains("liturgySeen"))
        compose.onNodeWithText(liturgyDateLabel(liturgyToday()), ignoreCase = true).assertIsDisplayed()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitForTag("chapter")
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        compose.onNodeWithTag("chapter").performScrollToIndex(9)
        val before = compose.onNodeWithTag("verse-9", true).getUnclippedBoundsInRoot()
        compose.onNodeWithTag("open-menu").performClick()
        capture("liturgia-menu")
        assertTrue(compose.onNodeWithTag("go-liturgy").getUnclippedBoundsInRoot().top <
            compose.onNodeWithTag("compare").getUnclippedBoundsInRoot().top)
        compose.onNodeWithTag("go-liturgy").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithTag("liturgy-next").performClick()
        waitForTag("liturgy-title")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitForTag("liturgy-title")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitForTag("chapter")
        assertEquals(before, compose.onNodeWithTag("verse-9", true).getUnclippedBoundsInRoot())
        reopenReader("after-reading")
        waitForTag("liturgy-invitation")
    }

    @Test
    fun liturgyDismissalIsForTodayOnly() {
        waitForTag("liturgy-invitation")
        compose.onNodeWithTag("liturgy-dismiss").performClick()
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        val prefs = compose.activity.getSharedPreferences("reader", Context.MODE_PRIVATE)
        assertEquals(liturgyToday(), prefs.getString("liturgySeen", null))
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        reopenReader("after-close")
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        val yesterday = requireNotNull(com.bibliatraduzida.reader.liturgyOffset(liturgyToday(), -1))
        prefs.edit().putString("liturgySeen", yesterday).apply()
        reopenReader("next-day")
        waitForTag("liturgy-invitation")
    }

    @Test
    fun liturgyInvitationReturnsUntilExplicitlyClosed() {
        // O tempo do Android mede o avanço da borda. O relógio do Compose dispara o próximo desenho.
        fun advance(ms: Long) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(ms))
            compose.mainClock.advanceTimeBy(ms)
        }
        waitForTag("liturgy-invitation")
        val prefs = compose.activity.getSharedPreferences("reader", Context.MODE_PRIVATE)
        advance(1_700)
        capture("liturgia-borda-inicio")
        advance(2_000)
        capture("liturgia-borda-meio")
        advance(3_000)
        capture("liturgia-borda-fim")
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitForTag("liturgy-invitation")
        capture("liturgia-segunda-abertura")
        toggleTheme(true)
        advance(4_000)
        capture("liturgia-borda-escuro")
        compose.mainClock.advanceTimeBy(8_600)
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        reopenReader("third")
        waitForTag("liturgy-invitation")
        capture("liturgia-terceira-abertura")
        assertTrue(!prefs.contains("liturgySeen"))
    }

    @Test
    fun liturgyTimeoutDoesNotMoveTheReadingOrDismissForTheDay() {
        waitForTag("liturgy-invitation")
        val first = compose.onNodeWithTag("verse-1", true).getUnclippedBoundsInRoot()
        compose.mainClock.advanceTimeBy(8_600)
        compose.onNodeWithTag("liturgy-invitation").assertDoesNotExist()
        assertEquals(first, compose.onNodeWithTag("verse-1", true).getUnclippedBoundsInRoot())
        assertTrue(!compose.activity.getSharedPreferences("reader", Context.MODE_PRIVATE).contains("liturgySeen"))
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-edition").performClick()
        waitForTag("edition-list")
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-liturgy").performClick()
        waitForTag("liturgy-title")
        compose.runOnIdle { assertEquals(3, model.path.size) }
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.runOnIdle { assertEquals(2, model.path.size) }
        waitForTag("edition-list")
        choose("edition-list", "edition-book-genesis")
        waitForTag("book-index")
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-liturgy").performClick()
        waitForTag("liturgy-title")
    }

    @Test
    fun liturgyReadingLinksAndScroll() {
        liturgy("2026-12-27#leitura-2")
        compose.onNodeWithTag("liturgy-heading-1").assertIsDisplayed()
        val readings = compose.onNodeWithTag("liturgy")
        readings.performTouchInput { swipeUp(durationMillis = 600) }
        compose.onNodeWithTag("liturgy-tab-1").assertIsNotDisplayed()
        readings.performTouchInput { swipeDown(startY = height * .25f, endY = height * .55f, durationMillis = 600) }
        compose.onNodeWithTag("liturgy-tab-3").assertIsDisplayed().performClick()
        compose.onNodeWithText("Lc 2,22-40").assertIsDisplayed()
        liturgy("2027-06-13&celebracao=santos.06-13")
        compose.onNodeWithText("Para consulta", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Is 61,1-3a").assertIsDisplayed()
    }

    @Test
    fun liturgyReminderSettings() {
        liturgy("2026-12-27")
        compose.onNodeWithTag("liturgy-reminder").performClick()
        compose.onNodeWithText("07:00").assertIsDisplayed()
        capture("liturgia-lembrete")
        compose.onNodeWithText("Fechar").performClick()
        compose.onNodeWithTag("liturgy-title").assertIsDisplayed()
    }

    @Test
    fun liturgyPsalmAndChapter() {
        compose.runOnIdle { model.openLink("https://bibliatraduzida.com/vulgata/genesis/1/") }
        waitForTag("chapter")
        liturgy("2026-12-27")
        compose.onNodeWithText("Sagrada Família de Jesus, Maria e José").assertIsDisplayed()
        capture("liturgia-390")
        compose.onNodeWithTag("liturgy-tab-1").performClick()
        compose.onNodeWithTag("liturgy-heading-1").assertIsDisplayed()
        capture("liturgia-salmo")
        val verse = compose.onNodeWithTag("lit-1-2-verse-3", true)
        val at = verse.getUnclippedBoundsInRoot()
        verse.performFirstLinkClick()
        compose.onNodeWithText("(2) NO RETIRO DE TUA CASA").assertIsDisplayed()
        capture("liturgia-nota")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        assertEquals(at, verse.getUnclippedBoundsInRoot())
        compose.runOnIdle { assertEquals(Location("vulgata", "genesis", 1), model.state.value.location) }
        compose.onNodeWithTag("liturgy-tab-0").performClick()
        compose.onNodeWithTag("liturgy-open-0-3").assertIsDisplayed().performClick()
        waitForTag("chapter")
        compose.runOnIdle {
            assertEquals(Location("figueiredo", "eclesiastico", 3), model.state.value.location)
            assertEquals(VerseAnchor(3, 1), model.state.value.marked)
            compose.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForTag("liturgy")
        compose.onNodeWithTag("liturgy-open-0-3").assertIsDisplayed()
    }

    @Test
    fun liturgyDayTurnsAndChapterLinks() {
        fun turn(from: Float, to: Float) {
            compose.onNodeWithTag("liturgy").performTouchInput {
                swipe(Offset(width * from, height * .66f), Offset(width * to, height * .66f), 420)
            }
            waitForTag("liturgy-title")
        }
        fun checkDay(date: String) {
            compose.onNodeWithText(liturgyDateLabel(date), ignoreCase = true).assertIsDisplayed()
        }
        liturgy("1970-01-01")
        turn(.15f, .83f)
        checkDay("1970-01-01")
        liturgy("2026-12-27")
        turn(.6f, .5f)
        checkDay("2026-12-27")
        turn(.83f, .15f)
        checkDay("2026-12-28")
        capture("liturgia-28")
        turn(.15f, .83f)
        checkDay("2026-12-27")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitForTag("liturgy-title")
        checkDay("2026-12-28")
        compose.onNodeWithTag("liturgy-open-0-1").assertIsDisplayed().performClick()
        waitForTag("chapter")
        compose.runOnIdle {
            assertEquals(Location("figueiredo", "1-joao", 1), model.state.value.location)
            assertEquals(VerseAnchor(5, 1), model.state.value.marked)
            compose.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForTag("liturgy")
        compose.onNodeWithTag("liturgy-tab-0").performClick()
        compose.onNodeWithTag("liturgy").performScrollToNode(hasTestTag("liturgy-open-0-2"))
        val second = compose.onNodeWithTag("liturgy-open-0-2").assertIsDisplayed().assertHasClickAction()
        capture("liturgia-capitulos")
        second.performTouchInput { click(Offset(width - 14f, centerY)) }
        waitForTag("chapter")
        compose.runOnIdle {
            assertEquals(Location("figueiredo", "1-joao", 2), model.state.value.location)
            assertEquals(VerseAnchor(1, 1), model.state.value.marked)
        }
    }

    @Test
    fun liturgyPendingReferenceKeepsItsContextLink() {
        liturgy("2050-03-03")
        compose.onNodeWithTag("liturgy").performScrollToNode(hasTestTag("liturgy-open-0-14"))
        capture("liturgia-ester")
        compose.onNodeWithTag("liturgy-open-0-14").assertIsDisplayed().performClick()
        waitForTag("chapter")
        compose.runOnIdle {
            assertEquals(Location("figueiredo", "ester", 14), model.state.value.location)
            assertEquals(null, model.state.value.marked)
        }
    }

    @Test
    fun liturgyMassAndCalendar() {
        liturgy("2026-06-28")
        capture("liturgia-pedro")
        compose.onNodeWithTag("liturgy-mass").performClick()
        capture("liturgia-pedro-escolha")
        compose.onNodeWithTag("liturgy-choice-vigilia").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithText("At 3,1-10").assertIsDisplayed()
        compose.onNodeWithTag("liturgy-next").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithTag("liturgy-mass").assertDoesNotExist()
        compose.onNodeWithTag("liturgy-others").assertDoesNotExist()
        liturgy("2028-02-28")
        compose.onNodeWithTag("liturgy-date").performClick()
        capture("liturgia-calendario")
        compose.onNodeWithText("29 de fevereiro de 2028", substring = true).performClick()
        compose.onNodeWithTag("liturgy-confirm").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithText("Terça, 29 de fevereiro de 2028", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithTag("liturgy-date").performClick()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Terça, 29 de fevereiro de 2028", ignoreCase = true).assertIsDisplayed()
        compose.onNodeWithTag("liturgy-date").performClick()
        compose.onNodeWithTag("liturgy-today").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithText(liturgyDateLabel(liturgyToday()), ignoreCase = true).assertIsDisplayed()
        liturgy("1970-01-01")
        compose.onNodeWithTag("liturgy-previous").assertIsNotEnabled()
        liturgy("2026-02-29")
        compose.onNodeWithText("Data inválida.", substring = true).assertIsDisplayed()
    }

    @Test
    fun liturgyVigilLastReading() {
        liturgy("2026-04-04")
        capture("liturgia-pascoa")
        compose.onNodeWithTag("liturgy-sections").performClick()
        compose.onNodeWithTag("liturgy-choice-16").performScrollTo().performClick()
        compose.onNodeWithText("Mt 28,1-10").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun liturgyCelebrationsOnTablet() {
        toggleTheme(true)
        RuntimeEnvironment.setFontScale(1.5f)
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        liturgy("2026-06-13")
        capture("liturgia-800")
        compose.onNodeWithTag("liturgy-others").performClick()
        capture("liturgia-800-escolha")
        compose.onNodeWithTag("liturgy-choice-santos.06-13").performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithText("Memória facultativa · Leituras do Santoral").assertIsDisplayed()
        compose.onNodeWithTag("liturgy-tab-2").performClick()
        compose.onNodeWithText("Lc 10,1-9").assertIsDisplayed()
        RuntimeEnvironment.setQualifiers("w1280dp-h800dp-land-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("liturgy")
        compose.onNodeWithText("Lc 10,1-9").assertIsDisplayed()
        compose.onNodeWithTag("liturgy-tab-2").assertIsSelected()
        capture("liturgia-paisagem")
        RuntimeEnvironment.setQualifiers("w510dp-h800dp-port-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("liturgy")
        compose.onNodeWithText("Lc 10,1-9").assertIsDisplayed()
        compose.onNodeWithTag("liturgy-tab-2").assertIsSelected()
        capture("liturgia-dividida")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun liturgyChristmasOnWideScreen() {
        liturgy("2026-12-25")
        capture("liturgia-1280")
        compose.onNodeWithTag("liturgy-mass").performClick()
        for (id in listOf("dia", "vigilia", "noite", "aurora")) {
            compose.onNodeWithTag("liturgy-choice-$id").assertIsDisplayed()
        }
        capture("liturgia-1280-escolha")
    }

    @Test
    fun liturgyLargeFont() {
        toggleTheme(true)
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        liturgy("2026-06-13")
        capture("liturgia-grande")
        compose.onNodeWithTag("liturgy-others").performScrollTo().performClick()
        capture("liturgia-grande-escolha")
        compose.onNodeWithTag("liturgy-choice-santos.06-13").performScrollTo().performClick()
        waitForTag("liturgy-title")
        compose.onNodeWithTag("liturgy-date").performClick()
        capture("liturgia-grande-calendario")
    }

    @Test
    fun updatesFirstCheckAndFailure() {
        openUpdates()
        compose.onNodeWithText("Nenhuma consulta feita.").assertDoesNotExist()
        compose.onNodeWithText("Última verificação", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Verificar atualizações").assertIsDisplayed()
        val close = compose.onNodeWithTag("updates-close").getUnclippedBoundsInRoot()
        val check = compose.onNodeWithTag("updates-primary").getUnclippedBoundsInRoot()
        assertEquals(close.top, check.top)
        assertTrue(close.right <= check.left)
        capture("390-atualizacoes")
        val flow = TextUpdates.progress
        val initial = flow.value
        try {
            flow.value = initial.copy(action = TextAction.CHECK)
            compose.onNodeWithText("Verificando atualizações…").assertIsDisplayed()
            compose.onNodeWithTag("updates-primary").assertIsNotEnabled()
            assertEquals(close.left, compose.onNodeWithTag("updates-close").getUnclippedBoundsInRoot().left)
            flow.value = initial.copy(error = R.string.text_no_catalog)
            compose.onNodeWithText("O catálogo de atualizações", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Última verificação", substring = true).assertDoesNotExist()
            compose.onNodeWithText("Sem conexão", substring = true).assertDoesNotExist()
            capture("390-atualizacoes-indisponivel")
            val checked = requireNotNull(initial.status).copy(checked = 1797859139000)
            flow.value = TextProgress(checked, checkedNow = true)
            compose.onNodeWithText("Não há atualizações disponíveis.").assertIsDisplayed()
            flow.value = TextProgress(checked, error = R.string.text_offline)
            compose.onNodeWithText("Sem conexão", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Última verificação concluída", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Não há atualizações disponíveis.").assertDoesNotExist()
            capture("390-atualizacoes-offline")
            compose.onNodeWithTag("updates-close").performClick()
            openUpdates()
            compose.onNodeWithText("Sem conexão", substring = true).assertDoesNotExist()
            compose.onNodeWithText("Última verificação concluída", substring = true).assertIsDisplayed()
        } finally {
            flow.value = initial
        }
        compose.onNodeWithText("Fechar").performClick()
        compose.onNodeWithTag("verse-1", true).assertIsDisplayed()
    }

    @Test
    fun updatesPauseAndResume() {
        val flow = TextUpdates.progress
        val initial = flow.value
        val installed = requireNotNull(initial.status)
        val edition = parseNavigation(installed.installed.navigation).first()
        val pack = TextPackage("figueiredo/genesis", edition.books.first(), edition.name,
            "teste", "", 125000, 250000, "")
        val offer = installed.copy(
            pending = TextRelease(installed.installed.revision + 1, "", mapOf(pack.id to pack), ""),
            changes = listOf(pack), checked = 1797859139000,
        )
        try {
            flow.value = TextProgress(offer)
            openUpdates()
            compose.onNodeWithText("Atualizar textos").assertIsDisplayed()
            compose.onNodeWithContentDescription("Verificar atualizações").assertIsDisplayed()
            compose.onNodeWithText("Gênesis").assertIsDisplayed()
            capture("390-atualizacoes-disponivel")
            flow.value = TextProgress(offer, TextAction.INSTALL, total = 1)
            compose.onNodeWithText("Pausar").assertIsDisplayed()
            flow.value = TextProgress(offer, paused = true)
            compose.onNodeWithText("Retomar atualização").assertIsDisplayed()
            flow.value = TextProgress(offer.copy(validated = setOf(pack.revision)), paused = true)
            compose.onNodeWithText("Concluir atualização").assertIsDisplayed()
            compose.onNodeWithText("Descartar download").performClick()
            compose.onNodeWithText("Excluir os livros", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Cancelar").performClick()
            flow.value = TextProgress(offer, error = R.string.text_missing_book)
            compose.onNodeWithText("Verificar atualizações").assertIsDisplayed()
            compose.onNodeWithText("Atualizar textos").assertDoesNotExist()
        } finally {
            flow.value = initial
        }
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun updatesLargeText() {
        RuntimeEnvironment.setFontScale(1.6f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        openUpdates()
        compose.onNodeWithText("Verificar atualizações").assertIsDisplayed()
        compose.onNodeWithText("Fechar").assertIsDisplayed()
        capture("1280-atualizacoes-ampliado")
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun updatesDarkTablet() {
        toggleTheme(dark = true)
        openUpdates()
        compose.onNodeWithText("Verificar atualizações").assertIsDisplayed()
        capture("800-atualizacoes-escuro")
    }

    @Test
    fun bothThemesAndFirstFootnote() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, compose.activity.requestedOrientation)
        val verse = compose.onNodeWithTag("verse-1", useUnmergedTree = true)
        val initialTop = verse.assertIsDisplayed().getUnclippedBoundsInRoot().top
        capture("390-claro")
        toggleTheme(dark = true)
        capture("390-escuro")
        verse.performFirstLinkClick()
        compose.onNodeWithText("(1) NO PRINCÍPIO").assertIsDisplayed()
        capture("390-escuro-nota")
        val body = compose.onNodeWithTag("noteBody")
        fun range() = body.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        body.performTouchInput { swipeUp() }
        assertEquals(range().maxValue(), range().value(), 0f)
        capture("390-escuro-nota-fim")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        compose.onNodeWithTag("noteBody").assertDoesNotExist()
        assertEquals(initialTop, verse.getUnclippedBoundsInRoot().top)
        verse.performFirstLinkClick()
        assertEquals(0f, range().value(), 0f)
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = false)
    }

    @Test
    fun accessibilityActionsOpenEachPrintedNote() {
        val source = File(requireNotNull(System.getProperty("chapter.file")))
        val chapter = parseChapter(source.readText())
        chapter.verses.forEachIndexed { index, verse ->
            val call = verse.text.calls.singleOrNull() ?: return@forEachIndexed
            compose.onNodeWithTag("chapter").performScrollToIndex(index + 1)
            val node = compose.onNodeWithTag("verse-${verse.number}", useUnmergedTree = true)
            val action = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].single()
            assertEquals("Abrir nota ${verse.text.text.substring(call.start, call.end)}", action.label)
            compose.runOnIdle { assertTrue(action.action()) }
            val note = chapter.notes.getValue(call.key)
            compose.onNodeWithText(note.label.text).assertIsDisplayed()
            compose.onNodeWithText(note.text.text).assertExists()
            compose.onNodeWithContentDescription("Fechar nota").performClick()
        }
    }

    @Test
    fun reversingScrollRevealsTheCompactBar() {
        val chapter = compose.onNodeWithTag("chapter")
        chapter.performScrollToIndex(12)
        chapter.performTouchInput { swipeUp(durationMillis = 600) }
        compose.onNodeWithText("Pe. Figueiredo (1950)").assertIsNotDisplayed()
        capture("390-recolhido")
        chapter.performTouchInput { swipeDown(startY = height * .25f, endY = height * .55f, durationMillis = 600) }
        compose.onNodeWithText("Gênesis 1").assertIsDisplayed()
        compose.onNodeWithText("Capítulo 1").assertIsNotDisplayed()
        capture("390-retorno")
        compose.onNodeWithTag("open-chapters").performClick()
        choose("chapter-grid", "picker-books")
        compose.onNodeWithTag("book-list").assertIsDisplayed()
    }

    @Test
    fun chapterGridStartsWithShortcutsAndEndsWithBooks() {
        fun left(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().left
        fun top(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().top
        compose.onNodeWithTag("open-chapters").performClick()
        waitForTag("chapter-grid")
        compose.onNodeWithText("Índice").assertIsDisplayed()
        compose.onNodeWithText("Introdução").assertIsDisplayed()
        assertTrue(left("picker-index") < left("picker-intro") && left("picker-intro") < left("chapter-1"))
        assertEquals(top("picker-index"), top("chapter-1"))
        compose.onNodeWithTag("chapter-1").assertIsSelected()
        compose.onNode(hasTestTag("chapter-1") and hasText("1")).assertIsDisplayed()
        capture("390-grade")
        choose("chapter-grid", "picker-books")
        compose.onNodeWithTag("book-list").assertIsDisplayed()
        choose("book-list", "book-salmos")
        waitForTag("chapter-grid")
        compose.onNode(hasTestTag("chapter-1") and hasText("Salmo 1")).assertIsDisplayed()
        capture("390-grade-outro-livro")
        compose.onNodeWithTag("chapter-grid").performScrollToNode(hasTestTag("picker-books"))
        compose.onNodeWithText("Outros livros").assertIsDisplayed()
        capture("390-grade-fim")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    fun chapterGridWithLargeText() {
        toggleTheme(dark = true)
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        compose.onNodeWithTag("open-chapters").performClick()
        waitForTag("chapter-grid")
        capture("320-grade-ampliada")
        compose.onNodeWithTag("chapter-grid").performScrollToNode(hasTestTag("picker-books"))
        capture("320-grade-ampliada-fim")
    }

    @Test
    fun enlargedTextAndThemeSurviveRecreation() {
        toggleTheme(dark = true)
        RuntimeEnvironment.setFontScale(1.6f)
        compose.activityRule.scenario.recreate()
        waitForChapter()
        compose.onNodeWithContentDescription("Versículo 1").assertIsDisplayed()
        capture("390-ampliado")
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        compose.onNodeWithTag("verse-1", useUnmergedTree = true).performFirstLinkClick()
        compose.onNodeWithContentDescription("Fechar nota").assertIsDisplayed()
        capture("390-ampliado-nota")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = false)
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun wideColumn() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, compose.activity.requestedOrientation)
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("go-edition").performClick()
        waitForTag("edition-list")
        capture("800-edicao")
        choose("edition-list", "edition-book-genesis")
        waitForTag("book-index")
        capture("800-sumarios")
        choose("book-index", "numbers")
        capture("800-numeros")
        choose("book-index", "chapter-1")
        waitForChapter()
        compose.onNodeWithTag("verse-1").assertIsDisplayed()
        capture("800-claro")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun landscape() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, compose.activity.requestedOrientation)
        toggleTheme(dark = true)
        compose.onNodeWithTag("verse-1").assertIsDisplayed()
        capture("1280-escuro")
    }

    private fun compare(other: String) {
        compose.onNodeWithTag("open-menu").performClick()
        compose.onNodeWithTag("compare").performClick()
        compose.onNodeWithTag("compare-$other").performScrollTo().performClick()
        compose.onNodeWithTag("compare-done").performClick()
        waitForTag("comparison-1/1")
    }

    @Test
    fun comparisonCounterFitsDoubleFont() {
        compare("all")
        RuntimeEnvironment.setFontScale(2f)
        compose.activityRule.scenario.recreate()
        waitForTag("compare-count")
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("+3", useUnmergedTree = true).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        capture("6-390-contador-200")
        // Conferir os dois caracteres e as bordas da linha. No Robolectric,
        // hasVisualOverflow também pode ser verdadeiro com a linha inteira visível.
        assertEquals(1, layout.lineCount)
        assertEquals(2, layout.getLineEnd(0, visibleEnd = true))
        assertTrue(layout.getLineLeft(0) >= 0 && layout.getLineRight(0) <= layout.size.width)
        assertTrue(layout.getLineTop(0) >= 0 && layout.getLineBottom(0) <= layout.size.height)
        compose.onNodeWithTag("compare-count").performClick()
        compose.onNodeWithTag("compare-all").assertIsDisplayed()
    }

    @Test
    fun comparisonOnPhone() {
        compare("vulgata")
        capture("4-390-duas")
        compose.onNodeWithTag("comparison-details").performClick()
        compose.onNodeWithTag("source-vulgata").assertIsDisplayed()
        capture("4-390-fontes")
        compose.onNodeWithTag("comparison-details").performClick()
        compare("all")
        capture("4-390-quatro")
        compose.onNodeWithTag("comparison-details").performClick()
        for ((id, label) in mapOf(
            "figueiredo" to "PDF de 1950",
            "figueiredo-original" to "PDF original",
            "vulgata" to "Vulgata Clementina no Wikisource",
            "douay-rheims" to "Douay-Rheims, Challoner no Wikisource",
        )) {
            compose.onNodeWithTag("source-$id").assertContentDescriptionEquals(label).assertHasClickAction()
        }
        compose.onNodeWithTag("comparison-details").performClick()
        compose.onNodeWithTag("verse-1", true).performFirstLinkClick()
        compose.onNodeWithText("(1) NO PRINCÍPIO").assertIsDisplayed()
        capture("4-390-nota")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        toggleTheme(dark = true)
        RuntimeEnvironment.setFontScale(1.6f)
        compose.activityRule.scenario.recreate()
        waitForTag("chapter")
        compose.onNodeWithTag("chapter").performScrollToIndex(1)
        compose.onNodeWithTag("number-1/1").assertIsDisplayed()
        capture("4-390-ampliado")
        compose.onNodeWithTag("compare-count").performClick()
        compose.onNodeWithTag("compare-all").assertIsDisplayed()
        capture("4-390-seletor-grande")
    }

    @Test
    @Config(qualifiers = "w800dp-h1024dp-port-mdpi")
    fun comparisonOnTablet() {
        compare("vulgata")
        fun position(tag: String) = compose.onNodeWithTag(tag, true).getUnclippedBoundsInRoot()
        assertEquals(position("verse-1").top, position("vulgata-verse-1").top)
        assertTrue(position("verse-1").right < position("vulgata-verse-1").left)
        capture("4-800-duas")
        compare("all")
        waitForTag("figueiredo-original-verse-1")
        assertTrue(position("verse-1").bottom < position("vulgata-verse-1").top)
        capture("4-800-quatro")
        compose.onNodeWithTag("chapter").performScrollToIndex(13)
        compose.onNodeWithTag("number-13/1").assertIsDisplayed()
        RuntimeEnvironment.setQualifiers("w1280dp-h800dp-land-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("comparison-13/1")
        compose.onNodeWithTag("number-13/1").assertIsDisplayed()
        assertEquals(position("verse-13").top, position("vulgata-verse-13").top)
        capture("4-1280-rotacao")
        compose.onNodeWithTag("chapter").performScrollToIndex(0)
        capture("4-1280-quatro")
        compose.onNodeWithTag("remove-vulgata").performClick()
        waitForTag("comparison-1/1")
        compose.onNodeWithTag("remove-vulgata").assertDoesNotExist()
        capture("4-1280-tres")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun comparisonPsalmWithResize() {
        toggleTheme(dark = true)
        compose.runOnIdle {
            ViewModelProvider(compose.activity)[ReaderViewModel::class.java].openLink(
                "https://bibliatraduzida.com/figueiredo/salmos/118/?compare=all&v=100",
            )
        }
        waitForTag("comparison-100/1")
        compose.onNodeWithTag("number-100/1").assertIsDisplayed()
        capture("4-1280-salmo118")
        RuntimeEnvironment.setQualifiers("w510dp-h800dp-port-mdpi")
        compose.activityRule.scenario.recreate()
        waitForTag("comparison-100/1")
        compose.onNodeWithTag("number-100/1").assertIsDisplayed()
        capture("4-510-salmo118")
        compose.onNodeWithTag("chapter").performScrollToIndex(177)
        compose.onNodeWithTag("douay-rheims-number-176/1").assertExists()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun comparisonSectionsAndMissingVerse() {
        fun open(path: String, target: String) {
            compose.runOnIdle {
                ViewModelProvider(compose.activity)[ReaderViewModel::class.java].openLink(
                    "https://bibliatraduzida.com/figueiredo/$path",
                )
            }
            waitForTag(target)
        }
        open("salmos/9/?compare=all&v=22", "comparison-22/1")
        assertEquals(compose.onNodeWithTag("verse-22", true).getUnclippedBoundsInRoot().top,
            compose.onNodeWithTag("vulgata-verse-22", true).getUnclippedBoundsInRoot().top)
        capture("4-1280-salmo9")
        open("deuteronomio/21/?compare=all&v=20", "comparison-20/1")
        compose.onNodeWithTag("figueiredo-original-verse-20", true).assertDoesNotExist()
        compose.onNodeWithTag("figueiredo-original-verse-21", true).assertIsDisplayed()
        capture("4-1280-lacuna")
        open("jeremias/52/?compare=figueiredo-original", "comparison-title-figueiredo-original")
        compose.onNodeWithTag("comparison-title-figueiredo-original", true).performFirstLinkClick()
        waitForTag("noteBody")
        capture("4-1280-nota-titulo")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
        open("levitico/4/?compare=figueiredo-original", "comparison-summary-figueiredo")
        compose.onNodeWithTag("comparison-summary-figueiredo", true).performFirstLinkClick()
        waitForTag("noteBody")
        capture("4-1280-nota-sumario")
        compose.onNodeWithContentDescription("Fechar nota").performClick()
    }
}
