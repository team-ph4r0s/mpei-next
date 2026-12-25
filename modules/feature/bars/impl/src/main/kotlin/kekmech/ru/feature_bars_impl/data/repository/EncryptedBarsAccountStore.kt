package kekmech.ru.feature_bars_impl.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kekmech.ru.feature_bars_impl.domain.AssessedDiscipline
import kekmech.ru.feature_bars_impl.domain.ControlActivity
import kekmech.ru.feature_bars_impl.domain.FinalGrade
import kekmech.ru.feature_bars_impl.domain.FinalGradeType
import kekmech.ru.feature_bars_impl.presentation.screen.login.elm.Account
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.MessageDigest
import java.security.ProviderException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Pure Kotlin JSON codec for BARS account records and cached marks.
 * Kept free of Android framework types so unit tests run directly on the JVM.
 */
internal object BarsAccountStoreCodec {

    const val PREFIX_DISCIPLINES = "disciplines_"

    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val accountsSerializer = ListSerializer(AccountDto.serializer())
    private val disciplinesSerializer = ListSerializer(AssessedDisciplineDto.serializer())

    fun encodeAccounts(accounts: List<Account>): String =
        json.encodeToString(accountsSerializer, accounts.map { it.toDto() })

    fun decodeAccounts(payload: String?): List<Account>? {
        if (payload.isNullOrBlank()) return null
        return try {
            json.decodeFromString(accountsSerializer, payload).map { it.toDomain() }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun encodeDisciplines(disciplines: List<AssessedDiscipline>): String =
        json.encodeToString(disciplinesSerializer, disciplines.map { it.toDto() })

    fun decodeDisciplines(payload: String?): List<AssessedDiscipline>? {
        if (payload.isNullOrBlank()) return null
        return try {
            json.decodeFromString(disciplinesSerializer, payload)
                .map { it.toDomain() }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun disciplinesPrefKey(userId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(userId.toByteArray(Charsets.UTF_8))
        return PREFIX_DISCIPLINES + digest.toLowerHex()
    }

    private fun ByteArray.toLowerHex(): String {
        val result = CharArray(size * 2)
        for (i in indices) {
            val value = this[i].toInt() and 0xFF
            result[i * 2] = HEX_CHARS[value ushr 4]
            result[i * 2 + 1] = HEX_CHARS[value and 0x0F]
        }
        return String(result)
    }

    @Serializable
    private data class AccountDto(
        val id: String,
        val name: String,
        val group: String,
        val status: String,
    )

    @Serializable
    private data class AssessedDisciplineDto(
        val name: String,
        val person: String,
        val assessmentType: String,
        val controlActivities: List<ControlActivityDto> = emptyList(),
        val finalGrades: List<FinalGradeDto> = emptyList(),
    )

    @Serializable
    private data class ControlActivityDto(
        val name: String,
        val weight: String,
        val deadline: String,
        val finalMark: Float,
        val rawMark: String = "",
    )

    @Serializable
    private data class FinalGradeDto(
        val name: String,
        val finalMark: Float,
        val type: FinalGradeTypeDto,
    )

    @Serializable
    private enum class FinalGradeTypeDto {
        CURRENT_SCORE,
        CONTROL_WEEK,
        INTERMEDIATE_MARK,
        FINAL_MARK,
    }

    private fun Account.toDto() = AccountDto(
        id = id,
        name = name,
        group = group,
        status = status,
    )

    private fun AccountDto.toDomain() = Account(
        id = id,
        name = name,
        group = group,
        status = status,
    )

    private fun AssessedDiscipline.toDto() = AssessedDisciplineDto(
        name = name,
        person = person,
        assessmentType = assessmentType,
        controlActivities = controlActivities.map { it.toDto() },
        finalGrades = finalGrades.map { it.toDto() },
    )

    private fun AssessedDisciplineDto.toDomain() = AssessedDiscipline(
        name = name,
        person = person,
        assessmentType = assessmentType,
        controlActivities = controlActivities.map { it.toDomain() },
        finalGrades = finalGrades.map { it.toDomain() },
    )

    private fun ControlActivity.toDto() = ControlActivityDto(
        name = name,
        weight = weight,
        deadline = deadline,
        finalMark = finalMark,
        rawMark = rawMark,
    )

    private fun ControlActivityDto.toDomain() = ControlActivity(
        name = name,
        weight = weight,
        deadline = deadline,
        finalMark = finalMark,
        rawMark = rawMark,
    )

    private fun FinalGrade.toDto() = FinalGradeDto(
        name = name,
        finalMark = finalMark,
        type = type.toDto(),
    )

    private fun FinalGradeDto.toDomain() = FinalGrade(
        name = name,
        finalMark = finalMark,
        type = type.toDomain(),
    )

    private fun FinalGradeType.toDto() = when (this) {
        FinalGradeType.CURRENT_SCORE -> FinalGradeTypeDto.CURRENT_SCORE
        FinalGradeType.CONTROL_WEEK -> FinalGradeTypeDto.CONTROL_WEEK
        FinalGradeType.INTERMEDIATE_MARK -> FinalGradeTypeDto.INTERMEDIATE_MARK
        FinalGradeType.FINAL_MARK -> FinalGradeTypeDto.FINAL_MARK
    }

    private fun FinalGradeTypeDto.toDomain() = when (this) {
        FinalGradeTypeDto.CURRENT_SCORE -> FinalGradeType.CURRENT_SCORE
        FinalGradeTypeDto.CONTROL_WEEK -> FinalGradeType.CONTROL_WEEK
        FinalGradeTypeDto.INTERMEDIATE_MARK -> FinalGradeType.INTERMEDIATE_MARK
        FinalGradeTypeDto.FINAL_MARK -> FinalGradeType.FINAL_MARK
    }
}

/**
 * Stores BARS account metadata and cached disciplines in a private [SharedPreferences] file encrypted with
 * an AES-256-GCM key held in the Android Keystore. Each entry binds its preference key as GCM AAD so
 * ciphertext cannot be swapped across entries or users. Corrupted or unreadable entries are wiped
 * synchronously on read.
 *
 * All operations hold [storeLock] and persist via [SharedPreferences.Editor.commit] so logout and session
 * expiration wipe data synchronously without resurrection races.
 */
internal class EncryptedBarsAccountStore internal constructor(
    private val preferences: SharedPreferences,
    private val existingKeyProvider: () -> SecretKey?,
    private val getOrCreateKeyProvider: () -> SecretKey,
) {

    constructor(context: Context) : this(
        preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE),
        existingKeyProvider = { loadKeyStore().getKey(KEY_ALIAS, null) as? SecretKey },
        getOrCreateKeyProvider = { getOrCreateAndroidKey() },
    )

    private val storeLock = Any()

    fun saveCurrentUserId(id: String) {
        synchronized(storeLock) {
            encryptAndSaveLocked(KEY_CURRENT_USER_ID, id)
        }
    }

    fun getCurrentUserId(): String? = synchronized(storeLock) {
        loadAndDecryptLocked(KEY_CURRENT_USER_ID)
    }

    fun saveAccounts(accounts: List<Account>) {
        synchronized(storeLock) {
            val encoded = try {
                BarsAccountStoreCodec.encodeAccounts(accounts)
            } catch (e: SerializationException) {
                Timber.w(e, "Serialization error while saving BARS accounts; clearing entry")
                removeKeyLocked(KEY_ACCOUNTS)
                return@synchronized
            } catch (e: IllegalArgumentException) {
                Timber.w(e, "Invalid BARS accounts payload; clearing entry")
                removeKeyLocked(KEY_ACCOUNTS)
                return@synchronized
            }
            encryptAndSaveLocked(KEY_ACCOUNTS, encoded)
        }
    }

    fun getAccounts(): List<Account> = synchronized(storeLock) {
        val raw = loadAndDecryptLocked(KEY_ACCOUNTS) ?: return@synchronized emptyList()
        BarsAccountStoreCodec.decodeAccounts(raw) ?: run {
            Timber.w("Unrecognized BARS accounts format; clearing entry")
            removeKeyLocked(KEY_ACCOUNTS)
            emptyList()
        }
    }

    fun saveDisciplines(userId: String, list: List<AssessedDiscipline>) {
        synchronized(storeLock) {
            val key = BarsAccountStoreCodec.disciplinesPrefKey(userId)
            val encoded = try {
                BarsAccountStoreCodec.encodeDisciplines(list)
            } catch (e: SerializationException) {
                Timber.w(e, "Serialization error while saving BARS disciplines; clearing entry")
                removeKeyLocked(key)
                return@synchronized
            } catch (e: IllegalArgumentException) {
                Timber.w(e, "Invalid BARS disciplines payload; clearing entry")
                removeKeyLocked(key)
                return@synchronized
            }
            encryptAndSaveLocked(key, encoded)
        }
    }

    fun getDisciplines(userId: String): List<AssessedDiscipline>? = synchronized(storeLock) {
        val key = BarsAccountStoreCodec.disciplinesPrefKey(userId)
        val raw = loadAndDecryptLocked(key) ?: return@synchronized null
        BarsAccountStoreCodec.decodeDisciplines(raw) ?: run {
            Timber.w("Unrecognized BARS disciplines format; clearing entry")
            removeKeyLocked(key)
            null
        }
    }

    fun clearAccounts() {
        synchronized(storeLock) {
            val editor = preferences.edit()
            editor.remove(KEY_CURRENT_USER_ID)
            editor.remove(KEY_ACCOUNTS)
            preferences.all.keys
                .filter { it.startsWith(BarsAccountStoreCodec.PREFIX_DISCIPLINES) }
                .forEach(editor::remove)
            editor.commit()
        }
    }

    fun clearAll() {
        synchronized(storeLock) {
            preferences.edit().clear().commit()
        }
    }

    private fun encryptAndSaveLocked(key: String, plaintext: String) {
        val saved = try {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, getOrCreateKeyProvider())
                updateAAD(key.toByteArray(Charsets.UTF_8))
            }
            val iv = cipher.iv
            check(iv.size == IV_BYTES) { "Unexpected GCM IV length: ${iv.size}" }
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val value = Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
            preferences.edit().putString(key, value).commit()
        } catch (e: KeyStoreException) {
            Timber.w(e, "Android Keystore error while saving BARS account entry; clearing entry")
            false
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Crypto error while saving BARS account entry; clearing entry")
            false
        } catch (e: ProviderException) {
            Timber.w(e, "Keystore provider error while saving BARS account entry; clearing entry")
            false
        } catch (e: IOException) {
            Timber.w(e, "I/O error while saving BARS account entry; clearing entry")
            false
        } catch (e: IllegalArgumentException) {
            Timber.w(e, "Invalid payload while saving BARS account entry; clearing entry")
            false
        } catch (e: IllegalStateException) {
            Timber.w(e, "Invalid cipher state while saving BARS account entry; clearing entry")
            false
        }
        if (!saved) removeKeyLocked(key)
    }

    private fun loadAndDecryptLocked(key: String): String? {
        val value = preferences.getString(key, null) ?: return null
        return try {
            val bytes = Base64.decode(value, Base64.NO_WRAP)
            if (bytes.size < MIN_CIPHERTEXT_BYTES) {
                Timber.w("Corrupted BARS account ciphertext (too short); clearing entry")
                removeKeyLocked(key)
                return null
            }
            val secretKey = existingKeyProvider() ?: run {
                Timber.w("BARS account Keystore key missing; clearing entry")
                removeKeyLocked(key)
                return null
            }
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
                updateAAD(key.toByteArray(Charsets.UTF_8))
            }
            String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
        } catch (e: AEADBadTagException) {
            Timber.w(e, "BARS account authentication tag mismatch; clearing entry")
            removeKeyLocked(key)
            null
        } catch (e: KeyStoreException) {
            Timber.w(e, "Android Keystore error while loading BARS account entry; clearing entry")
            removeKeyLocked(key)
            null
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Crypto error while loading BARS account entry; clearing entry")
            removeKeyLocked(key)
            null
        } catch (e: ProviderException) {
            Timber.w(e, "Keystore provider error while loading BARS account entry; clearing entry")
            removeKeyLocked(key)
            null
        } catch (e: IllegalArgumentException) {
            Timber.w(e, "Corrupted BARS account encoding; clearing entry")
            removeKeyLocked(key)
            null
        } catch (e: IOException) {
            Timber.w(e, "I/O error while accessing Android Keystore for BARS account store")
            null
        }
    }

    private fun removeKeyLocked(key: String) {
        preferences.edit().remove(key).commit()
    }

    private companion object {
        const val PREFERENCES = "bars_account_store_v1"
        const val KEY_CURRENT_USER_ID = "current_user_id"
        const val KEY_ACCOUNTS = "accounts"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mpeix_bars_accounts"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val TAG_BITS = 128
        const val IV_BYTES = 12
        const val MIN_CIPHERTEXT_BYTES = IV_BYTES + TAG_BITS / Byte.SIZE_BITS

        fun loadKeyStore(): KeyStore =
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

        fun getOrCreateAndroidKey(): SecretKey {
            val keyStore = loadKeyStore()
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
            return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                .apply {
                    init(
                        KeyGenParameterSpec.Builder(
                            KEY_ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                            .setKeySize(KEY_BITS)
                            .build(),
                    )
                }
                .generateKey()
        }
    }
}
