package mihon.feature.library.genres

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The type and genre part of the library filter: a chip per genre the library's entries list, with how many list
 * it. A tap includes the genre, a second tap excludes it and a third clears it.
 */
@Composable
fun GenreFilterSection(
    genres: List<GenreCount>,
    included: Set<String>,
    excluded: Set<String>,
    matchAll: Boolean,
    onToggle: (String) -> Unit,
    onMatchAllChange: (Boolean) -> Unit,
    onClear: () -> Unit,
    onSaveAsCategory: (name: String) -> Unit,
) {
    val types = genres.filter { it.isType }
    val others = genres.filterNot { it.isType }

    if (types.isNotEmpty()) {
        SettingsChipRow(MR.strings.genre_filter_type) {
            types.forEach { genre ->
                GenreChip(genre = genre, included = genre.key in included, excluded = genre.key in excluded) {
                    onToggle(genre.key)
                }
            }
        }
    }

    HeadingItem(MR.strings.genre_filter_genres)
    if (others.isEmpty()) {
        Text(
            text = stringResource(MR.strings.genre_filter_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal),
        )
        return
    }
    Text(
        text = stringResource(MR.strings.genre_filter_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal),
    )

    var showAll by rememberSaveable { mutableStateOf(false) }
    // The most common ones first; any that's picked stays in view even when the rest are folded away
    val shown = if (showAll || others.size <= FOLDED_COUNT) {
        others
    } else {
        others.filterIndexed { index, genre ->
            index < FOLDED_COUNT || genre.key in included || genre.key in excluded
        }
    }
    FlowRow(
        modifier = Modifier.padding(
            horizontal = SettingsItemsPaddings.Horizontal,
            vertical = SettingsItemsPaddings.Vertical,
        ),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        shown.forEach { genre ->
            GenreChip(genre = genre, included = genre.key in included, excluded = genre.key in excluded) {
                onToggle(genre.key)
            }
        }
        if (others.size > FOLDED_COUNT) {
            TextButton(onClick = { showAll = !showAll }) {
                Text(
                    text = if (showAll) {
                        stringResource(MR.strings.genre_filter_show_less)
                    } else {
                        stringResource(MR.strings.genre_filter_show_all, others.size)
                    },
                )
            }
        }
    }

    SettingsChipRow(MR.strings.genre_filter_match) {
        FilterChip(
            selected = !matchAll,
            onClick = { onMatchAllChange(false) },
            label = { Text(text = stringResource(MR.strings.genre_filter_match_any)) },
        )
        FilterChip(
            selected = matchAll,
            onClick = { onMatchAllChange(true) },
            label = { Text(text = stringResource(MR.strings.genre_filter_match_all)) },
        )
    }

    if (included.isNotEmpty() || excluded.isNotEmpty()) {
        var showSaveDialog by rememberSaveable { mutableStateOf(false) }
        Row(
            modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal - 12.dp),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            TextButton(onClick = { showSaveDialog = true }) {
                Text(text = stringResource(MR.strings.genre_filter_save_category))
            }
            TextButton(onClick = onClear) {
                Text(text = stringResource(MR.strings.genre_filter_clear))
            }
        }
        if (showSaveDialog) {
            // Suggest a name from the picked genres, in the order the chips show them
            val suggested = genres.filter { it.key in included }.joinToString(" + ") { it.label }
            SaveAsCategoryDialog(
                suggestedName = suggested,
                onDismiss = { showSaveDialog = false },
                onConfirm = { name ->
                    showSaveDialog = false
                    onSaveAsCategory(name)
                },
            )
        }
    }
}

@Composable
private fun SaveAsCategoryDialog(
    suggestedName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(suggestedName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(MR.strings.genre_filter_save_category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                Text(text = stringResource(MR.strings.genre_filter_save_category_info))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(MR.strings.name)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(text = stringResource(MR.strings.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
    )
}

@Composable
private fun GenreChip(
    genre: GenreCount,
    included: Boolean,
    excluded: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = included || excluded,
        onClick = onClick,
        label = { Text(text = "${genre.label} · ${genre.count}") },
        leadingIcon = when {
            included -> {
                { Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null, Modifier.size(18.dp)) }
            }
            excluded -> {
                { Icon(imageVector = MaterialSymbols.Rounded.Close, contentDescription = null, Modifier.size(18.dp)) }
            }
            else -> null
        },
        colors = if (excluded) {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            FilterChipDefaults.filterChipColors()
        },
    )
}

private const val FOLDED_COUNT = 24
