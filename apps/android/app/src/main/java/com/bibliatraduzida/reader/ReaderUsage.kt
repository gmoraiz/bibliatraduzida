package com.bibliatraduzida.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.bibliatraduzida.Estatisticas

// Usar somente nomes fixos de controles. Não passar texto, URL, datas, referências ou mensagens de erro.
internal object Usage {
    fun action(feature: String, step: String, source: String) =
        Estatisticas.registrar("acao_recurso", feature, step, source)

    fun navigate(target: String, step: String, source: String) =
        Estatisticas.registrar("navegacao", target, step, source)

    fun success(feature: String, source: String, step: String = "sucesso") =
        Estatisticas.registrar("resultado_fluxo", feature, step, source)

    fun error(feature: String, source: String, step: String = "falha") =
        Estatisticas.registrar("erro_fluxo", feature, step, source)
}

internal fun Screen.usageName(comparing: Boolean): String = when (this) {
    Screen.Reading -> if (comparing) "comparacao" else "leitura"
    is Screen.Catalog -> "indice_edicao"
    is Screen.Contents -> "indice_livro"
    is Screen.Liturgy -> "liturgia"
}

internal val LocalUsageScreen = compositionLocalOf { "direto" }
internal val LocalFeatureViews = compositionLocalOf<ArrayList<String>?> { null }

// A transição mantém duas telas por alguns quadros. Ignorar a tela que está saindo.
@Composable
internal fun SaveableStateHolder.VisitContent(visit: Visit, active: Boolean, content: @Composable () -> Unit) {
    val shown = if (active) LocalFeatureViews.current else null
    CompositionLocalProvider(LocalFeatureViews provides shown) { SaveableStateProvider(visit.id, content) }
}

// O menu pode rolar em janelas compactas. Só considerar o controle quando pelo
// menos metade da sua área entrar na janela, uma vez por abertura, mesmo ao voltar a rolar.
@Composable
internal fun Modifier.featureView(
    feature: String?, source: String, shown: ArrayList<String>? = LocalFeatureViews.current,
): Modifier {
    if (feature == null || shown == null || !Estatisticas.ativas) return this
    val key = "$source/$feature"
    return onGloballyPositioned { coordinates ->
        if (key !in shown && coordinates.isAttached) {
            val bounds = coordinates.boundsInWindow()
            val area = coordinates.size.width * coordinates.size.height
            if (area > 0 && bounds.width * bounds.height >= area * .5f) {
                shown.add(key)
                Estatisticas.registrar("recurso_visivel", feature, "exibido", source)
            }
        }
    }
}

// O ViewModel sobrevive à rotação. A referência serve só para distinguir duas páginas
// sucessivas da mesma tela, em memória. Não é enviada nem gravada em preferências.
internal class ScreenVisits(
    private val emitGroup: (String, String) -> Unit = { group, screen ->
        Estatisticas.registrar("grupo_leitura", group, "exibida", screen)
    },
) {
    private data class View(val name: String, val visit: Long, val link: Long, val page: Location?)
    private var previous: View? = null

    fun observe(
        enabled: Boolean, visit: Visit, state: ReaderState,
        emit: (String, String) -> Unit = { screen, source ->
            Estatisticas.registrar("tela_aberta", screen, "exibida", source)
        },
    ) {
        if (!enabled) {
            previous = null
            return
        }
        if (state.editions.isEmpty()) return
        val reader = visit.screen == Screen.Reading
        val comparing = state.compared.isNotEmpty()
        val name = when {
            reader && state.failed && state.location !in state.pages -> "leitura_indisponivel"
            reader && (state.location !in state.pages || (comparing && state.comparison == null)) -> return
            else -> visit.screen.usageName(comparing)
        }
        val current = View(name, visit.id, state.linkId, state.location.takeIf { reader })
        if (previous == current) return
        emit(current.name, previous?.name ?: "direto")
        // Trocar apenas o modo de comparação não abre uma nova passagem.
        val last = previous
        if (reader && name != "leitura_indisponivel" &&
            (last == null || last.page != current.page || last.visit != current.visit ||
                last.link != current.link || last.name == "leitura_indisponivel")) {
            val location = state.location
            val group = state.editions.firstOrNull { it.id == location.editionId }
                ?.books?.firstOrNull { it.id == location.bookId }?.group
            readingGroup(group)?.let { emitGroup(it, name) }
        }
        previous = current
    }
}

// Lista fechada. Os dois grupos unitários do catálogo não podem sair isolados.
internal fun readingGroup(group: String?): String? = when (group) {
    "Pentateuco" -> "pentateuco"
    "Livros Históricos" -> "historicos"
    "Livros Poéticos e Sapienciais" -> "poeticos_sapienciais"
    "Profetas Maiores" -> "profetas_maiores"
    "Profetas Menores" -> "profetas_menores"
    "Evangelhos", "Atos" -> "evangelhos_atos"
    "Epístolas Paulinas" -> "epistolas_paulinas"
    "Epístolas Católicas", "Apocalipse" -> "epistolas_catolicas_apocalipse"
    else -> null
}

// Chamar apenas nos painéis realmente abertos, fora das listas que reciclam os itens.
@Composable
internal fun PanelView(feature: String, source: String = LocalUsageScreen.current) {
    val enabled = Estatisticas.ativas
    var shown by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(feature, enabled) {
        if (enabled && feature != shown) Estatisticas.registrar("painel_aberto", feature, "exibido", source)
        shown = feature.takeIf { enabled }
    }
}
