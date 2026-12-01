package mihon.feature.sourcehealth

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.source.interactor.GetEnabledSources
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.core.metro.AppCoroutineScope
import tachiyomi.core.common.util.system.ImageUtil
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.source.service.SourceManager
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Checks whether the installed sources still work by doing what a reader does: open the source's list, open a
 * series, open a chapter and load its first image. Results are kept per device in
 * [SourcePreferences.sourceHealthResults].
 */
@Inject
@SingleIn(AppScope::class)
class SourceHealthChecker(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val preferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val getEnabledSources: GetEnabledSources,
    private val json: Json,
) {

    private val serializer = ListSerializer(SourceHealth.serializer())

    private val saveLock = Mutex()

    private var job: Job? = null

    private val _progress = MutableStateFlow<Progress?>(null)

    /**
     * How far the running check is, or null when none is running.
     */
    val progress: StateFlow<Progress?> = _progress.asStateFlow()

    /**
     * The last check of each source, by source ID.
     */
    val results: Flow<Map<Long, SourceHealth>> = preferences.sourceHealthResults.changes()
        .map(::decode)
        .distinctUntilChanged()

    /**
     * Checks every source shown in Browse, unless a check is already running. Returns right away; the check
     * carries on if the screen that started it is left.
     */
    fun checkAll() = start(onlySourceId = null)

    /**
     * Checks one source, unless a check is already running.
     */
    fun check(sourceId: Long) = start(onlySourceId = sourceId)

    fun stop() {
        job?.cancel()
    }

    @Synchronized
    private fun start(onlySourceId: Long?) {
        if (job?.isActive == true) return

        job = scope.launch(Dispatchers.IO) {
            try {
                val sources = getEnabledSources.subscribe().first()
                    .map { it.id }
                    .distinct()
                    .filter { onlySourceId == null || it == onlySourceId }
                    .mapNotNull { sourceManager.get(it) as? HttpSource }
                if (sources.isEmpty()) return@launch

                _progress.value = Progress(done = 0, total = sources.size, checking = emptyList())
                val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
                coroutineScope {
                    sources
                        .map { source ->
                            async {
                                semaphore.withPermit {
                                    _progress.update { it?.copy(checking = it.checking + source.name) }
                                    val result = checkSource(source)
                                    save(result)
                                    _progress.update {
                                        it?.copy(done = it.done + 1, checking = it.checking - source.name)
                                    }
                                }
                            }
                        }
                        .awaitAll()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Source health check failed" }
            } finally {
                _progress.value = null
            }
        }
    }

    private suspend fun checkSource(source: HttpSource): SourceHealth {
        var step = SourceHealth.Step.LIST
        val started = TimeSource.Monotonic.markNow()

        val error: String? = try {
            withTimeout(SOURCE_TIMEOUT) {
                val mangas = source.getPopularManga(1).mangas.ifEmpty {
                    if (source.supportsLatest) source.getLatestUpdates(1).mangas else emptyList()
                }
                if (mangas.isEmpty()) throw CheckFailedException("The source returned no series")

                step = SourceHealth.Step.CHAPTERS
                var chapters = emptyList<SChapter>()
                // A series can have no chapters yet, so a few are tried
                for (manga in mangas.take(SERIES_TO_TRY)) {
                    chapters = source.getMangaUpdate(
                        manga = manga,
                        chapters = emptyList(),
                        fetchDetails = false,
                        fetchChapters = true,
                    ).chapters
                    if (chapters.isNotEmpty()) break
                }
                if (chapters.isEmpty()) throw CheckFailedException("No chapters were found")

                step = SourceHealth.Step.PAGES
                var pages = emptyList<Page>()
                // The newest chapter can be locked behind a paywall, so the oldest one is tried too
                for (chapter in listOf(chapters.first(), chapters.last()).distinct()) {
                    pages = source.getPageList(chapter)
                    if (pages.isNotEmpty()) break
                }
                if (pages.isEmpty()) throw CheckFailedException("The chapter has no pages")

                step = SourceHealth.Step.IMAGE
                val page = pages.first()
                if (page.imageUrl.isNullOrEmpty()) {
                    page.imageUrl = source.getImageUrl(page)
                }
                source.getImage(page).use { response ->
                    val isImage = ImageUtil.findImageType(response.body.source().peek().inputStream()) != null ||
                        response.header("Content-Type").orEmpty().startsWith("image/")
                    if (!isImage) throw CheckFailedException("A web page was returned instead of an image")
                }
            }
            null
        } catch (e: TimeoutCancellationException) {
            "No answer within ${SOURCE_TIMEOUT.inWholeSeconds} seconds"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "${source.name} failed its health check at $step" }
            describe(e)
        }

        val durationMillis = started.elapsedNow().inWholeMilliseconds
        return SourceHealth(
            sourceId = source.id,
            status = healthStatus(durationMillis, failed = error != null),
            durationMillis = durationMillis,
            checkedAt = System.currentTimeMillis(),
            failedStep = step.takeIf { error != null },
            error = error,
        )
    }

    private fun describe(e: Exception): String {
        return when (e) {
            is CheckFailedException -> e.message
            is HttpException -> when (e.code) {
                403, 503 -> "The site blocked the request (HTTP ${e.code}). Open the source and use WebView to pass " +
                    "its check, then try again."
                404 -> "The page wasn't found (HTTP 404). The site may have moved; check for an extension update."
                else -> "The site answered with an error (HTTP ${e.code})"
            }
            is UnknownHostException -> "The site couldn't be reached. Check your internet connection, or the site " +
                "may be gone."
            is SocketTimeoutException -> "The site took too long to answer"
            is SSLException -> "A secure connection to the site couldn't be made"
            else -> e.message?.takeIf { it.isNotBlank() }?.take(MAX_ERROR_LENGTH) ?: e::class.simpleName.orEmpty()
        }
    }

    private suspend fun save(result: SourceHealth) {
        saveLock.withLock {
            val results = decode(preferences.sourceHealthResults.get()) + (result.sourceId to result)
            preferences.sourceHealthResults.set(json.encodeToString(serializer, results.values.toList()))
        }
    }

    private fun decode(encoded: String): Map<Long, SourceHealth> {
        if (encoded.isBlank()) return emptyMap()
        return try {
            json.decodeFromString(serializer, encoded).associateBy { it.sourceId }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Couldn't read the saved source health checks" }
            emptyMap()
        }
    }

    /**
     * @param checking names of the sources being checked right now.
     */
    data class Progress(
        val done: Int,
        val total: Int,
        val checking: List<String>,
    )

    private class CheckFailedException(override val message: String) : Exception(message)
}

private const val MAX_CONCURRENT_CHECKS = 3

private const val SERIES_TO_TRY = 3

private const val MAX_ERROR_LENGTH = 200

private val SOURCE_TIMEOUT = 60.seconds
