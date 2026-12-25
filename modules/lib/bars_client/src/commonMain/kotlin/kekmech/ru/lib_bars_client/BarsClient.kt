package kekmech.ru.lib_bars_client

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.accept
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.takeFrom
import io.ktor.util.date.getTimeMillis
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readAvailable
import kekmech.ru.lib_http.createPageHttpClient
import kekmech.ru.lib_bars_parser.BarsAttendanceRecord
import kekmech.ru.lib_bars_parser.BarsAttendanceStatus
import kekmech.ru.lib_bars_parser.BarsAuthParser
import kekmech.ru.lib_bars_parser.BarsHtmlParser
import kekmech.ru.lib_bars_parser.BarsMarksPage
import kekmech.ru.lib_bars_parser.BarsMarksPart
import kekmech.ru.lib_bars_parser.BarsPageKind
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.lib_bars_parser.BarsSendCodeResult
import kekmech.ru.lib_bars_parser.BarsSummaryPage
import kekmech.ru.lib_bars_parser.BarsTwoFactorPage
import kekmech.ru.lib_bars_parser.BarsTwoFactorProvider
import kotlin.concurrent.Volatile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_REDIRECTS = 8
private const val MAX_BODY_BYTES = 5 * 1024 * 1024
private const val READ_CHUNK_BYTES = 8 * 1024
private const val INITIAL_BUFFER_BYTES = 4 * 1024

// The values of the filters of "Посещение занятий" (the options of its selects)
private const val SKIPPED = "1"
private const val VISITED = "2"
private const val ANY_REASON = "*"
private const val GOOD_REASON = "2"

// The pager offers 500 records at most; a semester has far fewer, the limit is only a guard against a loop
private const val ATTENDANCE_PAGE_SIZE = 500
private const val MAX_ATTENDANCE_PAGES = 10

private fun HttpClientConfig<*>.configureBars(cookies: CookiesStorage) {
    // The redirects are followed by hand in BarsClient.send(): Ktor does not follow the one that answers a POST
    followRedirects = false
    install(HttpCookies) { storage = cookies }
}

// BARS is slow and sometimes accepts a connection and never answers
private const val BARS_TIMEOUT_MILLIS = 30_000L
private val STUDENT_ID_IN_URL = Regex("studentID=([0-9a-fA-F-]{36})", RegexOption.IGNORE_CASE)

/**
 * The client of the BARS student portal: it signs in (the login and the password, then the code of the second
 * factor), keeps the cookies of the session and downloads the pages that [BarsHtmlParser] parses.
 *
 * It does what the page does in a browser and nothing else: the forms are posted with the fields that the page
 * itself gives, the redirects are followed by hand (a POST that is answered with a redirect is read with a GET),
 * the code is requested the way the page's script requests it. The password is used for one request and is not kept.
 *
 * The session survives the end of the app if [sessionStore] keeps it: after a sign-in the cookies and the student are
 * saved, [restoreSession] brings them back, [logout] and a session that BARS has closed erase them. Only the cookies
 * are kept, never the login and the password. The calls are serialized, one at a time.
 *
 * @param engine the engine of the HTTP client; null takes the one of the platform (Darwin on iOS, OkHttp on JVM). The client
 * itself is the page client of `:lib_http`, the same as the rest of the app uses
 * @param sessionStore where the session is kept between the launches; the default forgets it with the process
 */
class BarsClient(
    private val endpoints: BarsEndpoints = BarsEndpoints(),
    private val engine: HttpClientEngine? = null,
    private val sessionStore: BarsSessionStore = InMemoryBarsSessionStore(),
) : BarsApi {

    private val baseOrigin: Url = parseUrl(endpoints.baseUrl).also {
        require(it.protocol == URLProtocol.HTTPS || it.protocol == URLProtocol.HTTP) {
            "Unsupported BARS base URL protocol: ${it.protocol.name}"
        }
    }
    private val mutex = Mutex()
    private var jar = newJar()
    private var http: HttpClient = createHttp()
    private var pending: BarsTwoFactorPage? = null

    /** True while the cookies belong to a signed-in session, so a change of them has to be saved. */
    @Volatile
    private var signedIn = false

    /** Immutable snapshot of the active jar cookies for lock-free reads by [portalCookies]. Never log these values! */
    @Volatile
    private var cachedCookies: List<BarsCookie> = emptyList()

    /** The student whose pages are asked for, known after the sign-in or the first page. */
    override var studentId: String? = null
        private set

    /**
     * Starts a sign-in. A new session is started: whatever session the client had is dropped.
     *
     * @param sendCode makes the request for a code that the page makes when it opens; set false if the code comes from
     * an authenticator app and nothing has to be sent
     */
    override suspend fun login(
        login: String,
        password: String,
        rememberMe: Boolean,
        sendCode: Boolean,
    ): BarsLoginResult = mutex.withLock {
        resetSession()
        // The session that was stored is not the one that is about to be opened
        sessionStore.clear()

        val loginPage = send(HttpMethod.Get, endpoints.login)
        if (BarsHtmlParser.detectPage(loginPage.body) != BarsPageKind.LOGIN) {
            throw BarsNetworkException("The sign-in page is not the sign-in page (HTTP ${loginPage.status})")
        }
        val form = BarsAuthParser.parseLoginForm(loginPage.body)

        val fields = LinkedHashMap(form.hiddenFields)
        fields[form.accountField] = login
        fields[form.passwordField] = password
        form.rememberMeField?.let { fields[it] = rememberMe.toString() }

        val response = send(HttpMethod.Post, resolveAndValidate(loginPage.url, form.action), form = fields)
        handleAuthResponse(response, sendCode = sendCode, afterCode = false)
    }

    /**
     * Asks BARS to send a code with [provider] (the default one of the page if null). The page does the same with its
     * "send again" buttons.
     */
    override suspend fun sendCode(provider: BarsTwoFactorProvider?): BarsSendCodeResult = mutex.withLock {
        val page = pending ?: error("There is no sign-in waiting for a code, call login() first")
        requestCode(page, provider ?: page.default)
    }

    /** Posts the code of the second factor. */
    override suspend fun submitCode(code: String): BarsLoginResult = mutex.withLock {
        val page = pending ?: error("There is no sign-in waiting for a code, call login() first")
        val form = page.form ?: throw BarsNetworkException("The second factor page has no form to post the code with")
        require(code.isNotBlank()) { "The code is empty" }

        val fields = LinkedHashMap(form.hiddenFields)
        fields[form.codeField] = code.trim()
        val response = send(HttpMethod.Post, resolveAndValidate(endpoints.login, form.action), form = fields)
        handleAuthResponse(response, sendCode = false, afterCode = true)
    }

    /**
     * The marks page of the student ([studentId] or the one of the sign-in).
     * @throws BarsSessionExpiredException if BARS wants the sign-in again
     */
    override suspend fun loadMarksPage(studentId: String?): BarsMarksPage = mutex.withLock {
        val id = studentId ?: this.studentId
        val response = send(
            HttpMethod.Get,
            endpoints.marks,
            query = if (id != null) listOf("studentID" to checkedId(id)) else emptyList(),
        )
        when (BarsHtmlParser.detectPage(response.body)) {
            BarsPageKind.MARKS -> {
                rememberStudent(response)
                BarsHtmlParser.parseMarksPage(response.body)
            }
            else -> throw failure(response)
        }
    }

    /**
     * The summary of the student: the page itself for the semester that BARS opens, or its table for [semesterId]
     * (a value of the semester filter, see `BarsSummaryPage.semesters`).
     */
    override suspend fun loadSummary(semesterId: String?, studentId: String?): BarsSummaryPage = mutex.withLock {
        val response = if (semesterId == null) {
            send(HttpMethod.Get, endpoints.summary, query = listOf("studentID" to knownStudent(studentId)))
        } else {
            sendSemesterPart(endpoints.summaryPart, semesterId, studentId)
        }
        when (BarsHtmlParser.detectPage(response.body)) {
            BarsPageKind.SUMMARY -> BarsHtmlParser.parseSummaryPage(response.body)
            else -> throw failure(response)
        }
    }

    /**
     * The marks of another semester ([semesterId] is a value of the semester filter, see `BarsMarksPage.semesters`):
     * the same request that the marks page makes when the semester is changed.
     * @throws BarsSessionExpiredException if BARS wants the sign-in again
     */
    override suspend fun loadSemesterMarks(semesterId: String, studentId: String?): BarsMarksPart = mutex.withLock {
        BarsHtmlParser.parseMarksPart(sendSemesterPart(endpoints.marksPart, semesterId, studentId).body)
    }

    /**
     * The rating of a semester: what the marks page asks for when the semester of the rating is changed. Null if BARS
     * answers without a rating.
     */
    override suspend fun loadRating(semesterId: String, studentId: String?): BarsRating? = mutex.withLock {
        BarsHtmlParser.parseRating(sendSemesterPart(endpoints.headerPart, semesterId, studentId).body)
    }

    /** @see BarsApi.loadAttendance */
    override suspend fun loadAttendance(semesterId: String?, studentId: String?): BarsAttendance = mutex.withLock {
        val id = knownStudent(studentId)
        val pageResponse = send(HttpMethod.Get, endpoints.attendance, query = listOf("studentID" to id))
        if (isSignInPage(pageResponse)) throw failure(pageResponse)
        val page = BarsHtmlParser.parseAttendancePage(pageResponse.body)
        val semester = semesterId?.let(::checkedId)
            ?: page.selectedSemester?.id
            ?: page.semesters.firstOrNull()?.id
            ?: throw BarsNetworkException("The attendance page has no semesters")

        // The skips with any reason, the ones among them that have a good reason, the visits
        val skips = loadAttendanceRecords(id, semester, skipType = SKIPPED, reason = ANY_REASON)
        val excused = loadAttendanceRecords(id, semester, skipType = SKIPPED, reason = GOOD_REASON).mapTo(HashSet()) { it.id }
        val visits = loadAttendanceRecords(id, semester, skipType = VISITED, reason = ANY_REASON)

        BarsAttendance(
            semesters = page.semesters,
            semesterId = semester,
            records = (
                skips.map { it.withStatus(if (it.id in excused) BarsAttendanceStatus.EXCUSED else BarsAttendanceStatus.ABSENT) } +
                    visits.map { it.withStatus(BarsAttendanceStatus.PRESENT) }
                ).distinctBy { it.id },
        )
    }

    /**
     * The records of one filter, all the pages of the pager: the request is the one of `getQuery__PartialListStudent__Lesson__Student`
     * of the page (the numbers go as the strings that the page takes them from the attributes of the table).
     */
    private suspend fun loadAttendanceRecords(
        studentId: String,
        semesterId: String,
        skipType: String,
        reason: String,
    ): List<BarsAttendanceRecord> {
        val records = mutableListOf<BarsAttendanceRecord>()
        for (pageNumber in 1..MAX_ATTENDANCE_PAGES) {
            val query = """{"ID":"$studentId","State":null,"SortOrder":"CustomSort1 desc","Page":"$pageNumber",""" +
                """"PageSize":"$ATTENDANCE_PAGE_SIZE","SearchText":"","FilterStartDate":"","FilterEndDate":"",""" +
                """"FilterSemester":{"Value":"$semesterId"},"FilterLessonSkipType":{"Value":"$skipType"},""" +
                """"FilterLessonSkipReason":{"Value":"$reason"}}"""
            val response = send(
                HttpMethod.Get,
                endpoints.attendancePart,
                query = listOf("studentID" to studentId, "query" to query),
                ajax = true,
            )
            if (isSignInPage(response)) throw failure(response)
            // No table is no records: BARS may answer a filter that matches nothing with a short text
            val part = runCatching { BarsHtmlParser.parseAttendancePage(response.body) }.getOrNull() ?: break
            records += part.records
            val total = part.total
            val last = part.records.isEmpty() || (total != null && records.size >= total) ||
                (total == null && part.records.size < ATTENDANCE_PAGE_SIZE)
            if (last) break
        }
        return records
    }

    private fun isSignInPage(response: BarsResponse): Boolean =
        BarsHtmlParser.detectPage(response.body).let { it == BarsPageKind.LOGIN || it == BarsPageKind.TWO_FACTOR }

    private fun knownStudent(studentId: String?): String = checkedId(
        studentId ?: this.studentId ?: error("The student is not known yet, call login() or loadMarksPage() first"),
    )

    /** The ajax request of the pages that have a semester filter: `studentID` and a JSON `query` with the semester. */
    private suspend fun sendSemesterPart(address: String, semesterId: String, studentId: String?): BarsResponse {
        val id = knownStudent(studentId)
        val query = """{"ID":"$id","FilterSemester":{"Value":"${checkedId(semesterId)}"}}"""
        val response = send(
            HttpMethod.Get,
            address,
            query = listOf("studentID" to id, "query" to query),
            ajax = true,
        )
        // A part is not a page, but the sign-in page comes instead of it when the session is gone
        val kind = BarsHtmlParser.detectPage(response.body)
        if (kind == BarsPageKind.LOGIN || kind == BarsPageKind.TWO_FACTOR) throw BarsSessionExpiredException()
        return response
    }

    /**
     * Takes the session that [sessionStore] kept (the cookies and the student) as the session of this client.
     * Nothing is asked of BARS: the session may be dead by now, the first call that needs it says so with
     * [BarsSessionExpiredException]. Returns false if the store has nothing.
     */
    override suspend fun restoreSession(): Boolean = mutex.withLock {
        val stored = sessionStore.load() ?: return@withLock false
        resetSession()
        jar = newJar(stored.cookies)
        http = createHttp()
        studentId = stored.studentId
        cachedCookies = stored.cookies.toList()
        signedIn = true
        true
    }

    /** Ends the session on the server and forgets the cookies, the stored ones too. */
    override suspend fun logout() {
        mutex.withLock {
            runCatching { send(HttpMethod.Get, endpoints.logout) }
            resetSession()
            sessionStore.clear()
        }
    }

    /** @see BarsApi.portalCookies */
    override fun portalCookies(): List<BarsCookie> {
        if (!signedIn) return emptyList()
        val nowMillis = getTimeMillis()
        return cachedCookies.filter { cookie ->
            isPortalHost(cookie.domain) && (cookie.expiresAtMillis == null || cookie.expiresAtMillis > nowMillis)
        }
    }

    /** Releases the HTTP client. The object is not usable after it. */
    fun close() {
        http.close()
    }

    private suspend fun handleAuthResponse(
        response: BarsResponse,
        sendCode: Boolean,
        afterCode: Boolean,
    ): BarsLoginResult {
        val body = response.body
        return when (BarsHtmlParser.detectPage(body)) {
            BarsPageKind.TWO_FACTOR -> {
                val page = BarsAuthParser.parseTwoFactorPage(body)
                pending = page
                // After a wrong code the page comes back with its error and a fresh token
                val pageError = page.error
                if (afterCode && pageError != null) {
                    BarsLoginResult.Rejected(pageError, canRetryCode = true)
                } else {
                    val sent = if (sendCode) requestCode(page, page.default) else null
                    BarsLoginResult.TwoFactorRequired(page, sent)
                }
            }
            BarsPageKind.LOGIN -> {
                pending = null
                BarsLoginResult.Rejected(BarsAuthParser.parseFormError(body) ?: "Не удалось войти", canRetryCode = false)
            }
            BarsPageKind.MARKS, BarsPageKind.SUMMARY, BarsPageKind.STUDENT_LIST -> {
                pending = null
                val students = BarsHtmlParser.parseStudentList(body)
                rememberStudent(response)
                saveSession()
                signedIn = true
                BarsLoginResult.LoggedIn(studentId, students)
            }
            BarsPageKind.UNKNOWN -> {
                val formError = BarsAuthParser.parseFormError(body)
                if (formError != null && response.status < SERVER_ERROR) {
                    BarsLoginResult.Rejected(formError, canRetryCode = pending != null && afterCode)
                } else {
                    throw failure(response)
                }
            }
        }
    }

    private suspend fun requestCode(page: BarsTwoFactorPage, provider: BarsTwoFactorProvider): BarsSendCodeResult {
        val response = send(
            HttpMethod.Get,
            resolveAndValidate(endpoints.login, page.sendCodeUrl),
            query = listOf("tid" to provider.tid),
            ajax = true,
        )
        if (response.status >= SERVER_ERROR) throw BarsNetworkException("HTTP ${response.status} on the request for a code")
        return BarsAuthParser.parseSendCodeResult(response.body)
    }

    /** The id comes from the url of the page ("...Main?studentID=...") or, if the page has no id in it, from its links. */
    private fun rememberStudent(response: BarsResponse) {
        val fromUrl = STUDENT_ID_IN_URL.find(response.url)?.groupValues?.get(1)
        val fromLinks = BarsHtmlParser.parseStudentList(response.body).singleOrNull()?.id
        (fromUrl ?: fromLinks)?.let { studentId = it }
    }

    private fun checkedId(value: String): String {
        // The value goes into a query and into a JSON by hand, so it is limited to what an id is made of
        require(value.isNotEmpty() && value.all { it.isLetterOrDigit() || it == '-' }) { "Not an id: $value" }
        return value
    }

    /**
     * What to throw for a page that is not the one that was asked for. The sign-in page in its place means that BARS
     * has closed the session: the stored one is dead too, so it is erased.
     */
    private suspend fun failure(response: BarsResponse): Exception = when (BarsHtmlParser.detectPage(response.body)) {
        BarsPageKind.LOGIN, BarsPageKind.TWO_FACTOR -> {
            if (signedIn) {
                signedIn = false
                cachedCookies = emptyList()
                sessionStore.clear()
            }
            BarsSessionExpiredException()
        }
        BarsPageKind.STUDENT_LIST -> BarsNetworkException("The account has several students, pass studentId")
        else -> BarsNetworkException("Unexpected page (HTTP ${response.status}) at ${response.url.substringBefore('?')}")
    }

    private fun parseUrl(urlString: String): Url = try {
        Url(urlString)
    } catch (e: IllegalArgumentException) {
        throw BarsNetworkException("Invalid URL: ${e.message ?: "parse error"}")
    } catch (e: IllegalStateException) {
        throw BarsNetworkException("Invalid URL: ${e.message ?: "parse error"}")
    }

    private fun assertAllowedUrl(urlString: String): Url {
        val parsed = parseUrl(urlString)
        if (parsed.protocol != baseOrigin.protocol ||
            !parsed.host.equals(baseOrigin.host, ignoreCase = true) ||
            parsed.port != baseOrigin.port ||
            parsed.user != null ||
            parsed.password != null
        ) {
            throw BarsNetworkException("Disallowed origin: ${parsed.protocol.name}://${parsed.host}:${parsed.port}")
        }
        return parsed
    }

    private fun resolveAndValidate(baseUrl: String, reference: String): String {
        val resolved = try {
            URLBuilder(baseUrl).takeFrom(reference).buildString()
        } catch (e: IllegalArgumentException) {
            throw BarsNetworkException("Invalid URL reference: ${e.message ?: "parse error"}")
        } catch (e: IllegalStateException) {
            throw BarsNetworkException("Invalid URL reference: ${e.message ?: "parse error"}")
        }
        assertAllowedUrl(resolved)
        return resolved
    }

    private fun resetSession() {
        http.close()
        jar = newJar()
        http = createHttp()
        pending = null
        studentId = null
        signedIn = false
        cachedCookies = emptyList()
    }

    private fun newJar(cookies: List<BarsCookie> = emptyList()): BarsCookieJar =
        BarsCookieJar(cookies).also { created ->
            // BARS renews the cookies while the session is used, the renewed ones are the ones to keep
            created.onChanged = {
                if (signedIn && jar === created) saveSession()
            }
        }

    private suspend fun saveSession() {
        val snapshot = jar.snapshot()
        cachedCookies = snapshot
        sessionStore.save(BarsStoredSession(cookies = snapshot, studentId = studentId))
    }

    private fun isPortalHost(domain: String): Boolean {
        val normalized = domain.trim().lowercase().removePrefix(".")
        return normalized == PORTAL_HOST
    }

    private fun createHttp(): HttpClient = createPageHttpClient(
        userAgent = "MPEI-Hub",
        engine = engine,
        timeoutMillis = BARS_TIMEOUT_MILLIS,
    ) { configureBars(jar) }

    private class BarsResponse(val status: Int, val body: String, val url: String)

    private sealed interface StepResult {
        data class Redirect(val location: String, val status: Int) : StepResult
        data class Complete(val response: BarsResponse) : StepResult
    }

    private suspend fun send(
        method: HttpMethod,
        address: String,
        query: List<Pair<String, String>> = emptyList(),
        form: Map<String, String>? = null,
        ajax: Boolean = false,
    ): BarsResponse {
        var currentUrl = address
        var currentMethod = method
        var currentQuery = query
        var currentForm = form
        var hops = 0
        while (true) {
            assertAllowedUrl(currentUrl)
            val queryNow = currentQuery
            val formNow = currentForm
            val methodNow = currentMethod
            val step = http.prepareRequest(currentUrl) {
                this.method = methodNow
                url {
                    queryNow.forEach { (name, value) ->
                        if (!parameters.contains(name, value)) parameters.append(name, value)
                    }
                }
                if (formNow != null) {
                    setBody(FormDataContent(Parameters.build { formNow.forEach { (name, value) -> append(name, value) } }))
                }
                if (ajax) {
                    header("X-Requested-With", "XMLHttpRequest")
                    accept(ContentType.Application.Json)
                }
            }.execute { response ->
                val status = response.status.value
                val location = response.headers[HttpHeaders.Location]
                if (location != null && status in REDIRECTS) {
                    StepResult.Redirect(location, status)
                } else {
                    if (status >= SERVER_ERROR) throw BarsNetworkException("HTTP $status at ${currentUrl.substringBefore('?')}")
                    val body = readBoundedText(response)
                    StepResult.Complete(BarsResponse(status, body, response.call.request.url.toString()))
                }
            }
            when (step) {
                is StepResult.Redirect -> {
                    if (++hops > MAX_REDIRECTS) throw BarsNetworkException("Too many redirects")
                    currentUrl = resolveAndValidate(currentUrl, step.location)
                    currentQuery = emptyList()
                    if (step.status !in PRESERVE_REDIRECTS) {
                        currentMethod = HttpMethod.Get
                        currentForm = null
                    }
                }
                is StepResult.Complete -> return step.response
            }
        }
    }

    private suspend fun readBoundedText(response: HttpResponse): String {
        val declaredLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
        val channel = response.bodyAsChannel()
        if (declaredLength != null && declaredLength > MAX_BODY_BYTES) {
            channel.cancel()
            throw BarsNetworkException("Response body exceeds $MAX_BODY_BYTES bytes")
        }
        val chunk = ByteArray(READ_CHUNK_BYTES)
        var capacity = declaredLength
            ?.takeIf { it > 0 }
            ?.toInt()
            ?.coerceAtMost(MAX_BODY_BYTES)
            ?: INITIAL_BUFFER_BYTES
        var accumulated = ByteArray(capacity)
        var total = 0
        while (true) {
            val read = channel.readAvailable(chunk, 0, chunk.size)
            if (read == -1) break
            if (read == 0) {
                if (channel.isClosedForRead) break
                continue
            }
            val newTotal = total + read
            if (newTotal > MAX_BODY_BYTES) {
                channel.cancel()
                throw BarsNetworkException("Response body exceeds $MAX_BODY_BYTES bytes")
            }
            if (newTotal > accumulated.size) {
                capacity = maxOf(accumulated.size * 2, newTotal).coerceAtMost(MAX_BODY_BYTES)
                accumulated = accumulated.copyOf(capacity)
            }
            chunk.copyInto(accumulated, destinationOffset = total, startIndex = 0, endIndex = read)
            total = newTotal
        }
        return accumulated.decodeToString(startIndex = 0, endIndex = total)
    }

    private companion object {
        const val PORTAL_HOST = "bars.mpei.ru"
        const val SERVER_ERROR = 500
        val REDIRECTS = setOf(301, 302, 303, 307, 308)
        val PRESERVE_REDIRECTS = setOf(307, 308)
    }
}
