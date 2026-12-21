package com.bibliatraduzida.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliatraduzida.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComparisonPicker(
    state: ReaderState, change: (List<String>) -> Unit, dismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val title = stringResource(R.string.compare)
    val primary = state.editions.first { it.id == state.location.editionId }
    val others = state.editions - primary
    val selected = state.compared
    val all = when (selected.size) {
        0 -> ToggleableState.Off
        others.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    ModalBottomSheet(
        onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 560.dp, containerColor = colors.surface, contentColor = colors.onSurface,
        tonalElevation = 0.dp, modifier = Modifier.semantics { paneTitle = title }.onEscape(dismiss),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = LocalWindowInfo.current.containerDpSize.height * .87f)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_compare), null, tint = colors.primary)
                Text(title, Modifier.weight(1f).padding(horizontal = 10.dp).semantics { heading() },
                    style = type.titleMedium.copy(fontSize = 19.sp, lineHeight = 27.sp))
                IconButton(dismiss, Modifier.testTag("compare-close")) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.picker_close))
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.compare_primary, primary.name), Modifier.padding(start = 10.dp, bottom = 12.dp),
                    style = type.bodySmall, color = colors.secondary)
                Option("all", stringResource(R.string.compare_all), all) {
                    change(if (all == ToggleableState.On) emptyList() else others.map { it.id })
                }
                others.forEach { edition ->
                    val active = edition.id in selected
                    Option(edition.id, edition.name, ToggleableState(active)) {
                        change(if (active) selected - edition.id else selected + edition.id)
                    }
                    if (active && state.comparison?.chapters?.containsKey(edition.id) == false) {
                        Text(stringResource(R.string.compare_error, edition.name), Modifier.padding(horizontal = 12.dp),
                            style = type.bodySmall, color = colors.error)
                    }
                }
                HorizontalDivider(Modifier.padding(top = 6.dp), color = colors.outlineVariant)
                Text(stringResource(R.string.compare_hint), Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    style = type.bodySmall, color = colors.secondary)
                if (selected.isNotEmpty()) {
                    TextButton({ change(emptyList()); dismiss() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .testTag("compare-stop")) {
                        Text(stringResource(R.string.compare_stop), style = type.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
            Button(dismiss, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
                .heightIn(min = 50.dp).testTag("compare-done"),
                colors = ButtonDefaults.buttonColors(contentColor = colors.surface)) {
                Text(if (selected.isEmpty()) stringResource(R.string.compare_done)
                    else pluralStringResource(R.plurals.compare_read, selected.size + 1, selected.size + 1),
                    style = type.titleMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Option(id: String, label: String, state: ToggleableState, change: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val all = id == "all"
    val checked = state == ToggleableState.On
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(if (all) colors.primaryContainer else colors.surface)
        .testTag("compare-$id").triStateToggleable(state, role = Role.Checkbox, onClick = change)
        .heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        TriStateCheckbox(state, onClick = null, colors = CheckboxDefaults.colors(
            checkmarkColor = colors.surface, uncheckedColor = colors.secondary))
        Text(label, Modifier.padding(start = 14.dp), style = if (all || checked) type.titleMedium else type.bodyMedium,
            color = if (checked) colors.primary else colors.onSurface)
    }
}
