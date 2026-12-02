package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.util.relativeTimeSpanString
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/**
 * Where Google Drive sync stands, for the cards and the tablet bar that show it.
 *
 * @param text a line saying whether it's on, when it last ran or why it failed.
 * @param shortText a word or two for tight spots, such as "Synced 2 min ago".
 */
data class SyncStatus(
    val enabled: Boolean,
    val failed: Boolean,
    val text: String,
    val shortText: String,
)

@Composable
fun rememberSyncStatus(): SyncStatus {
    val syncPreferences = LocalContext.current.appGraph.syncPreferences
    val enabled by remember { syncPreferences.enabled }.collectAsState()
    val lastSync by remember { syncPreferences.lastSyncTimestamp }.collectAsState()
    val lastError by remember { syncPreferences.lastError }.collectAsState()

    val failed = enabled && lastError.isNotEmpty()
    val ago = if (lastSync > 0L) relativeTimeSpanString(lastSync) else ""
    val text = when {
        !enabled -> stringResource(MR.strings.settings_sync_off)
        failed -> stringResource(MR.strings.sync_last_error, lastError)
        lastSync <= 0L -> stringResource(MR.strings.settings_sync_never)
        else -> stringResource(MR.strings.sync_last_synced, ago)
    }
    val shortText = when {
        !enabled -> stringResource(MR.strings.sync_short_off)
        failed -> stringResource(MR.strings.sync_short_failed)
        lastSync <= 0L -> stringResource(MR.strings.sync_short_on)
        else -> stringResource(MR.strings.sync_short_synced)
    }
    return SyncStatus(enabled = enabled, failed = failed, text = text, shortText = shortText)
}
