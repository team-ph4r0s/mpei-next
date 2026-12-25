package kekmech.ru.lib_bars_parser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Synthetic HTML fixtures modeling BARS portal navigation markup (no real user data). */
class BarsRoleDetectorTest {

    @Test
    fun `detects student only page from links and labels`() {
        val html = """
            <html>
              <body>
                <nav class="navbar">
                  <span class="navbar-brand">БАРС МЭИ</span>
                  <ul class="navbar-nav">
                    <li><a class="nav-link" href="/bars_web/ST_Study/Student/Main">Успеваемость</a></li>
                    <li><a class="nav-link" href="/bars_web/ST_Study/ListStudent">Посещение</a></li>
                    <li><span class="nav-link">ЛКС</span></li>
                  </ul>
                  <span class="navbar-text">Иванов Иван Иванович</span>
                </nav>
                <main><h1>Личный кабинет</h1></main>
              </body>
            </html>
        """.trimIndent()

        val result = BarsRoleDetector.detect(html)

        assertEquals(setOf(BarsRole.STUDENT), result.roles)
        assertTrue(result.hasStudentCabinet)
        assertFalse(result.hasEmployeeCabinet)
        assertEquals("Иванов Иван Иванович", result.displayName)
    }

    @Test
    fun `detects teacher only page from lecturer and employee signals`() {
        val html = """
            <html>
              <body>
                <nav class="navbar">
                  <a href="/bars_web/Lecturer/Sheets">Ведомости</a>
                  <a href="/bars_web/Employee/Journal">Журнал</a>
                  <span class="user-name">Петров Петр Петрович</span>
                </nav>
                <main><h2>ЛКП - Преподаватель</h2></main>
              </body>
            </html>
        """.trimIndent()

        val result = BarsRoleDetector.detect(html)

        assertEquals(setOf(BarsRole.TEACHER), result.roles)
        assertFalse(result.hasStudentCabinet)
        assertTrue(result.hasEmployeeCabinet)
        assertEquals("Петров Петр Петрович", result.displayName)
    }

    @Test
    fun `detects combined teacher curator department head and gek roles`() {
        val html = """
            <html>
              <body>
                <nav class="navbar">
                  <ul class="navbar-nav">
                    <li><a class="nav-link" href="/bars_web/Lecturer/Main">ЛКП</a></li>
                    <li><a class="nav-link" href="/bars_web/Curator/Groups">ЛКГ Куратор</a></li>
                    <li><a class="nav-link" href="/bars_web/Department/Overview">ЛКПод Кафедра</a></li>
                    <li><a class="nav-link" href="/bars_web/GEK/Schedule">ГЭК</a></li>
                  </ul>
                  <a id="userDropdown" class="dropdown-toggle" href="#">Сидорова Анна</a>
                </nav>
              </body>
            </html>
        """.trimIndent()

        val result = BarsRoleDetector.detect(html)

        assertEquals(
            setOf(
                BarsRole.TEACHER,
                BarsRole.CURATOR,
                BarsRole.DEPARTMENT_HEAD,
                BarsRole.GEK,
            ),
            result.roles,
        )
        assertFalse(result.hasStudentCabinet)
        assertTrue(result.hasEmployeeCabinet)
        assertEquals("Сидорова Анна", result.displayName)
    }

    @Test
    fun `detects all roles including sf and gec href variants`() {
        val html = """
            <html>
              <body>
                <nav>
                  <a href="/bars_web/student/marks">Marks</a>
                  <a href="/bars_web/employee/index">Home</a>
                  <a href="/bars_web/curator/index">Groups</a>
                  <a href="/bars_web/sf/main">Unit</a>
                  <a href="/bars_web/gec/protocol">Committee</a>
                </nav>
              </body>
            </html>
        """.trimIndent()

        val result = BarsRoleDetector.detect(html)

        assertEquals(
            setOf(
                BarsRole.STUDENT,
                BarsRole.TEACHER,
                BarsRole.CURATOR,
                BarsRole.DEPARTMENT_HEAD,
                BarsRole.GEK,
            ),
            result.roles,
        )
        assertTrue(result.hasStudentCabinet)
        assertTrue(result.hasEmployeeCabinet)
        assertNull(result.displayName)
    }

    @Test
    fun `returns empty capabilities for empty blank garbage and login html`() {
        val samples = listOf(
            "",
            "   \n\t  ",
            "<<<not valid html {{{",
            "<html><body><div>Hello world</div></body></html>",
            """
                <html><body>
                  <form action="/bars_web/" method="post">
                    <input type="text" name="Account">
                    <input type="password" name="Password">
                    <button type="submit">Войти</button>
                  </form>
                </body></html>
            """.trimIndent(),
        )

        for (sample in samples) {
            val result = BarsRoleDetector.detect(sample)
            assertEquals(emptySet(), result.roles)
            assertFalse(result.hasStudentCabinet)
            assertFalse(result.hasEmployeeCabinet)
            assertNull(result.displayName)
        }
    }

    @Test
    fun `does not confuse department head acronym with teacher acronym`() {
        val html = """
            <html>
              <body>
                <nav>
                  <a class="nav-link" href="/bars_web/Home/Index">ЛКПод</a>
                </nav>
              </body>
            </html>
        """.trimIndent()

        val result = BarsRoleDetector.detect(html)

        assertEquals(setOf(BarsRole.DEPARTMENT_HEAD), result.roles)
        assertFalse(BarsRole.TEACHER in result.roles)
    }

    @Test
    fun `extracts display name from explicit attribute form header and prefixed navbar text`() {
        val dataAttrHtml = """
            <html><body>
              <nav><span data-user-name="Козлов Дмитрий">Профиль</span></nav>
            </body></html>
        """.trimIndent()
        assertEquals("Козлов Дмитрий", BarsRoleDetector.detect(dataAttrHtml).displayName)

        val formHeaderHtml = """
            <html><body>
              <div id="div-FormHeader">
                <div class="col-sm">
                  <span class="fw-bold">Смирнова Елена (А-01-24)</span>
                </div>
              </div>
            </body></html>
        """.trimIndent()
        assertEquals("Смирнова Елена", BarsRoleDetector.detect(formHeaderHtml).displayName)

        val prefixedHtml = """
            <html><body>
              <nav>
                <span class="navbar-text">Вы вошли как: Орлов И.С.</span>
              </nav>
            </body></html>
        """.trimIndent()
        assertEquals("Орлов И.С.", BarsRoleDetector.detect(prefixedHtml).displayName)
    }

    @Test
    fun `extracts display name from navbar profile link and ignores chrome labels`() {
        val profileLinkHtml = """
            <html><body>
              <nav class="navbar">
                <a class="dropdown-toggle" href="#">Кабинеты</a>
                <a class="nav-link" href="/bars_web/Account/Profile">Морозов Алексей</a>
                <span class="navbar-text">Выход</span>
              </nav>
            </body></html>
        """.trimIndent()
        assertEquals("Морозов Алексей", BarsRoleDetector.detect(profileLinkHtml).displayName)

        val chromeOnlyHtml = """
            <html><body>
              <nav class="navbar">
                <a class="dropdown-toggle" href="#">Меню</a>
                <span class="navbar-text">БАРС МЭИ</span>
                <span class="navbar-text">2025/2026</span>
                <a class="nav-link" href="/bars_web/Account/Logout">Выход</a>
              </nav>
            </body></html>
        """.trimIndent()
        assertNull(BarsRoleDetector.detect(chromeOnlyHtml).displayName)
    }
}
