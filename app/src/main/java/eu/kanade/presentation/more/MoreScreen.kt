package eu.kanade.presentation.more

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.JaIconTile
import eu.kanade.presentation.components.rememberSyncStatus
import eu.kanade.presentation.util.isTabletUi
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.sync.SyncWorker
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Help
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.CloudOff
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Eyeglasses2
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Storage
import mihon.icons.materialsymbols.rounded.Sync
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickSettings: () -> Unit,
    onClickAbout: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val columns = if (isTabletUi()) 3 else 2

    val downloadQueueState = downloadQueueStateProvider()
    val queueText = when (downloadQueueState) {
        DownloadQueueState.Stopped -> stringResource(MR.strings.more_tile_queue_idle)
        is DownloadQueueState.Paused -> {
            val pending = downloadQueueState.pending
            if (pending == 0) {
                stringResource(MR.strings.paused)
            } else {
                "${stringResource(MR.strings.paused)} • ${
                    pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
                }"
            }
        }
        is DownloadQueueState.Downloading -> {
            val pending = downloadQueueState.pending
            pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
        }
    }

    val tiles = listOf(
        Tile(
            stringResource(MR.strings.label_download_queue),
            queueText,
            MaterialSymbols.Rounded.Download,
            onClickDownloadQueue,
        ),
        Tile(
            stringResource(MR.strings.categories),
            stringResource(MR.strings.more_tile_categories),
            MaterialSymbols.AutoMirroredRounded.Label,
            onClickCategories,
        ),
        Tile(
            stringResource(MR.strings.label_stats),
            stringResource(MR.strings.more_tile_stats),
            MaterialSymbols.Rounded.QueryStats,
            onClickStats,
        ),
        Tile(
            stringResource(MR.strings.label_data_storage),
            stringResource(MR.strings.more_tile_data),
            MaterialSymbols.Rounded.Storage,
            onClickDataAndStorage,
        ),
        Tile(
            stringResource(MR.strings.label_settings),
            stringResource(MR.strings.more_tile_settings),
            MaterialSymbols.Rounded.Settings,
            onClickSettings,
        ),
        Tile(
            stringResource(MR.strings.pref_category_about),
            stringResource(MR.strings.more_tile_about),
            MaterialSymbols.Rounded.Info,
            onClickAbout,
        ),
        Tile(
            stringResource(MR.strings.label_help),
            stringResource(MR.strings.more_tile_help),
            MaterialSymbols.AutoMirroredRounded.Help,
        ) { uriHandler.openUri(Constants.URL_HELP) },
    )

    Scaffold { contentPadding ->
        ScrollbarLazyColumn(contentPadding = contentPadding) {
            item(key = "header") { MoreHeader() }
            item(key = "sync") { SyncCard(onOpenSettings = onClickDataAndStorage) }
            item(key = "quick") {
                QuickSettingsCard(
                    downloadedOnly = downloadedOnly,
                    onDownloadedOnlyChange = onDownloadedOnlyChange,
                    incognitoMode = incognitoMode,
                    onIncognitoModeChange = onIncognitoModeChange,
                )
            }
            tiles.chunked(columns).forEachIndexed { index, row ->
                item(key = "tiles-$index") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { tile ->
                            MoreTile(tile = tile, modifier = Modifier.weight(1f))
                        }
                        repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
            item(key = "bottom") { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
        }
    }
}

private data class Tile(
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun MoreHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_mihon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Column {
            Text(
                text = stringResource(MR.strings.label_more),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Google Drive sync: where it stands, with a button to sync right away or, when it's off, to set it up.
 */
@Composable
private fun SyncCard(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val status = rememberSyncStatus()
    val startedText = stringResource(MR.strings.sync_started)
    Surface(
        onClick = onOpenSettings,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(22.dp),
        color = when {
            status.failed -> MaterialTheme.colorScheme.errorContainer
            status.enabled -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            JaIconTile(
                icon = if (status.enabled) MaterialSymbols.Rounded.Sync else MaterialSymbols.Rounded.CloudOff,
                background = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                tint = if (status.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(MR.strings.pref_sync_google_drive),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = status.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (status.enabled) {
                FilledTonalButton(
                    onClick = {
                        SyncWorker.start(context)
                        Toast.makeText(context, startedText, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text(text = stringResource(MR.strings.sync_now))
                }
            } else {
                FilledTonalButton(onClick = onOpenSettings) {
                    Text(text = stringResource(MR.strings.sync_set_up))
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsCard(
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            QuickSwitch(
                title = stringResource(MR.strings.label_downloaded_only),
                subtitle = stringResource(MR.strings.downloaded_only_summary),
                icon = MaterialSymbols.Rounded.CloudOff,
                checked = downloadedOnly,
                onCheckedChange = onDownloadedOnlyChange,
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 70.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            QuickSwitch(
                title = stringResource(MR.strings.pref_incognito_mode),
                subtitle = stringResource(MR.strings.pref_incognito_mode_summary),
                icon = MaterialSymbols.Rounded.Eyeglasses2,
                checked = incognitoMode,
                onCheckedChange = onIncognitoModeChange,
            )
        }
    }
}

@Composable
private fun QuickSwitch(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(onClick = { onCheckedChange(!checked) }, color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            JaIconTile(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun MoreTile(
    tile: Tile,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = tile.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = 112.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            JaIconTile(
                icon = tile.icon,
                background = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tile.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
