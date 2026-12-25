package kekmech.ru.lib_mpei_api

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kekmech.ru.lib_http.ClientIdentity
import kekmech.ru.lib_http.createHttpClient
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class MpeiScheduleApiTest {

    private val identity = ClientIdentity("test/1.0", "iOS", "ru", "0.5.2")
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private val requests = mutableListOf<HttpRequestData>()

    private fun api(body: String, status: HttpStatusCode = HttpStatusCode.OK): MpeiScheduleApi {
        val engine = MockEngine { request ->
            requests += request
            respond(body, status, jsonHeaders)
        }
        return MpeiScheduleApi(createHttpClient(identity, engine), baseUrl = { "https://ts.mpei.ru/api/" })
    }

    @Test
    fun `search sends the term and the type and reads the results`() = runTest {
        val results = api("""[{"id":9,"label":"А-01-22","description":"Группа","type":"group","extra":1}]""")
            .search(term = "А-01", type = "group")

        assertEquals(listOf(MpeiSearchResultDto(9, "А-01-22", "Группа", "group")), results)
        val url = requests.single().url
        assertEquals("/api/search", url.encodedPath)
        assertEquals("А-01", url.parameters["term"])
        assertEquals("group", url.parameters["type"])
    }

    @Test
    fun `search without a type does not send it`() = runTest {
        api("[]").search(term = "Иванов")
        assertEquals(null, requests.single().url.parameters["type"])
    }

    @Test
    fun `getSchedule puts the type and the id into the path`() = runTest {
        val classes = api(
            """[{"beginLesson":"09:20","endLesson":"10:55","date":"2026.10.30","discipline":"Физика","auditorium":"Е-101"}]""",
        ).getSchedule(type = "group", id = 9, start = "2026.10.26", finish = "2026.11.01")

        assertEquals("Физика", classes.single().discipline)
        assertEquals("Е-101", classes.single().auditorium)
        val url = requests.single().url
        assertEquals("/api/schedule/group/9", url.encodedPath)
        assertEquals("2026.10.26", url.parameters["start"])
        assertEquals("2026.11.01", url.parameters["finish"])
        assertEquals("1", url.parameters["lng"])
    }

    @Test
    fun `getWeek asks for Monday to Sunday`() = runTest {
        api("[]").getWeek(type = "person", id = 5, monday = LocalDate(2026, 10, 26))
        val url = requests.single().url
        assertEquals("2026.10.26", url.parameters["start"])
        assertEquals("2026.11.01", url.parameters["finish"])
    }

    @Test
    fun `formatMpeiDate pads the month and the day`() {
        assertEquals("2026.03.07", formatMpeiDate(LocalDate(2026, 3, 7)))
    }

    @Test
    fun `an error status is an exception`() = runTest {
        assertFailsWith<ClientRequestException> { api("{}", HttpStatusCode.NotFound).search("x") }
    }

    @Test
    fun `getBuildings hits dictionary buildings and decodes fields`() = runTest {
        val buildings = api(
            """
            [
              {
                "buildingOid": 12,
                "name": "Учебный корпус А",
                "abbr": "А",
                "address": "Красноказарменная ул., д. 17",
                "hidden": 0,
                "availableforgetfreeauditorium": 1,
                "latitude": 55.7547,
                "longitude": 37.7077,
                "note": "Главный учебный корпус",
                "extraField": "ignored"
              }
            ]
            """.trimIndent(),
        ).getBuildings()

        assertEquals(
            listOf(
                MpeiBuildingDto(
                    buildingOid = 12L,
                    name = "Учебный корпус А",
                    abbr = "А",
                    address = "Красноказарменная ул., д. 17",
                    hidden = 0,
                    availableforgetfreeauditorium = 1,
                    latitude = 55.7547,
                    longitude = 37.7077,
                    note = "Главный учебный корпус",
                ),
            ),
            buildings,
        )
        assertEquals("/api/dictionary/buildings", requests.single().url.encodedPath)
    }

    @Test
    fun `getAuditoriums hits dictionary auditoriums and decodes TypeOfAuditoriumOid`() = runTest {
        val auditoriums = api(
            """
            [
              {
                "auditoriumOid": 305,
                "number": "Г-305",
                "name": "Аудитория Г-305",
                "buildingOid": 4,
                "building": "Корпус Г",
                "amount": 96,
                "typeOfAuditorium": "Лекционная",
                "TypeOfAuditoriumOid": 2,
                "computerEquipment": 1,
                "mediaEquipment": 1,
                "ignoredKey": true
              }
            ]
            """.trimIndent(),
        ).getAuditoriums()

        assertEquals(
            listOf(
                MpeiAuditoriumDto(
                    auditoriumOid = 305L,
                    number = "Г-305",
                    name = "Аудитория Г-305",
                    buildingOid = 4L,
                    building = "Корпус Г",
                    amount = 96,
                    typeOfAuditorium = "Лекционная",
                    typeOfAuditoriumOid = 2,
                    computerEquipment = 1,
                    mediaEquipment = 1,
                ),
            ),
            auditoriums,
        )
        assertEquals("/api/dictionary/auditoriums", requests.single().url.encodedPath)
    }

    @Test
    fun `getFaculties hits dictionary faculties`() = runTest {
        val faculties = api(
            """
            [
              {
                "facultyOid": 7,
                "name": "Институт электроэнергетики",
                "abbr": "ИЭЭ",
                "institute": "ИЭЭ НИУ МЭИ",
                "unknown": 42
              }
            ]
            """.trimIndent(),
        ).getFaculties()

        assertEquals(
            listOf(
                MpeiFacultyDto(
                    facultyOid = 7L,
                    name = "Институт электроэнергетики",
                    abbr = "ИЭЭ",
                    institute = "ИЭЭ НИУ МЭИ",
                ),
            ),
            faculties,
        )
        assertEquals("/api/dictionary/faculties", requests.single().url.encodedPath)
    }

    @Test
    fun `getChairs hits dictionary chairs`() = runTest {
        val chairs = api(
            """
            [
              {
                "chairOid": 19,
                "name": "Кафедра релейной защиты и автоматизации энергосистем",
                "abbr": "РЗиАЭ",
                "facultyOid": 7,
                "faculty": "ИЭЭ",
                "unknown": "skip"
              }
            ]
            """.trimIndent(),
        ).getChairs()

        assertEquals(
            listOf(
                MpeiChairDto(
                    chairOid = 19L,
                    name = "Кафедра релейной защиты и автоматизации энергосистем",
                    abbr = "РЗиАЭ",
                    facultyOid = 7L,
                    faculty = "ИЭЭ",
                ),
            ),
            chairs,
        )
        assertEquals("/api/dictionary/chairs", requests.single().url.encodedPath)
    }

    @Test
    fun `getAuditoriumWeek calls schedule auditorium endpoint for Monday to Sunday`() = runTest {
        val classes = api(
            """[{"beginLesson":"11:10","endLesson":"12:45","date":"2026.10.28","discipline":"ТОЭ","auditorium":"Г-305","auditoriumOid":305}]""",
        ).getAuditoriumWeek(auditoriumOid = 305L, monday = LocalDate(2026, 10, 26))

        assertEquals(1, classes.size)
        assertEquals("ТОЭ", classes.single().discipline)
        assertEquals(305L, classes.single().auditoriumOid)
        val url = requests.single().url
        assertEquals("/api/schedule/auditorium/305", url.encodedPath)
        assertEquals("2026.10.26", url.parameters["start"])
        assertEquals("2026.11.01", url.parameters["finish"])
        assertEquals("1", url.parameters["lng"])
    }

    @Test
    fun `getBuildingDay calls schedule building endpoint for single day`() = runTest {
        val classes = api(
            """[{"beginLesson":"13:45","endLesson":"15:20","date":"2026.10.30","discipline":"Математика","building":"Корпус Е","buildingOid":8}]""",
        ).getBuildingDay(buildingOid = 8L, date = LocalDate(2026, 10, 30))

        assertEquals(1, classes.size)
        assertEquals("Математика", classes.single().discipline)
        assertEquals(8L, classes.single().buildingOid)
        val url = requests.single().url
        assertEquals("/api/schedule/building/8", url.encodedPath)
        assertEquals("2026.10.30", url.parameters["start"])
        assertEquals("2026.10.30", url.parameters["finish"])
        assertEquals("1", url.parameters["lng"])
    }

    @Test
    fun `getSchedule decodes rich live class payload with lecturers groups and online links`() = runTest {
        val payload =
            """
            [
              {
                "auditorium": "В-201",
                "auditoriumOid": 1402,
                "auditoriumAmount": 120,
                "building": "Корпус В",
                "buildingOid": 3,
                "beginLesson": "09:20",
                "endLesson": "10:55",
                "date": "2026.10.27",
                "dayOfWeek": 2,
                "lessonNumberStart": 2,
                "lessonNumberEnd": 2,
                "discipline": "Электроэнергетические системы и сети",
                "disciplineOid": 5501,
                "lessonOid": 884210,
                "kindOfWork": "Лекция",
                "kindOfWorkOid": 101,
                "lecturer": "Петров Алексей Сергеевич",
                "lecturerOid": 7710,
                "lecturerEmail": "petrov.as@example.mpei.ru",
                "lecturer_title": "доцент",
                "lecturer_rank": "к.т.н.",
                "group": "ИЭ-21-24",
                "subGroup": "1",
                "stream": "ИЭ-21-24, ИЭ-22-24",
                "listOfLecturers": [
                  {
                    "lecturer": "Петров Алексей Сергеевич",
                    "lecturerOid": 7710,
                    "lecturerEmail": "petrov.as@example.mpei.ru",
                    "lecturer_title": "доцент",
                    "lecturer_rank": "к.т.н."
                  },
                  {
                    "lecturer": "Сидорова Мария Ивановна",
                    "lecturerOid": 7711,
                    "lecturerEmail": "sidorova.mi@example.mpei.ru",
                    "lecturer_title": "старший преподаватель",
                    "lecturer_rank": "б/с"
                  }
                ],
                "listGroups": [
                  {
                    "group": "ИЭ-21-24",
                    "groupOid": 2124,
                    "group_facultyname": "ИЭЭ",
                    "group_facultyoid": 7
                  },
                  {
                    "group": "ИЭ-22-24",
                    "groupOid": 2224,
                    "group_facultyname": "ИЭЭ",
                    "group_facultyoid": 7
                  }
                ],
                "url1": "https://lms.mpei.ru/course/view.php?id=101",
                "url1_description": "Курс в Прометее",
                "url2": "https://bbb.mpei.ru/room/ie-21-24",
                "url2_description": "Вебинар",
                "detailInfo": "Поточная лекция",
                "note": "Подключение по ссылке",
                "replaces": "Замена занятия от 2026.10.20",
                "modifieddate": "2026-10-20T12:00:00"
              }
            ]
            """.trimIndent()

        val lesson = api(payload)
            .getSchedule(type = "group", id = 2124L, start = "2026.10.26", finish = "2026.11.01")
            .single()

        assertEquals(
            MpeiClassesDto(
                auditorium = "В-201",
                beginLesson = "09:20",
                endLesson = "10:55",
                date = "2026.10.27",
                discipline = "Электроэнергетические системы и сети",
                kindOfWork = "Лекция",
                lecturer = "Петров Алексей Сергеевич",
                group = "ИЭ-21-24",
                subGroup = "1",
                stream = "ИЭ-21-24, ИЭ-22-24",
                dayOfWeek = 2,
                lessonNumberStart = 2,
                auditoriumOid = 1402L,
                building = "Корпус В",
                buildingOid = 3L,
                lessonNumberEnd = 2,
                disciplineOid = 5501L,
                lessonOid = 884210L,
                lecturerTitle = "доцент",
                lecturerRank = "к.т.н.",
                lecturerEmail = "petrov.as@example.mpei.ru",
                lecturerOid = 7710L,
                listOfLecturers = listOf(
                    MpeiLecturerDto(
                        lecturer = "Петров Алексей Сергеевич",
                        lecturerOid = 7710L,
                        lecturerEmail = "petrov.as@example.mpei.ru",
                        lecturerTitle = "доцент",
                        lecturerRank = "к.т.н.",
                    ),
                    MpeiLecturerDto(
                        lecturer = "Сидорова Мария Ивановна",
                        lecturerOid = 7711L,
                        lecturerEmail = "sidorova.mi@example.mpei.ru",
                        lecturerTitle = "старший преподаватель",
                        lecturerRank = "б/с",
                    ),
                ),
                listGroups = listOf(
                    MpeiGroupRefDto(
                        group = "ИЭ-21-24",
                        groupOid = 2124L,
                        groupFacultyName = "ИЭЭ",
                        groupFacultyOid = 7L,
                    ),
                    MpeiGroupRefDto(
                        group = "ИЭ-22-24",
                        groupOid = 2224L,
                        groupFacultyName = "ИЭЭ",
                        groupFacultyOid = 7L,
                    ),
                ),
                url1 = "https://lms.mpei.ru/course/view.php?id=101",
                url1Description = "Курс в Прометее",
                url2 = "https://bbb.mpei.ru/room/ie-21-24",
                url2Description = "Вебинар",
                detailInfo = "Поточная лекция",
                note = "Подключение по ссылке",
                replaces = "Замена занятия от 2026.10.20",
            ),
            lesson,
        )
        assertEquals("/api/schedule/group/2124", requests.single().url.encodedPath)
    }
}
