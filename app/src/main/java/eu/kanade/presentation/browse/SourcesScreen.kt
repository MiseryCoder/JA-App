package eu.kanade.presentation.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.BaseSourceItem
import eu.kanade.presentation.components.JaCard
import eu.kanade.presentation.components.JaIconTile
import eu.kanade.presentation.components.ListSkeleton
import eu.kanade.presentation.components.ScreenStatusBanners
import eu.kanade.presentation.util.isTabletUi
import eu.kanade.presentation.util.relativeTimeSpanString
import eu.kanade.tachiyomi.ui.browse.source.SourcesViewModel
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.feature.sourcehealth.SourceHealth
import mihon.feature.sourcehealth.SourceHealthBadge
import mihon.feature.sourcehealth.color
import mihon.feature.sourcehealth.icon
import mihon.feature.sourcehealth.label
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Keep
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.roundedfilled.Keep
import tachiyomi.domain.source.model.Pin
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.plus
import tachiyomi.presentation.core.util.secondaryItemAlpha
import tachiyomi.source.local.isLocal

@Composable
fun SourcesScreen(
    state: SourcesViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    onClickHealth: () -> Unit = {},
    onCheckAllHealth: () -> Unit = {},
) {
    when {
        state.isLoading -> ListSkeleton(contentPadding = contentPadding)
        state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.source_empty_screen,
            modifier = Modifier.padding(contentPadding),
        )
        isTabletUi() -> SourcesGrid(
            state = state,
            contentPadding = contentPadding,
            onClickItem = onClickItem,
            onClickPin = onClickPin,
            onLongClickItem = onLongClickItem,
            onClickHealth = onClickHealth,
            onCheckAllHealth = onCheckAllHealth,
        )
        else -> {
            ScrollbarLazyColumn(
                contentPadding = contentPadding + topSmallPaddingValues,
            ) {
                item(key = "sources-status", contentType = "status") {
                    ScreenStatusBanners(offlineText = stringResource(MR.strings.browse_offline))
                }
                item(key = "source-health-summary", contentType = "health") {
                    SourceHealthSummaryCard(
                        items = state.items,
                        onClick = onClickHealth,
                        onCheckAll = onCheckAllHealth,
                        modifier = Modifier.animateItem(),
                    )
                }
                items(
                    items = state.items,
                    contentType = {
                        when (it) {
                            is SourceUiModel.Header -> "header"
                            is SourceUiModel.Item -> "item"
                        }
                    },
                    key = {
                        when (it) {
                            is SourceUiModel.Header -> it.hashCode()
                            is SourceUiModel.Item -> "source-${it.source.key()}"
                        }
                    },
                ) { model ->
                    when (model) {
                        is SourceUiModel.Header -> {
                            SourceHeader(
                                modifier = Modifier.animateItem(),
                                language = model.language,
                            )
                        }
                        is SourceUiModel.Item -> SourceItem(
                            modifier = Modifier.animateItem(),
                            source = model.source,
                            health = model.health,
                            libraryCount = model.libraryCount,
                            onClickItem = onClickItem,
                            onLongClickItem = onLongClickItem,
                            onClickPin = onClickPin,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The sources on a wide screen: two columns of cards, with each language's heading across both.
 */
@Composable
private fun SourcesGrid(
    state: SourcesViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source, Listing) -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    onClickHealth: () -> Unit,
    onCheckAllHealth: () -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = contentPadding + topSmallPaddingValues + PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "sources-status", span = { GridItemSpan(maxLineSpan) }, contentType = "status") {
            ScreenStatusBanners(offlineText = stringResource(MR.strings.browse_offline))
        }
        item(key = "source-health-summary", span = { GridItemSpan(maxLineSpan) }, contentType = "health") {
            SourceHealthSummaryCard(
                items = state.items,
                onClick = onClickHealth,
                onCheckAll = onCheckAllHealth,
                modifier = Modifier.animateItem(),
            )
        }
        items(
            items = state.items,
            span = {
                when (it) {
                    is SourceUiModel.Header -> GridItemSpan(maxLineSpan)
                    is SourceUiModel.Item -> GridItemSpan(1)
                }
            },
            contentType = {
                when (it) {
                    is SourceUiModel.Header -> "header"
                    is SourceUiModel.Item -> "item"
                }
            },
            key = {
                when (it) {
                    is SourceUiModel.Header -> it.hashCode()
                    is SourceUiModel.Item -> "source-${it.source.key()}"
                }
            },
        ) { model ->
            when (model) {
                is SourceUiModel.Header -> {
                    SourceHeader(
                        modifier = Modifier
                            .animateItem()
                            .padding(top = 8.dp),
                        language = model.language,
                    )
                }
                is SourceUiModel.Item -> Surface(
                    modifier = Modifier.animateItem(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    SourceItem(
                        source = model.source,
                        health = model.health,
                        libraryCount = model.libraryCount,
                        onClickItem = onClickItem,
                        onLongClickItem = onLongClickItem,
                        onClickPin = onClickPin,
                    )
                }
            }
        }
    }
}

/**
 * How the sources shown here did in their last health check, as one bar, with a way to check them again.
 */
@Composable
private fun SourceHealthSummaryCard(
    items: List<SourceUiModel>,
    onClick: () -> Unit,
    onCheckAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sources = items.filterIsInstance<SourceUiModel.Item>()
        .filterNot { it.source.isLocal() }
        .distinctBy { it.source.id }
    val counts = SourceHealth.Status.entries.associateWith { status -> sources.count { it.health?.status == status } }
    val unchecked = sources.count { it.health == null }
    val lastChecked = sources.mapNotNull { it.health?.checkedAt }.maxOrNull()

    JaCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            JaIconTile(icon = MaterialSymbols.Rounded.QueryStats)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = MaterialTheme.padding.small),
            ) {
                Text(text = stringResource(MR.strings.source_health), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (lastChecked != null) {
                        stringResource(MR.strings.source_health_checked_at, relativeTimeSpanString(lastChecked))
                    } else {
                        stringResource(MR.strings.source_health_unchecked)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onCheckAll) {
                Text(text = stringResource(MR.strings.source_health_check_all_short))
            }
        }
        if (lastChecked != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SourceHealth.Status.entries.forEach { status ->
                    val count = counts[status] ?: 0
                    if (count > 0) {
                        Row(
                            modifier = Modifier
                                .weight(count.toFloat())
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(status.color()),
                        ) {}
                    }
                }
                if (unchecked > 0) {
                    Row(
                        modifier = Modifier
                            .weight(unchecked.toFloat())
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    ) {}
                }
            }
            // A legend under the bar: each state with its icon, word and count
            val summary = stringResource(
                MR.strings.source_health_summary,
                counts[SourceHealth.Status.WORKING] ?: 0,
                counts[SourceHealth.Status.SLOW] ?: 0,
                counts[SourceHealth.Status.BROKEN] ?: 0,
                unchecked,
            )
            FlowRow(
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = summary },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SourceHealth.Status.entries.forEach { status ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = status.icon(),
                            contentDescription = null,
                            tint = status.color(),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${counts[status] ?: 0} ${stringResource(status.label()).lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = status.color(),
                        )
                    }
                }
                if (unchecked > 0) {
                    Text(
                        text = stringResource(MR.strings.source_health_unchecked_count, unchecked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            text = stringResource(MR.strings.sources_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourceHeader(
    language: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Text(
        text = LocaleHelper.getSourceDisplayName(language, context),
        modifier = modifier
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        style = MaterialTheme.typography.header,
    )
}

@Composable
private fun SourceItem(
    source: Source,
    health: SourceHealth?,
    libraryCount: Long,
    onClickItem: (Source, Listing) -> Unit,
    onLongClickItem: (Source) -> Unit,
    onClickPin: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseSourceItem(
        modifier = modifier,
        source = source,
        onClickItem = { onClickItem(source, Listing.Popular) },
        onLongClickItem = { onLongClickItem(source) },
        content = { _, sourceLangString ->
            Column(
                modifier = Modifier
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .weight(1f),
            ) {
                Text(
                    text = source.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (sourceLangString != null) {
                    Text(
                        modifier = Modifier.secondaryItemAlpha(),
                        text = sourceLangString,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SourceHealthBadge(health = health, libraryCount = libraryCount)
            }
        },
        action = {
            if (source.supportsLatest) {
                TextButton(onClick = { onClickItem(source, Listing.Latest) }) {
                    Text(
                        text = stringResource(MR.strings.latest_releases),
                        style = LocalTextStyle.current.copy(
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
            SourcePinButton(
                isPinned = Pin.Pinned in source.pin,
                onClick = { onClickPin(source) },
            )
        },
    )
}

@Composable
private fun SourcePinButton(
    isPinned: Boolean,
    onClick: () -> Unit,
) {
    val icon = if (isPinned) MaterialSymbols.RoundedFilled.Keep else MaterialSymbols.Rounded.Keep
    val tint = if (isPinned) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onBackground.copy(
            alpha = SECONDARY_ALPHA,
        )
    }
    val description = if (isPinned) MR.strings.action_unpin else MR.strings.action_pin
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            tint = tint,
            contentDescription = stringResource(description),
        )
    }
}

@Composable
fun SourceOptionsDialog(
    source: Source,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(text = source.visualName)
        },
        text = {
            Column {
                val textId = if (Pin.Pinned in source.pin) MR.strings.action_unpin else MR.strings.action_pin
                Text(
                    text = stringResource(textId),
                    modifier = Modifier
                        .clickable(onClick = onClickPin)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                )
                if (!source.isLocal()) {
                    Text(
                        text = stringResource(MR.strings.action_disable),
                        modifier = Modifier
                            .clickable(onClick = onClickDisable)
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    )
                }
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = {},
    )
}

sealed interface SourceUiModel {
    data class Item(
        val source: Source,
        val health: SourceHealth? = null,
        val libraryCount: Long = 0L,
    ) : SourceUiModel
    data class Header(val language: String) : SourceUiModel
}
