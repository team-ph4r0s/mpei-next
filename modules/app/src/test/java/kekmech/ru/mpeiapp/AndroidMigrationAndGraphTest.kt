package kekmech.ru.mpeiapp

import android.content.SharedPreferences
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.lib_bars_client.BarsCookie
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_client.BarsSessionCodec
import kekmech.ru.lib_bars_client.BarsStoredSession
import kekmech.ru.shared.navigation.AppRoute
import kekmech.ru.shared.navigation.DeepLinkRouter
import kekmech.ru.shared.navigation.RootTab

class AndroidMigrationAndGraphTest : StringSpec({

    "AndroidKeyValueStore returns null for missing string int and boolean keys" {
        val store = AndroidKeyValueStore(InMemorySharedPreferences())

        store.getString("missing_string") shouldBe null
        store.getInt("missing_int") shouldBe null
        store.getBoolean("missing_bool") shouldBe null
    }

    "AndroidKeyValueStore persists string int and boolean values including zero and false" {
        val store = AndroidKeyValueStore(InMemorySharedPreferences())

        store.putString("group", "ИЭ-21-24")
        store.putString("empty", "")
        store.putInt("zero", 0)
        store.putInt("count", SAMPLE_COUNT)
        store.putBoolean("disabled", false)
        store.putBoolean("enabled", true)

        store.getString("group") shouldBe "ИЭ-21-24"
        store.getString("empty") shouldBe ""
        store.getInt("zero") shouldBe 0
        store.getInt("count") shouldBe SAMPLE_COUNT
        store.getBoolean("disabled") shouldBe false
        store.getBoolean("enabled") shouldBe true
    }

    "AndroidKeyValueStore remove deletes keys so subsequent getters return null" {
        val store = AndroidKeyValueStore(InMemorySharedPreferences())

        store.putString("key_string", "value")
        store.putInt("key_int", 0)
        store.putBoolean("key_bool", false)

        store.remove("key_string")
        store.remove("key_int")
        store.remove("key_bool")

        store.getString("key_string") shouldBe null
        store.getInt("key_int") shouldBe null
        store.getBoolean("key_bool") shouldBe null
    }

    "BarsSessionCodec roundtrips cookies and studentId with special characters" {
        val session = BarsStoredSession(
            cookies = listOf(
                BarsCookie(
                    name = "ASP.NET_SessionId",
                    value = "sid\twith%percent\nand\rcrlf",
                    domain = "bars.mpei.ru",
                    path = "/bars_web",
                    expiresAtMillis = SAMPLE_EXPIRES_AT_MILLIS,
                    secure = true,
                    httpOnly = true,
                ),
                BarsCookie(
                    name = "prefs%09key",
                    value = "100%\tvalue",
                    domain = "bars.mpei.ru",
                    path = "/",
                    expiresAtMillis = null,
                    secure = false,
                    httpOnly = false,
                ),
            ),
            studentId = "stu\t100%id",
        )

        val encoded = BarsSessionCodec.encode(session)
        val decoded = BarsSessionCodec.decode(encoded)

        decoded shouldBe session
    }

    "DeepLinkRouter parses supported Android intent URIs" {
        DeepLinkRouter.parse("mpeihub://schedule?name=ИЭ-21-24&type=group") shouldBe
            AppRoute.SchedulePreview(name = "ИЭ-21-24", type = "group")
        DeepLinkRouter.parse("mpeihub://qr") shouldBe AppRoute.QrScanner
        DeepLinkRouter.parse("mpeihub://employee-schedules") shouldBe AppRoute.EmployeeSchedules
        DeepLinkRouter.parse("mpeix://map") shouldBe AppRoute.Root(RootTab.MAP)
    }

    "DeepLinkRouter rejects unsafe unknown and empty URIs" {
        val rejectedUris = listOf(
            "http://evil.example",
            "javascript:alert(1)",
            "mpeihub://../etc/passwd",
            "",
        )

        rejectedUris.forEach { uri ->
            DeepLinkRouter.parse(uri) shouldBe null
        }
    }

    "BarsPortalRouter allows only https bars mpei ru portal URLs" {
        BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru/bars_web/ST_Study/Main/Main") shouldBe true
        BarsPortalRouter.isAllowedPortalUrl("http://bars.mpei.ru/bars_web/ST_Study/Main/Main") shouldBe false
        BarsPortalRouter.isAllowedPortalUrl("https://evil.example/bars_web/ST_Study/Main/Main") shouldBe false
    }
}) {
    private companion object {
        const val SAMPLE_COUNT = 42
        const val SAMPLE_EXPIRES_AT_MILLIS = 1_767_225_600_000L
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val data = linkedMapOf<String, Any>()
    private val listeners = linkedSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    override fun getAll(): MutableMap<String, *> = linkedMapOf<String, Any>().apply { putAll(data) }

    override fun getString(key: String?, defValue: String?): String? =
        (key?.let(data::get) as? String) ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (key?.let(data::get) as? Set<String>)?.toMutableSet() ?: defValues

    override fun getInt(key: String?, defValue: Int): Int =
        (key?.let(data::get) as? Int) ?: defValue

    override fun getLong(key: String?, defValue: Long): Long =
        (key?.let(data::get) as? Long) ?: defValue

    override fun getFloat(key: String?, defValue: Float): Float =
        (key?.let(data::get) as? Float) ?: defValue

    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        (key?.let(data::get) as? Boolean) ?: defValue

    override fun contains(key: String?): Boolean = key != null && data.containsKey(key)

    override fun edit(): SharedPreferences.Editor = InMemoryEditor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) listeners += listener
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) {
        if (listener != null) listeners -= listener
    }

    private fun applyChanges(clearAll: Boolean, pending: Map<String, Any?>) {
        val changedKeys = linkedSetOf<String>()
        if (clearAll) {
            changedKeys += data.keys
            data.clear()
        }
        for ((key, value) in pending) {
            if (value == null) {
                if (data.remove(key) != null) changedKeys += key
            } else {
                data[key] = value
                changedKeys += key
            }
        }
        for (listener in listeners.toList()) {
            for (changedKey in changedKeys) {
                listener.onSharedPreferenceChanged(this, changedKey)
            }
        }
    }

    private inner class InMemoryEditor : SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearAll = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor =
            stage(key, value)

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor =
            stage(key, values?.toSet())

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor =
            stage(key, value)

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor =
            stage(key, value)

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor =
            stage(key, value)

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor =
            stage(key, value)

        override fun remove(key: String?): SharedPreferences.Editor =
            stage(key, null)

        override fun clear(): SharedPreferences.Editor = apply {
            clearAll = true
            pending.clear()
        }

        override fun commit(): Boolean {
            applyChanges(clearAll = clearAll, pending = pending.toMap())
            clearAll = false
            pending.clear()
            return true
        }

        override fun apply() {
            commit()
        }

        private fun stage(key: String?, value: Any?): SharedPreferences.Editor = apply {
            if (key != null) {
                pending[key] = value
            }
        }
    }
}
