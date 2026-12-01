package mihon.feature.recommended

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.secondaryItemAlpha

/**
 * Lists the recommended stores and extensions that aren't on this device, all ticked, for the user to pick from.
 */
@Composable
fun RecommendedSetupDialog(
    setup: RecommendedSetup,
    onConfirm: (RecommendedSetup) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var unselectedStores by remember { mutableStateOf(emptySet<String>()) }
    var unselectedExtensions by remember { mutableStateOf(emptySet<String>()) }
    val selected = RecommendedSetup(
        stores = setup.stores.filter { it.url !in unselectedStores },
        extensions = setup.extensions.filter { it.pkgName !in unselectedExtensions },
    )
    val selectedCount = selected.stores.size + selected.extensions.size

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(text = stringResource(MR.strings.recommended_setup))
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Text(
                        text = stringResource(MR.strings.recommended_setup_message),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                    )
                }
                if (setup.stores.isNotEmpty()) {
                    item {
                        SectionHeader(text = stringResource(MR.strings.recommended_setup_stores))
                    }
                    items(items = setup.stores, key = { "store-${it.url}" }) { store ->
                        SelectableRow(
                            title = store.name.ifBlank { store.url },
                            subtitle = store.url,
                            isSelected = store.url !in unselectedStores,
                            onClick = { unselectedStores = unselectedStores.toggle(store.url) },
                        )
                    }
                }
                if (setup.extensions.isNotEmpty()) {
                    item {
                        SectionHeader(text = stringResource(MR.strings.recommended_setup_extensions))
                    }
                    items(items = setup.extensions, key = { "extension-${it.pkgName}" }) { extension ->
                        SelectableRow(
                            title = extension.name.ifBlank { extension.pkgName },
                            subtitle = extension.lang.uppercase().ifBlank { null },
                            isSelected = extension.pkgName !in unselectedExtensions,
                            onClick = { unselectedExtensions = unselectedExtensions.toggle(extension.pkgName) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected) },
                enabled = selectedCount > 0,
            ) {
                Text(text = stringResource(MR.strings.recommended_setup_add, selectedCount))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_not_now))
            }
        },
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = MaterialTheme.padding.small),
    )
}

@Composable
private fun SelectableRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isSelected, onCheckedChange = { onClick() })
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.secondaryItemAlpha(),
                )
            }
        }
    }
}

private fun Set<String>.toggle(value: String): Set<String> = if (value in this) this - value else this + value
