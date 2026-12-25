package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BarsAuthHelpersTest {

    @Test
    fun `resend remaining seconds at start midpoint end and past cooldown`() {
        val sentAt = 100_000L

        assertEquals(60, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt))
        assertEquals(60, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 1L))
        assertEquals(59, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 1_000L))
        assertEquals(30, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 30_000L))
        assertEquals(1, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 59_999L))
        assertEquals(0, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 60_000L))
        assertEquals(0, resendRemainingSeconds(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 120_000L))
    }

    @Test
    fun `resend remaining seconds handles backward clock skew safely`() {
        assertEquals(60, resendRemainingSeconds(lastSentEpochMs = 50_000L, nowEpochMs = 49_999L))
        assertEquals(30, resendRemainingSeconds(lastSentEpochMs = 50_000L, nowEpochMs = 0L, cooldownSeconds = 30))
        assertEquals(60, resendRemainingSeconds(lastSentEpochMs = Long.MAX_VALUE, nowEpochMs = Long.MIN_VALUE))
    }

    @Test
    fun `resend remaining seconds handles extreme epoch values and non-positive cooldown`() {
        assertEquals(50, resendRemainingSeconds(lastSentEpochMs = Long.MAX_VALUE - 10_000L, nowEpochMs = Long.MAX_VALUE))
        assertEquals(0, resendRemainingSeconds(lastSentEpochMs = Long.MIN_VALUE, nowEpochMs = 0L))
        assertEquals(0, resendRemainingSeconds(lastSentEpochMs = 10_000L, nowEpochMs = 10_000L, cooldownSeconds = 0))
        assertEquals(0, resendRemainingSeconds(lastSentEpochMs = 10_000L, nowEpochMs = 5_000L, cooldownSeconds = -10))
    }

    @Test
    fun `can resend code matches zero remaining seconds`() {
        val sentAt = 10_000L

        assertFalse(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt))
        assertFalse(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt - 1_000L))
        assertFalse(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 59_999L))
        assertTrue(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 60_000L))
        assertTrue(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt + 90_000L))
        assertTrue(canResendCode(lastSentEpochMs = sentAt, nowEpochMs = sentAt, cooldownSeconds = 0))
    }

    @Test
    fun `filter otp digits strips spaces letters symbols and non-ascii digits`() {
        assertEquals("123456", filterOtpDigits("12 34-56", maxLength = 6))
        assertEquals("4092", filterOtpDigits("a4b0c9d2e", maxLength = 6))
        assertEquals("798", filterOtpDigits("٠١٢7٨98", maxLength = 4))
        assertEquals("1234", filterOtpDigits("1234567890", maxLength = 4))
        assertEquals("", filterOtpDigits("abcdef !@#", maxLength = 6))
        assertEquals("", filterOtpDigits("123456", maxLength = 0))
        assertEquals("", filterOtpDigits("123456", maxLength = -3))
    }

    @Test
    fun `all bars role display names are exact non-blank and unique`() {
        val roles = BarsRole.entries
        assertEquals(5, roles.size)

        assertEquals("Студент", barsRoleDisplayName(BarsRole.STUDENT))
        assertEquals("Преподаватель", barsRoleDisplayName(BarsRole.TEACHER))
        assertEquals("Куратор", barsRoleDisplayName(BarsRole.CURATOR))
        assertEquals("Подразделение", barsRoleDisplayName(BarsRole.DEPARTMENT_HEAD))
        assertEquals("ГЭК", barsRoleDisplayName(BarsRole.GEK))

        val names = roles.map(::barsRoleDisplayName)
        assertTrue(names.all { it.isNotBlank() })
        assertEquals(roles.size, names.toSet().size)
    }
}
