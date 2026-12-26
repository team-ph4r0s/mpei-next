package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

@Serializable
public enum class ScheduleType(public val pathName: String) {
    GROUP("group"),
    PERSON("person"),
}

@Serializable
public data class SearchResult(
    val id: String,
    val name: String,
    val description: String,
    val type: ScheduleType,
)

@Serializable
public data class Schedule(
    val name: String,
    val id: String,
    val type: ScheduleType,
    val weeks: List<Week>,
)

@Serializable
public data class Week(
    val weekOfYear: Int,
    val weekOfSemester: WeekOfSemester,
    val firstDayOfWeek: LocalDate,
    val days: List<Day>,
)

@Serializable
public sealed interface WeekOfSemester {

    /** A week of the holidays or of the session. */
    @Serializable
    public data object NonStudying : WeekOfSemester

    @Serializable
    public data class Studying(val num: Int) : WeekOfSemester
}

@Serializable
public data class Day(
    /** 1 is Monday, 7 is Sunday. */
    val dayOfWeek: Int,
    val date: LocalDate,
    val classes: List<Classes>,
)

@Serializable
public data class Classes(
    val name: String,
    val type: ClassesType,
    val rawType: String?,
    val place: String,
    val groups: String,
    val person: String,
    val time: Time,
    /** The number of the class in the day (1 to 7), or -1 when the time does not fit any class. */
    val number: Int,
    val url1: String? = null,
    val url1Description: String? = null,
    val url2: String? = null,
    val url2Description: String? = null,
    val building: String? = null,
    val buildingOid: Long? = null,
    val auditoriumOid: Long? = null,
    val lecturerTitle: String? = null,
    val lecturerRank: String? = null,
    val coLecturers: List<String> = emptyList(),
    val groupList: List<String> = emptyList(),
    val subGroup: String? = null,
    val stream: String? = null,
    val detailInfo: String? = null,
    val lecturerEmail: String? = null,
)

@Serializable
public data class Time(
    val start: LocalTime,
    val end: LocalTime,
)

@Serializable
public enum class ClassesType {
    UNDEFINED,
    LECTURE,
    PRACTICE,
    LAB,
    COURSE,
    EXAM,
    CONSULTATION,
}

@Serializable
public data class Building(
    val oid: Long,
    val name: String,
    val abbr: String,
    val address: String,
    val supportsFreeAuditoriums: Boolean,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
public data class Auditorium(
    val oid: Long,
    val name: String,
    val number: String,
    val buildingOid: Long,
    val building: String,
    val capacity: Int,
    val type: String,
    val hasComputer: Boolean,
    val hasMedia: Boolean,
)

@Serializable
public data class Faculty(
    val oid: Long,
    val name: String,
    val abbr: String,
    val institute: String,
)

@Serializable
public data class Chair(
    val oid: Long,
    val name: String,
    val abbr: String,
    val facultyOid: Long,
    val faculty: String,
)
