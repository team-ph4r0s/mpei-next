package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TeacherWorkloadTest {

    private val monday = LocalDate(2026, 11, 2)

    private fun lesson(
        type: ClassesType = ClassesType.LECTURE,
        groups: String = "",
        groupList: List<String> = emptyList(),
        number: Int = 1,
        start: LocalTime = LocalTime(9, 20),
        end: LocalTime = LocalTime(10, 55),
    ) = Classes(
        name = "Предмет",
        type = type,
        rawType = null,
        place = "А-101",
        groups = groups,
        person = "Иванов И.И.",
        time = Time(start, end),
        number = number,
        groupList = groupList,
    )

    private fun day(offset: Int, vararg classes: Classes) = Day(
        dayOfWeek = offset + 1,
        date = monday.plus(offset, DateTimeUnit.DAY),
        classes = classes.toList(),
    )

    private fun week(days: List<Day>) = Week(
        weekOfYear = 45,
        weekOfSemester = WeekOfSemester.Studying(10),
        firstDayOfWeek = monday,
        days = days,
    )

    @Test
    fun `empty week returns zero counts and no groups`() {
        val summaryFromNoDays = calculateWeeklyWorkload(week(emptyList()))
        val summaryFromEmptyDays = calculateWeeklyWorkload(
            week(
                listOf(
                    day(0),
                    day(1),
                    day(2),
                ),
            ),
        )
        val expected = WeeklyWorkloadSummary(
            totalClasses = 0,
            lectureCount = 0,
            practiceCount = 0,
            labCount = 0,
            otherCount = 0,
            totalAcademicHours = 0,
            distinctGroups = emptyList(),
            busyDays = 0,
        )

        assertEquals(expected, summaryFromNoDays)
        assertEquals(expected, summaryFromEmptyDays)
    }

    @Test
    fun `mixed class types are categorized and multiplied into academic hours`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(
                        0,
                        lesson(type = ClassesType.LECTURE, groups = "А-01-22"),
                        lesson(type = ClassesType.LECTURE, groups = "А-02-22"),
                        lesson(type = ClassesType.PRACTICE, groups = "А-01-22"),
                    ),
                    day(
                        1,
                        lesson(type = ClassesType.LAB, groups = "А-01-22"),
                        lesson(type = ClassesType.COURSE, groups = "А-01-22"),
                    ),
                    day(
                        2,
                        lesson(type = ClassesType.EXAM, groups = "А-02-22"),
                        lesson(type = ClassesType.CONSULTATION, groups = "А-02-22"),
                        lesson(type = ClassesType.UNDEFINED, groups = "А-03-22"),
                    ),
                ),
            ),
        )

        assertEquals(8, result.totalClasses)
        assertEquals(2, result.lectureCount)
        assertEquals(1, result.practiceCount)
        assertEquals(1, result.labCount)
        assertEquals(4, result.otherCount)
        assertEquals(16, result.totalAcademicHours)
        assertEquals(3, result.busyDays)
        assertEquals(listOf("А-01-22", "А-02-22", "А-03-22"), result.distinctGroups)
    }

    @Test
    fun `groupList takes precedence over groups and entries are deduplicated case insensitively`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(
                        0,
                        lesson(
                            groups = "Ignored-99-22, AlsoIgnored-00-22",
                            groupList = listOf(" Э-02-22 ", "", "  ", "а-01-22"),
                        ),
                        lesson(
                            groups = " б-03-22 ; А-01-22 , э-02-22 ; ; Г-04-22 ",
                            groupList = emptyList(),
                        ),
                    ),
                ),
            ),
        )

        assertEquals(listOf("а-01-22", "б-03-22", "Г-04-22", "Э-02-22"), result.distinctGroups)
    }

    @Test
    fun `busyDays counts only days with at least one class`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(0),
                    day(1, lesson(), lesson(number = 2)),
                    day(2),
                    day(3, lesson()),
                    day(4),
                    day(5),
                ),
            ),
        )

        assertEquals(3, result.totalClasses)
        assertEquals(6, result.totalAcademicHours)
        assertEquals(2, result.busyDays)
    }

    @Test
    fun `sunday classes are included in workload summary`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(0, lesson(type = ClassesType.LECTURE, groups = "А-01-22")),
                    day(6, lesson(type = ClassesType.CONSULTATION, groups = "Б-02-22")),
                ),
            ),
        )

        assertEquals(2, result.totalClasses)
        assertEquals(1, result.lectureCount)
        assertEquals(1, result.otherCount)
        assertEquals(4, result.totalAcademicHours)
        assertEquals(2, result.busyDays)
        assertEquals(listOf("А-01-22", "Б-02-22"), result.distinctGroups)
    }

    @Test
    fun `compact mpei group shorthand expands and deduplicates across classes`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(
                        0,
                        lesson(type = ClassesType.LECTURE, groups = "ИЭ-20,21-24"),
                        lesson(type = ClassesType.PRACTICE, groups = "иэ-21-24; ИЭ-22-24"),
                    ),
                    day(
                        1,
                        lesson(type = ClassesType.LAB, groups = "ИЭ-20-24"),
                    ),
                ),
            ),
        )

        assertEquals(listOf("ИЭ-20-24", "ИЭ-21-24", "ИЭ-22-24"), result.distinctGroups)
    }

    @Test
    fun `compact mpei group shorthand inside groupList expands and deduplicates case insensitively`() {
        val result = calculateWeeklyWorkload(
            week(
                listOf(
                    day(
                        0,
                        lesson(
                            groups = "Ignored-99-24",
                            groupList = listOf(" ИЭ-20,21-24 ", "   ", "иэ-20-24"),
                        ),
                        lesson(
                            groups = "ЭЛ-01,02-23",
                            groupList = listOf(" ", ""),
                        ),
                    ),
                ),
            ),
        )

        assertEquals(listOf("ИЭ-20-24", "ИЭ-21-24", "ЭЛ-01-23", "ЭЛ-02-23"), result.distinctGroups)
    }
}
