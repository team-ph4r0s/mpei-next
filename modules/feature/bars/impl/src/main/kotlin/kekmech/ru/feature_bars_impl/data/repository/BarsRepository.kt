package kekmech.ru.feature_bars_impl.data.repository

import android.content.Context
import android.os.Parcelable
import androidx.work.WorkManager
import com.tencent.mmkv.MMKV
import kekmech.ru.ext_kotlin.fromBase64
import kekmech.ru.ext_kotlin.toBase64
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
import kotlinx.parcelize.Parcelize

internal class BarsRepository(
    val api: BarsApi,
    private val sessionStore: KeystoreBarsSessionStore,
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

    private val storage = MMKV.mmkvWithID("bars")

    val loginStateTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loginStateTrigger.tryEmit(Unit)
    }

    /** An account is signed in from the moment the student is chosen until the sign-out or the end of the session. */
    override val isSignedIn: Flow<Boolean> = loginStateTrigger
        .map { getCurrentAccount() != null }
        .distinctUntilChanged()

    fun saveCurrentUserId(id: String) {
        storage.encode("current_user_id", id)
    }

    fun saveAccounts(accounts: List<Account>) {
        storage.encode("all_user_ids", accounts.map { it.id }.toSet())
        for (acc in accounts) {
            val encodedContent = buildString {
                append(acc.id.toBase64())
                append(":")
                append(acc.name.toBase64())
                append(":")
                append(acc.group.toBase64())
                append(":")
                append(acc.status.toBase64())
            }
            storage.encode("user-${acc.id}", encodedContent)
        }
    }

    fun getCurrentAccount(): Account? {
        val currentId = storage.decodeString("current_user_id") ?: return null
        val encodedContent = storage.decodeString("user-${currentId}") ?: return null
        val parts = encodedContent.split(":")
        return Account(
            id = currentId,
            name = parts.getOrNull(1)?.fromBase64().orEmpty(),
            group = parts.getOrNull(2)?.fromBase64().orEmpty(),
            status = parts.getOrNull(3)?.fromBase64().orEmpty(),
        )
    }

    fun saveDisciplines(list: List<AssessedDiscipline>) {
        val currentId = storage.decodeString("current_user_id") ?: return
        val container = Container(list)
        storage.encode(disciplinesKey(currentId), container)
        // The Parcelable layout of the cached marks changed (ControlActivity.rawMark), drop the old cache
        storage.removeValueForKey(legacyDisciplinesKey(currentId))
    }

    fun getSavedDisciplines(): List<AssessedDiscipline>? {
        val currentId = storage.decodeString("current_user_id") ?: return null
        val container =
            storage.decodeParcelable(disciplinesKey(currentId), Container::class.java)
        return container?.disciplines
    }

    /** BARS has closed the session by itself: the saved student is of no use any more. */
    fun onSessionExpired() {
        sessionStore.clearNow()
        forgetSignInInProgress()
        clearCachedAccounts()
        attendancePrefs.clearSnapshots()
        loginStateTrigger.tryEmit(Unit)
    }

    override fun logout() {
        // The session is erased here and now, the portal is told in the background
        sessionStore.clearNow()
        forgetSignInInProgress()
        scope.launch { runCatching { api.logout() } }
        // Everything the app knows about the accounts: the chosen student, the list of them, the cached marks
        storage.clearAll()
        attendancePrefs.clearSnapshots()
        cancelAttendanceSync()
        loginStateTrigger.tryEmit(Unit)
    }

    private fun clearCachedAccounts() {
        val knownIds = buildSet {
            storage.decodeString("current_user_id")?.let(::add)
            storage.decodeStringSet("all_user_ids")?.let(::addAll)
        }
        storage.removeValueForKey("current_user_id")
        storage.removeValueForKey("all_user_ids")
        for (userId in knownIds) {
            storage.removeValueForKey("user-$userId")
            storage.removeValueForKey(disciplinesKey(userId))
            storage.removeValueForKey(legacyDisciplinesKey(userId))
        }
        storage.allKeys()
            ?.filter { it.startsWith("user-") }
            ?.forEach { storage.removeValueForKey(it) }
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

    private fun disciplinesKey(userId: String) = "user-$userId-disciplines-v2"

    private fun legacyDisciplinesKey(userId: String) = "user-$userId-disciplines"

    @Parcelize
    private data class Container(val disciplines: List<AssessedDiscipline>) : Parcelable
}