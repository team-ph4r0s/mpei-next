package kekmech.ru.mock_server.routing.schedule

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.get
import kekmech.ru.ext_kotlin.moscowLocalDate
import kekmech.ru.mock_server.randomResponseDelay
import kekmech.ru.mock_server.routing.schedule.model.MpeiClassesDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

private val MpeiDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val AllowedScheduleTypes = setOf("group", "person")
private const val DefaultRangeDays = 6L
private const val MaxRangeDays = 31L
private const val MockGroupName = "Сэ-12-21"

private data class LessonTemplate(
    val dayOffset: Long,
    val number: Int,
    val beginLesson: String,
    val endLesson: String,
    val discipline: String,
    val kindOfWork: String,
    val auditorium: String,
    val group: String = MockGroupName,
    val subGroup: String? = null,
    val lecturer: String? = null,
)

private val EvenWeekTemplates = listOf(
    LessonTemplate(0, 2, "11:10", "12:45", "Электротехника и электроника", "Практика", "Б-409", lecturer = "ст. преп. Куликова Е.А."),
    LessonTemplate(0, 3, "13:45", "15:20", "Физика", "Лекция", "Н-201", lecturer = "доц. Губкин М.К."),
    LessonTemplate(0, 4, "15:35", "17:10", "Электротехника и электроника", "Лабораторная", "В-400а", lecturer = "ст. преп. Куликова Е.А."),
    LessonTemplate(1, 1, "09:20", "10:55", "Иностранный язык", "Практика", "М-812"),
    LessonTemplate(1, 2, "11:10", "12:45", "Механика материалов и конструкций", "Лекция", "Б-413", lecturer = "доц. Догадина Т.Н."),
    LessonTemplate(1, 3, "13:45", "15:20", "Элективные курсы по физической культуре и спорту", "Практика", "Спортзал"),
    LessonTemplate(2, 1, "09:20", "10:55", "Механика жидкости и газа", "Практика", "Б-409", lecturer = "доц. Почернина Н.И."),
    LessonTemplate(2, 2, "11:10", "12:45", "Высшая математика", "Практика", "Б-411", lecturer = "ст. преп. Капицына Т.В."),
    LessonTemplate(2, 3, "13:45", "15:20", "Основы PR-коммуникаций", "Лекция", "Б-413", lecturer = "доц. Веселов А.А."),
    LessonTemplate(2, 4, "15:35", "17:10", "Иностранный язык", "Практика", "М-910"),
    LessonTemplate(3, 1, "09:20", "10:55", "Высшая математика", "Лекция", "Б-409", lecturer = "ст. преп. Капицына Т.В."),
    LessonTemplate(3, 2, "11:10", "12:45", "Механика материалов и конструкций", "Практика", "Б-409", lecturer = "доц. Догадина Т.Н."),
    LessonTemplate(3, 3, "13:45", "15:20", "Высшая математика", "Практика", "Б-413", lecturer = "ст. преп. Капицына Т.В."),
    LessonTemplate(3, 4, "15:35", "17:10", "Элективные курсы по физической культуре и спорту", "Практика", "Спортзал"),
    LessonTemplate(
        4, 1, "09:20", "10:55",
        "Основы компьютерного моделирования и проектирования робототехнических устройств и систем",
        "Лекция", "Б-406", lecturer = "ассист. Салимов М.С.",
    ),
    LessonTemplate(4, 2, "11:10", "12:45", "Механика жидкости и газа", "Лекция", "Г-404", lecturer = "проф. Ляпин В.Ю."),
    LessonTemplate(4, 3, "13:45", "15:20", "Электротехника и электроника", "Лекция", "Б-409", lecturer = "ст. преп. Куликова Е.А."),
    LessonTemplate(4, 4, "15:35", "17:10", "Иностранный язык", "Практика", "М-814"),
)

private val OddWeekTemplates = listOf(
    LessonTemplate(1, 1, "09:20", "10:55", "Иностранный язык", "Практика", "М-812"),
    LessonTemplate(1, 2, "11:10", "12:45", "Механика материалов и конструкций", "Лекция", "Б-413", lecturer = "доц. Догадина Т.Н."),
    LessonTemplate(1, 3, "13:45", "15:20", "Физическая культура и спорт", "Практика", "Спортзал"),
    LessonTemplate(2, 1, "09:20", "10:55", "Физика", "Лабораторная", "А-305", lecturer = "доц. Губкин М.К."),
    LessonTemplate(2, 2, "11:10", "12:45", "Физика", "Лабораторная", "А-305", lecturer = "проф. Иванов Д.А."),
    LessonTemplate(2, 3, "13:45", "15:20", "Основы PR-коммуникаций", "Лекция", "Б-413", lecturer = "доц. Веселов А.А."),
    LessonTemplate(2, 4, "15:35", "17:10", "Иностранный язык", "Практика", "М-910"),
    LessonTemplate(3, 1, "09:20", "10:55", "Высшая математика", "Лекция", "Б-409", lecturer = "ст. преп. Капицына Т.В."),
    LessonTemplate(3, 2, "11:10", "12:45", "Механика материалов и конструкций", "Практика", "Б-409", lecturer = "доц. Догадина Т.Н."),
    LessonTemplate(3, 3, "13:45", "15:20", "Высшая математика", "Практика", "Б-413", lecturer = "ст. преп. Капицына Т.В."),
    LessonTemplate(3, 4, "15:35", "17:10", "Элективные курсы по физической культуре и спорту", "Практика", "Спортзал"),
    LessonTemplate(
        4, 1, "09:20", "10:55",
        "Основы компьютерного моделирования и проектирования робототехнических устройств и систем",
        "Лабораторная", "Б-406", subGroup = "Сэ-12-21\\1п.", lecturer = "ассист. Салимов М.С.",
    ),
    LessonTemplate(
        4, 1, "09:20", "10:55",
        "Основы компьютерного моделирования и проектирования робототехнических устройств и систем",
        "Лабораторная", "Б-406", subGroup = "Сэ-12-21\\2п.", lecturer = "ассист. Салимов М.С.",
    ),
    LessonTemplate(4, 2, "11:10", "12:45", "Механика жидкости и газа", "Лекция", "Г-404", lecturer = "проф. Ляпин В.Ю."),
    LessonTemplate(4, 3, "13:45", "15:20", "Электротехника и электроника", "Лекция", "Б-409", lecturer = "ст. преп. Куликова Е.А."),
    LessonTemplate(4, 4, "15:35", "17:10", "Иностранный язык", "Практика", "М-814"),
)

internal fun Routing.getSchedule() {
    get("/api/schedule/{type}/{id}") {
        randomResponseDelay()
        val type = call.parameters["type"]?.lowercase()
        val id = call.parameters["id"]?.toLongOrNull()
        if (type == null || type !in AllowedScheduleTypes || id == null) {
            call.respond(HttpStatusCode.BadRequest)
            return@get
        }

        val start = parseDateParam(call.request.queryParameters["start"])
            ?: if (call.request.queryParameters["start"] == null) {
                moscowLocalDate().monday()
            } else {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
        val finish = parseDateParam(call.request.queryParameters["finish"])
            ?: if (call.request.queryParameters["finish"] == null) {
                start.plusDays(DefaultRangeDays)
            } else {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }

        val spanDays = ChronoUnit.DAYS.between(start, finish)
        if (spanDays < 0L || spanDays > MaxRangeDays) {
            call.respond(HttpStatusCode.BadRequest)
            return@get
        }

        call.respond(buildScheduleClasses(start = start, finish = finish))
    }
}

private fun parseDateParam(raw: String?): LocalDate? {
    if (raw == null) return null
    return try {
        LocalDate.parse(raw.trim(), MpeiDateFormatter)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun LocalDate.monday(): LocalDate =
    minusDays(dayOfWeek.value - 1L)

private fun LocalDate.weekOfYear(): Int =
    get(WeekFields.of(Locale.ENGLISH).weekOfWeekBasedYear())

private fun buildScheduleClasses(
    start: LocalDate,
    finish: LocalDate,
): List<MpeiClassesDto> {
    val result = mutableListOf<MpeiClassesDto>()
    var weekMonday = start.monday()
    val lastMonday = finish.monday()
    while (!weekMonday.isAfter(lastMonday)) {
        val templates = if (weekMonday.weekOfYear() % 2 == 0) EvenWeekTemplates else OddWeekTemplates
        for (lesson in templates) {
            val date = weekMonday.plusDays(lesson.dayOffset)
            if (date.isBefore(start) || date.isAfter(finish)) continue
            result.add(
                MpeiClassesDto(
                    auditorium = lesson.auditorium,
                    beginLesson = lesson.beginLesson,
                    endLesson = lesson.endLesson,
                    date = date.format(MpeiDateFormatter),
                    discipline = lesson.discipline,
                    kindOfWork = lesson.kindOfWork,
                    lecturer = lesson.lecturer,
                    group = if (lesson.subGroup == null) lesson.group else null,
                    subGroup = lesson.subGroup,
                    dayOfWeek = date.dayOfWeek.value,
                    lessonNumberStart = lesson.number,
                ),
            )
        }
        weekMonday = weekMonday.plusWeeks(1)
    }
    return result
}
