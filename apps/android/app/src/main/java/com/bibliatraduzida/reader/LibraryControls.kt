package com.bibliatraduzida.reader

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.bibliatraduzida.R
import com.bibliatraduzida.LocalConsentimento

@Composable
internal fun LibraryMenu(
    dark: Boolean,
    toggleTheme: () -> Unit,
    editions: () -> Unit,
    reader: (() -> Unit)? = null,
    edition: (() -> Unit)? = null,
    book: (() -> Unit)? = null,
    top: (() -> Unit)? = null,
    shareChapter: (() -> Unit)? = null,
    compare: (() -> Unit)? = null,
    extras: Int = 0,
    sources: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    if (expanded) PanelView("menu")
    val visible = remember(expanded) { arrayListOf<String>() }
    val updates = LocalTextMenu.current
    val liturgy = LocalOpenLiturgy.current
    val open = openSource()
    val colors = MaterialTheme.colorScheme
    if (compare != null && extras > 0) {
        val description = pluralStringResource(R.plurals.compare_count, extras, extras)
        // Em 200% o número precisa de mais largura que o ícone de tamanho fixo.
        Box(
            Modifier.testTag("compare-count").featureView("comparacao", "contador").semantics { contentDescription = description }
                .clip(RoundedCornerShape(50)).clickable(role = Role.Button) {
                    Usage.action("comparacao", "abrir", "contador")
                    compare()
                }
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("+$extras", style = MaterialTheme.typography.labelLarge, color = colors.primary, maxLines = 1,
                modifier = Modifier.background(colors.primaryContainer, RoundedCornerShape(12.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp))
        }
    }
    Box {
        val notice = stringResource(R.string.text_notice)
        IconButton({ expanded = true }, Modifier.testTag("open-menu").featureView("menu", "barra").semantics {
            if (updates.pending) stateDescription = notice
        }) {
            Icon(painterResource(R.drawable.ic_menu), stringResource(R.string.menu), tint = colors.primary)
        }
        if (updates.pending) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(7.dp)
                .background(colors.primary, RoundedCornerShape(50)))
        }
        DropdownMenu(
            expanded = expanded, onDismissRequest = { expanded = false },
            containerColor = colors.surface, tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp),
        ) {
            @Composable
            fun action(label: Int, drawable: Int, tag: String, click: () -> Unit, featured: Boolean = false) {
                val title = stringResource(label)
                val feature = when (tag) {
                    "go-liturgy" -> "liturgia"
                    "go-reader" -> "leitura"
                    "go-book" -> "indice_livro"
                    "go-edition" -> "indice_edicao"
                    "go-editions" -> "edicoes"
                    "go-top" -> "topo"
                    "compare" -> "comparacao"
                    "sources" -> "fontes"
                    "share-chapter" -> "compartilhar"
                    "text-updates" -> "atualizacoes"
                    "change-theme" -> "tema"
                    "privacy-policy" -> "privacidade"
                    else -> null
                }
                val modifier = if (featured) Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)
                    .clip(RoundedCornerShape(10.dp)).background(colors.primary) else Modifier
                DropdownMenuItem(
                    text = { Text(title, Modifier.padding(vertical = 6.dp),
                        style = if (featured) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(painterResource(drawable), null, Modifier.size(22.dp)) },
                    colors = MenuDefaults.itemColors(
                        textColor = if (featured) colors.surface else colors.onSurface,
                        leadingIconColor = if (featured) colors.surface else colors.primary,
                    ),
                    contentPadding = if (featured) PaddingValues(horizontal = 8.dp) else MenuDefaults.DropdownMenuItemContentPadding,
                    modifier = modifier.heightIn(min = 48.dp).testTag(tag).semantics { contentDescription = title }
                        .featureView(feature, "menu", if (expanded) visible else null),
                    onClick = {
                        expanded = false
                        when (feature) {
                            "liturgia", "indice_livro", "indice_edicao" -> Usage.navigate(feature, "abrir", "menu")
                            "leitura" -> Usage.navigate(feature, "retomar", "menu")
                            "topo" -> Usage.navigate(feature, "voltar", "menu")
                            "comparacao" -> Usage.action(feature, "abrir", "menu")
                        }
                        click()
                    },
                )
            }
            if (liturgy != null) action(R.string.liturgy_daily, R.drawable.ic_calendar, "go-liturgy", liturgy, featured = true)
            if (compare != null) action(R.string.compare, R.drawable.ic_compare, "compare", compare)
            if (sources != null) action(R.string.chapter_sources, R.drawable.ic_document, "sources", sources)
            if (shareChapter != null) action(R.string.share_chapter, R.drawable.ic_share, "share-chapter", shareChapter)
            if (compare != null || shareChapter != null) HorizontalDivider(color = colors.outlineVariant)
            if (reader != null) action(R.string.to_reader, R.drawable.ic_book, "go-reader", reader)
            if (book != null) action(R.string.book_index, R.drawable.ic_list, "go-book", book)
            if (edition != null) action(R.string.edition_index, R.drawable.ic_library, "go-edition", edition)
            action(R.string.all_editions, R.drawable.ic_grid, "go-editions", editions)
            if (top != null) action(R.string.page_top, R.drawable.ic_up, "go-top", top)
            HorizontalDivider(color = colors.outlineVariant)
            action(R.string.text_updates, R.drawable.ic_update, "text-updates", updates.open)
            action(if (dark) R.string.light_theme else R.string.dark_theme,
                if (dark) R.drawable.ic_sun else R.drawable.ic_moon, "change-theme", toggleTheme)
            LocalConsentimento.current?.let {
                action(R.string.usage_statistics, R.drawable.ic_statistics, "usage-statistics", it::abrir)
            }
            action(R.string.privacy_policy, R.drawable.ic_external, "privacy-policy",
                { open("https://bibliatraduzida.com/privacidade/") })
        }
    }
}

@Composable
internal fun IndexBar(
    title: String, dark: Boolean, toggleTheme: () -> Unit, reader: () -> Unit, back: () -> Unit, editions: () -> Unit,
    top: (() -> Unit)?, edition: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(back) {
            Icon(painterResource(R.drawable.ic_up), stringResource(R.string.back), Modifier.rotate(-90f), colors.primary)
        }
        Row(
            Modifier.weight(1f).then(if (edition != null)
                Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.edition_index), onClick = edition)
                else Modifier).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading),
                color = colors.onSurfaceVariant)
            if (edition != null) Icon(painterResource(R.drawable.ic_chevron), null,
                Modifier.padding(start = 4.dp).rotate(-90f), colors.primary)
        }
        IconButton({
            Usage.navigate("leitura", "retomar", "barra")
            reader()
        }, Modifier.testTag("index-reader").featureView("leitura", "barra")) {
            Icon(painterResource(R.drawable.ic_book), stringResource(R.string.to_reader), tint = colors.primary)
        }
        LibraryMenu(dark, toggleTheme, editions, reader, edition, top = top)
    }
    HorizontalDivider(color = colors.outlineVariant)
}

@Composable
internal fun SectionLabel(label: String, modifier: Modifier = Modifier) {
    Text(label.uppercase(), modifier.semantics { heading() }, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, letterSpacing = 1.45.sp),
        color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun IndexHeading(label: String, modifier: Modifier = Modifier) {
    Text(label, modifier.semantics { heading() }, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 29.sp))
}

@Composable
internal fun Segments(
    labels: List<String>, tags: List<String>, selected: Int,
    compact: List<String> = labels, icons: List<Int> = emptyList(), choose: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val small = maxWidth < with(LocalDensity.current) { 14.sp.toDp() * (if (icons.isEmpty()) 23.5f else 21f) }
        Row(Modifier.fillMaxWidth().selectableGroup().focusGroup().clip(RoundedCornerShape(14.dp))
            .background(colors.primaryContainer).padding(4.dp)) {
            labels.forEachIndexed { i, name ->
                val active = i == selected
                // Alternar o par de cores junto. A interpolação torna o texto ilegível no meio da troca.
                val background = if (active) colors.primary else colors.primaryContainer
                val ink = if (active) colors.background else colors.onSurfaceVariant
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                        .background(background).testTag(tags[i])
                        .selectable(active, role = Role.Tab) { if (!active) choose(i) }
                        .semantics { contentDescription = name }.padding(horizontal = 3.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!small && icons.isNotEmpty()) Icon(painterResource(icons[i]), null, Modifier.size(18.dp), ink)
                    Text(if (small) compact[i] else name, style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center, color = ink)
                }
            }
        }
    }
}

@Composable
private fun Book.countLabel(): String {
    val count = chapters.size
    return pluralStringResource(if (id == "salmos") R.plurals.psalm_count else R.plurals.picker_count, count, count)
}

// Uma única descrição por botão evita que a contagem esconda o nome do livro no TalkBack.
@Composable
internal fun Book.accessibleTitle() = stringResource(R.string.book_with_count, indexTitle, countLabel())

@Composable
internal fun ChapterCount(book: Book, modifier: Modifier = Modifier, short: Boolean = false) {
    if (short) Text(book.chapters.size.toString(), modifier,
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "lnum, tnum", fontSize = 14.sp))
    else IndexHeading(book.countLabel(), modifier)
}

internal fun Modifier.onEscape(close: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.key != Key.Escape) return@onPreviewKeyEvent false
    if (event.type == KeyEventType.KeyUp) close()
    true
}

@Composable
internal fun openSource(): (String) -> Unit {
    val context = LocalContext.current
    val pdf = LocalOpenPdf.current
    return remember(context, pdf) {
        { url ->
            val target = when {
                isSourcePdf(url) -> "pdf"
                url == "https://bibliatraduzida.com/privacidade/" -> "privacidade"
                url.startsWith("https://en.wikisource.org/") || url.startsWith("https://la.wikisource.org/") -> "wikisource"
                else -> "link_externo"
            }
            val source = if (target == "privacidade") "menu" else "fontes"
            Usage.navigate(target, "abrir", source)
            if (target == "pdf") {
                pdf(url)
            } else if (!context.hasNetwork()) {
                Usage.error(target, source, "sem_rede")
                Toast.makeText(context, R.string.source_offline, Toast.LENGTH_LONG).show()
            } else try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: ActivityNotFoundException) {
                Usage.error(target, source, "indisponivel")
                Toast.makeText(context, R.string.external_unavailable, Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
internal fun BackToTop(top: () -> Unit) {
    TextButton(top, Modifier.heightIn(min = 48.dp)) {
        Icon(painterResource(R.drawable.ic_up), null, Modifier.size(18.dp))
        Text(stringResource(R.string.top), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
    }
}
