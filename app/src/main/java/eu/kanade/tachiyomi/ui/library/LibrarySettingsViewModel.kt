package eu.kanade.tachiyomi.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.base.BasePreferences
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.feature.library.genres.GenreCount
import mihon.feature.library.genres.GenreFilter
import mihon.feature.library.genres.countGenres
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.domain.category.interactor.CreateCategoryWithName
import tachiyomi.domain.category.interactor.GetCategories
import tachiyomi.domain.category.interactor.SetDisplayMode
import tachiyomi.domain.category.interactor.SetMangaCategories
import tachiyomi.domain.category.interactor.SetSortModeForCategory
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibrarySort
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.interactor.GetLibraryManga
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class LibrarySettingsViewModel(
    val preferences: BasePreferences,
    val libraryPreferences: LibraryPreferences,
    private val setDisplayMode: SetDisplayMode,
    private val setSortModeForCategory: SetSortModeForCategory,
    trackerManager: TrackerManager,
    private val getLibraryManga: GetLibraryManga,
    private val getCategories: GetCategories,
    private val createCategoryWithName: CreateCategoryWithName,
    private val setMangaCategories: SetMangaCategories,
) : ViewModel() {

    /**
     * The genres the library's entries list, most common first, for the genre filter.
     */
    val genresFlow: StateFlow<List<GenreCount>> = getLibraryManga.subscribe()
        .map { library -> countGenres(library.map { it.manga.genre }) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds.inWholeMilliseconds), emptyList())

    val trackersFlow = trackerManager.loggedInTrackersFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds.inWholeMilliseconds),
            initialValue = trackerManager.loggedInTrackers(),
        )

    fun toggleFilter(preference: (LibraryPreferences) -> Preference<TriState>) {
        preference(libraryPreferences).getAndSet {
            it.next()
        }
    }

    fun toggleTracker(id: Int) {
        toggleFilter { libraryPreferences.filterTracking(id) }
    }

    /**
     * Moves a genre from not filtered, to included, to excluded and back.
     */
    fun toggleGenre(key: String) {
        val included = libraryPreferences.filterGenresIncluded.get()
        val excluded = libraryPreferences.filterGenresExcluded.get()
        when (key) {
            in included -> {
                libraryPreferences.filterGenresIncluded.set(included - key)
                libraryPreferences.filterGenresExcluded.set(excluded + key)
            }
            in excluded -> libraryPreferences.filterGenresExcluded.set(excluded - key)
            else -> libraryPreferences.filterGenresIncluded.set(included + key)
        }
    }

    /**
     * Turns every filter back to Any: status, trackers, types and genres.
     */
    fun resetFilters() {
        with(libraryPreferences) {
            listOf(
                filterDownloaded,
                filterUnread,
                filterStarted,
                filterBookmarked,
                filterCompleted,
                filterIntervalCustom,
            ).forEach { it.set(TriState.DISABLED) }
            trackersFlow.value.forEach { filterTracking(it.id.toInt()).set(TriState.DISABLED) }
        }
        clearGenres()
    }

    fun setGenreMatchAll(matchAll: Boolean) {
        libraryPreferences.filterGenresMatchAll.set(matchAll)
    }

    fun clearGenres() {
        libraryPreferences.filterGenresIncluded.set(emptySet())
        libraryPreferences.filterGenresExcluded.set(emptySet())
    }

    /**
     * Puts every library entry the type and genre filter shows into a category called [name], making the category
     * if there's none by that name. Entries keep the categories they're already in.
     *
     * @param onDone called with how many entries were added, or -1 if the category couldn't be made.
     */
    fun saveGenresAsCategory(name: String, onDone: (Int) -> Unit) {
        val filter = GenreFilter(
            included = libraryPreferences.filterGenresIncluded.get(),
            excluded = libraryPreferences.filterGenresExcluded.get(),
            matchAll = libraryPreferences.filterGenresMatchAll.get(),
        )
        val trimmed = name.trim()
        if (!filter.isActive || trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val category = findCategory(trimmed) ?: run {
                createCategoryWithName.await(trimmed)
                findCategory(trimmed)
            }
            if (category == null) {
                withContext(Dispatchers.Main) { onDone(-1) }
                return@launch
            }
            var added = 0
            getLibraryManga.await()
                .filter { filter.matches(it.manga.genre) && category.id !in it.categories }
                .forEach { entry ->
                    val categoryIds = entry.categories.filter { it != Category.UNCATEGORIZED_ID } + category.id
                    setMangaCategories.await(entry.manga.id, categoryIds)
                    added++
                }
            withContext(Dispatchers.Main) { onDone(added) }
        }
    }

    private suspend fun findCategory(name: String): Category? {
        return getCategories.await()
            .filterNot { it.isSystemCategory }
            .lastOrNull { it.name.equals(name, ignoreCase = true) }
    }

    fun setDisplayMode(mode: LibraryDisplayMode) {
        setDisplayMode.await(mode)
    }

    fun setSort(category: Category?, mode: LibrarySort.Type, direction: LibrarySort.Direction) {
        viewModelScope.launch {
            setSortModeForCategory.await(category, mode, direction)
        }
    }
}
