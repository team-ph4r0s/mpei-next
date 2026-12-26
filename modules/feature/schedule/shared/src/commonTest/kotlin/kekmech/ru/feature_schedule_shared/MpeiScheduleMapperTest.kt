package kekmech.ru.feature_schedule_shared

import kekmech.ru.lib_mpei_api.MpeiAuditoriumDto
import kekmech.ru.lib_mpei_api.MpeiBuildingDto
import kekmech.ru.lib_mpei_api.MpeiChairDto
import kekmech.ru.lib_mpei_api.MpeiClassesDto
import kekmech.ru.lib_mpei_api.MpeiFacultyDto
import kekmech.ru.lib_mpei_api.MpeiGroupRefDto
import kekmech.ru.lib_mpei_api.MpeiLecturerDto
import kekmech.ru.lib_mpei_api.MpeiSearchResultDto
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class MpeiScheduleMapperTest {

    private val monday = LocalDate(2026, 10, 26)

    private fun dto(
        date: String = "2026.10.27",
        begin: String = "09:20",
        end: String = "10:55",
        kind: String? = "Лекция",
        lecturer: String? = "Иванов И.И.",
        stream: String? = null,
        group: String? = "А-01-22",
        subGroup: String? = null,
        lessonNumber: Int? = null,
        auditorium: String? = "Е-101",
        auditoriumOid: Long? = null,
        building: String? = null,
        buildingOid: Long? = null,
        lecturerTitle: String? = null,
        lecturerRank: String? = null,
        lecturerEmail: String? = null,
        listOfLecturers: List<MpeiLecturerDto> = emptyList(),
        listGroups: List<MpeiGroupRefDto> = emptyList(),
        url1: String? = null,
        url1Description: String? = null,
        url2: String? = null,
        url2Description: String? = null,
        detailInfo: String? = null,
    ) = MpeiClassesDto(
        auditorium = auditorium,
        beginLesson = begin,
        endLesson = end,
        date = date,
        discipline = "Физика",
        kindOfWork = kind,
        lecturer = lecturer,
        group = group,
        subGroup = subGroup,
        stream = stream,
        lessonNumberStart = lessonNumber,
        auditoriumOid = auditoriumOid,
        building = building,
        buildingOid = buildingOid,
        lecturerTitle = lecturerTitle,
        lecturerRank = lecturerRank,
        lecturerEmail = lecturerEmail,
        listOfLecturers = listOfLecturers,
        listGroups = listGroups,
        url1 = url1,
        url1Description = url1Description,
        url2 = url2,
        url2Description = url2Description,
        detailInfo = detailInfo,
    )

    private fun map(vararg items: MpeiClassesDto) =
        MpeiScheduleMapper.mapWeek("А-01-22", 9, ScheduleType.GROUP, monday, items.toList())

    @Test
    fun `search result of a teacher and of a group`() {
        val person = MpeiScheduleMapper.mapSearchResult(MpeiSearchResultDto(5, "Иванов И.И.", null, "person"))
        assertEquals(SearchResult("5", "Иванов И.И.", "", ScheduleType.PERSON), person)
        val group = MpeiScheduleMapper.mapSearchResult(MpeiSearchResultDto(9, "А-01-22", "Группа", "group"))
        assertEquals(ScheduleType.GROUP, group.type)
        assertEquals("Группа", group.description)
    }

    @Test
    fun `a week has seven days from Monday and the days without classes are empty`() {
        val week = map(dto()).weeks.single()
        assertEquals(7, week.days.size)
        assertEquals(monday, week.firstDayOfWeek)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), week.days.map { it.dayOfWeek })
        assertEquals(1, week.days[1].classes.size)
        assertTrue(week.days.filterIndexed { index, _ -> index != 1 }.all { it.classes.isEmpty() })
    }

    @Test
    fun `classes of a day are sorted by the start`() {
        val day = map(dto(begin = "12:50", end = "14:25"), dto(begin = "09:20", end = "10:55")).weeks.single().days[1]
        assertEquals(listOf(LocalTime(9, 20), LocalTime(12, 50)), day.classes.map { it.time.start })
    }

    @Test
    fun `a class with a date that is not a date is skipped`() {
        assertTrue(map(dto(date = "завтра")).weeks.single().days.all { it.classes.isEmpty() })
    }

    @Test
    fun `fields of a class`() {
        val classes = map(dto(stream = "Поток 3")).weeks.single().days[1].classes.single()
        assertEquals("Физика", classes.name)
        assertEquals(ClassesType.LECTURE, classes.type)
        assertEquals("Лекция", classes.rawType)
        assertEquals("Е-101", classes.place)
        assertEquals("Поток 3", classes.groups)
        assertEquals("Иванов И.И.", classes.person)
        assertEquals(1, classes.number)
    }

    @Test
    fun `groups come from the group when there is no stream`() {
        assertEquals("А-01-22", map(dto()).weeks.single().days[1].classes.single().groups)
    }

    @Test
    fun `a vacancy is not a teacher`() {
        assertEquals("", map(dto(lecturer = "Вакансия")).weeks.single().days[1].classes.single().person)
    }

    @Test
    fun `the number of the class comes from the API or from the time`() {
        assertEquals(5, map(dto(lessonNumber = 5)).weeks.single().days[1].classes.single().number)
        assertEquals(3, map(dto(begin = "13:45", end = "15:20")).weeks.single().days[1].classes.single().number)
    }

    @Test
    fun `a time that cannot be read becomes the first class`() {
        val time = map(dto(begin = "?", end = "?")).weeks.single().days[1].classes.single().time
        assertEquals(Time(LocalTime(9, 20), LocalTime(10, 55)), time)
    }

    @Test
    fun `type of classes by the words`() {
        assertEquals(ClassesType.LECTURE, MpeiScheduleMapper.mapClassesType("Лекция"))
        assertEquals(ClassesType.LAB, MpeiScheduleMapper.mapClassesType("Лабораторная работа"))
        assertEquals(ClassesType.PRACTICE, MpeiScheduleMapper.mapClassesType("Практика"))
        assertEquals(ClassesType.COURSE, MpeiScheduleMapper.mapClassesType("Курсовой проект"))
        assertEquals(ClassesType.EXAM, MpeiScheduleMapper.mapClassesType("Экзамен"))
        assertEquals(ClassesType.CONSULTATION, MpeiScheduleMapper.mapClassesType("Консультация"))
        assertEquals(ClassesType.UNDEFINED, MpeiScheduleMapper.mapClassesType(""))
    }

    @Test
    fun `lesson numbers at the borders of the breaks`() {
        assertEquals(-1, MpeiScheduleMapper.lessonNumber(LocalTime(8, 29)))
        assertEquals(1, MpeiScheduleMapper.lessonNumber(LocalTime(8, 30)))
        assertEquals(1, MpeiScheduleMapper.lessonNumber(LocalTime(10, 15)))
        assertEquals(2, MpeiScheduleMapper.lessonNumber(LocalTime(10, 16)))
        assertEquals(7, MpeiScheduleMapper.lessonNumber(LocalTime(21, 30)))
        assertEquals(-1, MpeiScheduleMapper.lessonNumber(LocalTime(21, 31)))
    }

    @Test
    fun `week of the semester in autumn`() {
        // 1 September 2026 is a Tuesday: the semester starts on the week of Monday 31 August. The rules of the Android
        // app (moved as they are) take a Monday in August for the spring branch, so that first week is not counted
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 8, 31)))
        assertEquals(2, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 9, 7)))
        assertEquals(9, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 10, 26)))
        assertEquals(18, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 12, 28)))
        // the weeks after the 18th are the session
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2027, 1, 4)))
    }

    @Test
    fun `week of the semester when 1 September is a Sunday`() {
        // 1 September 2024 is a Sunday: the semester starts on Monday 2 September
        assertEquals(1, MpeiScheduleMapper.weekOfSemester(LocalDate(2024, 9, 2)))
    }

    @Test
    fun `week of the semester in spring`() {
        // 1 February 2026 is a Sunday: the week of Monday 26 January is the first one, but it is in January and the rules
        // of the Android app count January as the autumn semester, so the first week that is counted is 2 February
        assertEquals(2, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 2, 2)))
        assertEquals(6, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 3, 2)))
    }

    @Test
    fun `week outside of the semester is not studying`() {
        val week = MpeiScheduleMapper.mapWeek("x", 1, ScheduleType.GROUP, LocalDate(2026, 7, 6), emptyList()).weeks.single()
        assertEquals(WeekOfSemester.NonStudying, week.weekOfSemester)
        val studying = map().weeks.single()
        assertEquals(WeekOfSemester.Studying(9), studying.weekOfSemester)
    }

    @Test
    fun `week of the year starts on Monday and the first week has four days of the year`() {
        assertEquals(44, MpeiScheduleMapper.weekOfYear(LocalDate(2026, 10, 26)))
        // 1 January 2026 is a Thursday: the days of 29 December to 4 January are the first week of 2026
        assertEquals(1, MpeiScheduleMapper.weekOfYear(LocalDate(2026, 1, 1)))
        // 1 January 2027 is a Friday: three days of the year, they belong to week 0
        assertEquals(0, MpeiScheduleMapper.weekOfYear(LocalDate(2027, 1, 1)))
        assertEquals(1, MpeiScheduleMapper.weekOfYear(LocalDate(2027, 1, 4)))
    }

    @Test
    fun `full seven day week includes Sunday and sorts each day by start time`() {
        val week = map(
            dto(date = "2026.10.26", begin = "13:45", end = "15:20"),
            dto(date = "2026.10.26", begin = "09:20", end = "10:55"),
            dto(date = "2026.10.27", begin = "11:10", end = "12:45"),
            dto(date = "2026.10.28", begin = "15:35", end = "17:10"),
            dto(date = "2026.10.29", begin = "17:25", end = "19:00"),
            dto(date = "2026.10.30", begin = "19:15", end = "20:50"),
            dto(date = "2026.10.31", begin = "09:20", end = "10:55"),
            dto(date = "2026.11.01", begin = "13:45", end = "15:20"),
            dto(date = "2026.11.01", begin = "11:10", end = "12:45"),
        ).weeks.single()

        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), week.days.map { it.dayOfWeek })
        assertEquals(LocalDate(2026, 11, 1), week.days[6].date)
        assertEquals(
            listOf(LocalTime(9, 20), LocalTime(13, 45)),
            week.days[0].classes.map { it.time.start },
        )
        assertEquals(
            listOf(LocalTime(11, 10), LocalTime(13, 45)),
            week.days[6].classes.map { it.time.start },
        )
        assertTrue(week.days.all { it.classes.isNotEmpty() })
    }

    @Test
    fun `rich class fields are mapped and placeholders are cleaned`() {
        val mapped = map(
            dto(
                auditorium = "  Е-205  ",
                auditoriumOid = 42L,
                building = "  Корпус Е  ",
                buildingOid = 7L,
                lecturerTitle = "  Профессор  ",
                lecturerRank = "  д.ф.-м.н.  ",
                subGroup = "  А-01-22 (1)  ",
                stream = "  Поток 1  ",
                url1 = "  https://lms.mpei.ru/course/1  ",
                url1Description = "  Курс в LMS  ",
                url2 = "  https://meet.example/room  ",
                url2Description = "  Онлайн ссылка  ",
                detailInfo = "  Вход со стороны двора  ",
            ),
            dto(
                date = "2026.10.28",
                auditorium = " - ",
                building = "!Не определена",
                lecturerTitle = "!Вакансия",
                lecturerRank = "   ",
                subGroup = "-",
                stream = "!Вакансия",
                url1 = "-",
                url1Description = "!Не определена",
                url2 = "   ",
                url2Description = "-",
                detailInfo = "!Вакансия",
            ),
        ).weeks.single()

        val rich = mapped.days[1].classes.single()
        assertEquals("Е-205", rich.place)
        assertEquals(42L, rich.auditoriumOid)
        assertEquals("Корпус Е", rich.building)
        assertEquals(7L, rich.buildingOid)
        assertEquals("Профессор", rich.lecturerTitle)
        assertEquals("д.ф.-м.н.", rich.lecturerRank)
        assertEquals("А-01-22 (1)", rich.subGroup)
        assertEquals("Поток 1", rich.stream)
        assertEquals("https://lms.mpei.ru/course/1", rich.url1)
        assertEquals("Курс в LMS", rich.url1Description)
        assertEquals("https://meet.example/room", rich.url2)
        assertEquals("Онлайн ссылка", rich.url2Description)
        assertEquals("Вход со стороны двора", rich.detailInfo)

        val cleaned = mapped.days[2].classes.single()
        assertEquals("", cleaned.place)
        assertNull(cleaned.building)
        assertNull(cleaned.lecturerTitle)
        assertNull(cleaned.lecturerRank)
        assertNull(cleaned.subGroup)
        assertNull(cleaned.stream)
        assertNull(cleaned.url1)
        assertNull(cleaned.url1Description)
        assertNull(cleaned.url2)
        assertNull(cleaned.url2Description)
        assertNull(cleaned.detailInfo)
    }

    @Test
    fun `coLecturers filters placeholders and promotes first valid when primary is missing`() {
        val withPrimary = map(
            dto(
                lecturer = "Иванов И.И.",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "иванов и.и."),
                    MpeiLecturerDto(lecturer = "!Не определена"),
                    MpeiLecturerDto(lecturer = " !Вакансия "),
                    MpeiLecturerDto(lecturer = "   "),
                    MpeiLecturerDto(lecturer = "-"),
                    MpeiLecturerDto(lecturer = " Петров П.П. "),
                    MpeiLecturerDto(lecturer = "Петров П.П."),
                    MpeiLecturerDto(lecturer = "Сидоров С.С."),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("Иванов И.И.", withPrimary.person)
        assertEquals(listOf("Петров П.П.", "Сидоров С.С."), withPrimary.coLecturers)

        val promotedFromVacancy = map(
            dto(
                lecturer = "!Вакансия",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "!Не определена"),
                    MpeiLecturerDto(lecturer = " !Вакансия "),
                    MpeiLecturerDto(lecturer = "  Петров П.П.  "),
                    MpeiLecturerDto(lecturer = "петров п.п."),
                    MpeiLecturerDto(lecturer = "Сидоров С.С."),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("Петров П.П.", promotedFromVacancy.person)
        assertEquals(listOf("Сидоров С.С."), promotedFromVacancy.coLecturers)

        val promotedFromBlank = map(
            dto(
                lecturer = "   ",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "Кузнецов К.К."),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("Кузнецов К.К.", promotedFromBlank.person)
        assertEquals(emptyList(), promotedFromBlank.coLecturers)

        val allInvalid = map(
            dto(
                lecturer = "!Не определена",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "!Вакансия"),
                    MpeiLecturerDto(lecturer = "-"),
                    MpeiLecturerDto(lecturer = null),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("", allInvalid.person)
        assertEquals(emptyList(), allInvalid.coLecturers)
    }

    @Test
    fun `groupList trims deduplicates and skips blank or placeholder names`() {
        val mapped = map(
            dto(
                listGroups = listOf(
                    MpeiGroupRefDto(group = "  А-01-22  "),
                    MpeiGroupRefDto(group = "А-01-22"),
                    MpeiGroupRefDto(group = "   "),
                    MpeiGroupRefDto(group = null),
                    MpeiGroupRefDto(group = "-"),
                    MpeiGroupRefDto(group = "!Не определена"),
                    MpeiGroupRefDto(group = "  А-02-22 "),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals(listOf("А-01-22", "А-02-22"), mapped.groupList)
    }

    @Test
    fun `mapBuildings filters hidden and placeholder entries and sorts by name`() {
        val result = MpeiScheduleMapper.mapBuildings(
            listOf(
                MpeiBuildingDto(buildingOid = 1, name = "Скрытый", hidden = 1),
                MpeiBuildingDto(buildingOid = 2, name = "-"),
                MpeiBuildingDto(buildingOid = 3, name = "!Не определена"),
                MpeiBuildingDto(
                    buildingOid = 4,
                    name = "  Корпус М  ",
                    abbr = " М ",
                    address = " - ",
                    availableforgetfreeauditorium = 1,
                    latitude = 55.75,
                    longitude = 37.70,
                ),
                MpeiBuildingDto(
                    buildingOid = 5,
                    name = "корпус А",
                    abbr = "!Не определена",
                    address = " Красноказарменная 14 ",
                    availableforgetfreeauditorium = 0,
                    latitude = 55.76,
                    longitude = 37.71,
                ),
            ),
        )

        assertEquals(
            listOf(
                Building(
                    oid = 5,
                    name = "корпус А",
                    abbr = "",
                    address = "Красноказарменная 14",
                    supportsFreeAuditoriums = false,
                    latitude = 55.76,
                    longitude = 37.71,
                ),
                Building(
                    oid = 4,
                    name = "Корпус М",
                    abbr = "М",
                    address = "",
                    supportsFreeAuditoriums = true,
                    latitude = 55.75,
                    longitude = 37.70,
                ),
            ),
            result,
        )
    }

    @Test
    fun `mapAuditoriums filters placeholders and sorts by building number and name`() {
        val result = MpeiScheduleMapper.mapAuditoriums(
            listOf(
                MpeiAuditoriumDto(auditoriumOid = 1, name = "-"),
                MpeiAuditoriumDto(auditoriumOid = 2, name = "!Не определена"),
                MpeiAuditoriumDto(
                    auditoriumOid = 3,
                    name = "Е-205",
                    number = "205",
                    buildingOid = 7,
                    building = "Е",
                    amount = 60,
                    typeOfAuditorium = "Лекционная",
                    computerEquipment = 0,
                    mediaEquipment = 1,
                ),
                MpeiAuditoriumDto(
                    auditoriumOid = 4,
                    name = "Б-101",
                    number = "101",
                    buildingOid = 2,
                    building = "б",
                    amount = 30,
                    typeOfAuditorium = "-",
                    computerEquipment = 1,
                    mediaEquipment = 0,
                ),
                MpeiAuditoriumDto(
                    auditoriumOid = 5,
                    name = "Е-102",
                    number = "102",
                    buildingOid = 7,
                    building = "Е",
                    amount = 25,
                    typeOfAuditorium = "Лаборатория",
                    computerEquipment = 1,
                    mediaEquipment = 1,
                ),
            ),
        )

        assertEquals(listOf(4L, 5L, 3L), result.map { it.oid })
        assertEquals(
            Auditorium(
                oid = 4,
                name = "Б-101",
                number = "101",
                buildingOid = 2,
                building = "б",
                capacity = 30,
                type = "",
                hasComputer = true,
                hasMedia = false,
            ),
            result.first(),
        )
    }

    @Test
    fun `mapFaculties filters placeholders and sorts by name`() {
        val result = MpeiScheduleMapper.mapFaculties(
            listOf(
                MpeiFacultyDto(facultyOid = 1, name = "!Не определена"),
                MpeiFacultyDto(facultyOid = 2, name = " - "),
                MpeiFacultyDto(facultyOid = 3, name = " ИЭТ ", abbr = " ИЭТ ", institute = " НИУ МЭИ "),
                MpeiFacultyDto(facultyOid = 4, name = "АВТИ", abbr = "-", institute = "!Вакансия"),
            ),
        )

        assertEquals(
            listOf(
                Faculty(oid = 4, name = "АВТИ", abbr = "", institute = ""),
                Faculty(oid = 3, name = "ИЭТ", abbr = "ИЭТ", institute = "НИУ МЭИ"),
            ),
            result,
        )
    }

    @Test
    fun `mapChairs filters placeholders and sorts by name`() {
        val result = MpeiScheduleMapper.mapChairs(
            listOf(
                MpeiChairDto(chairOid = 1, name = "-"),
                MpeiChairDto(chairOid = 2, name = "!Не определена"),
                MpeiChairDto(chairOid = 3, name = " Физика ", abbr = " Физ ", facultyOid = 10, faculty = " ИЭТ "),
                MpeiChairDto(chairOid = 4, name = "автоматизация", abbr = "-", facultyOid = 11, faculty = "!Не определена"),
            ),
        )

        assertEquals(
            listOf(
                Chair(oid = 4, name = "автоматизация", abbr = "", facultyOid = 11, faculty = ""),
                Chair(oid = 3, name = "Физика", abbr = "Физ", facultyOid = 10, faculty = "ИЭТ"),
            ),
            result,
        )
    }

    @Test
    fun `weekOfSemester handles Sept 1 Sunday Feb 1 January continuation and summer`() {
        // 1 September 2024 is a Sunday -> starts Monday 2 September
        assertEquals(1, MpeiScheduleMapper.weekOfSemester(LocalDate(2024, 9, 2)))
        assertEquals(18, MpeiScheduleMapper.weekOfSemester(LocalDate(2024, 12, 30)))
        // January continues the previous autumn semester rather than starting spring
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2025, 1, 6)))
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2025, 1, 27)))
        // 1 February 2027 is a Monday -> starts spring week 1
        assertEquals(1, MpeiScheduleMapper.weekOfSemester(LocalDate(2027, 2, 1)))
        assertEquals(2, MpeiScheduleMapper.weekOfSemester(LocalDate(2027, 2, 8)))
        // 1 February 2026 is a Sunday -> week of 2 February is week 2
        assertEquals(2, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 2, 2)))
        // Summer weeks are outside of the semester
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 6, 15)))
        assertEquals(-1, MpeiScheduleMapper.weekOfSemester(LocalDate(2026, 7, 6)))
        assertEquals(
            WeekOfSemester.NonStudying,
            MpeiScheduleMapper.mapWeek("x", 1, ScheduleType.GROUP, LocalDate(2026, 7, 6), emptyList())
                .weeks.single().weekOfSemester,
        )
    }

    @Test
    fun `lecturerEmail maps direct value trimmed and prefers it over listOfLecturers`() {
        val mapped = map(
            dto(
                lecturer = "Иванов И.И.",
                lecturerEmail = "  ivanov.i+lab@mpei.ru  ",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "Иванов И.И.", lecturerEmail = "other@mpei.ru"),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("ivanov.i+lab@mpei.ru", mapped.lecturerEmail)
    }

    @Test
    fun `lecturerEmail falls back to matching entry in listOfLecturers case insensitively`() {
        val matched = map(
            dto(
                lecturer = "Иванов И.И.",
                lecturerEmail = "-",
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "Петров П.П.", lecturerEmail = "petrov@mpei.ru"),
                    MpeiLecturerDto(lecturer = "иванов и.и.", lecturerEmail = "!Не определена"),
                    MpeiLecturerDto(lecturer = "  ИВАНОВ И.И. ", lecturerEmail = "  ivanov@mpei.ru "),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("ivanov@mpei.ru", matched.lecturerEmail)

        val unmatchedWithPrimary = map(
            dto(
                lecturer = "Иванов И.И.",
                lecturerEmail = null,
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "Петров П.П.", lecturerEmail = "petrov@mpei.ru"),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertNull(unmatchedWithPrimary.lecturerEmail)

        val fallbackWhenPrimaryMissing = map(
            dto(
                lecturer = "!Вакансия",
                lecturerEmail = null,
                listOfLecturers = listOf(
                    MpeiLecturerDto(lecturer = "Петров П.П.", lecturerEmail = "invalid"),
                    MpeiLecturerDto(lecturer = "Сидоров С.С.", lecturerEmail = " sidorov@mpei.ru "),
                ),
            ),
        ).weeks.single().days[1].classes.single()

        assertEquals("sidorov@mpei.ru", fallbackWhenPrimaryMissing.lecturerEmail)
    }

    @Test
    fun `lecturerEmail drops invalid placeholder and oversized values to null`() {
        val maxValidEmail = "${"a".repeat(246)}@mpei.ru"
        assertEquals(254, maxValidEmail.length)
        val oversizedEmail = "${"a".repeat(247)}@mpei.ru"
        assertEquals(255, oversizedEmail.length)

        val invalidSamples = listOf(
            null,
            "",
            "   ",
            "-",
            "!",
            "!Не определена",
            "!user@mpei.ru",
            "not-an-email",
            "user@localhost",
            "user@mpei.a",
            "@mpei.ru",
            "user@",
            "user name@mpei.ru",
            oversizedEmail,
        )

        for (raw in invalidSamples) {
            val mapped = map(dto(lecturerEmail = raw)).weeks.single().days[1].classes.single()
            assertNull(mapped.lecturerEmail, "Expected null for '$raw'")
        }

        val acceptedMax = map(dto(lecturerEmail = maxValidEmail)).weeks.single().days[1].classes.single()
        assertEquals(maxValidEmail, acceptedMax.lecturerEmail)
    }
}
