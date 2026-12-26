package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_client.BarsApi
import kekmech.ru.lib_bars_client.BarsLoginResult
import kekmech.ru.lib_bars_client.BarsNetworkException
import kekmech.ru.lib_bars_client.BarsSessionExpiredException
import kekmech.ru.lib_bars_parser.BarsMarksPage
import kekmech.ru.lib_bars_parser.BarsRole
import kekmech.ru.lib_bars_parser.BarsTwoFactorProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * What the BARS screen does: it keeps the [state] that the screen draws and changes it when the screen reports a tap.
 *
 * The login and the password go to the portal and nowhere else: they are not kept in the state. A tap while a request
 * is going is ignored, so the screen does not have to guard against it.
 *
 * @param scope where the requests run; the controller does not outlive it
 */
class BarsController(
    private val api: BarsApi,
    private val scope: CoroutineScope,
    private val snapshotCache: BarsSnapshotCache? = null,
) {

    private val mutableState = MutableStateFlow<BarsUiState>(BarsUiState.Starting)
    val state: StateFlow<BarsUiState> = mutableState.asStateFlow()

    private var activeLoadJob: Job? = null

    /** Brings back the saved session, or asks for the sign-in. Also the "try again" of [BarsUiState.Failed]. */
    fun start() {
        val current = mutableState.value
        if (current !is BarsUiState.Starting && current !is BarsUiState.Failed) return
        mutableState.value = BarsUiState.Starting
        launchLoad {
            val next = guardState(
                onError = { failure ->
                    if (failure is BarsNetworkException) {
                        offlineFallbackOrFailed(failure)
                    } else {
                        BarsUiState.Failed(describe(failure))
                    }
                },
            ) {
                if (api.restoreSession()) {
                    openContent(allowOfflineFallback = true)
                } else {
                    currentCoroutineContext().ensureActive()
                    snapshotCache?.clear()
                    BarsUiState.SignIn()
                }
            }
            ensureActive()
            mutableState.value = next
        }
    }

    fun signIn(login: String, password: String) {
        val current = mutableState.value as? BarsUiState.SignIn ?: return
        if (current.busy) return
        if (login.isBlank() || password.isEmpty()) {
            mutableState.value = current.copy(error = ERROR_EMPTY_CREDENTIALS)
            return
        }
        mutableState.value = current.copy(busy = true, error = null)
        launchLoad {
            val next = guardState(onError = { BarsUiState.SignIn(error = describe(it)) }) {
                afterAuth(api.login(login.trim(), password))
            }
            ensureActive()
            mutableState.value = next
        }
    }

    fun submitCode(code: String) {
        val current = mutableState.value as? BarsUiState.Code ?: return
        if (current.busy) return
        if (code.isBlank()) {
            mutableState.value = current.copy(error = ERROR_EMPTY_CODE)
            return
        }
        mutableState.value = current.copy(busy = true, error = null)
        launchLoad {
            val next = guardState(onError = { current.copy(busy = false, error = describe(it)) }) {
                when (val result = api.submitCode(code)) {
                    is BarsLoginResult.Rejected ->
                        if (result.canRetryCode) {
                            current.copy(busy = false, error = result.message, info = null)
                        } else {
                            BarsUiState.SignIn(error = result.message)
                        }
                    else -> afterAuth(result)
                }
            }
            ensureActive()
            mutableState.value = next
        }
    }

    /** Asks BARS to send the code another way, or again: the "send again" buttons of the page. */
    fun resendCode(provider: BarsTwoFactorProvider) {
        val current = mutableState.value as? BarsUiState.Code ?: return
        if (current.busy) return
        mutableState.value = current.copy(busy = true, error = null)
        launchLoad {
            val next = guardState(onError = { current.copy(busy = false, error = describe(it)) }) {
                val result = api.sendCode(provider)
                val failed = result.success == false || result.error != null
                current.copy(
                    busy = false,
                    provider = provider,
                    info = if (failed) null else result.message,
                    error = if (failed) result.error ?: ERROR_RESEND_FAILED else null,
                )
            }
            ensureActive()
            mutableState.value = next
        }
    }

    /** Leaves the entry of the code. */
    fun backToSignIn() {
        if (mutableState.value is BarsUiState.Code) mutableState.value = BarsUiState.SignIn()
    }

    fun selectSemester(semesterId: String) {
        val current = mutableState.value as? BarsUiState.Content ?: return
        if (current.loading || semesterId == current.semesterId) return
        reload(current, semesterId, current.tab)
    }

    /** Switches the active BARS role when [role] is available for the signed-in account. */
    @OptIn(ExperimentalTime::class)
    fun selectRole(role: BarsRole) {
        val current = mutableState.value as? BarsUiState.Content ?: return
        if (current.loading || role !in current.availableRoles || role == current.activeRole) return
        val updated = current.copy(activeRole = role)
        mutableState.value = updated
        val timestamp = updated.snapshotSavedAtEpochMs ?: Clock.System.now().toEpochMilliseconds()
        persistSnapshot(updated, savedAtEpochMs = timestamp)
    }

    fun selectTab(tab: BarsTab) {
        val current = mutableState.value as? BarsUiState.Content ?: return
        if (current.loading || tab == current.tab) return
        val semesterId = current.semesterId
        if (tab == BarsTab.SUMMARY && current.summary == null && semesterId != null) {
            mutableState.value = current.copy(tab = tab, loading = true, error = null)
            launchLoad {
                val next = contentGuard(current.copy(tab = tab)) { before ->
                    val updated = before.copy(summary = api.loadSummary(semesterId), loading = false, offline = false)
                    currentCoroutineContext().ensureActive()
                    persistSnapshot(updated)
                    updated
                }
                ensureActive()
                mutableState.value = next
            }
        } else if (tab == BarsTab.ATTENDANCE && (current.attendance == null || current.attendanceSemesterId != semesterId)) {
            // The attendance is four requests to a slow BARS: it is asked for when the student opens the tab
            mutableState.value = current.copy(tab = tab, loading = true, error = null)
            launchLoad {
                val next = contentGuard(current.copy(tab = tab)) { before ->
                    val result = loadAttendance(semesterId)
                    val updated = before.copy(
                        attendance = result.summary,
                        attendanceSemesterId = semesterId ?: result.semesterId,
                        loading = false,
                        offline = false,
                    )
                    currentCoroutineContext().ensureActive()
                    persistSnapshot(updated)
                    updated
                }
                ensureActive()
                mutableState.value = next
            }
        } else {
            mutableState.value = current.copy(tab = tab, error = null)
        }
    }

    private data class LoadedAttendance(
        val summary: AttendanceSummary,
        val semesterId: String,
    )

    private suspend fun loadAttendance(semesterId: String?): LoadedAttendance {
        val response = api.loadAttendance(semesterId = semesterId)
        return LoadedAttendance(
            summary = analyzeAttendance(response.records),
            semesterId = semesterId ?: response.semesterId,
        )
    }

    /** Loads the shown semester again. */
    fun refresh() {
        val current = mutableState.value as? BarsUiState.Content ?: return
        if (current.loading) return
        reload(current, current.semesterId ?: return, current.tab)
    }

    fun signOut() {
        activeLoadJob?.cancel()
        activeLoadJob = null
        snapshotCache?.clear()
        mutableState.value = BarsUiState.SignIn()
        scope.launch {
            attempt(onError = { Unit }) { api.logout() }
        }
    }

    private fun launchLoad(block: suspend CoroutineScope.() -> Unit) {
        activeLoadJob?.cancel()
        activeLoadJob = scope.launch(block = block)
    }

    private fun reload(current: BarsUiState.Content, semesterId: String, tab: BarsTab) {
        val sameSemester = semesterId == current.semesterId
        mutableState.value = current.copy(loading = true, error = null)
        launchLoad {
            val next = contentGuard(current) { before ->
                val part = api.loadSemesterMarks(semesterId)
                // The rating is a nice-to-have: its failure must not hide the marks
                val rating = attempt(onError = { if (sameSemester) before.rating else null }) {
                    api.loadRating(semesterId)
                }
                val summary = when {
                    tab == BarsTab.SUMMARY -> api.loadSummary(semesterId)
                    sameSemester -> before.summary
                    else -> null
                }
                val loadedAttendance = if (tab == BarsTab.ATTENDANCE) loadAttendance(semesterId) else null
                val keepAttendance = sameSemester && before.attendanceSemesterId == semesterId
                val updated = before.copy(
                    semesterId = semesterId,
                    disciplines = part.disciplines,
                    rating = rating,
                    summary = summary,
                    attendance = loadedAttendance?.summary ?: if (keepAttendance) before.attendance else null,
                    attendanceSemesterId = loadedAttendance?.semesterId
                        ?: if (keepAttendance) before.attendanceSemesterId else null,
                    loading = false,
                    offline = false,
                )
                currentCoroutineContext().ensureActive()
                persistSnapshot(updated)
                updated
            }
            ensureActive()
            mutableState.value = next
        }
    }

    private suspend fun afterAuth(result: BarsLoginResult): BarsUiState = when (result) {
        is BarsLoginResult.LoggedIn ->
            if (result.studentId == null && result.students.isNotEmpty()) {
                // The pages of a student are asked for by his id, and which of several is the user's is not a guess
                snapshotCache?.clear()
                attempt(onError = { Unit }) { api.logout() }
                BarsUiState.SignIn(error = ERROR_MULTI_STUDENT)
            } else {
                snapshotCache?.clear()
                openContent(allowOfflineFallback = false)
            }
        is BarsLoginResult.TwoFactorRequired -> BarsUiState.Code(
            page = result.page,
            info = result.codeRequest?.let { it.message ?: it.error },
        )
        is BarsLoginResult.Rejected -> BarsUiState.SignIn(error = result.message)
    }

    private suspend fun openContent(allowOfflineFallback: Boolean): BarsUiState =
        guardState(
            onError = { failure ->
                if (allowOfflineFallback) {
                    offlineFallbackOrFailed(failure)
                } else {
                    BarsUiState.Failed(describe(failure))
                }
            },
        ) {
            val fresh = content(api.loadMarksPage())
            currentCoroutineContext().ensureActive()
            persistSnapshot(fresh)
            fresh
        }

    private fun offlineFallbackOrFailed(failure: Exception): BarsUiState {
        val cached = snapshotCache?.read()
        return if (cached != null) {
            offlineContent(cached, describe(failure))
        } else {
            BarsUiState.Failed(describe(failure))
        }
    }

    private fun offlineContent(snapshot: BarsSnapshot, error: String): BarsUiState.Content {
        val role = if (snapshot.activeRole in snapshot.content.availableRoles) {
            snapshot.activeRole
        } else {
            snapshot.content.activeRole
        }
        return snapshot.content.copy(
            activeRole = role,
            loading = false,
            offline = true,
            error = error,
            snapshotSavedAtEpochMs = snapshot.savedAtEpochMs ?: snapshot.content.snapshotSavedAtEpochMs,
        )
    }

    @OptIn(ExperimentalTime::class)
    private fun persistSnapshot(
        content: BarsUiState.Content,
        savedAtEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ) {
        snapshotCache?.write(
            BarsSnapshot(
                content = content,
                activeRole = content.activeRole,
                savedAtEpochMs = savedAtEpochMs,
            ),
        )
    }

    private fun content(page: BarsMarksPage) = BarsUiState.Content(
        studentName = page.studentName,
        group = page.studentGroup,
        meta = page.meta,
        semesters = page.semesters,
        semesterId = (page.selectedSemester ?: page.semesters.firstOrNull())?.id,
        disciplines = page.disciplines,
        rating = page.rating,
    )

    /** A request of the signed-in screen: on a failure the data that was shown stays, with the reason. */
    private suspend fun contentGuard(
        before: BarsUiState.Content,
        block: suspend (BarsUiState.Content) -> BarsUiState,
    ): BarsUiState = guardState(onError = { before.copy(loading = false, error = describe(it)) }) { block(before) }

    /**
     * Runs [block]. The sign-in page where a page was asked for (the session has ended) leads to the sign-in screen,
     * any other failure to what [onError] makes of it. A cancellation is not a failure.
     */
    private suspend fun guardState(
        onError: (Exception) -> BarsUiState,
        block: suspend () -> BarsUiState,
    ): BarsUiState = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (expired: BarsSessionExpiredException) {
        snapshotCache?.clear()
        BarsUiState.SignIn(error = ERROR_SESSION_EXPIRED)
    } catch (failure: Exception) {
        onError(failure)
    }

    /** Runs [block]; whatever fails (a cancellation excepted) gives what [onError] makes of it. */
    private suspend fun <T> attempt(onError: (Exception) -> T, block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        onError(failure)
    }

    private fun describe(failure: Exception): String = when (failure) {
        is BarsNetworkException -> failure.message ?: ERROR_UNEXPECTED_RESPONSE
        else -> ERROR_NETWORK
    }

    companion object {
        const val ERROR_EMPTY_CREDENTIALS = "Введите логин и пароль"
        const val ERROR_EMPTY_CODE = "Введите код"
        const val ERROR_RESEND_FAILED = "Не удалось отправить код"
        const val ERROR_MULTI_STUDENT = "На этом аккаунте несколько студентов, такой вход пока не поддерживается"
        const val ERROR_SESSION_EXPIRED = "Сессия закончилась, войдите снова"
        const val ERROR_UNEXPECTED_RESPONSE = "БАРС ответил не так, как ожидалось"
        const val ERROR_NETWORK = "Не удалось связаться с БАРС. Проверьте интернет и попробуйте ещё раз"
    }
}
