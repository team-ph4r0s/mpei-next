package kekmech.ru.feature_bars_impl.data.repository

import android.content.Context
import androidx.work.WorkManager
import kekmech.ru.feature_bars_api.BarsSessionHandle
import kekmech.ru.feature_bars_impl.data.attendance.AttendancePrefs
import kekmech.ru.feature_bars_impl.data.attendance.AttendanceSyncWorker
import kekmech.ru.feature_bars_impl.data.network.KeystoreBarsSessionStore
import kekmech.ru.feature_bars_impl.domain.AssessedDiscipline
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.Account
import kekmech.ru.lib_bars_client.BarsApi
import kekmech.ru.lib_bars_parser.BarsStudentLink
import kekmech.ru.lib_bars_parser.BarsTwoFactorPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class BarsRepository(
    val api: BarsApi,
    private val sessionStore: KeystoreBarsSessionStore,
    private val accountStore: EncryptedBarsAccountStore,
    private val attendancePrefs: AttendancePrefs,
    private val context: Context,
) : BarsSessionHandle {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The page that asks for the code, while the student is entering it. Kept in memory only. */
    @Volatile
    var twoFactorPage: BarsTwoFactorPage? = null

    /** The students of the account that has just signed in, for the choice of the one whose marks are shown. */
    @Volatile
    var students: List<BarsStudentLink> = emptyList()

    val loginStateTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loginStateTrigger.tryEmit(Unit)
    }

    /** An account is signed in from the moment the student is chosen until the sign-out or the end of the session. */
    override val isSignedIn: Flow<Boolean> = loginStateTrigger
        .map { getCurrentAccount() != null }
        .distinctUntilChanged()

    fun saveCurrentUserId(id: String) {
        accountStore.saveCurrentUserId(id)
    }

    fun saveAccounts(accounts: List<Account>) {
        accountStore.saveAccounts(accounts)
    }

    fun getCurrentAccount(): Account? {
        val currentId = accountStore.getCurrentUserId() ?: return null
        return accountStore.getAccounts().firstOrNull { it.id == currentId }
    }

    fun saveDisciplines(list: List<AssessedDiscipline>) {
        val currentId = accountStore.getCurrentUserId() ?: return
        accountStore.saveDisciplines(currentId, list)
    }

    fun getSavedDisciplines(): List<AssessedDiscipline>? {
        val currentId = accountStore.getCurrentUserId() ?: return null
        return accountStore.getDisciplines(currentId)
    }

    /** BARS has closed the session by itself: the saved student is of no use any more. */
    fun onSessionExpired() {
        sessionStore.clearNow()
        forgetSignInInProgress()
        accountStore.clearAccounts()
        attendancePrefs.clearSnapshots()
        loginStateTrigger.tryEmit(Unit)
    }

    override fun logout() {
        // The session is erased here and now, the portal is told in the background
        sessionStore.clearNow()
        forgetSignInInProgress()
        scope.launch { runCatching { api.logout() } }
        // Everything the app knows about the accounts: the chosen student, the list of them, the cached marks
        accountStore.clearAll()
        attendancePrefs.clearSnapshots()
        cancelAttendanceSync()
        loginStateTrigger.tryEmit(Unit)
    }

    private fun cancelAttendanceSync() {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(AttendanceSyncWorker.PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(AttendanceSyncWorker.IMMEDIATE_WORK_NAME)
    }

    /**
     * The student has left the sign-in before it was finished: the session that the portal has already given must not stay
     * on the device without an account to which it belongs.
     */
    fun abandonSignIn() {
        forgetSignInInProgress()
        if (getCurrentAccount() == null) sessionStore.clearNow()
    }

    private fun forgetSignInInProgress() {
        twoFactorPage = null
        students = emptyList()
    }
}