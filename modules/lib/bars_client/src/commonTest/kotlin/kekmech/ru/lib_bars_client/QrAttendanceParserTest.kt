package kekmech.ru.lib_bars_client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class QrAttendanceParserTest {

    @Test
    fun `parses valid full https attendance url`() {
        val input = "https://bars.mpei.ru/bars_web/ST_Study/Attendance?id=abc123"
        val result = assertIs<QrParseResult.ValidPortalUrl>(QrAttendanceParser.parse(input))

        assertEquals(input, result.url)
        assertEquals("Отметка посещаемости", result.title)
    }

    @Test
    fun `parses and canonicalizes valid relative qr check url`() {
        val result = assertIs<QrParseResult.ValidPortalUrl>(
            QrAttendanceParser.parse("/bars_web/ST_Study/Lesson__Student/QrCheck?token=xyz"),
        )

        assertEquals(
            "https://bars.mpei.ru/bars_web/ST_Study/Lesson__Student/QrCheck?token=xyz",
            result.url,
        )
        assertEquals("Отметка посещаемости", result.title)
    }

    @Test
    fun `trims outer ascii spaces and canonicalizes uppercase host and port 443`() {
        val result = assertIs<QrParseResult.ValidPortalUrl>(
            QrAttendanceParser.parse("  HTTPS://BARS.MPEI.RU:443/bars_web/ST_Study/Mark?id=42  "),
        )

        assertEquals("https://bars.mpei.ru/bars_web/ST_Study/Mark?id=42", result.url)
        assertEquals("Отметка посещаемости", result.title)
    }

    @Test
    fun `derives generic portal title when attendance keyword is absent from path`() {
        val summary = assertIs<QrParseResult.ValidPortalUrl>(
            QrAttendanceParser.parse("https://bars.mpei.ru/bars_web/ST_Study/Main/Summary"),
        )
        assertEquals("Портал БАРС", summary.title)

        val queryOnlyKeyword = assertIs<QrParseResult.ValidPortalUrl>(
            QrAttendanceParser.parse("https://bars.mpei.ru/bars_web/Common/Directory?q=lesson_qr_mark_attend"),
        )
        assertEquals("Портал БАРС", queryOnlyKeyword.title)
    }

    @Test
    fun `rejects phishing hosts without echoing payload`() {
        val disallowed = listOf(
            "https://bars.mpei.ru.evil.example/bars_web/ST_Study/Attendance?id=1",
            "https://evil.example/bars_web/ST_Study/Attendance?id=1",
            "https://evil.bars.mpei.ru/bars_web/ST_Study/Attendance?id=1",
            "https://bars.mpei.ru@evil.example/bars_web/ST_Study/Attendance?id=1",
            "https://b\u0430rs.mpei.ru/bars_web/ST_Study/Attendance?id=1",
        )
        for (payload in disallowed) {
            val result = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(payload))
            assertEquals(EXPECTED_DISALLOWED_REASON, result.reason)
            assertFalse(result.reason.contains("evil"))
        }
    }

    @Test
    fun `rejects http downgrade javascript data and protocol relative urls`() {
        val disallowed = listOf(
            "http://bars.mpei.ru/bars_web/ST_Study/Attendance?id=1",
            "javascript:alert(1)",
            "data:text/html,<script>alert(1)</script>",
            "//bars.mpei.ru/bars_web/ST_Study/Attendance?id=1",
            "//evil.example/bars_web/ST_Study/Attendance?id=1",
        )
        for (payload in disallowed) {
            val result = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(payload))
            assertEquals(EXPECTED_DISALLOWED_REASON, result.reason)
            assertFalse(result.reason.contains("alert"))
            assertFalse(result.reason.contains("script"))
        }
    }

    @Test
    fun `rejects raw and encoded path traversal`() {
        val disallowed = listOf(
            "https://bars.mpei.ru/bars_web/../admin",
            "https://bars.mpei.ru/bars_web/%2e%2e/admin",
            "https://bars.mpei.ru/bars_web/%2E%2E/admin",
            "https://bars.mpei.ru/bars_web/%252e%252e/admin",
            "https://bars.mpei.ru/bars_web/%252fadmin",
            "/bars_web/../admin",
            "/bars_web/%2e%2e/admin",
        )
        for (payload in disallowed) {
            val result = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(payload))
            assertEquals(EXPECTED_DISALLOWED_REASON, result.reason)
            assertFalse(result.reason.contains("admin"))
        }
    }

    @Test
    fun `enforces max qr length boundary`() {
        val prefix = "https://bars.mpei.ru/bars_web/ST_Study/Attendance?id="
        val exactMax = prefix + "a".repeat(QrAttendanceParser.MAX_QR_LENGTH - prefix.length)
        val overMax = exactMax + "a"

        assertEquals(QrAttendanceParser.MAX_QR_LENGTH, exactMax.length)
        val valid = assertIs<QrParseResult.ValidPortalUrl>(QrAttendanceParser.parse(exactMax))
        assertEquals(exactMax, valid.url)

        val invalid = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(overMax))
        assertEquals(EXPECTED_TOO_LONG_REASON, invalid.reason)
    }

    @Test
    fun `accepts relative url at max qr length boundary and rejects overflow`() {
        val prefix = "/bars_web/ST_Study/QrCheck?token="
        val exactMax = prefix + "b".repeat(QrAttendanceParser.MAX_QR_LENGTH - prefix.length)
        val overMax = exactMax + "b"

        val valid = assertIs<QrParseResult.ValidPortalUrl>(QrAttendanceParser.parse(exactMax))
        assertEquals(BarsPortalRouter.BASE_URL + exactMax, valid.url)

        val invalid = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(overMax))
        assertEquals(EXPECTED_TOO_LONG_REASON, invalid.reason)
    }

    @Test
    fun `rejects control characters anywhere in raw input`() {
        val disallowed = listOf(
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\r",
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\n",
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\r\nHeader:1",
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\u0000",
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\t",
            "\thttps://bars.mpei.ru/bars_web/ST_Study/Attendance",
            "https://bars.mpei.ru/bars_web/ST_Study/Attendance\u007f",
        )
        for (payload in disallowed) {
            val result = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(payload))
            assertEquals(EXPECTED_CONTROL_CHARS_REASON, result.reason)
            assertFalse(result.reason.contains("Header"))
        }
    }

    @Test
    fun `rejects empty and ascii space only payloads`() {
        val disallowed = listOf("", " ", "   ")
        for (payload in disallowed) {
            val result = assertIs<QrParseResult.Invalid>(QrAttendanceParser.parse(payload))
            assertEquals(EXPECTED_EMPTY_REASON, result.reason)
        }
    }

    private companion object {
        const val EXPECTED_EMPTY_REASON: String = "Пустой QR-код"
        const val EXPECTED_CONTROL_CHARS_REASON: String = "Недопустимые символы в ссылке"
        const val EXPECTED_TOO_LONG_REASON: String = "Ссылка превышает допустимую длину"
        const val EXPECTED_DISALLOWED_REASON: String =
            "Разрешены только защищённые ссылки https://bars.mpei.ru"
    }
}
