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
        ColetaFirebase(FirebaseAnalytics.getInstance(context))
    }
}

private class ColetaFirebase(private val ga: FirebaseAnalytics) : Coletor {
    private fun consentimento(armazenamento: ConsentStatus) = mapOf(
        ConsentType.ANALYTICS_STORAGE to armazenamento,
        ConsentType.AD_STORAGE to ConsentStatus.DENIED,
        ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
        ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
    )

    init {
        ga.setConsent(consentimento(ConsentStatus.GRANTED))
        ga.setAnalyticsCollectionEnabled(true)
    }

    override fun registrar(evento: String, recurso: String, etapa: String, origem: String) {
        if (evento == "tela_aberta") {
            ga.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundleOf(
                FirebaseAnalytics.Param.SCREEN_NAME to recurso,
                FirebaseAnalytics.Param.SCREEN_CLASS to "Leitor",
            ))
        }
        ga.logEvent(evento, bundleOf("recurso" to recurso, "etapa" to etapa, "origem" to origem))
    }

    override fun revogar() {
        ga.setAnalyticsCollectionEnabled(false)
        ga.setConsent(consentimento(ConsentStatus.DENIED))
        ga.resetAnalyticsData()
    }
}
