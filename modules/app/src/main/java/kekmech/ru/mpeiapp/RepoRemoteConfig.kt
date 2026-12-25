package kekmech.ru.mpeiapp

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kekmech.ru.feature_app_update_api.ForceUpdateChecker
import kekmech.ru.lib_feature_toggles.RemoteConfigWrapper
import kekmech.ru.lib_network.BackendServiceUrl
import kekmech.ru.lib_network.ServiceUrlResolver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext
import timber.log.Timber
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The settings that can be changed without a new version of the app (the force update, the toggles): the file
 * `statics/app/config.json` of the repository. The last answer is kept on the device and is used when the network fails; what is
 * in neither of them is the default of the app.
 */
class RepoRemoteConfig(
    context: Context,
    private val client: HttpClient,
    defaults: Map<String, String>,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : RemoteConfigWrapper {

    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val serializer = MapSerializer(String.serializer(), String.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var values: Map<String, String> = defaults + readSaved()

    private val _isRefreshed = MutableStateFlow(false)
    val isRefreshed: StateFlow<Boolean> = _isRefreshed.asStateFlow()

    private val hasFreshConfig = AtomicBoolean(false)
    private val initialRefreshCompleted = CompletableDeferred<Boolean>()
    private val refreshListeners = CopyOnWriteArrayList<() -> Unit>()

    override fun getUntyped(name: String): String = values[name].orEmpty()

    override fun getAll(): Map<String, String> = values

    /**
     * Suspends until the initial [refresh] attempt finishes or [timeoutMs] elapses.
     * Returns `true` if fresh settings were loaded before timeout, `false` otherwise.
     */
    suspend fun awaitInitialRefresh(timeoutMs: Long = DEFAULT_REFRESH_TIMEOUT_MS): Boolean =
        withTimeoutOrNull(timeoutMs) { initialRefreshCompleted.await() } ?: false

    /**
     * Registers a listener invoked on the main thread when fresh settings are loaded.
     * If fresh settings have already been loaded, [listener] is invoked immediately on the main thread.
     */
    fun addOnRefreshListener(listener: () -> Unit) {
        refreshListeners.add(listener)
        if (hasFreshConfig.get()) {
            runOnMain(listener)
        }
    }

    fun removeOnRefreshListener(listener: () -> Unit) {
        refreshListeners.remove(listener)
    }

    /** Asks the repository for the file; the new values are used from the next read. */
    fun refresh() {
        scope.launch {
            var loaded = false
            try {
                val url = ServiceUrlResolver.resolve(BackendServiceUrl.APP_CONFIG) + "config.json"
                val response = client.get(url)
                if (response.status.isSuccess()) {
                    // GitHub serves the file as text/plain, so it is read as text
                    val text = response.bodyAsText()
                    val fresh = json.decodeFromString(serializer, text)
                    values = values + fresh
                    preferences.edit().putString(KEY_SAVED, text).apply()
                    hasFreshConfig.set(true)
                    loaded = true
                } else {
                    Timber.w("The settings of the app returned HTTP %s, the last ones are used", response.status)
                }
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Timber.w(e, "The settings of the app were not loaded, the last ones are used")
            } finally {
                initialRefreshCompleted.complete(loaded)
                _isRefreshed.value = true
                if (loaded) {
                    notifyRefreshed()
                }
            }
        }
    }

    private fun notifyRefreshed() {
        runOnMain {
            refreshListeners.forEach { it() }
            runCatching {
                GlobalContext.getOrNull()?.getOrNull<ForceUpdateChecker>()?.check()
            }.onFailure { e ->
                Timber.w(e, "Failed to re-check force update after config refresh")
            }
        }
    }

    private fun runOnMain(action: () -> Unit) {
        val mainLooper = Looper.getMainLooper()
        if (mainLooper != null && Looper.myLooper() != mainLooper) {
            Handler(mainLooper).post(action)
        } else {
            action()
        }
    }

    private fun readSaved(): Map<String, String> {
        val text = preferences.getString(KEY_SAVED, null) ?: return emptyMap()
        return runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyMap())
    }

    companion object {

        private const val PREFERENCES = "repo_remote_config"
        private const val KEY_SAVED = "config_json"
        private const val DEFAULT_REFRESH_TIMEOUT_MS = 5_000L

        /** What the app does when it has not got the file: no force update, no toggles. */
        fun defaults(versionName: String) = mapOf(
            ForceUpdateChecker.KEY_UPDATE_REQUIRED to "false",
            ForceUpdateChecker.KEY_CURRENT_VERSION to versionName,
            // empty: the page of the app is opened in the market that has installed it, see `openAppInMarket`
            ForceUpdateChecker.KEY_UPDATE_URL to "",
            ForceUpdateChecker.KEY_UPDATE_DESCRIPTION to "",
        )
    }
}
