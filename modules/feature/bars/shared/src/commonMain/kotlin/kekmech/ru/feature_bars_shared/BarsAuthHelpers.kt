package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsRole

/** Default delay in seconds before another two-factor code can be requested. */
public const val DEFAULT_RESEND_COOLDOWN_SECONDS: Int = 60

private const val MS_PER_SECOND: Long = 1_000L

/**
 * Whole seconds remaining until a verification code may be resent.
 *
 * Returns `0` once the cooldown has elapsed or when [cooldownSeconds] is non-positive.
 * If the clock skewed backward ([nowEpochMs] < [lastSentEpochMs]), returns the coerced
 * cooldown duration so the UI never yields a negative countdown.
 */
public fun resendRemainingSeconds(
    lastSentEpochMs: Long,
    nowEpochMs: Long,
    cooldownSeconds: Int = DEFAULT_RESEND_COOLDOWN_SECONDS,
): Int {
    val safeCooldown = cooldownSeconds.coerceAtLeast(0)
    if (safeCooldown == 0) return 0
    if (nowEpochMs < lastSentEpochMs) return safeCooldown
    if (lastSentEpochMs < 0L && nowEpochMs > Long.MAX_VALUE + lastSentEpochMs) {
        return 0
    }
    val elapsedMs = nowEpochMs - lastSentEpochMs
    val cooldownMs = safeCooldown.toLong() * MS_PER_SECOND
    if (elapsedMs >= cooldownMs) return 0
    val remainingMs = cooldownMs - elapsedMs
    return ((remainingMs + MS_PER_SECOND - 1L) / MS_PER_SECOND)
        .toInt()
        .coerceIn(0, safeCooldown)
}

/** Whether a new verification code can be requested at [nowEpochMs]. */
public fun canResendCode(
    lastSentEpochMs: Long,
    nowEpochMs: Long,
    cooldownSeconds: Int = DEFAULT_RESEND_COOLDOWN_SECONDS,
): Boolean = resendRemainingSeconds(lastSentEpochMs, nowEpochMs, cooldownSeconds) == 0

/**
 * Keeps only ASCII digits `'0'..'9'` from [raw] and truncates the result to [maxLength]
 * (clamped to at least `0`).
 */
public fun filterOtpDigits(raw: String, maxLength: Int): String {
    val limit = maxLength.coerceAtLeast(0)
    if (limit == 0) return ""
    val result = StringBuilder(minOf(raw.length, limit))
    for (ch in raw) {
        if (ch in '0'..'9') {
            result.append(ch)
            if (result.length == limit) break
        }
    }
    return result.toString()
}

/** Russian display label for a BARS portal role. */
public fun barsRoleDisplayName(role: BarsRole): String = when (role) {
    BarsRole.STUDENT -> "Студент"
    BarsRole.TEACHER -> "Преподаватель"
    BarsRole.CURATOR -> "Куратор"
    BarsRole.DEPARTMENT_HEAD -> "Подразделение"
    BarsRole.GEK -> "ГЭК"
}
