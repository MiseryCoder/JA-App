package mihon.feature.sourcehealth

import kotlinx.serialization.Serializable

/**
 * The outcome of the last health check of a source on this device.
 *
 * @param durationMillis how long the whole check took, or how long it ran before it failed.
 * @param checkedAt when the check finished, in milliseconds since the epoch.
 * @param failedStep the step that went wrong, if the source is [Status.BROKEN].
 * @param error what went wrong, in words, if the source is [Status.BROKEN].
 */
@Serializable
data class SourceHealth(
    val sourceId: Long,
    val status: Status,
    val durationMillis: Long,
    val checkedAt: Long,
    val failedStep: Step? = null,
    val error: String? = null,
) {

    @Serializable
    enum class Status {
        WORKING,
        SLOW,
        BROKEN,
    }

    /**
     * The steps of a check, in the order they run: what a reader goes through to get to the first page.
     */
    @Serializable
    enum class Step {
        LIST,
        CHAPTERS,
        PAGES,
        IMAGE,
    }
}

/**
 * A source that needs longer than this to get through a whole check works, but is slow to read from.
 */
internal const val SLOW_CHECK_MILLIS = 15_000L

internal fun healthStatus(durationMillis: Long, failed: Boolean): SourceHealth.Status {
    return when {
        failed -> SourceHealth.Status.BROKEN
        durationMillis > SLOW_CHECK_MILLIS -> SourceHealth.Status.SLOW
        else -> SourceHealth.Status.WORKING
    }
}

/**
 * Puts the best source first: working ones, then slow ones, then those not checked yet, then broken ones.
 * Among those, the source with the most library entries comes first, then the fastest, then by name.
 */
internal fun <T> sourceHealthComparator(
    health: (T) -> SourceHealth?,
    libraryCount: (T) -> Long,
    name: (T) -> String,
): Comparator<T> {
    return compareBy<T>(
        { health(it).rank() },
        { -libraryCount(it) },
        { health(it)?.durationMillis ?: Long.MAX_VALUE },
        { name(it).lowercase() },
    )
}

private fun SourceHealth?.rank(): Int {
    return when (this?.status) {
        SourceHealth.Status.WORKING -> 0
        SourceHealth.Status.SLOW -> 1
        null -> 2
        SourceHealth.Status.BROKEN -> 3
    }
}
