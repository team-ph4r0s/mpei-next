package kekmech.ru.shared.navigation

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class DeepLinkRouterTest {

    @BeforeTest
    fun setUp() {
        DeepLinkQueue.consume()
    }

    @AfterTest
    fun tearDown() {
        DeepLinkQueue.consume()
    }

    @Test
    fun parsesAllSupportedStaticRoutesForBothSchemes() {
        val cases = listOf(
            "mpeihub://notes" to AppRoute.Notes,
            "mpeix://notes" to AppRoute.Notes,
            "mpeihub://notes/" to AppRoute.Notes,
            "mpeihub:///notes" to AppRoute.Notes,
            "mpeihub://favorites" to AppRoute.Favorites,
            "mpeix://favorites" to AppRoute.Favorites,
            "mpeihub://map" to AppRoute.Root(RootTab.MAP),
            "mpeihub://bars" to AppRoute.Root(RootTab.BARS),
            "mpeihub://profile" to AppRoute.Root(RootTab.PROFILE),
            "mpeihub://settings" to AppRoute.Root(RootTab.PROFILE),
            "mpeihub://home" to AppRoute.Root(RootTab.HOME),
            "mpeihub://free-rooms" to AppRoute.FreeAuditoriums,
            "mpeihub://employee-schedules" to AppRoute.EmployeeSchedules,
            "mpeihub://qr" to AppRoute.QrScanner,
            "mpeihub://about" to AppRoute.AboutPrivacy,
            "mpeihub://notifications" to AppRoute.NotificationSettings,
            "mpeihub://onboarding" to AppRoute.Onboarding,
        )

        for ((uri, expected) in cases) {
            assertEquals(expected, DeepLinkRouter.parse(uri), "Failed for URI: $uri")
        }
    }

    @Test
    fun schemeAndHostParsingIsCaseInsensitive() {
        assertEquals(AppRoute.Notes, DeepLinkRouter.parse("MPEIHUB://NOTES"))
        assertEquals(AppRoute.Root(RootTab.BARS), DeepLinkRouter.parse("MpEiX://Bars"))
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "person"),
            DeepLinkRouter.parse("MpeiHub://Schedule?name=A-01-22&type=PERSON"),
        )
    }

    @Test
    fun parsesScheduleWithDefaultTypeAndExplicitPersonType() {
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule?name=A-01-22"),
        )
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule?name=A-01-22&type=group"),
        )
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule?name=A-01-22&type="),
        )
        assertEquals(
            AppRoute.SchedulePreview(name = "Ivanov", type = "person"),
            DeepLinkRouter.parse("mpeix://schedule?name=Ivanov&type=person"),
        )
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule/?name=A-01-22"),
        )
    }

    @Test
    fun parsesPercentEncodedCyrillicScheduleNameAndQuery() {
        // UTF-8 percent encoding for "А-01-22" (Cyrillic A = D0 90)
        assertEquals(
            AppRoute.SchedulePreview(name = "А-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule?name=%D0%90-01-22"),
        )
        // UTF-8 percent encoding for "Иванов И.И." with lowercase hex and '+' space
        assertEquals(
            AppRoute.SchedulePreview(name = "Иванов И.И.", type = "person"),
            DeepLinkRouter.parse("mpeihub://schedule?name=%d0%98%d0%b2%d0%b0%d0%bd%d0%be%d0%b2+%d0%98.%d0%98.&type=person"),
        )
        // UTF-8 percent encoding for "Физика"
        assertEquals(
            AppRoute.GlobalSearch(initialQuery = "Физика"),
            DeepLinkRouter.parse("mpeihub://search?q=%D0%A4%D0%B8%D0%B7%D0%B8%D0%BA%D0%B0"),
        )
    }

    @Test
    fun rejectsScheduleWithMissingBlankOrInvalidType() {
        assertNull(DeepLinkRouter.parse("mpeihub://schedule"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name="))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=%20%20"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?type=group"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=A-01-22&type=room"))
    }

    @Test
    fun parsesGlobalSearchWithOptionalQueryAndLiteralEncodedPlus() {
        assertEquals(AppRoute.GlobalSearch(initialQuery = ""), DeepLinkRouter.parse("mpeihub://search"))
        assertEquals(AppRoute.GlobalSearch(initialQuery = ""), DeepLinkRouter.parse("mpeihub://search?q="))
        assertEquals(
            AppRoute.GlobalSearch(initialQuery = "math physics"),
            DeepLinkRouter.parse("mpeihub://search?q=math+physics"),
        )
        assertEquals(
            AppRoute.GlobalSearch(initialQuery = "C++"),
            DeepLinkRouter.parse("mpeihub://search?q=C%2B%2B"),
        )
        assertEquals(
            AppRoute.GlobalSearch(initialQuery = "linear algebra"),
            DeepLinkRouter.parse("mpeihub://search?q=linear%20algebra&extra=ignored#section"),
        )
    }

    @Test
    fun keepsFirstValueForDuplicateQueryKeys() {
        assertEquals(
            AppRoute.SchedulePreview(name = "A-01-22", type = "group"),
            DeepLinkRouter.parse("mpeihub://schedule?name=A-01-22&name=B-02-22"),
        )
    }

    @Test
    fun rejectsUnknownSchemeAndUnknownHost() {
        assertNull(DeepLinkRouter.parse(""))
        assertNull(DeepLinkRouter.parse("notes"))
        assertNull(DeepLinkRouter.parse("http://notes"))
        assertNull(DeepLinkRouter.parse("https://mpeihub://notes"))
        assertNull(DeepLinkRouter.parse("javascript://notes"))
        assertNull(DeepLinkRouter.parse("mpeihub://"))
        assertNull(DeepLinkRouter.parse("mpeihub:///"))
        assertNull(DeepLinkRouter.parse("mpeihub://unknown"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes/extra"))
        assertNull(DeepLinkRouter.parse("mpeihub:///notes/extra"))
    }

    @Test
    fun rejectsOversizedUri() {
        val prefix = "mpeihub://search?q="
        val atLimit = prefix + "a".repeat(DeepLinkRouter.MAX_URI_LENGTH - prefix.length)
        val overLimit = atLimit + "a"

        assertEquals(DeepLinkRouter.MAX_URI_LENGTH, atLimit.length)
        assertEquals(
            AppRoute.GlobalSearch(initialQuery = "a".repeat(DeepLinkRouter.MAX_URI_LENGTH - prefix.length)),
            DeepLinkRouter.parse(atLimit),
        )
        assertNull(DeepLinkRouter.parse(overLimit))
    }

    @Test
    fun rejectsControlCharactersRawAndPercentEncoded() {
        assertNull(DeepLinkRouter.parse("mpeihub://notes\u0000"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes\n"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes\r\n"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes\t"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes\u007F"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=A-01%00"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=A-01%0D%0A"))
        assertNull(DeepLinkRouter.parse("mpeihub://search?q=test%7F"))
    }

    @Test
    fun rejectsMalformedPercentEncodingAndInvalidUtf8() {
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=%"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=%2"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=%ZZ"))
        assertNull(DeepLinkRouter.parse("mpeihub://schedule?name=A-01%2G"))
        assertNull(DeepLinkRouter.parse("mpeihub://search?q=%D0"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes?bad=%FF%FE"))
    }

    @Test
    fun rejectsPathTraversalAndUserinfoAndBackslashAndPort() {
        assertNull(DeepLinkRouter.parse("mpeihub://user@notes"))
        assertNull(DeepLinkRouter.parse("mpeihub://user:pass@schedule?name=A-01-22"))
        assertNull(DeepLinkRouter.parse("mpeihub://user%40notes"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes:8080"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes/../favorites"))
        assertNull(DeepLinkRouter.parse("mpeihub://../notes"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes/%2e%2e/favorites"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes/%2E%2E"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes\\..\\favorites"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes%5c..%5cfavorites"))
        assertNull(DeepLinkRouter.parse("mpeihub://notes%2ffavorites"))
    }

    @Test
    fun deepLinkQueueEnqueueAndConsumeLifecycle() {
        assertNull(DeepLinkQueue.pending.value)
        assertNull(DeepLinkQueue.consume())

        DeepLinkQueue.enqueue("mpeihub://notes")
        assertEquals("mpeihub://notes", DeepLinkQueue.pending.value)
        assertEquals("mpeihub://notes", DeepLinkQueue.consume())
        assertNull(DeepLinkQueue.pending.value)
        assertNull(DeepLinkQueue.consume())
    }

    @Test
    fun deepLinkQueueRejectsInvalidUriAndOverwritesWithLatestValid() {
        DeepLinkQueue.enqueue("http://evil.example/notes")
        assertNull(DeepLinkQueue.pending.value)

        DeepLinkQueue.enqueue("mpeihub://favorites")
        DeepLinkQueue.enqueue("mpeihub://schedule?name=%ZZ")
        assertEquals("mpeihub://favorites", DeepLinkQueue.pending.value)

        DeepLinkQueue.enqueue("mpeix://map")
        assertEquals("mpeix://map", DeepLinkQueue.consume())
        assertNull(DeepLinkQueue.pending.value)
    }
}
