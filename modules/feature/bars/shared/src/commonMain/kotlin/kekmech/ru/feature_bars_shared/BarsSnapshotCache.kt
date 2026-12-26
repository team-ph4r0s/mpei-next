package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_parser.BarsRole
import kotlin.concurrent.Volatile

/** Immutable snapshot of the last loaded BARS content for offline viewing and role persistence. */
data class BarsSnapshot(
    val content: BarsUiState.Content,
    val activeRole: BarsRole = content.activeRole,
    val savedAtEpochMs: Long? = null,
)

/**
 * Lightweight offline snapshot cache for [BarsController].
 *
 * Implementations must erase stored personal data when [clear] is called
 * (on sign-out or session expiry) to comply with 152-FZ data-minimization requirements.
 */
interface BarsSnapshotCache {

    fun read(): BarsSnapshot?

    fun write(snapshot: BarsSnapshot)

    fun clear()
}

/** Simple in-memory [BarsSnapshotCache] without external serialization dependencies. */
class InMemoryBarsSnapshotCache : BarsSnapshotCache {

    @Volatile
    private var cached: BarsSnapshot? = null

    override fun read(): BarsSnapshot? = cached

    override fun write(snapshot: BarsSnapshot) {
        val normalizedRole = if (snapshot.activeRole in snapshot.content.availableRoles) {
            snapshot.activeRole
        } else {
            snapshot.content.activeRole
        }
        cached = snapshot.copy(
            content = snapshot.content.copy(
                activeRole = normalizedRole,
                loading = false,
                error = null,
                offline = false,
            ),
            activeRole = normalizedRole,
        )
    }

    override fun clear() {
        cached = null
    }
}
