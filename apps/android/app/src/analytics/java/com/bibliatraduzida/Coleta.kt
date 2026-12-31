package com.bibliatraduzida

import android.content.Context
import androidx.core.os.bundleOf
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import java.io.File

internal fun criarConsentimento(context: Context): Consentimento {
    // A escolha é local a esta instalação. Não restaurar o aceite de um backup.
    return Consentimento(File(context.noBackupFilesDir, "estatisticas-v1")) {
        checkNotNull(FirebaseApp.initializeApp(context))
        ColetaFirebase(FirebaseAnalytics.getInstance(context), File(context.noBackupFilesDir, "ultimo-dia"))
    }
}

private class ColetaFirebase(private val ga: FirebaseAnalytics, private val arquivo: File) : Coletor {
    private fun semIdentificadores() = mapOf(
        ConsentType.ANALYTICS_STORAGE to ConsentStatus.DENIED,
        ConsentType.AD_STORAGE to ConsentStatus.DENIED,
        ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
        ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
    )

    init {
        ga.setConsent(semIdentificadores())
        ga.setAnalyticsCollectionEnabled(true)
    }

    private var verificado = -1L

    // O dia fica no aparelho. Somente o intervalo categorizado vai ao GA4.
    @Synchronized
    private fun retorno() {
        val dia = System.currentTimeMillis() / 86400000
        if (dia == verificado) return
        verificado = dia
        val anterior = runCatching { arquivo.readText().toLong() }.getOrNull()
        if (anterior == dia) return
        val faixa = when {
            anterior == null || anterior > dia -> "primeira"
            dia - anterior == 1L -> "ontem"
            dia - anterior <= 7 -> "semana"
            dia - anterior <= 30 -> "mes"
            else -> "mais_de_mes"
        }
        arquivo.writeText(dia.toString())
        ga.logEvent("visita_diaria", bundleOf("recurso" to "retorno", "etapa" to faixa, "origem" to "app"))
    }

    override fun registrar(evento: String, recurso: String, etapa: String, origem: String) {
        if (evento == "tela_aberta") {
            runCatching { retorno() }
            ga.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundleOf(
                FirebaseAnalytics.Param.SCREEN_NAME to recurso,
                FirebaseAnalytics.Param.SCREEN_CLASS to "Leitor",
            ))
        }
        ga.logEvent(evento, bundleOf("recurso" to recurso, "etapa" to etapa, "origem" to origem))
    }

    override fun revogar() {
        ga.setAnalyticsCollectionEnabled(false)
        ga.setConsent(semIdentificadores())
        ga.resetAnalyticsData()
        arquivo.delete()
    }
}
