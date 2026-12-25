package kekmech.ru.lib_bars_client

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.request.prepareRequest
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readAvailable
import kekmech.ru.lib_bars_parser.BarsDirectoryContact
import kekmech.ru.lib_bars_parser.BarsInstitute
import kekmech.ru.lib_bars_parser.BarsPublicParser
import kekmech.ru.lib_bars_parser.EmployeeScheduleEntry
import kekmech.ru.lib_http.createPageHttpClient
import kotlinx.coroutines.CancellationException

private const val USER_AGENT = "MPEI-Hub"
private const val PUBLIC_TIMEOUT_MILLIS = 20_000L
private const val MAX_BODY_BYTES = 2 * 1024 * 1024
private const val READ_CHUNK_BYTES = 8 * 1024
private const val INITIAL_BUFFER_BYTES = 4 * 1024

private const val CACHE_KEY_PREFIX = "bars_public_v1:"
private const val INSTITUTES_CACHE_KEY = "${CACHE_KEY_PREFIX}institutes"
private const val INSTITUTES_PATH = "/bars_web/Open/EmployeeSchedule/JSON_AE_inst"
private const val EMPLOYEE_SCHEDULE_PATH = "/bars_web/Open/EmployeeSchedule/Schedule"

private const val ERROR_INVALID_INSTITUTE_ID = "Некорректный идентификатор института"
private const val ERROR_FALLBACK_CACHE = "Не удалось обновить данные. Показана сохранённая копия"
private const val ERROR_LOAD_FAILED = "Не удалось загрузить данные. Проверьте подключение к сети"

private val HTTP_SUCCESS_RANGE = 200..299
private val INSTITUTE_ID_REGEX = Regex("^[0-9a-zA-Z-]{1,64}$")

/** Lightweight key-value cache for raw payloads of public BARS pages. */
public interface PublicTextCache {
    /** Returns the cached raw response for [key], or `null` if absent. */
    public fun get(key: String): String?

    /** Stores the raw response [value] under [key]. */
    public fun put(key: String, value: String)
}

/** Process-local in-memory implementation of [PublicTextCache]. */
public class InMemoryPublicTextCache : PublicTextCache {
    private val map = mutableMapOf<String, String>()

    override fun get(key: String): String? = map[key]

    override fun put(key: String, value: String) {
        map[key] = value
    }
}

/** Publicly accessible BARS contact directories that require no authentication. */
public enum class BarsDirectoryKind(
    public val title: String,
    public val portalUrl: String,
) {
    COORDINATORS(
        title = "Координаторы",
        portalUrl = "${BarsPortalRouter.BASE_URL}/bars_web/OpenR/PermissionGroup_coordinator/Main",
    ),
    SF_RESPONSIBLES(
        title = "Ответственные СФ",
        portalUrl = "${BarsPortalRouter.BASE_URL}/bars_web/OpenR/PermissionGroup_sf_resp/Main",
    ),
}

/** Result of loading a public BARS resource with optional offline cache fallback. */
public data class PublicLoadResult<T>(
    public val data: T,
    public val fromCache: Boolean,
    public val error: String? = null,
)

/**
 * Unauthenticated, cookie-free client for public BARS pages (employee schedules and contact directories).
 *
 * Uses a dedicated Ktor client without `HttpCookies` so no session cookies or credentials are ever sent.
 * Requests run network-first so users receive fresh data while caching each valid raw response for
 * offline fallback.
 */
public class BarsPublicService(
    private val baseUrl: String = BarsPortalRouter.BASE_URL,
    engine: HttpClientEngine? = null,
    private val cache: PublicTextCache = InMemoryPublicTextCache(),
) {
    private val normalizedBaseUrl: String = baseUrl.trimEnd('/')

    private val http: HttpClient = createPageHttpClient(
        userAgent = USER_AGENT,
        engine = engine,
        timeoutMillis = PUBLIC_TIMEOUT_MILLIS,
    ) {
        followRedirects = true
        // Deliberately no HttpCookies plugin: public endpoints must remain completely cookie-free.
    }

    /**
     * Loads the list of institutes for the public employee schedule filter.
     *
     * Always attempts a network refresh first; falls back to the cached payload on failure.
     * [forceRefresh] is retained for callers that explicitly request bypassing any future memoization.
     */
    public suspend fun loadInstitutes(
        forceRefresh: Boolean = false,
    ): PublicLoadResult<List<BarsInstitute>> = fetchListWithCache(
        url = "$normalizedBaseUrl$INSTITUTES_PATH",
        cacheKey = INSTITUTES_CACHE_KEY,
        parse = BarsPublicParser::parseInstitutesJson,
    )

    /**
     * Loads the public employee schedule for [instituteId].
     *
     * Validates [instituteId] strictly against `^[0-9a-zA-Z-]{1,64}$` before constructing the URL.
     * Invalid identifiers are rejected immediately without issuing an HTTP request.
     * [forceRefresh] is retained for callers that explicitly request bypassing any future memoization.
     */
    public suspend fun loadEmployeeSchedule(
        instituteId: String,
        forceRefresh: Boolean = false,
    ): PublicLoadResult<List<EmployeeScheduleEntry>> {
        if (!INSTITUTE_ID_REGEX.matches(instituteId)) {
            return PublicLoadResult(
                data = emptyList(),
                fromCache = false,
                error = ERROR_INVALID_INSTITUTE_ID,
            )
        }
        return fetchListWithCache(
            url = "$normalizedBaseUrl$EMPLOYEE_SCHEDULE_PATH?instID=$instituteId",
            cacheKey = "${CACHE_KEY_PREFIX}employee_schedule:$instituteId",
            parse = BarsPublicParser::parseEmployeeScheduleHtml,
        )
    }

    /**
     * Loads a public BARS contact directory specified by [kind].
     *
     * Always attempts a network refresh first; falls back to the cached payload on failure.
     * [forceRefresh] is retained for callers that explicitly request bypassing any future memoization.
     */
    public suspend fun loadDirectory(
        kind: BarsDirectoryKind,
        forceRefresh: Boolean = false,
    ): PublicLoadResult<List<BarsDirectoryContact>> {
        val path = kind.portalUrl.removePrefix(BarsPortalRouter.BASE_URL)
        return fetchListWithCache(
            url = "$normalizedBaseUrl$path",
            cacheKey = "${CACHE_KEY_PREFIX}directory:${kind.name}",
            parse = { html -> BarsPublicParser.parseDirectoryHtml(html, defaultRole = kind.title) },
        )
    }

    /** Releases the underlying unauthenticated HTTP client. */
    public fun close() {
        http.close()
    }

    private suspend fun <T> fetchListWithCache(
        url: String,
        cacheKey: String,
        parse: (String) -> List<T>,
    ): PublicLoadResult<List<T>> {
        val body = try {
            fetchText(url).takeIf { it.isNotBlank() }
                ?: return fallbackOrEmpty(cacheKey, parse)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return fallbackOrEmpty(cacheKey, parse)
        }

        return try {
            val parsed = parse(body)
            cache.put(cacheKey, body)
            PublicLoadResult(data = parsed, fromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fallbackOrEmpty(cacheKey, parse)
        }
    }

    private fun <T> fallbackOrEmpty(
        cacheKey: String,
        parse: (String) -> List<T>,
    ): PublicLoadResult<List<T>> {
        val cached = cache.get(cacheKey)?.takeIf { it.isNotBlank() }
            ?: return PublicLoadResult(
                data = emptyList(),
                fromCache = false,
                error = ERROR_LOAD_FAILED,
            )

        return try {
            PublicLoadResult(
                data = parse(cached),
                fromCache = true,
                error = ERROR_FALLBACK_CACHE,
            )
        } catch (_: Exception) {
            PublicLoadResult(
                data = emptyList(),
                fromCache = false,
                error = ERROR_LOAD_FAILED,
            )
        }
    }

    private suspend fun fetchText(url: String): String =
        http.prepareRequest(url) {
            method = HttpMethod.Get
        }.execute { response ->
            val status = response.status.value
            if (status !in HTTP_SUCCESS_RANGE) {
                throw IllegalStateException("Unexpected HTTP status $status")
            }
            readBoundedText(response)
        }

    private suspend fun readBoundedText(response: HttpResponse): String {
        val declaredLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        val channel = response.bodyAsChannel()
        if (declaredLength != null && declaredLength > MAX_BODY_BYTES) {
            channel.cancel()
            throw IllegalStateException("Response body exceeds $MAX_BODY_BYTES bytes")
        }
        val chunk = ByteArray(READ_CHUNK_BYTES)
        var capacity = declaredLength
            ?.takeIf { it > 0 }
            ?.toInt()
            ?.coerceAtMost(MAX_BODY_BYTES)
            ?: INITIAL_BUFFER_BYTES
        var accumulated = ByteArray(capacity)
        var total = 0
        while (true) {
            val read = channel.readAvailable(chunk, 0, chunk.size)
            if (read == -1) break
            if (read == 0) {
                if (channel.isClosedForRead) break
                continue
            }
            val newTotal = total + read
            if (newTotal > MAX_BODY_BYTES) {
                channel.cancel()
                throw IllegalStateException("Response body exceeds $MAX_BODY_BYTES bytes")
            }
            if (newTotal > accumulated.size) {
                capacity = maxOf(accumulated.size * 2, newTotal).coerceAtMost(MAX_BODY_BYTES)
                accumulated = accumulated.copyOf(capacity)
            }
            chunk.copyInto(accumulated, destinationOffset = total, startIndex = 0, endIndex = read)
            total = newTotal
        }
        return accumulated.decodeToString(startIndex = 0, endIndex = total)
    }
}
