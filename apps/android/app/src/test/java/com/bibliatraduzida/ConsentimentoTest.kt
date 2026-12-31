package com.bibliatraduzida

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ConsentimentoTest {
    @get:Rule val temp = TemporaryFolder()
    private val file get() = File(temp.root, "preferencia")
    private val events = mutableListOf<String>()
    private fun open() = Consentimento(file) {
        events += "iniciar"
        object : Coletor {
            override fun registrar(evento: String, recurso: String, etapa: String, origem: String) {
                events += "$evento $recurso $etapa $origem"
            }
            override fun revogar() { events += "revogar" }
        }
    }

    @Test
    fun noInitializationUntilConsentAndNoReplay() {
        val first = open()
        assertTrue(first.aberta)
        first.registrar("tela_aberta", "leitura", "exibida", "direto")
        first.fechar()
        val next = open()
        assertFalse(next.aberta)
        assertFalse(next.ativo)
        next.abrir()
        next.escolher(true)
        next.registrar("painel_aberto", "nota", "exibido", "leitura")
        assertEquals(listOf("iniciar", "painel_aberto nota exibido leitura"), events)
        val afterRestart = open()
        assertTrue(afterRestart.ativo)
        assertFalse(afterRestart.aberta)
        afterRestart.abrir()
        afterRestart.fechar()
        assertTrue(afterRestart.ativo)
        afterRestart.escolher(false)
        afterRestart.registrar("tela_aberta", "liturgia", "exibida", "direto")
        assertFalse(open().ativo)
        assertEquals(listOf("iniciar", "painel_aberto nota exibido leitura", "iniciar", "revogar"), events)
    }

    @Test
    fun rejectsUnexpectedNamesAndFreeText() {
        val consent = open()
        consent.escolher(true)
        consent.registrar("click", "nota", "abrir", "leitura")
        consent.registrar("acao_recurso", "Gênesis 1", "abrir", "leitura")
        consent.registrar("acao_recurso", "nota", "https://bibliatraduzida.com", "leitura")
        consent.registrar("acao_recurso", "nota", "abrir", "verso?x=1")
        consent.registrar("recurso_visivel", "nota", "exibido", "leitura")
        assertEquals(listOf("iniciar", "recurso_visivel nota exibido leitura"), events)
    }

    @Test
    fun malformedPreferenceOrUnavailableSdkKeepsReaderUsable() {
        file.writeText("yes")
        assertFalse(open().ativo)
        assertTrue(events.isEmpty())
        val consent = Consentimento(file) { error("unavailable") }
        consent.escolher(true)
        assertFalse(consent.ativo)
        consent.escolher(false)
        assertFalse(open().ativo)
    }
}
