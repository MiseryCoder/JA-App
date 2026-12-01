package eu.kanade.tachiyomi.data.sync

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import mihon.core.metro.AppCoroutineScope
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Keeps Google Drive in step while the app is used, not only when it's opened or left:
 *
 * - Whatever is read or changed here is uploaded shortly after, once nothing has changed for [CHANGE_DELAY].
 *   Turning pages only pushes the upload back, so a reading session ends in one sync rather than one per page.
 * - While the app is on screen, Drive is looked at every [CHECK_INTERVAL] for what other devices uploaded. That
 *   look is a single request; the library is only backed up and merged when there's something new.
 */
@OptIn(FlowPreview::class)
@Inject
@SingleIn(AppScope::class)
class SyncTrigger(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val context: Context,
    private val preferences: SyncPreferences,
) {

    private val changes = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private var foregroundJob: Job? = null

    init {
        scope.launch {
            changes.debounce(CHANGE_DELAY).collect {
                if (preferences.enabled.get()) SyncWorker.startAfterRunning(context)
            }
        }
    }

    /**
     * Something that's synced changed on this device: a page or chapter read, the reading history, a bookmark
     * or the library.
     */
    fun onLocalChange() {
        if (!preferences.enabled.get()) return
        // Remembered until a sync uploads it, so a change made while offline still goes up later
        if (!preferences.pendingLocalChanges.get()) preferences.pendingLocalChanges.set(true)
        changes.tryEmit(Unit)
    }

    /**
     * The app came on screen: start looking for what other devices uploaded.
     */
    @Synchronized
    fun onForeground() {
        foregroundJob?.cancel()
        foregroundJob = scope.launch {
            while (true) {
                delay(CHECK_INTERVAL)
                if (preferences.enabled.get()) SyncWorker.check(context)
            }
        }
    }

    /**
     * The app left the screen: stop looking. Leaving runs a full sync of its own.
     */
    @Synchronized
    fun onBackground() {
        foregroundJob?.cancel()
        foregroundJob = null
    }
}

private val CHANGE_DELAY = 10.seconds

private val CHECK_INTERVAL = 2.minutes
