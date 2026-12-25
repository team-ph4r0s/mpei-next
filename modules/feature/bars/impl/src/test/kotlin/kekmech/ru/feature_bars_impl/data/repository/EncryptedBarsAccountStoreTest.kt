package kekmech.ru.feature_bars_impl.data.repository

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kekmech.ru.feature_bars_impl.domain.AssessedDiscipline
import kekmech.ru.feature_bars_impl.domain.ControlActivity
import kekmech.ru.feature_bars_impl.domain.FinalGrade
import kekmech.ru.feature_bars_impl.domain.FinalGradeType
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.Account
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EncryptedBarsAccountStoreTest {

    private lateinit var prefsName: String
    private lateinit var app: Application
    private var secretKey: SecretKey? = null

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        prefsName = "bars_account_store_test_${System.nanoTime()}"
        secretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }

    private fun createStore(keyProvider: () -> SecretKey? = { secretKey }) =
        EncryptedBarsAccountStore(
            preferences = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE),
            existingKeyProvider = keyProvider,
            getOrCreateKeyProvider = { checkNotNull(keyProvider()) },
        )

    private fun sampleAccounts() = listOf(
        Account(
            id = "student-1",
            name = "Иванов Иван Иванович",
            group = "А-01-26",
            status = "Обучается",
        ),
        Account(
            id = "id:with:colons/и-кириллица",
            name = "Петров \"Пётр\": \\тест\nстрока",
            group = "ЭЛ-12:25",
            status = "Академ: да",
        ),
    )

    private fun sampleDisciplines() = listOf(
        AssessedDiscipline(
            name = "Физика: оптика и кванты",
            person = "Сидоров А.А.",
            assessmentType = "Экзамен",
            controlActivities = listOf(
                ControlActivity(
                    name = "КМ-1: \"Лабораторная\"",
                    weight = "30",
                    deadline = "15",
                    finalMark = 4f,
                    rawMark = "4 (12.10.2025)",
                ),
                ControlActivity(
                    name = "КМ-2",
                    weight = "70",
                    deadline = "16",
                    finalMark = -1f,
                    rawMark = "",
                ),
            ),
            finalGrades = listOf(
                FinalGrade(name = "Балл текущего контроля", finalMark = 3.5f, type = FinalGradeType.CURRENT_SCORE),
                FinalGrade(name = "Контрольная неделя", finalMark = 4f, type = FinalGradeType.CONTROL_WEEK),
                FinalGrade(name = "Промежуточная аттестация", finalMark = 4f, type = FinalGradeType.INTERMEDIATE_MARK),
                FinalGrade(name = "Итоговая оценка", finalMark = 5f, type = FinalGradeType.FINAL_MARK),
            ),
        ),
    )

    @Test
    fun accountsCodecRoundTripsEmptyAndSpecialCharacters() {
        assertEquals(
            emptyList<Account>(),
            BarsAccountStoreCodec.decodeAccounts(BarsAccountStoreCodec.encodeAccounts(emptyList())),
        )

        val accounts = sampleAccounts()
        val encoded = BarsAccountStoreCodec.encodeAccounts(accounts)
        assertEquals(accounts, BarsAccountStoreCodec.decodeAccounts(encoded))
    }

    @Test
    fun accountsCodecReturnsNullForMissingBlankOrCorruptedPayload() {
        assertNull(BarsAccountStoreCodec.decodeAccounts(null))
        assertNull(BarsAccountStoreCodec.decodeAccounts(""))
        assertNull(BarsAccountStoreCodec.decodeAccounts("   "))
        assertNull(BarsAccountStoreCodec.decodeAccounts("{not-a-list}"))
        assertNull(BarsAccountStoreCodec.decodeAccounts("""[{"id":"1"}]"""))
    }

    @Test
    fun accountsCodecIgnoresUnknownFields() {
        val raw = """[{"id":"1","name":"Иван","group":"А-01-26","status":"ok","extra":"ignored"}]"""
        val decoded = BarsAccountStoreCodec.decodeAccounts(raw)
        assertEquals(listOf(Account(id = "1", name = "Иван", group = "А-01-26", status = "ok")), decoded)
    }

    @Test
    fun disciplinesCodecRoundTripsNestedFieldsAndAllGradeTypes() {
        val disciplines = sampleDisciplines()
        val encoded = BarsAccountStoreCodec.encodeDisciplines(disciplines)
        assertEquals(disciplines, BarsAccountStoreCodec.decodeDisciplines(encoded))
    }

    @Test
    fun disciplinesCodecDefaultsMissingRawMarkAndIgnoresUnknownFields() {
        val raw = """
            [{
              "name": "Математика",
              "person": "Смирнов И.И.",
              "assessmentType": "Зачёт",
              "futureField": 123,
              "controlActivities": [{
                "name": "КМ-1",
                "weight": "100",
                "deadline": "10",
                "finalMark": 5.0
              }],
              "finalGrades": [{
                "name": "Итог",
                "finalMark": 5.0,
                "type": "FINAL_MARK"
              }]
            }]
        """.trimIndent()
        val decoded = BarsAccountStoreCodec.decodeDisciplines(raw)
        val activity = decoded!!.single().controlActivities.single()
        assertEquals("", activity.rawMark)
        assertEquals(5f, activity.finalMark, 0f)
    }

    @Test
    fun disciplinesCodecReturnsNullForMissingBlankCorruptedOrUnknownEnum() {
        assertNull(BarsAccountStoreCodec.decodeDisciplines(null))
        assertNull(BarsAccountStoreCodec.decodeDisciplines(""))
        assertNull(BarsAccountStoreCodec.decodeDisciplines("   "))
        assertNull(BarsAccountStoreCodec.decodeDisciplines("corrupted"))
        val unknownEnum = """
            [{
              "name": "Математика",
              "person": "Смирнов",
              "assessmentType": "Зачёт",
              "controlActivities": [],
              "finalGrades": [{"name": "Итог", "finalMark": 5.0, "type": "UNKNOWN_TYPE"}]
            }]
        """.trimIndent()
        assertNull(BarsAccountStoreCodec.decodeDisciplines(unknownEnum))
    }

    @Test
    fun disciplinesPrefKeyIsDeterministicAndDistinctForSpecialIds() {
        val keyA1 = BarsAccountStoreCodec.disciplinesPrefKey("id:кириллица:1")
        val keyA2 = BarsAccountStoreCodec.disciplinesPrefKey("id:кириллица:1")
        val keyB = BarsAccountStoreCodec.disciplinesPrefKey("id:кириллица:2")

        assertEquals(keyA1, keyA2)
        assertNotEquals(keyA1, keyB)
        assertTrue(keyA1.startsWith(BarsAccountStoreCodec.PREFIX_DISCIPLINES))
        assertTrue(keyA1.all { it.isLetterOrDigit() || it == '_' })
    }

    @Test
    fun storeRoundTripsEncryptedValuesWithoutLeakingPlaintext() {
        val store = createStore()
        val accounts = sampleAccounts()
        val disciplines = sampleDisciplines()

        store.saveCurrentUserId(accounts[1].id)
        store.saveAccounts(accounts)
        store.saveDisciplines(accounts[1].id, disciplines)

        assertEquals(accounts[1].id, store.getCurrentUserId())
        assertEquals(accounts, store.getAccounts())
        assertEquals(disciplines, store.getDisciplines(accounts[1].id))
        assertNull(store.getDisciplines("missing-user"))

        val rawEntries = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE).all
        val joined = rawEntries.entries.joinToString("\n") { "${it.key}=${it.value}" }
        assertFalse(joined.contains("Иванов"))
        assertFalse(joined.contains("Физика"))
        assertFalse(joined.contains("А-01-26"))
        assertFalse(joined.contains("id:with:colons"))
    }

    @Test
    fun storeSelfHealsAndWipesCorruptedCiphertext() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val store = createStore()
        val userKey = BarsAccountStoreCodec.disciplinesPrefKey("u1")

        prefs.edit()
            .putString("current_user_id", "!!!not-base64!!!")
            .putString("accounts", Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP))
            .putString(userKey, Base64.encodeToString(ByteArray(40) { it.toByte() }, Base64.NO_WRAP))
            .commit()

        assertNull(store.getCurrentUserId())
        assertEquals(emptyList<Account>(), store.getAccounts())
        assertNull(store.getDisciplines("u1"))

        assertFalse(prefs.contains("current_user_id"))
        assertFalse(prefs.contains("accounts"))
        assertFalse(prefs.contains(userKey))
    }

    @Test
    fun storeRejectsCiphertextSwappedAcrossKeysViaAad() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val store = createStore()
        store.saveDisciplines("user-a", sampleDisciplines())

        val keyA = BarsAccountStoreCodec.disciplinesPrefKey("user-a")
        val keyB = BarsAccountStoreCodec.disciplinesPrefKey("user-b")
        val cipherA = prefs.getString(keyA, null)!!
        prefs.edit().putString(keyB, cipherA).commit()

        assertNull(store.getDisciplines("user-b"))
        assertFalse(prefs.contains(keyB))
        assertEquals(sampleDisciplines(), store.getDisciplines("user-a"))
    }

    @Test
    fun storeWipesEntriesWhenKeyIsMissing() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val writer = createStore()
        writer.saveCurrentUserId("u1")
        writer.saveAccounts(sampleAccounts())
        writer.saveDisciplines("u1", sampleDisciplines())

        val readerWithoutKey = createStore(keyProvider = { null })
        assertNull(readerWithoutKey.getCurrentUserId())
        assertEquals(emptyList<Account>(), readerWithoutKey.getAccounts())
        assertNull(readerWithoutKey.getDisciplines("u1"))
        assertTrue(prefs.all.isEmpty())
    }

    @Test
    fun clearAccountsRemovesAccountAndDisciplineEntriesAndKeepsUnrelatedKeys() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val store = createStore()
        store.saveCurrentUserId("u1")
        store.saveAccounts(sampleAccounts())
        store.saveDisciplines("u1", sampleDisciplines())
        store.saveDisciplines("u2", sampleDisciplines())
        prefs.edit().putString("unrelated_setting", "keep").commit()

        store.clearAccounts()

        assertNull(store.getCurrentUserId())
        assertEquals(emptyList<Account>(), store.getAccounts())
        assertNull(store.getDisciplines("u1"))
        assertNull(store.getDisciplines("u2"))
        assertEquals("keep", prefs.getString("unrelated_setting", null))
    }

    @Test
    fun clearAllWipesEntirePreferenceFile() {
        val prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val store = createStore()
        store.saveCurrentUserId("u1")
        store.saveAccounts(sampleAccounts())
        store.saveDisciplines("u1", sampleDisciplines())
        prefs.edit().putString("unrelated_setting", "drop").commit()

        store.clearAll()

        assertTrue(prefs.all.isEmpty())
        assertNull(store.getCurrentUserId())
        assertEquals(emptyList<Account>(), store.getAccounts())
        assertNull(store.getDisciplines("u1"))
    }
}
