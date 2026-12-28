package com.bibliatraduzida.reader

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream

internal data class LiturgyChoice(val id: String, val title: String, val detail: String)

internal data class LiturgyDay(
    val title: String,
    val year: String,
    val celebration: String,
    val options: List<LiturgyChoice>,
    val detail: String,
    val source: String?,
    val notices: List<String>,
    val masses: Map<String, String>,
    val forms: Map<String, List<JSONObject>>,
    val easterVigil: Boolean = false,
)

internal fun LiturgyDay.blockTitle(block: JSONObject): String {
    val type = block.getString("tipo")
    return when {
        type == "Salmo" -> if (block.getString("livro") == "salmos") "Salmo responsorial" else "Cântico"
        easterVigil && type == "1ª leitura" -> "${(block.getInt("ordem") + 1) / 2}ª leitura"
        easterVigil && type == "2ª leitura" -> "Epístola"
        else -> type
    }
}

/** Consulta local dos modelos preparados por scripts/liturgia.mjs. Usar em Dispatchers.IO. */
internal class LiturgyCalendar(private val open: (String) -> InputStream) {
    private val years by lazy { open("liturgia/anos.json").bufferedReader().use { JSONArray(it.readText()) } }
    private fun entry(name: String, index: Int) = open("liturgia/$name.jsonl").bufferedReader().useLines {
        JSONObject(it.elementAt(index))
    }

    private fun celebrations(date: String): List<JSONObject> {
        require(validLiturgyDate(date))
        val model = years.getInt(date.take(4).toInt() - 1970)
        val table = entry("dias/${date.substring(5, 7)}", date.takeLast(2).toInt() - 1)
        val index = table.getJSONArray("modelos").getInt(model)
        val entries = table.getJSONArray("opcoes").getJSONArray(index)
        return List(entries.length()) { entries.getJSONObject(it) }
    }

    fun title(date: String): String = celebrations(date).first().displayTitle()

    fun day(date: String, celebration: String? = null): LiturgyDay {
        val choices = celebrations(date)
        val current = choices.find { it.optString("id") == celebration } ?: choices.first()
        val address = current.getJSONObject("leituras")
        val readings = entry("leituras/${address.getInt("arquivo")}", address.getInt("linha"))
        val masses = linkedMapOf(
            "dia" to if (current.getString("chave") == "quaresma.6.4") "Missa da Ceia do Senhor" else "Missa do dia",
            "vigilia" to "Missa da vigília", "noite" to "Missa da noite", "aurora" to "Missa da aurora",
            "crisma" to "Missa do Crisma", "procissao" to "Procissão de Ramos",
        ).filterKeys { readings.has(it) }
        val forms = masses.mapValues { (id, _) ->
            val blocks = readings.getJSONArray(id)
            List(blocks.length()) { blocks.getJSONObject(it) }
        }
        val options = if (choices.size == 1) emptyList() else choices.map { option ->
            val detail = buildList {
                if (option.optBoolean("somenteConsulta")) add("Para consulta")
                if (option.has("ambito")) add(option.getString("ambito"))
            }
            LiturgyChoice(option.getString("id"), option.getString("titulo"), detail.joinToString(" · "))
        }
        val detail = buildList {
            if (current.has("memoriaEmRevisao")) {
                add(current.getString("memoriaEmRevisao"))
                add("Grau da celebração em confirmação.")
            }
            if (options.isNotEmpty()) {
                when {
                    current.optBoolean("somenteConsulta") -> add("Para consulta")
                    current.has("ambito") -> add(current.getString("ambito"))
                    current.optString("grau") == "facultativa" -> add("Memória facultativa")
                }
                if (current.has("selecao")) add(current.getString("selecao"))
            }
        }
        val notices = buildList {
            if (current.optBoolean("conferenciaBrasilPendente")) {
                add("Leituras provisórias. Falta confirmar esta seleção no Lecionário brasileiro.")
            }
            if (current.has("previsaoTransferencia")) add(current.getString("previsaoTransferencia"))
        }
        return LiturgyDay(
            title = current.displayTitle(),
            year = current.getString("anoDominical"),
            celebration = current.optString("id", "dia"),
            options = options,
            detail = detail.joinToString(" · "),
            source = current.optString("fonte").takeIf { it.startsWith("https://") },
            notices = notices,
            masses = masses,
            forms = forms,
            easterVigil = current.getString("chave") == "quaresma.6.6",
        )
    }

    private fun JSONObject.displayTitle() = if (getString("chave") == "quaresma.6.4") "Quinta-feira Santa"
        else getString("titulo").removeSuffix(" — Ano ${getString("anoDominical")}")
}
