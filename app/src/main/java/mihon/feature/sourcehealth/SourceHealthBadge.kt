package mihon.feature.sourcehealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Schedule
import mihon.icons.materialsymbols.roundedfilled.Cancel
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import java.util.Locale

// Lighter on dark themes and darker on light ones so the words stay readable; icons tell them apart too
private val WorkingColorDark = Color(0xFF5FD68A)
private val SlowColorDark = Color(0xFFF2B94B)
private val WorkingColorLight = Color(0xFF2E7D32)
private val SlowColorLight = Color(0xFF9A5B00)

/**
 * One line with a source's health and its number of library entries, such as "✓ Working  3.2 s · 12 in library".
 * The state is a word with its own icon, so it doesn't rest on colour; the details after it are quieter.
 * Shows nothing when the source hasn't been checked and has nothing in the library.
 */
@Composable
fun SourceHealthBadge(
    health: SourceHealth?,
    libraryCount: Long,
    modifier: Modifier = Modifier,
) {
    if (health == null && libraryCount == 0L) return

    val details = buildList {
        if (health != null && health.status != SourceHealth.Status.BROKEN) {
            add(stringResource(MR.strings.source_health_seconds, formatSeconds(health.durationMillis)))
        }
        if (libraryCount > 0) {
            add(stringResource(MR.strings.source_health_in_library, libraryCount.toInt()))
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (health != null) {
            Icon(
                imageVector = health.status.icon(),
                contentDescription = null,
                tint = health.status.color(),
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(health.status.label()),
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = health.status.color(),
            )
            if (details.isNotEmpty()) Spacer(modifier = Modifier.width(4.dp))
        }
        if (details.isNotEmpty()) {
            Text(
                text = details.joinToString(" · "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Each state has its own shape as well as colour: a tick, a clock and a cross.
 */
internal fun SourceHealth.Status.icon(): ImageVector = when (this) {
    SourceHealth.Status.WORKING -> MaterialSymbols.RoundedFilled.CheckCircle
    SourceHealth.Status.SLOW -> MaterialSymbols.Rounded.Schedule
    SourceHealth.Status.BROKEN -> MaterialSymbols.RoundedFilled.Cancel
}

@Composable
internal fun SourceHealth.Status.color(): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (this) {
        SourceHealth.Status.WORKING -> if (dark) WorkingColorDark else WorkingColorLight
        SourceHealth.Status.SLOW -> if (dark) SlowColorDark else SlowColorLight
        SourceHealth.Status.BROKEN -> MaterialTheme.colorScheme.error
    }
}

internal fun SourceHealth.Status.label() = when (this) {
    SourceHealth.Status.WORKING -> MR.strings.source_health_working
    SourceHealth.Status.SLOW -> MR.strings.source_health_slow
    SourceHealth.Status.BROKEN -> MR.strings.source_health_broken
}

internal fun SourceHealth.Step.label() = when (this) {
    SourceHealth.Step.LIST -> MR.strings.source_health_step_list
    SourceHealth.Step.CHAPTERS -> MR.strings.source_health_step_chapters
    SourceHealth.Step.PAGES -> MR.strings.source_health_step_pages
    SourceHealth.Step.IMAGE -> MR.strings.source_health_step_image
}

internal fun formatSeconds(millis: Long): String = String.format(Locale.getDefault(), "%.1f", millis / 1000.0)
