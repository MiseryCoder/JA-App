package mihon.feature.library.genres

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.core.common.preference.TriState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The type and genre part of the library filter: a chip per genre the library's entries list, with how many list
 * it. Chips cycle Any → Include → Exclude like every other filter. Long lists can be searched.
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
) {
    val types = genres.filter { it.isType }
    val others = genres.filterNot { it.isType }

    if (types.isNotEmpty()) {
        HeadingItem(MR.strings.genre_filter_type)
        ChipFlow {
            types.forEach { genre ->
                GenreChip(genre = genre, included = included, excluded = excluded, onToggle = onToggle)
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

    var query by rememberSaveable { mutableStateOf("") }
    if (others.size > FOLDED_COUNT) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(text = stringResource(MR.strings.genre_filter_search, others.size)) },
            leadingIcon = { Icon(imageVector = MaterialSymbols.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsItemsPaddings.Horizontal, vertical = SettingsItemsPaddings.Vertical),
        )
    }

    var showAll by rememberSaveable { mutableStateOf(false) }
    val searching = query.isNotBlank()
    // The most common ones first; any that's picked stays in view even when the rest are folded away
    val shown = when {
        searching -> others.filter { it.label.contains(query.trim(), ignoreCase = true) }
        showAll || others.size <= FOLDED_COUNT -> others
        else -> others.filterIndexed { index, genre ->
            index < FOLDED_COUNT || genre.key in included || genre.key in excluded
        }
    }
    ChipFlow {
        shown.forEach { genre ->
            GenreChip(genre = genre, included = included, excluded = excluded, onToggle = onToggle)
        }
        if (!searching && others.size > FOLDED_COUNT) {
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
    if (searching && shown.isEmpty()) {
        Text(
            text = stringResource(MR.strings.no_results_found),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal),
        )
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
        TextButton(
            onClick = onClear,
            modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal - 12.dp),
        ) {
            Text(text = stringResource(MR.strings.genre_filter_clear))
        }
    }
}

/**
 * Chips wrapping over as many lines as they need, with the settings' side padding.
 */
@Composable
fun ChipFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.padding(
            horizontal = SettingsItemsPaddings.Horizontal,
            vertical = SettingsItemsPaddings.Vertical,
        ),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        content()
    }
}

/**
 * A name for the category the type and genre filter would make, from the picked genres in chip order.
 */
fun suggestedCategoryName(genres: List<GenreCount>, included: Set<String>): String {
    return genres.filter { it.key in included }.joinToString(" + ") { it.label }
}

@Composable
fun SaveAsCategoryDialog(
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
    included: Set<String>,
    excluded: Set<String>,
    onToggle: (String) -> Unit,
) {
    TriStateChip(
        label = genre.label,
        count = genre.count,
        state = when (genre.key) {
            in included -> TriState.ENABLED_IS
            in excluded -> TriState.ENABLED_NOT
            else -> TriState.DISABLED
        },
        onClick = { onToggle(genre.key) },
    )
}

private const val FOLDED_COUNT = 24
