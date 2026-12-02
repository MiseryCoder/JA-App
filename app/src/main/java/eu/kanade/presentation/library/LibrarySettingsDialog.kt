package eu.kanade.presentation.library

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.TabbedDialog
import eu.kanade.presentation.components.TabbedDialogPaddings
import eu.kanade.tachiyomi.ui.library.LibrarySettingsViewModel
import eu.kanade.tachiyomi.util.system.isReleaseBuildType
import eu.kanade.tachiyomi.util.system.toast
import mihon.feature.library.genres.ChipFlow
import mihon.feature.library.genres.GenreFilterSection
import mihon.feature.library.genres.SaveAsCategoryDialog
import mihon.feature.library.genres.TriStateChip
import mihon.feature.library.genres.TriStateKey
import mihon.feature.library.genres.suggestedCategoryName
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibrarySort
import tachiyomi.domain.library.model.sort
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.BaseSortItem
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.components.SortItem
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun LibrarySettingsDialog(
    onDismissRequest: () -> Unit,
    viewModel: LibrarySettingsViewModel,
    category: Category?,
    resultCount: Int? = null,
) {
    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabTitles = listOf(
            stringResource(MR.strings.action_filter),
            stringResource(MR.strings.action_sort),
            stringResource(MR.strings.action_display),
        ),
        footer = { page ->
            if (page == 0) {
                LibraryFilterActions(
                    viewModel = viewModel,
                    resultCount = resultCount,
                    onShowResults = onDismissRequest,
                )
            }
        },
    ) { page ->
        Column(
            modifier = Modifier
                .padding(vertical = TabbedDialogPaddings.Vertical)
                .verticalScroll(rememberScrollState()),
        ) {
            when (page) {
                0 -> LibraryFilterContent(
                    viewModel = viewModel,
                )
                1 -> SortPage(
                    category = category,
                    viewModel = viewModel,
                )
                2 -> DisplayPage(
                    viewModel = viewModel,
                )
            }
        }
    }
}

/**
 * The actions under the filter, fixed while the chips scroll: make a category of what the type and genre filter
 * shows, and close to see the results.
 *
 * @param onShowResults null where the filter stays open beside the library, as on a tablet.
 */
@Composable
fun LibraryFilterActions(
    viewModel: LibrarySettingsViewModel,
    resultCount: Int?,
    onShowResults: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val genres by viewModel.genresFlow.collectAsState()
    val includedGenres by viewModel.libraryPreferences.filterGenresIncluded.collectAsState()
    val excludedGenres by viewModel.libraryPreferences.filterGenresExcluded.collectAsState()
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }

    HorizontalDivider()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { showSaveDialog = true },
            enabled = includedGenres.isNotEmpty() || excludedGenres.isNotEmpty(),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .then(if (onShowResults == null) Modifier.weight(1f) else Modifier),
        ) {
            Text(text = stringResource(MR.strings.genre_filter_save_category))
        }
        if (onShowResults != null) {
            Button(
                onClick = onShowResults,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = if (resultCount != null) {
                        pluralStringResource(MR.plurals.filter_show_titles, resultCount, resultCount)
                    } else {
                        stringResource(MR.strings.filter_show_results)
                    },
                )
            }
        }
    }

    if (showSaveDialog) {
        SaveAsCategoryDialog(
            suggestedName = suggestedCategoryName(genres, includedGenres),
            onDismiss = { showSaveDialog = false },
            onConfirm = { name ->
                showSaveDialog = false
                viewModel.saveGenresAsCategory(name) { added ->
                    val message = if (added < 0) {
                        context.stringResource(MR.strings.genre_filter_save_category_failed)
                    } else {
                        context.pluralStringResource(MR.plurals.genre_filter_saved_category, added, added, name.trim())
                    }
                    context.toast(message)
                }
            },
        )
    }
}

/**
 * The filter as a panel beside the library on a tablet, so changes show straight away. It can be hidden from its
 * corner or with the filter button; sort and display open in the usual sheet.
 */
@Composable
fun LibraryFilterPanel(
    viewModel: LibrarySettingsViewModel,
    onHide: () -> Unit,
    onOpenSortAndDisplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(336.dp)
            .fillMaxHeight()
            .padding(end = 12.dp, bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(MR.strings.action_filter),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenSortAndDisplay) {
                    Text(text = stringResource(MR.strings.filter_sort_display))
                }
                IconButton(onClick = onHide) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = stringResource(MR.strings.filter_hide_panel),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                LibraryFilterContent(viewModel = viewModel)
            }
            LibraryFilterActions(viewModel = viewModel, resultCount = null, onShowResults = null)
        }
    }
}

/**
 * Every library filter as chips that cycle Any → Include → Exclude: status first, then type and genre.
 */
@Composable
fun ColumnScope.LibraryFilterContent(
    viewModel: LibrarySettingsViewModel,
) {
    val prefs = viewModel.libraryPreferences
    val filterDownloaded by prefs.filterDownloaded.collectAsState()
    val downloadedOnly by viewModel.preferences.downloadedOnly.collectAsState()
    val autoUpdateMangaRestrictions by prefs.autoUpdateMangaRestrictions.collectAsState()
    val filterUnread by prefs.filterUnread.collectAsState()
    val filterStarted by prefs.filterStarted.collectAsState()
    val filterBookmarked by prefs.filterBookmarked.collectAsState()
    val filterCompleted by prefs.filterCompleted.collectAsState()
    val filterIntervalCustom by prefs.filterIntervalCustom.collectAsState()
    val trackers by viewModel.trackersFlow.collectAsState()
    val genres by viewModel.genresFlow.collectAsState()
    val includedGenres by prefs.filterGenresIncluded.collectAsState()
    val excludedGenres by prefs.filterGenresExcluded.collectAsState()
    val genresMatchAll by prefs.filterGenresMatchAll.collectAsState()

    // label, state, toggle; the same list feeds the chips and the summary line
    val statusFilters = buildList<Triple<String, TriState, () -> Unit>> {
        add(
            Triple(
                stringResource(MR.strings.label_downloaded),
                if (downloadedOnly) TriState.ENABLED_IS else filterDownloaded,
                { viewModel.toggleFilter(LibraryPreferences::filterDownloaded) },
            ),
        )
        add(
            Triple(
                stringResource(MR.strings.action_filter_unread),
                filterUnread,
                { viewModel.toggleFilter(LibraryPreferences::filterUnread) },
            ),
        )
        add(
            Triple(
                stringResource(MR.strings.label_started),
                filterStarted,
                { viewModel.toggleFilter(LibraryPreferences::filterStarted) },
            ),
        )
        add(
            Triple(
                stringResource(MR.strings.action_filter_bookmarked),
                filterBookmarked,
                { viewModel.toggleFilter(LibraryPreferences::filterBookmarked) },
            ),
        )
        add(
            Triple(
                stringResource(MR.strings.completed),
                filterCompleted,
                { viewModel.toggleFilter(LibraryPreferences::filterCompleted) },
            ),
        )
        // TODO: re-enable when custom intervals are ready for stable
        if (!isReleaseBuildType && LibraryPreferences.MANGA_OUTSIDE_RELEASE_PERIOD in autoUpdateMangaRestrictions) {
            add(
                Triple(
                    stringResource(MR.strings.action_filter_interval_custom),
                    filterIntervalCustom,
                    { viewModel.toggleFilter(LibraryPreferences::filterIntervalCustom) },
                ),
            )
        }
    }
    val trackerFilters = trackers.map { service ->
        val state by prefs.filterTracking(service.id.toInt()).collectAsState()
        Triple(
            if (trackers.size == 1) stringResource(MR.strings.action_filter_tracked) else service.name,
            state,
            { viewModel.toggleTracker(service.id.toInt()) },
        )
    }

    TriStateKey()

    // What's on, in words
    val all = statusFilters + trackerFilters
    val genreLabels = genres.associate { it.key to it.label }
    val includedNames = all.filter { it.second == TriState.ENABLED_IS }.map { it.first } +
        includedGenres.mapNotNull { genreLabels[it] }
    val excludedNames = all.filter { it.second == TriState.ENABLED_NOT }.map { it.first } +
        excludedGenres.mapNotNull { genreLabels[it] }
    if (includedNames.isNotEmpty() || excludedNames.isNotEmpty()) {
        Row(
            modifier = Modifier.padding(start = SettingsItemsPaddings.Horizontal, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildString {
                    if (includedNames.isNotEmpty()) {
                        append(stringResource(MR.strings.filter_summary_including, includedNames.joinToString()))
                    }
                    if (includedNames.isNotEmpty() && excludedNames.isNotEmpty()) append(" · ")
                    if (excludedNames.isNotEmpty()) {
                        append(stringResource(MR.strings.filter_summary_excluding, excludedNames.joinToString()))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = viewModel::resetFilters) {
                Text(text = stringResource(MR.strings.action_reset))
            }
        }
    }

    HeadingItem(MR.strings.filter_status)
    ChipFlow {
        statusFilters.forEachIndexed { index, (label, state, toggle) ->
            TriStateChip(
                label = label,
                state = state,
                onClick = toggle,
                // "Downloaded only" in More already forces this one
                enabled = !(index == 0 && downloadedOnly),
            )
        }
    }
    if (trackerFilters.isNotEmpty()) {
        HeadingItem(MR.strings.action_filter_tracked)
        ChipFlow {
            trackerFilters.forEach { (label, state, toggle) ->
                TriStateChip(label = label, state = state, onClick = toggle)
            }
        }
    }

    GenreFilterSection(
        genres = genres,
        included = includedGenres,
        excluded = excludedGenres,
        matchAll = genresMatchAll,
        onToggle = viewModel::toggleGenre,
        onMatchAllChange = viewModel::setGenreMatchAll,
        onClear = viewModel::clearGenres,
    )
}

@Composable
private fun ColumnScope.SortPage(
    category: Category?,
    viewModel: LibrarySettingsViewModel,
) {
    val trackers by viewModel.trackersFlow.collectAsState()
    val sortingMode = category.sort.type
    val sortDescending = !category.sort.isAscending

    val options = remember(trackers.isEmpty()) {
        val trackerMeanPair = if (trackers.isNotEmpty()) {
            MR.strings.action_sort_tracker_score to LibrarySort.Type.TrackerMean
        } else {
            null
        }
        listOfNotNull(
            MR.strings.action_sort_alpha to LibrarySort.Type.Alphabetical,
            MR.strings.action_sort_total to LibrarySort.Type.TotalChapters,
            MR.strings.action_sort_last_read to LibrarySort.Type.LastRead,
            MR.strings.action_sort_last_manga_update to LibrarySort.Type.LastUpdate,
            MR.strings.action_sort_unread_count to LibrarySort.Type.UnreadCount,
            MR.strings.action_sort_latest_chapter to LibrarySort.Type.LatestChapter,
            MR.strings.action_sort_chapter_fetch_date to LibrarySort.Type.ChapterFetchDate,
            MR.strings.action_sort_date_added to LibrarySort.Type.DateAdded,
            trackerMeanPair,
            MR.strings.action_sort_random to LibrarySort.Type.Random,
        )
    }

    options.map { (titleRes, mode) ->
        if (mode == LibrarySort.Type.Random) {
            BaseSortItem(
                label = stringResource(titleRes),
                icon = MaterialSymbols.Rounded.Refresh
                    .takeIf { sortingMode == LibrarySort.Type.Random },
                onClick = {
                    viewModel.setSort(category, mode, LibrarySort.Direction.Ascending)
                },
            )
            return@map
        }
        SortItem(
            label = stringResource(titleRes),
            sortDescending = sortDescending.takeIf { sortingMode == mode },
            onClick = {
                val isTogglingDirection = sortingMode == mode
                val direction = when {
                    isTogglingDirection -> if (sortDescending) {
                        LibrarySort.Direction.Ascending
                    } else {
                        LibrarySort.Direction.Descending
                    }
                    else -> if (sortDescending) {
                        LibrarySort.Direction.Descending
                    } else {
                        LibrarySort.Direction.Ascending
                    }
                }
                viewModel.setSort(category, mode, direction)
            },
        )
    }
}

private val displayModes = listOf(
    MR.strings.action_display_grid to LibraryDisplayMode.CompactGrid,
    MR.strings.action_display_comfortable_grid to LibraryDisplayMode.ComfortableGrid,
    MR.strings.action_display_cover_only_grid to LibraryDisplayMode.CoverOnlyGrid,
    MR.strings.action_display_list to LibraryDisplayMode.List,
)

@Composable
private fun ColumnScope.DisplayPage(
    viewModel: LibrarySettingsViewModel,
) {
    val displayMode by viewModel.libraryPreferences.displayMode.collectAsState()
    SettingsChipRow(MR.strings.action_display_mode) {
        displayModes.map { (titleRes, mode) ->
            FilterChip(
                selected = displayMode == mode,
                onClick = { viewModel.setDisplayMode(mode) },
                label = { Text(stringResource(titleRes)) },
            )
        }
    }

    if (displayMode != LibraryDisplayMode.List) {
        val configuration = LocalConfiguration.current
        val columnPreference = remember {
            if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                viewModel.libraryPreferences.landscapeColumns
            } else {
                viewModel.libraryPreferences.portraitColumns
            }
        }

        val columns by columnPreference.collectAsState()
        SliderItem(
            value = columns,
            valueRange = 0..10,
            label = stringResource(MR.strings.pref_library_columns),
            valueString = if (columns > 0) {
                columns.toString()
            } else {
                stringResource(MR.strings.label_auto)
            },
            onChange = columnPreference::set,
            pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }

    HeadingItem(MR.strings.overlay_header)
    CheckboxItem(
        label = stringResource(MR.strings.action_display_download_badge),
        pref = viewModel.libraryPreferences.downloadBadge,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_unread_badge),
        pref = viewModel.libraryPreferences.unreadBadge,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_local_badge),
        pref = viewModel.libraryPreferences.localBadge,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_language_badge),
        pref = viewModel.libraryPreferences.languageBadge,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_show_continue_reading_button),
        pref = viewModel.libraryPreferences.showContinueReadingButton,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_continue_reading_row),
        pref = viewModel.libraryPreferences.showContinueReadingRow,
    )

    HeadingItem(MR.strings.tabs_header)
    CheckboxItem(
        label = stringResource(MR.strings.action_display_show_tabs),
        pref = viewModel.libraryPreferences.categoryTabs,
    )
    CheckboxItem(
        label = stringResource(MR.strings.action_display_show_number_of_items),
        pref = viewModel.libraryPreferences.categoryNumberOfItems,
    )
}
