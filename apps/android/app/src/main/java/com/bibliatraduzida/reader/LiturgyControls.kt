package com.bibliatraduzida.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bibliatraduzida.R

internal enum class LiturgyPanel { DATE, CELEBRATIONS, MASSES, SECTIONS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiturgyBar(
    date: String, day: LiturgyDay?, edition: Edition, dark: Boolean, toggle: () -> Unit,
    editions: () -> Unit, reader: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    TopAppBar(
        title = {
            Column {
                val title = if (day == null) stringResource(R.string.liturgy_daily) else
                    stringResource(R.string.liturgy_cycle, day.year)
                Text(title, Modifier.semantics { heading() }, color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium)
                Text(edition.name, style = MaterialTheme.typography.bodySmall, color = colors.secondary)
            }
        },
        actions = {
            LiturgyReminderButton()
            if (day != null) IconButton({
                val choice = if (day.options.isNotEmpty()) "&celebracao=${day.celebration}" else ""
                Usage.action("compartilhar", "iniciar", "liturgia")
                context.shareText(day.title, "https://bibliatraduzida.com/liturgia/?data=$date$choice", "liturgia")
            }, Modifier.featureView("compartilhar", "liturgia")) {
                Icon(painterResource(R.drawable.ic_share), stringResource(R.string.liturgy_share), tint = colors.primary)
            }
            CompositionLocalProvider(LocalOpenLiturgy provides null) {
                LibraryMenu(dark, toggle, editions, reader)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background),
        windowInsets = WindowInsets(0, 0, 0, 0),
        expandedHeight = barHeight(),
    )
}

@Composable
private fun DateLabel(date: String, wide: Boolean) {
    val label = remember(date) { liturgyDateLabel(date) }
    val type = MaterialTheme.typography
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        // Usar a caixa alta do livro apenas quando a data inteira cabe entre as setas.
        val upper = label.uppercase()
        val bookStyle = remember(measurer, upper, constraints.maxWidth, type.labelLarge) {
            listOf(2.sp, 1.sp, 0.5.sp, 0.sp).firstNotNullOfOrNull { spacing ->
                val style = type.labelLarge.copy(letterSpacing = spacing)
                style.takeIf { measurer.measure(upper, style, softWrap = false).size.width <= constraints.maxWidth }
            }
        }
        Text(if (bookStyle != null) upper else label, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
            style = bookStyle ?: type.titleMedium.copy(fontSize = if (wide) 16.sp else 15.sp, lineBreak = LineBreak.Heading))
    }
}

@Composable
internal fun LiturgyHeading(
    date: String, day: LiturgyDay?, mass: String, wide: Boolean, showToday: Boolean, notice: Int?,
    changeDate: (String) -> Unit, today: () -> Unit, panel: (LiturgyPanel) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val previous = remember(date) { liturgyOffset(date, -1) }
    val next = remember(date) { liturgyOffset(date, 1) }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (showToday) TextButton(today, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.liturgy_new_day), style = type.labelLarge, textAlign = TextAlign.Center)
        }
        Row(Modifier.widthIn(max = 424.dp).fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton({ previous?.let(changeDate) }, Modifier.testTag("liturgy-previous"), enabled = previous != null) {
                Icon(painterResource(R.drawable.ic_chevron), stringResource(R.string.liturgy_previous),
                    Modifier.size(24.dp).rotate(90f), if (previous == null) colors.outline else colors.primary)
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).testTag("liturgy-date").featureView("calendario", "liturgia")
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.liturgy_choose_date)) {
                    panel(LiturgyPanel.DATE)
                }.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                DateLabel(date, wide)
            }
            IconButton({ next?.let(changeDate) }, Modifier.testTag("liturgy-next"), enabled = next != null) {
                Icon(painterResource(R.drawable.ic_chevron), stringResource(R.string.liturgy_next),
                    Modifier.size(24.dp).rotate(-90f), if (next == null) colors.outline else colors.primary)
            }
        }
        if (day != null) {
            Text(day.title, Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)
                .testTag("liturgy-title").semantics { heading() }, textAlign = TextAlign.Center,
                style = type.headlineMedium.copy(lineBreak = LineBreak.Heading))
            if (day.detail.isNotBlank()) Text(day.detail, Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                style = type.bodyMedium, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                color = colors.onSurfaceVariant)
            if (day.source != null) LiturgySource(stringResource(R.string.liturgy_source), day.source)
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.Center) {
                if (day.options.isNotEmpty()) ChoiceButton(stringResource(R.string.liturgy_others), "liturgy-others") {
                    panel(LiturgyPanel.CELEBRATIONS)
                }
                if (day.masses.size > 1) ChoiceButton(day.masses.getValue(mass), "liturgy-mass") {
                    panel(LiturgyPanel.MASSES)
                }
            }
            day.notices.forEach { LiturgyNotice(it) }
        }
        if (notice != null) LiturgyNotice(stringResource(notice))
    }
}

@Composable
internal fun LiturgyNotice(message: String, retry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)).padding(14.dp)) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (retry != null) TextButton(retry, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.retry), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun LiturgySource(label: String, url: String = "https://liturgiadiaria.edicoescnbb.com.br/") {
    val open = openSource()
    TextButton({
        Usage.action("fonte_liturgia", "abrir", "liturgia")
        open(url)
    }, Modifier.heightIn(min = 48.dp).featureView("fonte_liturgia", "liturgia")) {
        Text(label, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center)
        Icon(painterResource(R.drawable.ic_external), null, Modifier.padding(start = 6.dp).size(17.dp))
    }
}

@Composable
private fun ChoiceButton(title: String, tag: String, action: () -> Unit) {
    val feature = when (tag) {
        "liturgy-others" -> "celebracao"
        "liturgy-mass" -> "missa"
        else -> "leituras"
    }
    TextButton(action, Modifier.testTag(tag).heightIn(min = 48.dp).featureView(feature, "liturgia"),
        contentPadding = PaddingValues(8.dp)) {
        Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Icon(painterResource(R.drawable.ic_chevron), null, Modifier.padding(start = 4.dp))
    }
}

@Composable
internal fun ReadingShortcuts(titles: List<String>, active: Int, more: () -> Unit, jump: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().background(colors.background)
        .padding(horizontal = 16.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        // A lista também protege os nomes das leituras no zoom de texto do sistema.
        if (titles.size > 5 || maxWidth < with(LocalDensity.current) { 14.sp.toDp() * (titles.size * 5.7f) }) {
            ChoiceButton(pluralStringResource(R.plurals.liturgy_sections, titles.size, titles.size), "liturgy-sections", more)
        } else {
            val labels = titles.map { it.removeSuffix(" responsorial") }
            Row(Modifier.fillMaxWidth().selectableGroup().background(colors.primaryContainer, RoundedCornerShape(14.dp))
                .padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                labels.forEachIndexed { i, label ->
                    val selected = active == i
                    Box(Modifier.weight(label.length.coerceAtLeast(6).toFloat()).clip(RoundedCornerShape(10.dp))
                        .then(if (selected) Modifier.background(colors.primary) else Modifier)
                        .testTag("liturgy-tab-$i").featureView(sectionName(titles[i]), "abas")
                        .selectable(selected, role = Role.Tab) { jump(i) }
                        .heightIn(min = 48.dp).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                            color = if (selected) colors.background else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiturgyChoices(
    title: String, choices: List<LiturgyChoice>, current: String, dismiss: () -> Unit, select: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val window = LocalWindowInfo.current.containerDpSize
    val content = @Composable {
        Column(Modifier.fillMaxWidth().heightIn(max = window.height * .82f)
            .semantics { paneTitle = title }.onEscape(dismiss).testTag("liturgy-choices")) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                IconButton(dismiss) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.picker_close), tint = colors.primary)
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup().padding(vertical = 8.dp)) {
                for (item in choices) {
                    val selected = item.id == current
                    Row(Modifier.fillMaxWidth().testTag("liturgy-choice-${item.id}")
                        .selectable(selected, role = Role.RadioButton) { select(item.id) }
                        .heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected, onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.secondary))
                        Column {
                            Text(item.title, style = if (selected) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.bodyMedium, color = if (selected) colors.primary else colors.onSurface)
                            if (item.detail.isNotBlank()) Text(item.detail,
                                style = MaterialTheme.typography.bodySmall, color = colors.secondary)
                        }
                    }
                }
            }
        }
    }
    if (window.width >= 600.dp) Dialog(onDismissRequest = dismiss) {
        Surface(shape = RoundedCornerShape(18.dp), color = colors.surface) {
            Box(Modifier.padding(vertical = 10.dp)) { content() }
        }
    } else ModalBottomSheet(onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface, contentColor = colors.onSurface, tonalElevation = 0.dp) {
        content()
    }
}
