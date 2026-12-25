package kekmech.ru.lib_bars_parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Synthetic fixtures mirroring public BARS pages and JSON endpoints without real personal data. */
class BarsPublicParserTest {

    @Test
    fun `parses institutes json with escapes reordered keys disabled flag and unknown fields`() {
        val json = """
            [
              {
                "id": "inst-1",
                "text": "Институт \"Энерго\" \\ \u0418\u042d\u0422",
                "disabled": false,
                "meta": { "id": "nested-bad", "text": "should-ignore", "codes": [1, 2.5, -3e2, true, null] }
              },
              {
                "disabled": true,
                "extra": [ { "nested": "ok" } ],
                "text": "Архивный\u00A0институт",
                "id": "inst-2"
              },
              {
                "text": "ИВТИ",
                "id": "inst-3"
              }
            ]
        """.trimIndent()

        val result = BarsPublicParser.parseInstitutesJson(json)

        assertEquals(3, result.size)
        assertEquals(BarsInstitute(id = "inst-1", name = """Институт "Энерго" \ ИЭТ""", disabled = false), result[0])
        assertEquals(BarsInstitute(id = "inst-2", name = "Архивный институт", disabled = true), result[1])
        assertEquals(BarsInstitute(id = "inst-3", name = "ИВТИ", disabled = false), result[2])
        assertFalse(result[2].disabled)
        assertTrue(result[1].disabled)
    }

    @Test
    fun `skips institute entries with blank or non-string id or text`() {
        val json = """
            [
              {"id": "", "text": "Пустой id"},
              {"id": "   ", "text": "Пробелы"},
              {"id": "valid-1", "text": "   "},
              {"id": 123, "text": "Числовой id"},
              {"id": "valid-2", "text": null},
              {"id": "valid-3", "text": "ИЭЭ", "disabled": null}
            ]
        """.trimIndent()

        val result = BarsPublicParser.parseInstitutesJson(json)

        assertEquals(listOf(BarsInstitute(id = "valid-3", name = "ИЭЭ", disabled = false)), result)
    }

    @Test
    fun `returns empty list for empty or malformed institutes json`() {
        val malformed = listOf(
            "",
            "   ",
            "[]",
            "{}",
            """{"id":"1","text":"Not an array"}""",
            """[{"id":"1","text":"Missing closing bracket"}""",
            """[{"id":"1","text":"Trailing comma"},]""",
            """[{"id":"1","text":"Trailing garbage"}] extra""",
            """[{"id":"1","text":"Bad \x escape"}]""",
            """[{"id":"1","text":"Short \u041"}]""",
            """[{"id":"1","text":"Lone \uD800 surrogate"}]""",
            """[{"id":"1","text":"Unescaped newline
line"}]""",
            """[null]""",
            """[{"id":"1","text":"Deep","x":${"[".repeat(70)}1${"]".repeat(70)}}]""",
        )

        malformed.forEach { payload ->
            assertEquals(emptyList(), BarsPublicParser.parseInstitutesJson(payload), "Expected empty list for: $payload")
        }
    }

    @Test
    fun `parses live-style PartialSchedule table without duplicating mailto or clipboard text`() {
        val html = """
            <html>
              <body>
                <table id="tbl__PartialSchedule" class="table table-bordered">
                  <thead>
                    <tr>
                      <th>Преподаватель</th>
                      <th>Тип графика</th>
                      <th>Дисциплина</th>
                      <th>Учебные группы</th>
                      <th>Период</th>
                      <th>Расписание</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr>
                      <td>Преподаватель</td>
                      <td>Тип графика</td>
                      <td>Дисциплина</td>
                      <td>Учебные группы</td>
                      <td>Период</td>
                      <td>Расписание</td>
                    </tr>
                    <tr>
                      <td>
                        Иванов&nbsp;Иван Иванович
                        <br />
                        <a href="mailto:IvanovII@mpei.ru?subject=BARS">IvanovII@mpei.ru</a>
                        <a href="javascript:void(0)" onclick="toClipboard('IvanovII@mpei.ru')" title="Скопировать">
                          <i class="bi bi-clipboard"></i> Копировать
                        </a>
                      </td>
                      <td>Консультации</td>
                      <td>Теоретические основы электротехники</td>
                      <td>ЭЛ-01-24, ЭЛ-02-24</td>
                      <td>01.09.2026 - 31.12.2026</td>
                      <td>Вт 15:00-16:30, ауд. Г-301</td>
                    </tr>
                    <tr>
                      <td>
                        <a href="/bars_web/Teacher/Card?id=42">Петрова Анна Сергеевна</a>
                      </td>
                      <td>Приём долгов</td>
                      <td>Физика</td>
                      <td>ИВТ-03-24</td>
                      <td>10.09.2026 - 25.12.2026</td>
                      <td>Чт 13:45-15:20, ауд. А-214</td>
                    </tr>
                    <tr>
                      <td></td><td></td><td></td><td></td><td></td><td></td>
                    </tr>
                  </tbody>
                </table>
              </body>
            </html>
        """.trimIndent()

        val entries = BarsPublicParser.parseEmployeeScheduleHtml(html)

        assertEquals(2, entries.size)
        assertEquals(
            EmployeeScheduleEntry(
                teacherName = "Иванов Иван Иванович",
                email = "IvanovII@mpei.ru",
                scheduleType = "Консультации",
                discipline = "Теоретические основы электротехники",
                groups = "ЭЛ-01-24, ЭЛ-02-24",
                period = "01.09.2026 - 31.12.2026",
                schedule = "Вт 15:00-16:30, ауд. Г-301",
            ),
            entries[0],
        )
        assertFalse(entries[0].teacherName.contains("IvanovII@mpei.ru"))
        assertFalse(entries[0].teacherName.contains("Копировать"))

        assertEquals("Петрова Анна Сергеевна", entries[1].teacherName)
        assertNull(entries[1].email)
        assertEquals("Приём долгов", entries[1].scheduleType)
    }

    @Test
    fun `falls back to generic six-column table when PartialSchedule id is absent`() {
        val html = """
            <html><body>
              <table>
                <tbody>
                  <tr>
                    <td>Сидоров Пётр Николаевич <a href="MAILTO:SidorovPN@mpei.ru#top">SidorovPN@mpei.ru</a></td>
                    <td>Лекции</td>
                    <td>Математический анализ</td>
                    <td>А-01-24</td>
                    <td>Весенний семестр</td>
                    <td>Пн 09:20-10:55</td>
                  </tr>
                </tbody>
              </table>
            </body></html>
        """.trimIndent()

        val entries = BarsPublicParser.parseEmployeeScheduleHtml(html)

        assertEquals(1, entries.size)
        assertEquals("Сидоров Пётр Николаевич", entries[0].teacherName)
        assertEquals("SidorovPN@mpei.ru", entries[0].email)
    }

    @Test
    fun `does not fall back to other tables when PartialSchedule exists but is empty`() {
        val html = """
            <html><body>
              <table id="tbl__PartialSchedule">
                <tbody>
                  <tr><td colspan="6">Данные отсутствуют</td></tr>
                </tbody>
              </table>
              <table id="unrelated">
                <tbody>
                  <tr><td>A</td><td>B</td><td>C</td><td>D</td><td>E</td><td>F</td></tr>
                </tbody>
              </table>
            </body></html>
        """.trimIndent()

        assertEquals(emptyList(), BarsPublicParser.parseEmployeeScheduleHtml(html))
        assertEquals(emptyList(), BarsPublicParser.parseEmployeeScheduleHtml(""))
    }

    @Test
    fun `parses directory html table with headers mailto tel phone regex and notes`() {
        val html = """
            <html><body>
              <table class="table">
                <thead>
                  <tr>
                    <th>ФИО</th>
                    <th>Подразделение</th>
                    <th>Должность</th>
                    <th>E-mail</th>
                    <th>Телефон</th>
                    <th>Примечание</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td>
                      Смирнов Алексей Викторович
                      <a href="javascript:void(0)" onclick="toClipboard('smirnov@mpei.ru')">Копировать</a>
                    </td>
                    <td>Дирекция ИВТИ</td>
                    <td>—</td>
                    <td><a href="mailto:SmirnovAV@mpei.ru?subject=Info">SmirnovAV@mpei.ru</a></td>
                    <td><a href="tel:+7 (495) 362-70-00">+7 (495) 362-70-00</a></td>
                    <td>ауд. М-201</td>
                  </tr>
                  <tr>
                    <td>Кузнецова Мария Олеговна</td>
                    <td>Кафедра ВМСС</td>
                    <td>Зам. заведующего</td>
                    <td>kuznetsova@mpei.ru</td>
                    <td>Тел.: 8 (495) 362-75-60 доб. 1234</td>
                    <td>—</td>
                  </tr>
                  <tr>
                    <td><input type="text" name="filter" /></td>
                    <td><select name="inst"><option>ИВТИ</option></select></td>
                    <td></td><td></td><td></td><td></td>
                  </tr>
                </tbody>
              </table>
            </body></html>
        """.trimIndent()

        val contacts = BarsPublicParser.parseDirectoryHtml(html, defaultRole = "Сотрудник")

        assertEquals(2, contacts.size)
        assertEquals(
            BarsDirectoryContact(
                name = "Смирнов Алексей Викторович",
                department = "Дирекция ИВТИ",
                role = "Сотрудник",
                email = "SmirnovAV@mpei.ru",
                phone = "+7 (495) 362-70-00",
                note = "ауд. М-201",
            ),
            contacts[0],
        )
        assertEquals(
            BarsDirectoryContact(
                name = "Кузнецова Мария Олеговна",
                department = "Кафедра ВМСС",
                role = "Зам. заведующего",
                email = "kuznetsova@mpei.ru",
                phone = "8 (495) 362-75-60 доб. 1234",
                note = null,
            ),
            contacts[1],
        )
    }

    @Test
    fun `parses positional directory html table without thead`() {
        val html = """
            <table>
              <tbody>
                <tr>
                  <td>Волков Дмитрий Игоревич</td>
                  <td>Кафедра ТОЭ</td>
                  <td>volkov@mpei.ru</td>
                  <td>362-71-22</td>
                  <td>Пн-Пт 10:00-17:00</td>
                </tr>
              </tbody>
            </table>
        """.trimIndent()

        val contacts = BarsPublicParser.parseDirectoryHtml(html, defaultRole = "Куратор")

        assertEquals(1, contacts.size)
        assertEquals("Волков Дмитрий Игоревич", contacts[0].name)
        assertEquals("Кафедра ТОЭ", contacts[0].department)
        assertEquals("Куратор", contacts[0].role)
        assertEquals("volkov@mpei.ru", contacts[0].email)
        assertEquals("362-71-22", contacts[0].phone)
        assertEquals("Пн-Пт 10:00-17:00", contacts[0].note)
    }

    @Test
    fun `returns empty list for js report shells without data tables`() {
        val jsReportShell = """
            <html>
              <head><title>Отчёт</title></head>
              <body>
                <div id="icc_report_container"></div>
                <script>
                  icc_report.init({ url: '/bars_web/Report/JSON_Data', autoLoad: true });
                </script>
              </body>
            </html>
        """.trimIndent()
        val filterOnlyTable = """
            <html><body>
              <table id="params">
                <tbody>
                  <tr><td>Институт</td><td><select id="inst"><option>ИВТИ</option></select></td></tr>
                </tbody>
              </table>
            </body></html>
        """.trimIndent()

        assertEquals(emptyList(), BarsPublicParser.parseDirectoryHtml(jsReportShell, defaultRole = "Контакт"))
        assertEquals(emptyList(), BarsPublicParser.parseDirectoryHtml(filterOnlyTable, defaultRole = "Контакт"))
        assertEquals(emptyList(), BarsPublicParser.parseDirectoryHtml("<html><div>broken", defaultRole = "Контакт"))
        assertEquals(emptyList(), BarsPublicParser.parseDirectoryHtml("", defaultRole = "Контакт"))
    }
}
