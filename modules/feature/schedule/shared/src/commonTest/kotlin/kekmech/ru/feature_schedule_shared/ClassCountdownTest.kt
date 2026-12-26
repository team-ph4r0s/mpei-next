package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ClassCountdownTest {

    private val classDate = LocalDate(2026, 10, 30)

    private fun lesson(start: LocalTime, end: LocalTime) = Classes(
        name = "Physics",
        type = ClassesType.LECTURE,
        rawType = null,
        place = "E-301",
        groups = "A-01-22",
        person = "Lecturer",
        time = Time(start, end),
        number = 1,
    )

    @Test
    fun `before class within twelve hours returns starts in minutes`() {
        val classes = lesson(LocalTime(13, 45), LocalTime(15, 20))
        val now = LocalDateTime(classDate, LocalTime(12, 0))

        assertEquals(ClassCountdown.StartsIn(105), computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `exactly twelve hours before start returns starts in seven hundred twenty minutes`() {
        val classes = lesson(LocalTime(20, 0), LocalTime(21, 30))
        val now = LocalDateTime(classDate, LocalTime(8, 0))

        assertEquals(ClassCountdown.StartsIn(720), computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `one second before start rounds up to starts in one minute`() {
        val classes = lesson(LocalTime(9, 20, 0), LocalTime(10, 55, 0))
        val now = LocalDateTime(classDate, LocalTime(9, 19, 59))

        assertEquals(ClassCountdown.StartsIn(1), computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `exact start returns ends in full duration`() {
        val classes = lesson(LocalTime(9, 20), LocalTime(10, 55))
        val now = LocalDateTime(classDate, LocalTime(9, 20))

        assertEquals(ClassCountdown.EndsIn(95), computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `mid class returns ends in remaining minutes rounded up`() {
        val classes = lesson(LocalTime(9, 20), LocalTime(10, 55))
        val exactMinuteNow = LocalDateTime(classDate, LocalTime(10, 0, 0))
        val partialMinuteNow = LocalDateTime(classDate, LocalTime(10, 0, 1))

        assertEquals(ClassCountdown.EndsIn(55), computeClassCountdown(classes, classDate, exactMinuteNow))
        assertEquals(ClassCountdown.EndsIn(55), computeClassCountdown(classes, classDate, partialMinuteNow))
    }

    @Test
    fun `ten seconds before end rounds up to ends in one minute`() {
        val classes = lesson(LocalTime(9, 20, 0), LocalTime(10, 55, 0))
        val now = LocalDateTime(classDate, LocalTime(10, 54, 50))

        assertEquals(ClassCountdown.EndsIn(1), computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `exact end returns null`() {
        val classes = lesson(LocalTime(9, 20), LocalTime(10, 55))
        val now = LocalDateTime(classDate, LocalTime(10, 55))

        assertNull(computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `after class returns null`() {
        val classes = lesson(LocalTime(9, 20), LocalTime(10, 55))
        val now = LocalDateTime(classDate, LocalTime(11, 0))

        assertNull(computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `different date returns null`() {
        val classes = lesson(LocalTime(9, 20), LocalTime(10, 55))
        val previousDay = LocalDateTime(LocalDate(2026, 10, 29), LocalTime(9, 0))
        val nextDay = LocalDateTime(LocalDate(2026, 10, 31), LocalTime(9, 0))

        assertNull(computeClassCountdown(classes, classDate, previousDay))
        assertNull(computeClassCountdown(classes, classDate, nextDay))
    }

    @Test
    fun `more than twelve hours before start returns null`() {
        val classes = lesson(LocalTime(20, 0, 1), LocalTime(21, 30, 0))
        val now = LocalDateTime(classDate, LocalTime(8, 0, 0))

        assertNull(computeClassCountdown(classes, classDate, now))
    }

    @Test
    fun `invalid inverted or zero length range returns null`() {
        val inverted = lesson(LocalTime(11, 0), LocalTime(10, 0))
        val zeroLength = lesson(LocalTime(10, 0), LocalTime(10, 0))
        val now = LocalDateTime(classDate, LocalTime(9, 30))

        assertNull(computeClassCountdown(inverted, classDate, now))
        assertNull(computeClassCountdown(zeroLength, classDate, now))
    }

    @Test
    fun `formatCountdownMinutes splits hours and minutes and clamps negatives`() {
        assertEquals(0 to 0, formatCountdownMinutes(0))
        assertEquals(0 to 45, formatCountdownMinutes(45))
        assertEquals(1 to 0, formatCountdownMinutes(60))
        assertEquals(1 to 35, formatCountdownMinutes(95))
        assertEquals(0 to 0, formatCountdownMinutes(-10))
    }
}
