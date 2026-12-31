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
    fun automaticWithPersistentOptOutAndNoReplay() {
        val first = open()
        assertFalse(first.aberta)
        assertTrue(first.ativo)
        first.registrar("tela_aberta", "leitura", "exibida", "direto")
        first.abrir()
        first.fechar()
        assertTrue(first.ativo)
        first.escolher(false)
        val next = open()
        assertFalse(next.ativo)
        next.registrar("painel_aberto", "nota", "exibido", "leitura")
        next.escolher(true)
        assertTrue(next.ativo)
        assertEquals(listOf("iniciar", "tela_aberta leitura exibida direto", "revogar", "iniciar"), events)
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
