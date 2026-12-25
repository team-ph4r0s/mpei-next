package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IcsExporterTest {

    private fun scheduleOf(
        name: String = "А-01-23",
        id: String = "group-1",
        type: ScheduleType = ScheduleType.GROUP,
        weeks: List<Week> = emptyList(),
    ): Schedule = Schedule(name = name, id = id, type = type, weeks = weeks)

    private fun classItem(
        name: String,
        type: ClassesType = ClassesType.LECTURE,
        rawType: String? = "Лекция",
        place: String = "А-301",
        groups: String = "А-01-23",
        person: String = "Иванов И.И.",
        start: LocalTime = LocalTime(9, 20),
        end: LocalTime = LocalTime(10, 55),
        number: Int = 1,
    ): Classes = Classes(
        name = name,
        type = type,
        rawType = rawType,
        place = place,
        groups = groups,
        person = person,
        time = Time(start, end),
        number = number,
    )

    private fun physicalLines(ics: String): List<String> {
        assertTrue(ics.endsWith("\r\n"), "ICS output must end with CRLF")
        return ics.removeSuffix("\r\n").split("\r\n")
    }

    private fun unfoldLines(ics: String): List<String> =
        physicalLines(ics).let { lines ->
            val result = mutableListOf<String>()
            for (line in lines) {
                if (line.startsWith(" ") && result.isNotEmpty()) {
                    result[result.lastIndex] = result.last() + line.substring(1)
                } else {
                    result += line
                }
            }
            result
        }

    private fun assertStrictCrlf(ics: String) {
        assertTrue(ics.endsWith("\r\n"), "Output must end with CRLF")
        var i = 0
        while (i < ics.length) {
            val ch = ics[i]
            if (ch == '\r') {
                assertTrue(i + 1 < ics.length && ics[i + 1] == '\n', "Found bare CR at index $i")
                i += 2
                continue
            }
            assertFalse(ch == '\n', "Found bare LF at index $i")
            i++
        }
    }

    private fun assertMaxLineOctets(ics: String, maxOctets: Int = 75) {
        for (line in physicalLines(ics)) {
            val octets = line.encodeToByteArray().size
            assertTrue(octets <= maxOctets, "Line exceeds $maxOctets UTF-8 bytes ($octets): $line")
        }
    }

    @Test
    fun `empty schedule exports valid empty vcalendar ending with crlf`() {
        val ics = IcsExporter.export(scheduleOf(name = "ИЭ-01-24", weeks = emptyList()))

        assertStrictCrlf(ics)
        assertMaxLineOctets(ics)

        val lines = unfoldLines(ics)
        assertEquals("BEGIN:VCALENDAR", lines.first())
        assertEquals("END:VCALENDAR", lines.last())
        assertTrue("VERSION:2.0" in lines)
        assertTrue("PRODID:-//MPEI.Hub//Schedule//RU" in lines)
        assertTrue("CALSCALE:GREGORIAN" in lines)
        assertTrue("METHOD:PUBLISH" in lines)
        assertTrue("X-WR-CALNAME:ИЭ-01-24" in lines)
        assertTrue("X-WR-TIMEZONE:Europe/Moscow" in lines)
        assertFalse(lines.any { it == "BEGIN:VEVENT" })
    }

    @Test
    fun `full week exports moscow vtimezone and all event fields`() {
        val monday = LocalDate(2026, 9, 7)
        val tuesday = LocalDate(2026, 9, 8)
        val schedule = scheduleOf(
            name = "С-05-23",
            weeks = listOf(
                Week(
                    weekOfYear = 37,
                    weekOfSemester = WeekOfSemester.Studying(2),
                    firstDayOfWeek = monday,
                    days = listOf(
                        Day(
                            dayOfWeek = 1,
                            date = monday,
                            classes = listOf(
                                classItem(
                                    name = "Высшая математика",
                                    type = ClassesType.LECTURE,
                                    rawType = "Лекция",
                                    place = "Г-200",
                                    groups = "С-05-23",
                                    person = "Петров П.П.",
                                    start = LocalTime(9, 20),
                                    end = LocalTime(10, 55),
                                ),
                                classItem(
                                    name = "Физика",
                                    type = ClassesType.PRACTICE,
                                    rawType = "Практическое занятие",
                                    place = "Е-101",
                                    groups = "С-05-23",
                                    person = "Сидорова А.А.",
                                    start = LocalTime(11, 10),
                                    end = LocalTime(12, 45),
                                ),
                            ),
                        ),
                        Day(
                            dayOfWeek = 2,
                            date = tuesday,
                            classes = listOf(
                                classItem(
                                    name = "Электротехника",
                                    type = ClassesType.LAB,
                                    rawType = "Лабораторная работа",
                                    place = "М-402",
                                    groups = "С-05-23",
                                    person = "Козлов К.К.",
                                    start = LocalTime(13, 45),
                                    end = LocalTime(15, 20),
                                ),
                                classItem(
                                    name = "Теоретическая механика",
                                    type = ClassesType.EXAM,
                                    rawType = "Экзамен",
                                    place = "   ",
                                    groups = "",
                                    person = "",
                                    start = LocalTime(10, 0),
                                    end = LocalTime(13, 0),
                                ),
                                classItem(
                                    name = "Факультатив",
                                    type = ClassesType.UNDEFINED,
                                    rawType = null,
                                    place = "",
                                    groups = "",
                                    person = "",
                                    start = LocalTime(17, 20),
                                    end = LocalTime(18, 55),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val ics = IcsExporter.export(schedule)
        assertStrictCrlf(ics)
        assertMaxLineOctets(ics)

        val lines = unfoldLines(ics)
        assertTrue("BEGIN:VTIMEZONE" in lines)
        assertTrue("TZID:Europe/Moscow" in lines)
        assertTrue("BEGIN:STANDARD" in lines)
        assertTrue("DTSTART:20141026T020000" in lines)
        assertTrue("TZOFFSETFROM:+0300" in lines)
        assertTrue("TZOFFSETTO:+0300" in lines)
        assertTrue("TZNAME:MSK" in lines)
        assertTrue("END:STANDARD" in lines)
        assertTrue("END:VTIMEZONE" in lines)

        assertEquals(5, lines.count { it == "BEGIN:VEVENT" })
        assertEquals(5, lines.count { it == "END:VEVENT" })
        assertEquals(5, lines.count { it == "STATUS:CONFIRMED" })
        assertEquals(5, lines.count { it == "DTSTAMP:20260907T000000Z" })

        assertTrue("DTSTART;TZID=Europe/Moscow:20260907T092000" in lines)
        assertTrue("DTEND;TZID=Europe/Moscow:20260907T105500" in lines)
        assertTrue("SUMMARY:Лекция · Высшая математика" in lines)
        assertTrue("SUMMARY:Практика · Физика" in lines)
        assertTrue("SUMMARY:Лабораторная · Электротехника" in lines)
        assertTrue("SUMMARY:Экзамен · Теоретическая механика" in lines)
        assertTrue("SUMMARY:Факультатив" in lines)
        assertTrue("LOCATION:Г-200" in lines)
        assertTrue("DESCRIPTION:Петров П.П.\\nС-05-23\\nЛекция" in lines)

        // Blank location/description are omitted for the exam and undefined classes.
        assertEquals(3, lines.count { it.startsWith("LOCATION:") })
        assertEquals(4, lines.count { it.startsWith("DESCRIPTION:") })
    }

    @Test
    fun `special characters are escaped per rfc 5545`() {
        val date = LocalDate(2026, 10, 1)
        val schedule = scheduleOf(
            name = "Группа; A, B\\C\nD",
            weeks = listOf(
                Week(
                    weekOfYear = 40,
                    weekOfSemester = WeekOfSemester.Studying(5),
                    firstDayOfWeek = LocalDate(2026, 9, 28),
                    days = listOf(
                        Day(
                            dayOfWeek = 4,
                            date = date,
                            classes = listOf(
                                classItem(
                                    name = "A\\B; C, D\r\nE\rF\nG",
                                    type = ClassesType.COURSE,
                                    rawType = "Курсовая; проект, 1",
                                    place = "Корпус\\А; ауд., 101",
                                    groups = "А-01, А-02",
                                    person = "Иванов; Пётр\r\nдоцент",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val ics = IcsExporter.export(schedule)
        assertStrictCrlf(ics)
        assertMaxLineOctets(ics)

        val lines = unfoldLines(ics)
        assertTrue("X-WR-CALNAME:Группа\\; A\\, B\\\\C\\nD" in lines)
        assertTrue("SUMMARY:Курсовая · A\\\\B\\; C\\, D\\nE\\nF\\nG" in lines)
        assertTrue("LOCATION:Корпус\\\\А\\; ауд.\\, 101" in lines)
        assertTrue("DESCRIPTION:Иванов\\; Пётр\\nдоцент\\nА-01\\, А-02\\nКурсовая\\; проект\\, 1" in lines)
    }

    @Test
    fun `uids are deterministic across exports and distinct across classes`() {
        val date = LocalDate(2026, 10, 5)
        val schedule = scheduleOf(
            name = "ЭЛ-02-23",
            weeks = listOf(
                Week(
                    weekOfYear = 41,
                    weekOfSemester = WeekOfSemester.Studying(6),
                    firstDayOfWeek = date,
                    days = listOf(
                        Day(
                            dayOfWeek = 1,
                            date = date,
                            classes = listOf(
                                classItem(name = "Физика", place = "Г-100", start = LocalTime(9, 20), end = LocalTime(10, 55)),
                                classItem(name = "Физика", place = "Г-101", start = LocalTime(9, 20), end = LocalTime(10, 55)),
                                classItem(name = "Математика", place = "Г-100", start = LocalTime(11, 10), end = LocalTime(12, 45)),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val first = IcsExporter.export(schedule)
        val second = IcsExporter.export(schedule)
        assertEquals(first, second)

        val uids = unfoldLines(first).filter { it.startsWith("UID:") }.map { it.removePrefix("UID:") }
        assertEquals(3, uids.size)
        assertEquals(3, uids.toSet().size)
        val uidPattern = Regex("^[0-9a-f]{16}@mpeihub\\.ru$")
        for (uid in uids) {
            assertTrue(uidPattern.matches(uid), "UID must be 16 lowercase hex chars + @mpeihub.ru: $uid")
        }
    }

    @Test
    fun `long cyrillic summary and description fold at 75 octets without corrupting utf8`() {
        val longName = "Очень длинное название дисциплины с кириллическими символами и дополнительной информацией о потоке студентов НИУ МЭИ для проверки переноса строк"
        val longPerson = "Профессор Константинопольский Александр Владимирович старший преподаватель кафедры прикладной математики и информатики"
        val longGroups = "А-01-23 А-02-23 А-03-23 А-04-23 А-05-23 А-06-23 А-07-23 А-08-23"
        val longRawType = "Лекционное занятие повышенной продолжительности с использованием мультимедийного оборудования"
        val date = LocalDate(2026, 11, 2)

        val schedule = scheduleOf(
            name = "Потоковое расписание",
            weeks = listOf(
                Week(
                    weekOfYear = 45,
                    weekOfSemester = WeekOfSemester.Studying(10),
                    firstDayOfWeek = date,
                    days = listOf(
                        Day(
                            dayOfWeek = 1,
                            date = date,
                            classes = listOf(
                                classItem(
                                    name = longName,
                                    type = ClassesType.CONSULTATION,
                                    rawType = longRawType,
                                    place = "Большая физическая аудитория корпуса Е имени профессора",
                                    groups = longGroups,
                                    person = longPerson,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val ics = IcsExporter.export(schedule)
        assertStrictCrlf(ics)
        assertMaxLineOctets(ics, 75)
        assertFalse(ics.contains('\uFFFD'), "Folded output must not contain replacement character")

        val rawLines = physicalLines(ics)
        assertTrue(rawLines.any { it.startsWith(" ") }, "Expected folded continuation lines starting with space")

        val unfolded = unfoldLines(ics)
        assertFalse(unfolded.any { it.contains('\uFFFD') })
        assertTrue("SUMMARY:Консультация · $longName" in unfolded)
        assertTrue("DESCRIPTION:$longPerson\\n$longGroups\\n$longRawType" in unfolded)
    }

    @Test
    fun `four byte supplementary codepoint does not split across fold boundary`() {
        // Mathematical bold capital A (U+1D400) encodes as 4 UTF-8 bytes and a UTF-16 surrogate pair.
        val supplementary = "\uD835\uDC00"
        val name = "a".repeat(66) + supplementary + "b".repeat(10)
        val date = LocalDate(2026, 11, 9)

        val schedule = scheduleOf(
            name = "UTF8",
            weeks = listOf(
                Week(
                    weekOfYear = 46,
                    weekOfSemester = WeekOfSemester.Studying(11),
                    firstDayOfWeek = date,
                    days = listOf(
                        Day(
                            dayOfWeek = 1,
                            date = date,
                            classes = listOf(
                                classItem(
                                    name = name,
                                    type = ClassesType.UNDEFINED,
                                    rawType = null,
                                    place = "",
                                    groups = "",
                                    person = "",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val ics = IcsExporter.export(schedule)
        assertStrictCrlf(ics)
        assertMaxLineOctets(ics, 75)
        assertFalse(ics.contains('\uFFFD'))

        val unfolded = unfoldLines(ics)
        assertTrue("SUMMARY:$name" in unfolded)
    }

    @Test
    fun `custom timezone omits moscow vtimezone block`() {
        val date = LocalDate(2026, 10, 12)
        val schedule = scheduleOf(
            name = "UTC Schedule",
            weeks = listOf(
                Week(
                    weekOfYear = 42,
                    weekOfSemester = WeekOfSemester.Studying(7),
                    firstDayOfWeek = date,
                    days = listOf(
                        Day(
                            dayOfWeek = 1,
                            date = date,
                            classes = listOf(classItem(name = "Seminar", type = ClassesType.PRACTICE)),
                        ),
                    ),
                ),
            ),
        )

        val ics = IcsExporter.export(schedule, zoneId = "UTC")
        assertStrictCrlf(ics)
        assertMaxLineOctets(ics)

        val lines = unfoldLines(ics)
        assertTrue("X-WR-TIMEZONE:UTC" in lines)
        assertFalse("BEGIN:VTIMEZONE" in lines)
        assertTrue("DTSTART;TZID=UTC:20261012T092000" in lines)
        assertTrue("DTEND;TZID=UTC:20261012T105500" in lines)
    }

    @Test
    fun `suggested file name sanitizes unsafe chars and ends with ics`() {
        assertEquals("А-01-23.ics", IcsExporter.suggestedFileName(scheduleOf(name = "А-01-23")))
        assertEquals(
            "Иванов-И-И-кафедра.ics",
            IcsExporter.suggestedFileName(scheduleOf(name = "  Иванов И. И. / кафедра  ")),
        )
        assertEquals(
            "A-B-C-D-E-F-G-H-I-J.ics",
            IcsExporter.suggestedFileName(scheduleOf(name = "A/B\\C:D*E?F\"G<H>I|J")),
        )
        assertEquals("schedule.ics", IcsExporter.suggestedFileName(scheduleOf(name = "   ///...---   ")))
        assertEquals("schedule.ics", IcsExporter.suggestedFileName(scheduleOf(name = "")))

        val longFileName = IcsExporter.suggestedFileName(scheduleOf(name = "Очень Длинное Название ".repeat(10)))
        assertTrue(longFileName.endsWith(".ics"))
        assertTrue(longFileName.length <= 68)
        assertFalse(longFileName.contains("--"))
        assertFalse(longFileName.startsWith("-"))
        assertFalse(longFileName.endsWith("-.ics"))
    }
}
