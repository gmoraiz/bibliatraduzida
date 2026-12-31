package com.bibliatraduzida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bibliatraduzida.reader.openSource

internal val LocalConsentimento = compositionLocalOf<Consentimento?> { null }

@Composable
internal fun ComEstatisticas(preferencia: Consentimento?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalConsentimento provides preferencia, content = content)
    if (preferencia == null || !preferencia.aberta) return
    val open = openSource()
    Dialog(onDismissRequest = preferencia::fechar) {
        Surface(Modifier.widthIn(max = 560.dp), shape = MaterialTheme.shapes.extraLarge) {
            val type = MaterialTheme.typography
            val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.usage_statistics), Modifier.semantics { heading() },
                    style = type.titleLarge, color = MaterialTheme.colorScheme.primary)
                if (preferencia.escolha != null) {
                    Text(stringResource(if (preferencia.ativo) R.string.statistics_on else R.string.statistics_off),
                        style = type.titleMedium)
                }
                Text(stringResource(R.string.statistics_intro), style = type.bodyMedium)
                Text(stringResource(R.string.statistics_choice), style = type.bodyMedium)
                TextButton({ open("https://bibliatraduzida.com/privacidade/") }, button) {
                    Text(stringResource(R.string.privacy_policy))
                }
                OutlinedButton({ preferencia.escolher(false) }, button.testTag("statistics-decline")) {
                    Text(stringResource(if (preferencia.ativo) R.string.statistics_stop else R.string.statistics_decline))
                }
                if (!preferencia.ativo) {
                    OutlinedButton({ preferencia.escolher(true) }, button.testTag("statistics-accept")) {
                        Text(stringResource(R.string.statistics_accept))
                    }
                } else {
                    OutlinedButton(preferencia::fechar, button) { Text(stringResource(R.string.back)) }
                }
            }
        }
    }
}
