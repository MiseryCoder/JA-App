package mihon.feature.whatsnew

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.base.BasePreferences
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.data.updater.RELEASE_TAG
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.util.system.updaterEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tachiyomi.data.release.GithubRelease

/**
 * Shows the release notes of the version just installed, once, the first time it's opened after an update.
 * The notes are the ones written for the version's release on GitHub.
 */
@Inject
@SingleIn(AppScope::class)
class WhatsNew(
    private val preferences: BasePreferences,
    private val network: NetworkHelper,
    private val json: Json,
) {

    /**
     * Returns the notes of the version that's running if they haven't been shown yet, or null. A first install
     * shows none, since nothing was updated. Throws when GitHub can't be reached, so that it's tried again on the
     * next start.
     */
    suspend fun getUnseen(): Notes? {
        if (!updaterEnabled || BuildConfig.GITHUB_REPO.isEmpty()) return null
        if (preferences.whatsNewShownVersion.get() >= BuildConfig.VERSION_CODE) return null
        if (!preferences.shownOnboardingFlow.get()) {
            markSeen()
            return null
        }

        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/tags/$RELEASE_TAG"
        val body = withContext(Dispatchers.IO) {
            network.client.newCall(GET(url)).await().use { response ->
                when {
                    // No release for this version, so there's nothing to show
                    response.code == 404 -> null
                    !response.isSuccessful -> throw HttpException(response.code)
                    else -> response.body.string()
                }
            }
        }

        val release = body?.let {
            try {
                json.decodeFromString(GithubRelease.serializer(), it)
            } catch (_: SerializationException) {
                // A release without notes has none to show
                null
            }
        }
        if (release == null || release.info.isBlank()) {
            markSeen()
            return null
        }
        return Notes(versionName = BuildConfig.VERSION_NAME, text = release.info.substringBeforeLast("<!-->"))
    }

    fun markSeen() {
        preferences.whatsNewShownVersion.set(BuildConfig.VERSION_CODE)
    }

    data class Notes(
        val versionName: String,
        val text: String,
    )
}
