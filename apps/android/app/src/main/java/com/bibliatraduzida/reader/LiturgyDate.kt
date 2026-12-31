package com.bibliatraduzida.reader

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private val weekdays = listOf("Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado")
private val months = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
private val isoDate = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}""")
private val years = 1970..9999
private fun two(value: Int) = value.toString().padStart(2, '0')
private fun Calendar.iso() = "${get(Calendar.YEAR)}-${two(get(Calendar.MONTH) + 1)}-${two(get(Calendar.DAY_OF_MONTH))}"

// Só a escolha de hoje depende do fuso do aparelho. Dias civis continuam consecutivos
// mesmo quando o relógio local adianta à meia-noite ou pula uma data.
internal fun liturgyToday(): String = GregorianCalendar().iso()

private fun civilDate(date: String): Calendar? {
    if (!isoDate.matches(date) || date.take(4).toInt() !in years) return null
    return GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(date.take(4).toInt(), date.substring(5, 7).toInt() - 1, date.takeLast(2).toInt())
    }.takeIf { it.iso() == date }
}

internal fun validLiturgyDate(date: String) = civilDate(date) != null

internal fun liturgyOffset(date: String, days: Int): String? {
    val calendar = civilDate(date) ?: return null
    calendar.add(Calendar.DAY_OF_MONTH, days)
    return calendar.iso().takeIf { calendar.get(Calendar.YEAR) in years && calendar.get(Calendar.ERA) == GregorianCalendar.AD }
}

private fun dateLabel(weekday: Int, day: Int, month: Int, year: Int) =
    "${weekdays[weekday]}, $day de ${months[month]} de $year"

internal fun liturgyDateLabel(date: String): String = requireNotNull(civilDate(date)).run {
    dateLabel(get(Calendar.DAY_OF_WEEK) - 1, get(Calendar.DAY_OF_MONTH), get(Calendar.MONTH), get(Calendar.YEAR))
}

@Composable
internal fun LiturgyDatePicker(date: String, today: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    // A leitura e o campo numérico usam dia/mês/ano mesmo em aparelhos em outro idioma.
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val localized = remember(context, configuration) {
        context.createConfigurationContext(Configuration(configuration).apply { setLocale(Locale.forLanguageTag("pt-BR")) })
    }
    CompositionLocalProvider(LocalConfiguration provides localized.resources.configuration) {
        CalendarDialog(localized, date, today, onDismiss, onSelect)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDialog(localized: Context, date: String, today: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    // O DatePicker usa meia-noite UTC. A conversão local mudaria o dia no Brasil.
    val initial = remember(date) { requireNotNull(civilDate(date)).timeInMillis }
    val state = rememberDatePickerState(initialSelectedDateMillis = initial, yearRange = years)
    val palette = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val colors = DatePickerDefaults.colors(
        containerColor = palette.background,
        selectedDayContentColor = palette.background,
        selectedYearContentColor = palette.background,
        dividerColor = palette.outlineVariant,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss, modifier = Modifier.testTag("liturgy-calendar"),
        colors = colors, tonalElevation = 0.dp,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { millis ->
                    onSelect(GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }.iso())
                }
            }, Modifier.testTag("liturgy-confirm"), enabled = state.selectedDateMillis != null) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            Row {
                TextButton({ Usage.action("calendario", "hoje", "liturgia"); onSelect(today) }, Modifier.testTag("liturgy-today")) {
                    Text(stringResource(R.string.liturgy_go_today))
                }
                TextButton({ Usage.action("calendario", "cancelar", "liturgia"); onDismiss() }) { Text(stringResource(R.string.text_cancel)) }
            }
        },
    ) {
        CompositionLocalProvider(
            LocalContext provides localized, LocalConfiguration provides localized.resources.configuration,
            LocalResources provides localized.resources,
        ) {
            MaterialTheme(typography = type.copy(
                headlineLarge = type.headlineLarge.copy(fontSize = type.bodyLarge.fontSize, lineHeight = type.bodyLarge.lineHeight),
                labelMedium = type.bodySmall, labelSmall = type.bodySmall, bodyLarge = type.bodyMedium,
            )) {
                DatePicker(state = state, colors = colors)
            }
        }
    }
}
