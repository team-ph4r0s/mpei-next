package kekmech.ru.feature_schedule_shared

import kekmech.ru.ext_datetime.startOfWeek
import kekmech.ru.ext_datetime.weeksTo
import kekmech.ru.lib_mpei_api.MpeiAuditoriumDto
import kekmech.ru.lib_mpei_api.MpeiBuildingDto
import kekmech.ru.lib_mpei_api.MpeiChairDto
import kekmech.ru.lib_mpei_api.MpeiClassesDto
import kekmech.ru.lib_mpei_api.MpeiFacultyDto
import kekmech.ru.lib_mpei_api.MpeiSearchResultDto
import kekmech.ru.lib_mpei_api.parseMpeiDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** The answers of the MPEI API to the models of the app. The rules are those of the Android app, moved as they are. */
internal object MpeiScheduleMapper {

    fun mapSearchResult(result: MpeiSearchResultDto): SearchResult =
        SearchResult(
            id = result.id.toString(),
            name = result.label,
            description = result.description.orEmpty(),
            type = if (result.type.equals("person", ignoreCase = true)) ScheduleType.PERSON else ScheduleType.GROUP,
        )

    /** The week that starts on [monday] (Monday to Sunday); the days without classes are there, empty. */
    fun mapWeek(
        name: String,
        id: Long,
        type: ScheduleType,
        monday: LocalDate,
        classesList: List<MpeiClassesDto>,
    ): Schedule {
        val classesByDate = mutableMapOf<LocalDate, MutableList<Classes>>()
        for (item in classesList) {
            val date = parseMpeiDate(item.date) ?: continue
            classesByDate.getOrPut(date) { mutableListOf() }.add(mapClasses(item))
        }

        val days = (0 until DAYS_IN_WEEK).map { offset ->
            val date = monday.plus(offset, DateTimeUnit.DAY)
            Day(
                dayOfWeek = date.dayOfWeek.isoDayNumber,
                date = date,
                classes = classesByDate[date].orEmpty().sortedBy { it.time.start },
            )
        }
        val weekOfSemester = weekOfSemester(monday)
        return Schedule(
            name = name,
            id = id.toString(),
            type = type,
            weeks = listOf(
                Week(
                    weekOfYear = weekOfYear(monday),
                    weekOfSemester = if (weekOfSemester < 0) WeekOfSemester.NonStudying else WeekOfSemester.Studying(weekOfSemester),
                    firstDayOfWeek = monday,
                    days = days,
                ),
            ),
        )
    }

    fun mapBuildings(items: List<MpeiBuildingDto>): List<Building> =
        items.mapNotNull { dto ->
            if (dto.hidden != 0) return@mapNotNull null
            val name = cleanText(dto.name) ?: return@mapNotNull null
            Building(
                oid = dto.buildingOid,
                name = name,
                abbr = cleanText(dto.abbr).orEmpty(),
                address = cleanText(dto.address).orEmpty(),
                supportsFreeAuditoriums = dto.availableforgetfreeauditorium != 0,
                latitude = dto.latitude,
                longitude = dto.longitude,
            )
        }.sortedBy { it.name.lowercase() }

    fun mapAuditoriums(items: List<MpeiAuditoriumDto>): List<Auditorium> =
        items.mapNotNull { dto ->
            val name = cleanText(dto.name) ?: return@mapNotNull null
            Auditorium(
                oid = dto.auditoriumOid,
                name = name,
                number = cleanText(dto.number).orEmpty(),
                buildingOid = dto.buildingOid,
                building = cleanText(dto.building).orEmpty(),
                capacity = dto.amount,
                type = cleanText(dto.typeOfAuditorium).orEmpty(),
                hasComputer = dto.computerEquipment != 0,
                hasMedia = dto.mediaEquipment != 0,
            )
        }.sortedWith(compareBy({ it.building.lowercase() }, { it.number.lowercase() }, { it.name.lowercase() }))

    fun mapFaculties(items: List<MpeiFacultyDto>): List<Faculty> =
        items.mapNotNull { dto ->
            val name = cleanText(dto.name) ?: return@mapNotNull null
            Faculty(
                oid = dto.facultyOid,
                name = name,
                abbr = cleanText(dto.abbr).orEmpty(),
                institute = cleanText(dto.institute).orEmpty(),
            )
        }.sortedBy { it.name.lowercase() }

    fun mapChairs(items: List<MpeiChairDto>): List<Chair> =
        items.mapNotNull { dto ->
            val name = cleanText(dto.name) ?: return@mapNotNull null
            Chair(
                oid = dto.chairOid,
                name = name,
                abbr = cleanText(dto.abbr).orEmpty(),
                facultyOid = dto.facultyOid,
                faculty = cleanText(dto.faculty).orEmpty(),
            )
        }.sortedBy { it.name.lowercase() }

    internal fun mapBuildingClassSlot(item: MpeiClassesDto): BuildingClassSlot? {
        val start = runCatching { LocalTime.parse(item.beginLesson) }.getOrNull() ?: return null
        val end = runCatching { LocalTime.parse(item.endLesson) }.getOrNull() ?: return null
        val participants = extractParticipants(item)
        return BuildingClassSlot(
            auditorium = item.auditorium.orEmpty(),
            auditoriumOid = item.auditoriumOid,
            start = start,
            end = end,
            discipline = item.discipline,
            lessonNumber = item.lessonNumberStart ?: lessonNumber(start).takeIf { it > 0 },
            rawType = cleanText(item.kindOfWork),
            type = mapClassesType(item.kindOfWork.orEmpty()),
            lecturer = participants.lecturer,
            coLecturers = participants.coLecturers,
            groups = participants.groups,
            groupList = participants.groupList,
        )
    }

    private fun mapClasses(item: MpeiClassesDto): Classes {
        val time = parseTime(item.beginLesson, item.endLesson)
        val participants = extractParticipants(item)
        return Classes(
            name = item.discipline,
            type = mapClassesType(item.kindOfWork.orEmpty()),
            rawType = item.kindOfWork,
            place = cleanText(item.auditorium).orEmpty(),
            groups = participants.groups,
            person = participants.lecturer,
            time = time,
            number = item.lessonNumberStart ?: lessonNumber(time.start),
            url1 = cleanUrl(item.url1),
            url1Description = cleanOptionalText(item.url1Description),
            url2 = cleanUrl(item.url2),
            url2Description = cleanOptionalText(item.url2Description),
            building = cleanText(item.building),
            buildingOid = item.buildingOid,
            auditoriumOid = item.auditoriumOid,
            lecturerTitle = cleanText(item.lecturerTitle),
            lecturerRank = cleanText(item.lecturerRank),
            coLecturers = participants.coLecturers,
            groupList = participants.groupList,
            subGroup = participants.subGroup,
            stream = participants.stream,
            detailInfo = cleanOptionalText(item.detailInfo),
            lecturerEmail = resolveLecturerEmail(item, participants.primaryLecturer, participants.lecturer),
        )
    }

    private data class Participants(
        val primaryLecturer: String?,
        val lecturer: String,
        val coLecturers: List<String>,
        val stream: String?,
        val subGroup: String?,
        val groups: String,
        val groupList: List<String>,
    )

    private fun extractParticipants(item: MpeiClassesDto): Participants {
        val primaryLecturer = cleanText(item.lecturer)
        val extraLecturers = item.listOfLecturers
            .mapNotNull { cleanText(it.lecturer) }
            .distinct()
        val lecturer = primaryLecturer ?: extraLecturers.firstOrNull().orEmpty()
        val coLecturers = extraLecturers.filterNot { it.equals(lecturer, ignoreCase = true) }
        val stream = cleanText(item.stream)
        val subGroup = cleanText(item.subGroup)
        val group = cleanText(item.group)
        val groupList = item.listGroups
            .mapNotNull { cleanText(it.group) }
            .distinct()
        return Participants(
            primaryLecturer = primaryLecturer,
            lecturer = lecturer,
            coLecturers = coLecturers,
            stream = stream,
            subGroup = subGroup,
            groups = stream ?: group ?: subGroup.orEmpty(),
            groupList = groupList,
        )
    }

    private fun resolveLecturerEmail(
        item: MpeiClassesDto,
        primaryLecturer: String?,
        person: String,
    ): String? {
        cleanEmail(item.lecturerEmail)?.let { return it }
        if (person.isNotEmpty()) {
            item.listOfLecturers.firstNotNullOfOrNull { entry ->
                if (cleanText(entry.lecturer)?.equals(person, ignoreCase = true) == true) {
                    cleanEmail(entry.lecturerEmail)
                } else {
                    null
                }
            }?.let { return it }
        }
        if (primaryLecturer == null) {
            return item.listOfLecturers.firstNotNullOfOrNull { cleanEmail(it.lecturerEmail) }
        }
        return null
    }

    private fun cleanEmail(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == PLACEHOLDER_DASH || trimmed.startsWith("!")) return null
        if (trimmed.length > MAX_EMAIL_LENGTH) return null
        return trimmed.takeIf { EMAIL_REGEX.matches(it) }
    }

    private fun cleanText(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == PLACEHOLDER_DASH || isPlaceholder(trimmed)) return null
        return trimmed
    }

    private fun cleanOptionalText(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == PLACEHOLDER_DASH) return null
        if (trimmed.equals(PLACEHOLDER_BANG_UNDEFINED, ignoreCase = true) ||
            trimmed.equals(PLACEHOLDER_BANG_VACANCY, ignoreCase = true)
        ) {
            return null
        }
        return trimmed
    }

    private fun cleanUrl(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() && it != PLACEHOLDER_DASH }

    private fun isPlaceholder(value: String): Boolean =
        value.startsWith("!") ||
            value.contains(PLACEHOLDER_VACANCY, ignoreCase = true) ||
            value.contains(PLACEHOLDER_UNDEFINED, ignoreCase = true)

    internal fun mapClassesType(rawType: String): ClassesType {
        val lower = rawType.lowercase()
        return when {
            lower.contains("лек") -> ClassesType.LECTURE
            lower.contains("лаб") -> ClassesType.LAB
            lower.contains("прак") -> ClassesType.PRACTICE
            lower.contains("курс") || lower.contains("кп") -> ClassesType.COURSE
            lower.contains("экз") -> ClassesType.EXAM
            lower.contains("конс") -> ClassesType.CONSULTATION
            else -> ClassesType.UNDEFINED
        }
    }

    private fun parseTime(begin: String, end: String): Time =
        Time(
            start = runCatching { LocalTime.parse(begin) }.getOrElse { LocalTime(DEFAULT_START_HOUR, DEFAULT_START_MINUTE) },
            end = runCatching { LocalTime.parse(end) }.getOrElse { LocalTime(DEFAULT_END_HOUR, DEFAULT_END_MINUTE) },
        )

    /** The number of the class by its start; the borders are the breaks between the classes of MPEI. */
    internal fun lessonNumber(start: LocalTime): Int {
        val minutes = start.hour * MINUTES_IN_HOUR + start.minute
        return LESSON_STARTS.indexOfFirst { minutes in it }.let { if (it < 0) -1 else it + 1 }
    }

    /**
     * The number of the week of the semester (1 to 18), or -1 for the weeks outside of it. The autumn semester
     * starts on the week of 1 September (the next Monday if it is Sunday), the spring one on the week of 1 February.
     */
    internal fun weekOfSemester(monday: LocalDate): Int {
        val month = monday.month.number
        val firstMonday = if (month in AUTUMN_FIRST_MONTH..DECEMBER || month == JANUARY) {
            val year = if (month == JANUARY) monday.year - 1 else monday.year
            val september1 = LocalDate(year, SEPTEMBER, 1)
            if (september1.dayOfWeek == DayOfWeek.SUNDAY) september1.plus(1, DateTimeUnit.DAY) else september1.startOfWeek()
        } else {
            LocalDate(monday.year, FEBRUARY, 1).startOfWeek()
        }
        val number = 1 + firstMonday.weeksTo(monday)
        return if (number in 1..LAST_STUDY_WEEK) number else -1
    }

    /**
     * The week of the year as `WeekFields.of(Locale("ru"))` gives it: weeks start on Monday, the first week is the one
     * with at least four days in the year, the days before it are in week 0.
     */
    internal fun weekOfYear(date: LocalDate): Int {
        val january4 = LocalDate(date.year, JANUARY, MIN_DAYS_IN_FIRST_WEEK)
        val firstWeekStart = january4.startOfWeek()
        if (date < firstWeekStart) return 0
        return firstWeekStart.weeksTo(date.startOfWeek()) + 1
    }

    private const val DAYS_IN_WEEK = 7
    private const val MINUTES_IN_HOUR = 60
    private const val DEFAULT_START_HOUR = 9
    private const val DEFAULT_START_MINUTE = 20
    private const val DEFAULT_END_HOUR = 10
    private const val DEFAULT_END_MINUTE = 55
    private const val JANUARY = 1
    private const val FEBRUARY = 2
    private const val SEPTEMBER = 9
    private const val DECEMBER = 12
    private const val AUTUMN_FIRST_MONTH = 9
    private const val LAST_STUDY_WEEK = 18
    private const val MIN_DAYS_IN_FIRST_WEEK = 4
    private const val PLACEHOLDER_DASH = "-"
    private const val PLACEHOLDER_VACANCY = "вакансия"
    private const val PLACEHOLDER_UNDEFINED = "не определена"
    private const val PLACEHOLDER_BANG_UNDEFINED = "!не определена"
    private const val PLACEHOLDER_BANG_VACANCY = "!вакансия"
    private const val MAX_EMAIL_LENGTH = 254

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // 8:30-10:15, 10:16-12:45, 12:46-14:40, 14:41-16:30, 16:31-18:15, 18:16-19:45, 19:46-21:30
    private val LESSON_STARTS = listOf(
        510..615,
        616..765,
        766..880,
        881..990,
        991..1095,
        1096..1185,
        1186..1290,
    )
}
