package mihon.feature.sourcehealth

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.source.interactor.GetEnabledSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import tachiyomi.domain.manga.interactor.GetFavorites
import tachiyomi.domain.source.model.Source
import tachiyomi.domain.source.repository.SourceRepository
import tachiyomi.source.local.isLocal
import kotlin.time.Duration.Companion.seconds

/**
 * The sources shown in Browse with their last health check and how many library entries they have, best first.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourceHealthViewModel(
    private val checker: SourceHealthChecker,
    private val getFavorites: GetFavorites,
    getEnabledSources: GetEnabledSources,
    sourceRepository: SourceRepository,
) : ViewModel() {

    val state: StateFlow<State> = combine(
        getEnabledSources.subscribe(),
        sourceRepository.getSourcesWithFavoriteCount(),
        checker.results,
        checker.progress,
    ) { sources, favoriteCounts, results, progress ->
        val libraryCounts = favoriteCounts.associate { (source, count) -> source.id to count }
        val items = sources
            .filterNot { it.isLocal() || it.isStub }
            .distinctBy { it.id }
            .map { Item(source = it, health = results[it.id], libraryCount = libraryCounts[it.id] ?: 0L) }
            .sortedWith(sourceHealthComparator({ it.health }, { it.libraryCount }, { it.source.name }))
        State(isLoading = false, items = items, progress = progress)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun checkAll() = checker.checkAll()

    fun check(sourceId: Long) = checker.check(sourceId)

    fun stop() = checker.stop()

    /**
     * IDs of the library entries on the source, to migrate them elsewhere.
     */
    suspend fun getLibraryMangaIds(sourceId: Long): List<Long> {
        return getFavorites.subscribe(sourceId).first().map { it.id }
    }

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val items: List<Item> = emptyList(),
        val progress: SourceHealthChecker.Progress? = null,
    ) {
        val isChecking: Boolean = progress != null

        fun count(status: SourceHealth.Status?): Int = items.count { it.health?.status == status }
    }

    @Immutable
    data class Item(
        val source: Source,
        val health: SourceHealth?,
        val libraryCount: Long,
    )
}
