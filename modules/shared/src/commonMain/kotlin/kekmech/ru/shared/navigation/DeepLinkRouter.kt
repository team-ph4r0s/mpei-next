package kekmech.ru.shared.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Pure Kotlin deep-link parser and validator for custom `mpeihub://` and `mpeix://` URIs.
 *
 * Rejects oversized inputs, control characters, unknown schemes/hosts, userinfo,
 * path traversal, and malformed percent-encoding without relying on platform URI APIs.
 */
public object DeepLinkRouter {
    public const val MAX_URI_LENGTH: Int = 2048

    private const val SCHEME_SEPARATOR = "://"
    private const val DEFAULT_SCHEDULE_TYPE = "group"
    private const val PERSON_SCHEDULE_TYPE = "person"

    private val ALLOWED_SCHEMES = setOf("mpeihub", "mpeix")
    private val ALLOWED_SCHEDULE_TYPES = setOf(DEFAULT_SCHEDULE_TYPE, PERSON_SCHEDULE_TYPE)

    /** Parses [rawUri] into an [AppRoute], or returns `null` when invalid or unsupported. */
    public fun parse(rawUri: String): AppRoute? {
        if (rawUri.isEmpty() || rawUri.length > MAX_URI_LENGTH) return null
        if (hasControlChar(rawUri)) return null

        val schemeEnd = rawUri.indexOf(SCHEME_SEPARATOR)
        if (schemeEnd <= 0) return null

        val scheme = rawUri.substring(0, schemeEnd).lowercase()
        if (scheme !in ALLOWED_SCHEMES) return null

        val afterScheme = rawUri.substring(schemeEnd + SCHEME_SEPARATOR.length).substringBefore('#')
        val queryStart = afterScheme.indexOf('?')
        val authorityAndPath = if (queryStart >= 0) afterScheme.substring(0, queryStart) else afterScheme
        val rawQuery = if (queryStart >= 0) afterScheme.substring(queryStart + 1) else null

        val slashIndex = authorityAndPath.indexOf('/')
        val rawAuthority = if (slashIndex >= 0) authorityAndPath.substring(0, slashIndex) else authorityAndPath
        val rawPath = if (slashIndex >= 0) authorityAndPath.substring(slashIndex) else ""

        val authority = percentDecode(rawAuthority, plusAsSpace = false) ?: return null
        val path = percentDecode(rawPath, plusAsSpace = false) ?: return null

        if (!isSafeAuthority(authority) || !isSafePath(path)) return null

        val routeKey = resolveRouteKey(authority, path) ?: return null
        val query = parseQuery(rawQuery) ?: return null

        return mapRoute(routeKey, query)
    }

    private fun isSafeAuthority(authority: String): Boolean =
        '@' !in authority &&
            ':' !in authority &&
            '/' !in authority &&
            '\\' !in authority &&
            ".." !in authority

    private fun isSafePath(path: String): Boolean =
        '\\' !in path && ".." !in path

    private fun resolveRouteKey(authority: String, path: String): String? {
        if (authority.isNotEmpty()) {
            if (path.isNotEmpty() && path != "/") return null
            return authority.lowercase()
        }
        val normalized = path.removePrefix("/").removeSuffix("/")
        if (normalized.isEmpty() || '/' in normalized) return null
        return normalized.lowercase()
    }

    private fun mapRoute(routeKey: String, query: Map<String, String>): AppRoute? =
        when (routeKey) {
            "schedule" -> parseScheduleRoute(query)
            "search" -> AppRoute.GlobalSearch(initialQuery = query["q"]?.trim().orEmpty())
            "notes" -> AppRoute.Notes
            "favorites" -> AppRoute.Favorites
            "map" -> AppRoute.Root(RootTab.MAP)
            "bars" -> AppRoute.Root(RootTab.BARS)
            "profile", "settings" -> AppRoute.Root(RootTab.PROFILE)
            "home" -> AppRoute.Root(RootTab.HOME)
            "free-rooms" -> AppRoute.FreeAuditoriums
            "employee-schedules" -> AppRoute.EmployeeSchedules
            "qr" -> AppRoute.QrScanner
            "about" -> AppRoute.AboutPrivacy
            "notifications" -> AppRoute.NotificationSettings
            "onboarding" -> AppRoute.Onboarding
            else -> null
        }

    private fun parseScheduleRoute(query: Map<String, String>): AppRoute.SchedulePreview? {
        val name = query["name"]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val type = query["type"]?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: DEFAULT_SCHEDULE_TYPE
        if (type !in ALLOWED_SCHEDULE_TYPES) return null
        return AppRoute.SchedulePreview(name = name, type = type)
    }

    private fun parseQuery(rawQuery: String?): Map<String, String>? {
        if (rawQuery.isNullOrEmpty()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isEmpty()) continue
            val eqIndex = pair.indexOf('=')
            val rawKey = if (eqIndex >= 0) pair.substring(0, eqIndex) else pair
            val rawValue = if (eqIndex >= 0) pair.substring(eqIndex + 1) else ""
            val key = percentDecode(rawKey, plusAsSpace = true) ?: return null
            val value = percentDecode(rawValue, plusAsSpace = true) ?: return null
            if (key.isEmpty()) continue
            if (key !in result) {
                result[key] = value
            }
        }
        return result
    }

    private fun percentDecode(input: String, plusAsSpace: Boolean): String? {
        if ('%' !in input && (!plusAsSpace || '+' !in input)) {
            return if (hasControlChar(input)) null else input
        }
        val bytes = mutableListOf<Byte>()
        var index = 0
        while (index < input.length) {
            val ch = input[index]
            when {
                ch == '%' -> {
                    if (index + 2 >= input.length) return null
                    val high = hexValue(input[index + 1])
                    val low = hexValue(input[index + 2])
                    if (high < 0 || low < 0) return null
                    bytes.add(((high shl 4) or low).toByte())
                    index += 3
                }
                plusAsSpace && ch == '+' -> {
                    bytes.add(' '.code.toByte())
                    index += 1
                }
                ch.code < 0x80 -> {
                    bytes.add(ch.code.toByte())
                    index += 1
                }
                else -> {
                    val end = if (
                        ch.isHighSurrogate() &&
                        index + 1 < input.length &&
                        input[index + 1].isLowSurrogate()
                    ) {
                        index + 2
                    } else {
                        index + 1
                    }
                    val encoded = input.substring(index, end).encodeToByteArray()
                    for (byte in encoded) {
                        bytes.add(byte)
                    }
                    index = end
                }
            }
        }
        val decoded = try {
            bytes.toByteArray().decodeToString(throwOnInvalidSequence = true)
        } catch (_: CharacterCodingException) {
            return null
        }
        return if (hasControlChar(decoded)) null else decoded
    }

    private fun hasControlChar(value: String): Boolean =
        value.any { it.code < 0x20 || it.code == 0x7F }

    private fun hexValue(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> -1
    }
}

/**
 * In-memory queue bridging platform deep-link callbacks (such as Swift `onOpenURL`)
 * into the Compose Multiplatform shell.
 */
public object DeepLinkQueue {
    private val _pending: MutableStateFlow<String?> = MutableStateFlow(null)

    /** Latest unconsumed valid deep-link URI, or `null` when idle. */
    public val pending: StateFlow<String?> = _pending.asStateFlow()

    /** Queues [rawUri] if it passes [DeepLinkRouter.parse] validation. */
    public fun enqueue(rawUri: String) {
        if (DeepLinkRouter.parse(rawUri) == null) return
        _pending.value = rawUri
    }

    /** Atomically reads and clears the currently pending deep-link URI. */
    public fun consume(): String? = _pending.getAndUpdate { null }
}
