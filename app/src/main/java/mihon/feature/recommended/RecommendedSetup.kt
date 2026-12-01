package mihon.feature.recommended

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import mihon.core.metro.AppCoroutineScope
import mihon.domain.extension.interactor.AddExtensionStore
import mihon.domain.extension.interactor.GetExtensionStores
import okhttp3.Headers.Companion.headersOf
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The extension stores and extensions the author of the app recommends, as kept in [FILE_NAME] in the app's
 * GitHub repository.
 */
@Serializable
data class RecommendedSetup(
    val stores: List<Store> = emptyList(),
    val extensions: List<RecommendedExtension> = emptyList(),
) {
    val isEmpty: Boolean
        get() = stores.isEmpty() && extensions.isEmpty()

    @Serializable
    data class Store(
        val url: String,
        val name: String = "",
    )

    @Serializable
    data class RecommendedExtension(
        val pkgName: String,
        val name: String = "",
        val lang: String = "",
    )
}

/**
 * Offers new users the stores and extensions the author uses, and makes the file that lists them from the
 * author's own device.
 */
@Inject
@SingleIn(AppScope::class)
class RecommendedSetupManager(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val context: Context,
    private val preferences: SourcePreferences,
    private val network: NetworkHelper,
    private val json: Json,
    private val extensionManager: ExtensionManager,
    private val getExtensionStores: GetExtensionStores,
    private val addExtensionStore: AddExtensionStore,
) {

    /**
     * Whether this build has a GitHub repository to get a recommended setup from.
     */
    val isAvailable: Boolean
        get() = BuildConfig.GITHUB_REPO.isNotEmpty()

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    /**
     * What to offer on the first start: the recommended items that aren't on this device yet, or null if
     * there's nothing to offer. Once it has been offered, or everything is already here, it isn't offered by
     * itself again. If none has been published yet, it's looked for again on the next start.
     */
    suspend fun getFirstStartSuggestion(): RecommendedSetup? {
        if (!isAvailable || preferences.recommendedSetupHandled.get()) return null

        val setup = fetch() ?: return null
        val missing = missing(setup)
        if (missing.isEmpty) {
            markHandled()
            return null
        }
        return missing
    }

    fun markHandled() {
        preferences.recommendedSetupHandled.set(true)
    }

    /**
     * Downloads the recommended setup, or returns null if the repository has none.
     */
    suspend fun fetch(): RecommendedSetup? {
        if (!isAvailable) return null

        // The contents API serves the file from whichever branch is the repository's default
        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/contents/$FILE_NAME"
        val request = GET(url, headersOf("Accept", "application/vnd.github.raw+json"))
        val body = withContext(Dispatchers.IO) {
            network.client.newCall(request).await().use { response ->
                when {
                    response.code == 404 -> null
                    !response.isSuccessful -> throw HttpException(response.code)
                    else -> response.body.string()
                }
            }
        } ?: return null
        return json.decodeFromString(RecommendedSetup.serializer(), body)
    }

    /**
     * Leaves out of [setup] the stores already added and the extensions already installed.
     */
    suspend fun missing(setup: RecommendedSetup): RecommendedSetup {
        val stores = getExtensionStores.get().mapTo(HashSet()) { it.indexUrl }
        val installed = installedExtensions().mapTo(HashSet()) { it.pkgName }
        return RecommendedSetup(
            stores = setup.stores.filter { it.url !in stores }.distinctBy { it.url },
            extensions = setup.extensions.filter { it.pkgName !in installed }.distinctBy { it.pkgName },
        )
    }

    /**
     * Writes the stores and extensions of this device to a file to publish as the recommended setup.
     */
    suspend fun export(): File {
        val setup = RecommendedSetup(
            stores = getExtensionStores.get()
                .map { RecommendedSetup.Store(url = it.indexUrl, name = it.name) }
                .sortedBy { it.name.lowercase() },
            extensions = installedExtensions()
                .map { RecommendedSetup.RecommendedExtension(it.pkgName, it.name, it.lang.orEmpty()) }
                .sortedBy { it.name.lowercase() },
        )
        return withContext(Dispatchers.IO) {
            File(context.cacheDir, FILE_NAME).apply {
                writeText(prettyJson.encodeToString(RecommendedSetup.serializer(), setup))
            }
        }
    }

    /**
     * Adds the stores of [setup] and installs its extensions, one at a time since each can come with a
     * confirmation from Android. Returns right away.
     */
    fun install(setup: RecommendedSetup) {
        scope.launch(Dispatchers.IO) {
            try {
                setup.stores.forEach { store ->
                    // One that's already added or can't be reached is left out
                    addExtensionStore(store.url)
                        .onFailure { logcat(LogPriority.WARN, it) { "Couldn't add the store ${store.url}" } }
                }
                if (setup.extensions.isEmpty()) return@launch

                extensionManager.findAvailableExtensions()
                val wanted = setup.extensions.mapTo(HashSet()) { it.pkgName }
                val available = withTimeoutOrNull(LISTINGS_TIMEOUT) {
                    extensionManager.availableExtensionsFlow.first { list -> list.any { it.pkgName in wanted } }
                }
                    ?: extensionManager.availableExtensionsFlow.value
                val listings = available
                    .filter { it.pkgName in wanted }
                    .groupBy { it.pkgName }
                    .map { (_, listings) -> listings.maxBy { it.versionCode } }

                val notFound = wanted.size - listings.size
                if (notFound > 0) {
                    withContext(Dispatchers.Main) {
                        context.toast(context.stringResource(MR.strings.recommended_setup_not_found, notFound))
                    }
                }

                for (listing in listings) {
                    withTimeoutOrNull(INSTALL_TIMEOUT) {
                        extensionManager.installExtension(listing).first { it.isCompleted() }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to install the recommended setup" }
            }
        }
    }

    private suspend fun installedExtensions(): List<Extension.Installed> {
        return extensionManager.getLoadedExtensions() + extensionManager.getNotLoadedExtensions()
    }

    companion object {
        const val FILE_NAME = "recommended-setup.json"
    }
}

private val LISTINGS_TIMEOUT = 20.seconds

// Long enough to download an extension and answer Android's confirmation
private val INSTALL_TIMEOUT = 3.minutes
