package mihon.feature.library.genres

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.rounded.Check
import tachiyomi.core.common.preference.TriState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The library filter's one control: Any → Include → Exclude, used alike for status, type and genre.
 * Each state has its own mark (none, a tick, a minus) and is spoken by screen readers, so colour and the line through
 * an excluded label only back it up.
 */
@Composable
fun TriStateChip(
    label: String,
    state: TriState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    enabled: Boolean = true,
) {
    val stateText = stringResource(
        when (state) {
            TriState.DISABLED -> MR.strings.filter_state_any
            TriState.ENABLED_IS -> MR.strings.filter_state_included
            TriState.ENABLED_NOT -> MR.strings.filter_state_excluded
        },
    )
    val excluded = state == TriState.ENABLED_NOT
    FilterChip(
        selected = state != TriState.DISABLED,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { stateDescription = stateText },
        label = {
            Text(
                text = if (count != null) "$label · $count" else label,
                textDecoration = if (excluded) TextDecoration.LineThrough else null,
            )
        },
        leadingIcon = when (state) {
            TriState.ENABLED_IS -> {
                { Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null, Modifier.size(18.dp)) }
            }
            TriState.ENABLED_NOT -> {
                { MinusMark() }
            }
            TriState.DISABLED -> null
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

/**
 * A short bar standing in for a minus icon.
 */
@Composable
private fun MinusMark() {
    Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(width = 11.dp, height = 2.5.dp)
                .background(LocalContentColor.current, RoundedCornerShape(2.dp)),
        )
    }
}

/**
 * A small key at the top of the filter showing how every chip cycles.
 */
@Composable
fun TriStateKey(modifier: Modifier = Modifier) {
    val description = stringResource(MR.strings.filter_key_a11y)
    Column(
        modifier = modifier
            .padding(horizontal = SettingsItemsPaddings.Horizontal, vertical = SettingsItemsPaddings.Vertical)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(MR.strings.filter_key_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            TriStateChip(label = stringResource(MR.strings.filter_state_any), state = TriState.DISABLED, onClick = {})
            Arrow()
            TriStateChip(
                label = stringResource(MR.strings.filter_state_include),
                state = TriState.ENABLED_IS,
                onClick = {},
            )
            Arrow()
            TriStateChip(
                label = stringResource(MR.strings.filter_state_exclude),
                state = TriState.ENABLED_NOT,
                onClick = {},
            )
        }
    }
}

@Composable
private fun Arrow() {
    Icon(
        imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
    )
}
