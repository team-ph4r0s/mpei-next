package kekmech.ru.lib_bars_client

import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.http.Cookie
import io.ktor.http.Url
import io.ktor.http.URLProtocol
import io.ktor.util.date.GMTDate
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The cookies of the session for the Ktor client. It does what the standard storage does (the domain, the path, the
 * expiry, "secure") and lets the owner know about every change, so the session can be saved. It does not know how.
 *
 * @param now the clock, milliseconds since the epoch
 */
internal class BarsCookieJar(
    initial: List<BarsCookie> = emptyList(),
    private val now: () -> Long = { getTimeMillis() },
) : CookiesStorage {

    private data class StoredCookie(
        val cookie: BarsCookie,
        val hostOnly: Boolean,
    )

    private val lock = Mutex()
    // v1 stored cookies do not record hostOnly; default to true (fail-closed, exact host only).
    private val cookies = initial.map { StoredCookie(it, hostOnly = true) }.toMutableList()

    /** Called after the cookies have changed. */
    var onChanged: (suspend () -> Unit)? = null

    /** The cookies that are alive now. */
    suspend fun snapshot(): List<BarsCookie> = lock.withLock {
        val time = now()
        cookies.filter { !it.cookie.isDead(time) }.map { it.cookie }
    }

    override suspend fun get(requestUrl: Url): List<Cookie> = lock.withLock {
        val time = now()
        cookies.removeAll { it.cookie.isDead(time) }
        cookies.filter { it.matches(requestUrl) }.map { it.cookie.toKtor() }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) {
        if (cookie.name.isBlank()) return

        val requestHost = requestUrl.host.lowercase()
        val rawDomain = cookie.domain?.trim()?.lowercase()
        val hostOnly: Boolean
        val domain: String
        if (rawDomain.isNullOrEmpty()) {
            hostOnly = true
            domain = requestHost
        } else {
            val normalized = rawDomain.removePrefix(".")
            if (!isValidCookieDomain(normalized, requestHost)) return
            hostOnly = false
            domain = normalized
        }

        val path = cookie.path?.takeIf { it.startsWith("/") } ?: defaultPath(requestUrl.encodedPath)
        val time = now()
        val maxAge = cookie.maxAge
        val expires = cookie.expires
        val expiresAt = when {
            maxAge != null && maxAge > 0 -> time + maxAge * MILLIS_IN_SECOND
            expires != null -> expires.timestamp
            maxAge != null -> time // Max-Age=0 deletes the cookie
            else -> null
        }

        lock.withLock {
            cookies.removeAll {
                it.cookie.name == cookie.name &&
                    it.cookie.domain == domain &&
                    it.cookie.path.equals(path, ignoreCase = true)
            }
            if (expiresAt == null || expiresAt > time) {
                cookies += StoredCookie(
                    cookie = BarsCookie(
                        name = cookie.name,
                        value = cookie.value,
                        domain = domain,
                        path = path,
                        expiresAtMillis = expiresAt,
                        secure = cookie.secure,
                        httpOnly = cookie.httpOnly,
                    ),
                    hostOnly = hostOnly,
                )
            }
        }
        onChanged?.invoke()
    }

    override fun close() = Unit

    private fun BarsCookie.isDead(time: Long): Boolean = expiresAtMillis != null && expiresAtMillis <= time

    private fun StoredCookie.matches(url: Url): Boolean {
        val host = url.host.lowercase()
        if (hostOnly) {
            if (host != cookie.domain) return false
        } else if (!isDomainMatch(host, cookie.domain)) {
            return false
        }
        if (cookie.secure && url.protocol != URLProtocol.HTTPS) return false
        val requestPath = url.encodedPath.ifEmpty { "/" }.lowercase()
        val cookiePath = cookie.path.lowercase()
        return requestPath == cookiePath ||
            (requestPath.startsWith(cookiePath) && (cookiePath.endsWith("/") || requestPath[cookiePath.length] == '/'))
    }

    private fun isValidCookieDomain(domain: String, requestHost: String): Boolean {
        if (domain.isEmpty() || domain.startsWith('.') || domain.endsWith('.') || ".." in domain) return false
        if ('.' !in domain || domain in COMMON_PUBLIC_SUFFIXES) return false
        return isDomainMatch(requestHost, domain)
    }

    private fun isDomainMatch(host: String, domain: String): Boolean {
        if (host == domain) return true
        if (isIpAddress(host)) return false
        return host.endsWith(".$domain")
    }

    private fun isIpAddress(host: String): Boolean = ':' in host || IPV4_REGEX.matches(host)

    private fun BarsCookie.toKtor() = Cookie(
        name = name,
        value = value,
        domain = domain,
        path = path,
        secure = secure,
        httpOnly = httpOnly,
        expires = expiresAtMillis?.let { GMTDate(it) },
    )

    /** RFC 6265: the path of a cookie without a Path is the directory of the request. */
    private fun defaultPath(requestPath: String): String {
        val last = requestPath.lastIndexOf('/')
        return if (!requestPath.startsWith("/") || last <= 0) "/" else requestPath.substring(0, last)
    }

    private companion object {
        const val MILLIS_IN_SECOND = 1000L
        val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        val COMMON_PUBLIC_SUFFIXES = setOf(
            "com.ru", "org.ru", "net.ru", "edu.ru", "gov.ru", "ac.ru", "msk.ru", "spb.ru",
            "co.uk", "org.uk", "gov.uk", "ac.uk",
            "com.au", "net.au", "org.au",
            "co.jp", "or.jp", "ne.jp", "ac.jp", "go.jp",
        )
    }
}
