package mihon.feature.sourcehealth

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceScreen
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import kotlinx.coroutines.launch
import mihon.feature.migration.list.MigrationListScreen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LazyColumnWithAction
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.secondaryItemAlpha

/**
 * Lists the sources shown in Browse, best first, with whether they work, how fast they are and how many library
 * entries they have, and checks them when asked.
 */
class SourceHealthScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val viewModel = metroViewModel<SourceHealthViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(MR.strings.source_health),
                    navigateUp = navigator::pop,
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { contentPadding ->
            when {
                state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
                state.items.isEmpty() -> EmptyScreen(
                    message = stringResource(MR.strings.source_health_empty),
                    modifier = Modifier.padding(contentPadding),
                )
                else -> {
                    val progress = state.progress
                    LazyColumnWithAction(
                        contentPadding = contentPadding,
                        actionLabel = if (progress != null) {
                            stringResource(MR.strings.source_health_stop, progress.done, progress.total)
                        } else {
                            stringResource(MR.strings.source_health_check_all)
                        },
                        onClickAction = if (progress != null) viewModel::stop else viewModel::checkAll,
                    ) {
                        item(key = "summary") {
                            Summary(state = state)
                        }
                        items(
                            items = state.items,
                            key = { it.source.id },
                        ) { item ->
                            SourceHealthItem(
                                item = item,
                                isChecking = item.source.name in progress?.checking.orEmpty(),
                                canCheck = progress == null,
                                onClick = {
                                    navigator.push(BrowseSourceScreen(item.source.id, Listing.Popular.query))
                                },
                                onClickCheck = { viewModel.check(item.source.id) },
                                onClickMigrate = {
                                    scope.launch {
                                        val mangaIds = viewModel.getLibraryMangaIds(item.source.id)
                                        if (mangaIds.isNotEmpty()) {
                                            navigator.push(
                                                MigrationListScreen(
                                                    mangaIds,
                                                    extraSearchQuery = null,
                                                    searchAllSources = true,
                                                ),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Summary(state: SourceHealthViewModel.State) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        ) {
            Text(
                text = stringResource(
                    MR.strings.source_health_summary,
                    state.count(SourceHealth.Status.WORKING),
                    state.count(SourceHealth.Status.SLOW),
                    state.count(SourceHealth.Status.BROKEN),
                    state.count(null),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            val progress = state.progress
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { if (progress.total == 0) 0f else progress.done.toFloat() / progress.total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MaterialTheme.padding.small),
                )
                if (progress.checking.isNotEmpty()) {
                    Text(
                        text = stringResource(MR.strings.source_health_checking, progress.checking.joinToString()),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = stringResource(MR.strings.source_health_info),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .secondaryItemAlpha()
                        .padding(top = MaterialTheme.padding.extraSmall),
                )
            }
            HorizontalDivider(modifier = Modifier.padding(top = MaterialTheme.padding.small))
        }
    }

    @Composable
    private fun SourceHealthItem(
        item: SourceHealthViewModel.Item,
        isChecking: Boolean,
        canCheck: Boolean,
        onClick: () -> Unit,
        onClickCheck: () -> Unit,
        onClickMigrate: () -> Unit,
    ) {
        val health = item.health
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SourceIcon(source = item.source, modifier = Modifier.size(40.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = MaterialTheme.padding.medium),
            ) {
                Text(
                    text = item.source.visualName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                when {
                    isChecking -> Text(
                        text = stringResource(MR.strings.source_health_checking_now),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    health == null -> Text(
                        text = stringResource(MR.strings.source_health_unchecked),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.secondaryItemAlpha(),
                    )
                    else -> Unit
                }
                if (!isChecking) {
                    SourceHealthBadge(health = health, libraryCount = item.libraryCount)
                }
                if (health?.status == SourceHealth.Status.BROKEN && !isChecking) {
                    val step = health.failedStep?.let { stringResource(it.label()) }.orEmpty()
                    Text(
                        text = stringResource(MR.strings.source_health_failed_at, step, health.error.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (health?.status == SourceHealth.Status.BROKEN && item.libraryCount > 0 && !isChecking) {
                    TextButton(onClick = onClickMigrate) {
                        Text(text = stringResource(MR.strings.source_health_migrate, item.libraryCount.toInt()))
                    }
                }
                if (health != null && !isChecking) {
                    Text(
                        text = stringResource(
                            MR.strings.source_health_checked_at,
                            DateUtils.getRelativeTimeSpanString(
                                health.checkedAt,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS,
                            ).toString(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.secondaryItemAlpha(),
                    )
                }
            }
            IconButton(onClick = onClickCheck, enabled = canCheck) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Refresh,
                    contentDescription = stringResource(MR.strings.source_health_check_source),
                )
            }
        }
    }
}
