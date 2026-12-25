package kekmech.ru.shared.schedule

import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.Day
import kekmech.ru.feature_schedule_shared.Time
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ScheduleFilterTest {

    @Test
    fun `availableSubGroups trims deduplicates case-insensitively and sorts naturally`() {
        val week = testWeek(
            Day(
                dayOfWeek = 1,
                date = LocalDate(2026, 9, 7),
                classes = listOf(
                    testClass(name = "C1", subGroup = "10"),
                    testClass(name = "C2", subGroup = "2"),
                    testClass(name = "C3", subGroup = "   "),
                    testClass(name = "C4", subGroup = "Group B"),
                    testClass(name = "C5", subGroup = " group b "),
                    testClass(name = "C6", subGroup = "alpha 10"),
                ),
            ),
            Day(
                dayOfWeek = 2,
                date = LocalDate(2026, 9, 8),
                classes = listOf(
                    testClass(name = "C7", subGroup = "1"),
                    testClass(name = "C8", subGroup = " 2 "),
                    testClass(name = "C9", subGroup = null),
                    testClass(name = "C10", subGroup = ""),
                    testClass(name = "C11", subGroup = "ALPHA 2"),
                    testClass(name = "C12", subGroup = "Alpha 2"),
                ),
            ),
        )

        assertEquals(
            listOf("1", "2", "10", "ALPHA 2", "alpha 10", "Group B"),
            availableSubGroups(week),
        )
    }

    @Test
    fun `availableSubGroups returns empty when no subgroups exist`() {
        val emptyWeek = testWeek()
        val weekWithoutSubGroups = testWeek(
            Day(
                dayOfWeek = 1,
                date = LocalDate(2026, 9, 7),
                classes = listOf(
                    testClass(name = "Lecture", subGroup = null),
                    testClass(name = "Practice", subGroup = ""),
                    testClass(name = "Lab", subGroup = "   "),
                ),
            ),
        )

        assertEquals(emptyList(), availableSubGroups(emptyWeek))
        assertEquals(emptyList(), availableSubGroups(weekWithoutSubGroups))
    }

    @Test
    fun `filterClasses with ALL and null subGroup returns all classes unchanged`() {
        val classes = listOf(
            testClass(name = "Lecture", type = ClassesType.LECTURE, subGroup = null),
            testClass(name = "Lab 1", type = ClassesType.LAB, subGroup = "1"),
            testClass(name = "Exam", type = ClassesType.EXAM, subGroup = "2", url1 = "https://example.com/exam"),
        )

        assertEquals(classes, filterClasses(classes, ScheduleFilter()))
        assertEquals(classes, filterClasses(classes, ScheduleFilter(option = ClassFilterOption.ALL, subGroup = null)))
        assertEquals(classes, filterClasses(classes, ScheduleFilter(option = ClassFilterOption.ALL, subGroup = "   ")))
    }

    @Test
    fun `filterClasses filters by LECTURE PRACTICE LAB and EXAM`() {
        val lecture = testClass(name = "Lecture", type = ClassesType.LECTURE)
        val practice = testClass(name = "Practice", type = ClassesType.PRACTICE)
        val lab = testClass(name = "Lab", type = ClassesType.LAB)
        val exam = testClass(name = "Exam", type = ClassesType.EXAM)
        val course = testClass(name = "Course", type = ClassesType.COURSE)
        val consultation = testClass(name = "Consultation", type = ClassesType.CONSULTATION)
        val undefined = testClass(name = "Undefined", type = ClassesType.UNDEFINED)
        val classes = listOf(lecture, practice, lab, exam, course, consultation, undefined)

        assertEquals(listOf(lecture), filterClasses(classes, ScheduleFilter(option = ClassFilterOption.LECTURE)))
        assertEquals(listOf(practice), filterClasses(classes, ScheduleFilter(option = ClassFilterOption.PRACTICE)))
        assertEquals(listOf(lab), filterClasses(classes, ScheduleFilter(option = ClassFilterOption.LAB)))
        assertEquals(listOf(exam), filterClasses(classes, ScheduleFilter(option = ClassFilterOption.EXAM)))
    }

    @Test
    fun `filterClasses ONLINE matches classes with url1 or url2 and ignores blank urls`() {
        val url1Only = testClass(name = "URL1", url1 = "https://example.com/1", url2 = null)
        val url2Only = testClass(name = "URL2", url1 = null, url2 = "https://example.com/2")
        val blankUrl1ValidUrl2 = testClass(name = "Blank1Valid2", url1 = "   ", url2 = "https://example.com/3")
        val bothUrls = testClass(name = "Both", url1 = "https://example.com/a", url2 = "https://example.com/b")
        val noUrls = testClass(name = "None", url1 = null, url2 = null)
        val blankUrls = testClass(name = "Blank", url1 = "", url2 = "   ")
        val classes = listOf(url1Only, url2Only, blankUrl1ValidUrl2, bothUrls, noUrls, blankUrls)

        val result = filterClasses(classes, ScheduleFilter(option = ClassFilterOption.ONLINE))

        assertEquals(listOf(url1Only, url2Only, blankUrl1ValidUrl2, bothUrls), result)
    }

    @Test
    fun `filterClasses with subGroup keeps shared whole-group classes and case-insensitive matches`() {
        val sharedNull = testClass(name = "SharedNull", subGroup = null)
        val sharedEmpty = testClass(name = "SharedEmpty", subGroup = "")
        val sharedBlank = testClass(name = "SharedBlank", subGroup = "   ")
        val groupA = testClass(name = "GroupA", subGroup = "Group A")
        val groupAPadded = testClass(name = "GroupAPadded", subGroup = " group a ")
        val groupB = testClass(name = "GroupB", subGroup = "Group B")
        val classes = listOf(sharedNull, sharedEmpty, sharedBlank, groupA, groupAPadded, groupB)

        val result = filterClasses(classes, ScheduleFilter(subGroup = " group a "))

        assertEquals(listOf(sharedNull, sharedEmpty, sharedBlank, groupA, groupAPadded), result)
    }

    @Test
    fun `filterClasses combines class type option and subGroup`() {
        val sharedLab = testClass(name = "SharedLab", type = ClassesType.LAB, subGroup = null)
        val lab1 = testClass(name = "Lab1", type = ClassesType.LAB, subGroup = "1")
        val lab2 = testClass(name = "Lab2", type = ClassesType.LAB, subGroup = "2")
        val lecture1 = testClass(name = "Lecture1", type = ClassesType.LECTURE, subGroup = "1")
        val online2 = testClass(name = "Online2", type = ClassesType.PRACTICE, subGroup = "2", url2 = "https://example.com/2")
        val onlineShared = testClass(name = "OnlineShared", type = ClassesType.LECTURE, subGroup = " ", url1 = "https://example.com/s")
        val online1 = testClass(name = "Online1", type = ClassesType.LAB, subGroup = "1", url1 = "https://example.com/1")
        val classes = listOf(sharedLab, lab1, lab2, lecture1, online2, onlineShared, online1)

        assertEquals(
            listOf(sharedLab, lab1, online1),
            filterClasses(classes, ScheduleFilter(option = ClassFilterOption.LAB, subGroup = "1")),
        )
        assertEquals(
            listOf(online2, onlineShared),
            filterClasses(classes, ScheduleFilter(option = ClassFilterOption.ONLINE, subGroup = "2")),
        )
    }

    @Test
    fun `ScheduleFilter isActive reflects option and subGroup state`() {
        assertFalse(ScheduleFilter().isActive)
        assertFalse(ScheduleFilter(option = ClassFilterOption.ALL, subGroup = null).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.LECTURE).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.PRACTICE).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.LAB).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.EXAM).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.ONLINE).isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.ALL, subGroup = "1").isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.LAB, subGroup = "2").isActive)
        assertTrue(ScheduleFilter(option = ClassFilterOption.ALL, subGroup = "").isActive)
    }

    private fun testWeek(vararg days: Day): Week = Week(
        weekOfYear = 37,
        weekOfSemester = WeekOfSemester.Studying(num = 1),
        firstDayOfWeek = LocalDate(2026, 9, 7),
        days = days.toList(),
    )

    private fun testClass(
        name: String,
        type: ClassesType = ClassesType.LECTURE,
        subGroup: String? = null,
        url1: String? = null,
        url2: String? = null,
    ): Classes = Classes(
        name = name,
        type = type,
        rawType = null,
        place = "A-101",
        groups = "A-01-22",
        person = "Ivanov I.I.",
        time = Time(start = LocalTime(9, 20), end = LocalTime(10, 55)),
        number = 1,
        url1 = url1,
        url2 = url2,
        subGroup = subGroup,
    )
}
