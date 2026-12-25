package kekmech.ru.mock_server

import android.content.res.AssetManager
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import kekmech.ru.mock_server.routing.app.getAppConfig
import kekmech.ru.mock_server.routing.map.getMapMarkers
import kekmech.ru.mock_server.routing.schedule.getSchedule
import kekmech.ru.mock_server.routing.schedule.getSearchResults
import kotlinx.serialization.json.Json
import timber.log.Timber

private const val Port = 8080
private const val Host = "127.0.0.1"

/**
 * # Mock Server
 *
 * MockServer is a server that runs on loopback (127.0.0.1) and can emulate the behavior of the
 * application's backend. MockServer blocks the thread it runs on, so run it on a dedicated thread.
 *
 * ## Usage:
 * ```kotlin
 * val mockServer = MockServer(assetManager = context.assets)
 * mockServer.start() // blocking call
 * ```
 *
 * @param assetManager [AssetManager] for accessing static resources (stubs)
 * located in the assets directory
 */
public class MockServer(
    private val assetManager: AssetManager,
) {

    private val server by lazy {
        embeddedServer(
            factory = Netty,
            port = Port,
            host = Host,
            watchPaths = emptyList(),
        ) {
            install(ContentNegotiation) {
                json(Json {
                    encodeDefaults = true
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                    explicitNulls = false
                    prettyPrint = true
                }, ContentType.parse("application/json"))
            }
            routing {
                // region schedule
                getSchedule()
                getSearchResults()
                // endregion

                // region map
                getMapMarkers(assetManager)
                // endregion

                // region app
                getAppConfig(assetManager)
                // endregion
            }
        }
    }

    /**
     * Start MockServer.
     *
     * This call is blocking. Don't run MockServer on the main application thread!
     */
    public fun start() {
        Timber.i("Starting mock server on $Host:$Port...")
        server.start(wait = true)
    }
}
