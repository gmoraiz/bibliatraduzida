package com.bibliatraduzida

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

internal interface Coletor {
    fun registrar(evento: String, recurso: String, etapa: String, origem: String)
    fun revogar()
}

internal class Consentimento(private val arquivo: File, private val iniciar: () -> Coletor) {
    private var coletor by mutableStateOf<Coletor?>(null)
    val ativo get() = coletor != null
    var escolha by mutableStateOf(runCatching { arquivo.readText().toBooleanStrict() }.getOrNull())
        private set
    var aberta by mutableStateOf(escolha == null)
        private set

    fun abrir() { aberta = true }

    fun fechar() {
        if (escolha == null) escolher(false)
        aberta = false
    }

    init {
        if (escolha == true) coletor = runCatching(iniciar).getOrNull()
    }

    fun escolher(permitir: Boolean) {
        if (!permitir) {
            val anterior = coletor
            coletor = null
            runCatching { anterior?.revogar() }
        }
        val salvo = runCatching { arquivo.writeText(permitir.toString()) }.isSuccess
        if (!salvo) runCatching { arquivo.delete() }
        escolha = permitir && salvo
        if (escolha == true && !ativo) coletor = runCatching(iniciar).getOrNull()
        aberta = false
    }

    fun registrar(evento: String, recurso: String, etapa: String, origem: String) {
        val destino = coletor ?: return
        if (evento !in eventos || !rotulo.matches(recurso) || !rotulo.matches(etapa) || !rotulo.matches(origem)) return
        // Uma falha da medição nunca deve interromper a ação do leitor.
        runCatching { destino.registrar(evento, recurso, etapa, origem) }
    }

    private companion object {
        val eventos = setOf("tela_aberta", "painel_aberto", "recurso_visivel", "acao_recurso", "navegacao",
            "resultado_fluxo", "erro_fluxo")
        val rotulo = Regex("[a-z][a-z0-9_]{0,39}")
    }
}

internal object Estatisticas {
    var consentimento: Consentimento? = null
        private set
    val ativas get() = consentimento?.ativo == true

    fun preparar(context: Context) {
        if (consentimento == null) consentimento = criarConsentimento(context.applicationContext)
    }

    fun registrar(evento: String, recurso: String, etapa: String, origem: String = "direto") {
        consentimento?.registrar(evento, recurso, etapa, origem)
    }
}
