package kekmech.ru.lib_mpei_api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class MpeiSearchResultDto(
    @SerialName("id")
    val id: Long,
    @SerialName("label")
    val label: String,
    @SerialName("description")
    val description: String? = null,
    @SerialName("type")
    val type: String,
)

@Serializable
public data class MpeiClassesDto(
    @SerialName("auditorium")
    val auditorium: String? = null,
    @SerialName("beginLesson")
    val beginLesson: String,
    @SerialName("endLesson")
    val endLesson: String,
    @SerialName("date")
    val date: String,
    @SerialName("discipline")
    val discipline: String,
    @SerialName("kindOfWork")
    val kindOfWork: String? = null,
    @SerialName("lecturer")
    val lecturer: String? = null,
    @SerialName("group")
    val group: String? = null,
    @SerialName("subGroup")
    val subGroup: String? = null,
    @SerialName("stream")
    val stream: String? = null,
    @SerialName("dayOfWeek")
    val dayOfWeek: Int? = null,
    @SerialName("lessonNumberStart")
    val lessonNumberStart: Int? = null,
    @SerialName("auditoriumOid")
    val auditoriumOid: Long? = null,
    @SerialName("building")
    val building: String? = null,
    @SerialName("buildingOid")
    val buildingOid: Long? = null,
    @SerialName("lessonNumberEnd")
    val lessonNumberEnd: Int? = null,
    @SerialName("disciplineOid")
    val disciplineOid: Long? = null,
    @SerialName("lessonOid")
    val lessonOid: Long? = null,
    @SerialName("lecturer_title")
    val lecturerTitle: String? = null,
    @SerialName("lecturer_rank")
    val lecturerRank: String? = null,
    @SerialName("lecturerEmail")
    val lecturerEmail: String? = null,
    @SerialName("lecturerOid")
    val lecturerOid: Long? = null,
    @SerialName("listOfLecturers")
    val listOfLecturers: List<MpeiLecturerDto> = emptyList(),
    @SerialName("listGroups")
    val listGroups: List<MpeiGroupRefDto> = emptyList(),
    @SerialName("url1")
    val url1: String? = null,
    @SerialName("url1_description")
    val url1Description: String? = null,
    @SerialName("url2")
    val url2: String? = null,
    @SerialName("url2_description")
    val url2Description: String? = null,
    @SerialName("detailInfo")
    val detailInfo: String? = null,
    @SerialName("note")
    val note: String? = null,
    @SerialName("replaces")
    val replaces: String? = null,
)

@Serializable
public data class MpeiLecturerDto(
    @SerialName("lecturer")
    val lecturer: String? = null,
    @SerialName("lecturerOid")
    val lecturerOid: Long? = null,
    @SerialName("lecturerEmail")
    val lecturerEmail: String? = null,
    @SerialName("lecturer_title")
    val lecturerTitle: String? = null,
    @SerialName("lecturer_rank")
    val lecturerRank: String? = null,
)

@Serializable
public data class MpeiGroupRefDto(
    @SerialName("group")
    val group: String? = null,
    @SerialName("groupOid")
    val groupOid: Long? = null,
    @SerialName("group_facultyname")
    val groupFacultyName: String? = null,
    @SerialName("group_facultyoid")
    val groupFacultyOid: Long? = null,
)

@Serializable
public data class MpeiBuildingDto(
    @SerialName("buildingOid")
    val buildingOid: Long,
    @SerialName("name")
    val name: String,
    @SerialName("abbr")
    val abbr: String? = null,
    @SerialName("address")
    val address: String? = null,
    @SerialName("hidden")
    val hidden: Int = 0,
    @SerialName("availableforgetfreeauditorium")
    val availableforgetfreeauditorium: Int = 0,
    @SerialName("latitude")
    val latitude: Double = 0.0,
    @SerialName("longitude")
    val longitude: Double = 0.0,
    @SerialName("note")
    val note: String? = null,
)

@Serializable
public data class MpeiAuditoriumDto(
    @SerialName("auditoriumOid")
    val auditoriumOid: Long,
    @SerialName("number")
    val number: String? = null,
    @SerialName("name")
    val name: String,
    @SerialName("buildingOid")
    val buildingOid: Long = 0,
    @SerialName("building")
    val building: String? = null,
    @SerialName("amount")
    val amount: Int = 0,
    @SerialName("typeOfAuditorium")
    val typeOfAuditorium: String? = null,
    @SerialName("TypeOfAuditoriumOid")
    val typeOfAuditoriumOid: Int = 0,
    @SerialName("computerEquipment")
    val computerEquipment: Int = 0,
    @SerialName("mediaEquipment")
    val mediaEquipment: Int = 0,
)

@Serializable
public data class MpeiFacultyDto(
    @SerialName("facultyOid")
    val facultyOid: Long,
    @SerialName("name")
    val name: String,
    @SerialName("abbr")
    val abbr: String? = null,
    @SerialName("institute")
    val institute: String? = null,
)

@Serializable
public data class MpeiChairDto(
    @SerialName("chairOid")
    val chairOid: Long,
    @SerialName("name")
    val name: String,
    @SerialName("abbr")
    val abbr: String? = null,
    @SerialName("facultyOid")
    val facultyOid: Long = 0,
    @SerialName("faculty")
    val faculty: String? = null,
)
