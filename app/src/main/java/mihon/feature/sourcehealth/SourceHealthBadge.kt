package mihon.feature.sourcehealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.Circle
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import java.util.Locale

private val WorkingColor = Color(0xFF43A047)
private val SlowColor = Color(0xFFFB8C00)

/**
 * One line with a source's health and its number of library entries, such as "● Working · 3.2 s · 12 in library".
 * Shows nothing when the source hasn't been checked and has nothing in the library.
 */
@Composable
fun SourceHealthBadge(
    health: SourceHealth?,
    libraryCount: Long,
    modifier: Modifier = Modifier,
) {
    if (health == null && libraryCount == 0L) return

    val parts = buildList {
        if (health != null) {
            add(stringResource(health.status.label()))
            if (health.status != SourceHealth.Status.BROKEN) {
                add(stringResource(MR.strings.source_health_seconds, formatSeconds(health.durationMillis)))
            }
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
                imageVector = MaterialSymbols.RoundedFilled.Circle,
                contentDescription = null,
                tint = health.status.color(),
                modifier = Modifier.size(8.dp),
            )
        }
        Text(
            text = parts.joinToString(" · "),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            color = if (health?.status == SourceHealth.Status.BROKEN) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
internal fun SourceHealth.Status.color(): Color {
    return when (this) {
        SourceHealth.Status.WORKING -> WorkingColor
        SourceHealth.Status.SLOW -> SlowColor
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
