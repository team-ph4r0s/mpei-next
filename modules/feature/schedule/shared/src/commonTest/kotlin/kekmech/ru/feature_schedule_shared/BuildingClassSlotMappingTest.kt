package kekmech.ru.feature_schedule_shared

import kekmech.ru.lib_mpei_api.MpeiClassesDto
import kekmech.ru.lib_mpei_api.MpeiGroupRefDto
import kekmech.ru.lib_mpei_api.MpeiLecturerDto
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class BuildingClassSlotMappingTest {

    private fun dto(
        begin: String = "09:20",
        end: String = "10:55",
        discipline: String = "Физика",
        kind: String? = "Лекция",
        auditorium: String? = "Е-101",
        auditoriumOid: Long? = 42L,
        lessonNumber: Int? = null,
        lecturer: String? = "Иванов И.И.",
        listOfLecturers: List<MpeiLecturerDto> = emptyList(),
        stream: String? = null,
        group: String? = null,
        subGroup: String? = null,
        listGroups: List<MpeiGroupRefDto> = emptyList(),
    ): MpeiClassesDto = MpeiClassesDto(
        auditorium = auditorium,
        auditoriumOid = auditoriumOid,
        beginLesson = begin,
        endLesson = end,
        date = "2026.10.27",
        discipline = discipline,
        kindOfWork = kind,
        lecturer = lecturer,
        listOfLecturers = listOfLecturers,
        stream = stream,
        group = group,
        subGroup = subGroup,
        listGroups = listGroups,
        lessonNumberStart = lessonNumber,
    )

    @Test
    fun `maps full slot fields and deduplicates coLecturers excluding primary`() {
        val slot = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(
                    kind = "  Лекция  ",
                    auditorium = "Е-205",
                    auditoriumOid = 77L,
                    lessonNumber = 2,
                    lecturer = "  Иванов И.И. ",
                    listOfLecturers = listOf(
                        MpeiLecturerDto(lecturer = "иванов и.и."),
                        MpeiLecturerDto(lecturer = " Петров П.П. "),
                        MpeiLecturerDto(lecturer = "Петров П.П."),
                        MpeiLecturerDto(lecturer = "Сидоров С.С."),
                        MpeiLecturerDto(lecturer = "-"),
                    ),
                    stream = "Поток ИЭ",
                    group = "ИЭ-41-24",
                    subGroup = "ИЭ-41-24 (1)",
                    listGroups = listOf(
                        MpeiGroupRefDto(group = " ИЭ-41-24 "),
                        MpeiGroupRefDto(group = "ИЭ-41-24"),
                        MpeiGroupRefDto(group = "ИЭ-42-24"),
                        MpeiGroupRefDto(group = "!Вакансия"),
                    ),
                ),
            ),
        )

        assertEquals("Е-205", slot.auditorium)
        assertEquals(77L, slot.auditoriumOid)
        assertEquals(LocalTime(9, 20), slot.start)
        assertEquals(LocalTime(10, 55), slot.end)
        assertEquals("Физика", slot.discipline)
        assertEquals(2, slot.lessonNumber)
        assertEquals("Лекция", slot.rawType)
        assertEquals(ClassesType.LECTURE, slot.type)
        assertEquals("Иванов И.И.", slot.lecturer)
        assertEquals(listOf("Петров П.П.", "Сидоров С.С."), slot.coLecturers)
        assertEquals("Поток ИЭ", slot.groups)
        assertEquals(listOf("ИЭ-41-24", "ИЭ-42-24"), slot.groupList)
    }

    @Test
    fun `promotes first valid lecturer when primary is placeholder`() {
        val slot = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(
                    lecturer = "!вакансия",
                    listOfLecturers = listOf(
                        MpeiLecturerDto(lecturer = "!не определена"),
                        MpeiLecturerDto(lecturer = "  Петров П.П.  "),
                        MpeiLecturerDto(lecturer = "петров п.п."),
                        MpeiLecturerDto(lecturer = "Сидоров С.С."),
                    ),
                ),
            ),
        )

        assertEquals("Петров П.П.", slot.lecturer)
        assertEquals(listOf("Сидоров С.С."), slot.coLecturers)
    }

    @Test
    fun `groups fall back from stream to group to subGroup and populate groupList`() {
        val fromStream = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(
                    stream = "Поток 1",
                    group = "ИЭ-41-24",
                    subGroup = "ИЭ-41-24 (1)",
                    listGroups = listOf(MpeiGroupRefDto(group = "ИЭ-41-24")),
                ),
            ),
        )
        assertEquals("Поток 1", fromStream.groups)
        assertEquals(listOf("ИЭ-41-24"), fromStream.groupList)

        val fromGroup = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(
                    stream = "-",
                    group = " ИЭ-41-24 ",
                    subGroup = "ИЭ-41-24 (1)",
                ),
            ),
        )
        assertEquals("ИЭ-41-24", fromGroup.groups)

        val fromSubGroup = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(
                    stream = "!не определена",
                    group = "!вакансия",
                    subGroup = " ИЭ-41-24 (2) ",
                ),
            ),
        )
        assertEquals("ИЭ-41-24 (2)", fromSubGroup.groups)

        val none = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(
                dto(stream = "-", group = "!не определена", subGroup = "!другое"),
            ),
        )
        assertEquals("", none.groups)
        assertEquals(emptyList(), none.groupList)
    }

    @Test
    fun `rawType and ClassesType map across known kinds`() {
        val samples = listOf(
            "Лекция" to ClassesType.LECTURE,
            "Лабораторная работа" to ClassesType.LAB,
            "Практика" to ClassesType.PRACTICE,
            "Курсовой проект" to ClassesType.COURSE,
            "Экзамен" to ClassesType.EXAM,
            "Консультация" to ClassesType.CONSULTATION,
            "Прочее" to ClassesType.UNDEFINED,
        )
        for ((raw, expectedType) in samples) {
            val slot = assertNotNull(MpeiScheduleMapper.mapBuildingClassSlot(dto(kind = raw)))
            assertEquals(raw, slot.rawType)
            assertEquals(expectedType, slot.type)
        }
    }

    @Test
    fun `filters placeholders from rawType lecturer coLecturers groups and groupList`() {
        val placeholders = listOf("-", "!вакансия", "!не определена", "!служебная", "   ")
        for (value in placeholders) {
            val slot = assertNotNull(
                MpeiScheduleMapper.mapBuildingClassSlot(
                    dto(
                        kind = value,
                        lecturer = value,
                        listOfLecturers = listOf(MpeiLecturerDto(lecturer = value)),
                        stream = value,
                        group = value,
                        subGroup = value,
                        listGroups = listOf(MpeiGroupRefDto(group = value)),
                    ),
                ),
            )
            assertNull(slot.rawType, "Expected null rawType for '$value'")
            assertEquals(ClassesType.UNDEFINED, slot.type)
            assertEquals("", slot.lecturer, "Expected empty lecturer for '$value'")
            assertEquals(emptyList(), slot.coLecturers, "Expected empty coLecturers for '$value'")
            assertEquals("", slot.groups, "Expected empty groups for '$value'")
            assertEquals(emptyList(), slot.groupList, "Expected empty groupList for '$value'")
        }
    }

    @Test
    fun `returns null when beginLesson or endLesson is invalid`() {
        assertNull(MpeiScheduleMapper.mapBuildingClassSlot(dto(begin = "invalid", end = "10:55")))
        assertNull(MpeiScheduleMapper.mapBuildingClassSlot(dto(begin = "09:20", end = "bad")))
        assertNull(MpeiScheduleMapper.mapBuildingClassSlot(dto(begin = "", end = "")))
    }

    @Test
    fun `lessonNumber falls back to start time or null when outside schedule bounds`() {
        val derived = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(dto(begin = "13:45", end = "15:20", lessonNumber = null)),
        )
        assertEquals(3, derived.lessonNumber)

        val outOfRange = assertNotNull(
            MpeiScheduleMapper.mapBuildingClassSlot(dto(begin = "07:00", end = "08:00", lessonNumber = null)),
        )
        assertNull(outOfRange.lessonNumber)
    }

    @Test
    fun `BuildingClassSlot retains backward compatible defaults`() {
        val slot = BuildingClassSlot(
            auditorium = "Е-101",
            auditoriumOid = 1L,
            start = LocalTime(9, 20),
            end = LocalTime(10, 55),
            discipline = "Физика",
            lessonNumber = 1,
        )
        assertNull(slot.rawType)
        assertEquals(ClassesType.UNDEFINED, slot.type)
        assertEquals("", slot.lecturer)
        assertEquals(emptyList(), slot.coLecturers)
        assertEquals("", slot.groups)
        assertEquals(emptyList(), slot.groupList)
    }
}
