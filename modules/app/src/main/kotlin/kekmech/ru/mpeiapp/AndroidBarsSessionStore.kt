package kekmech.ru.mpeiapp

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kekmech.ru.lib_bars_client.BarsSessionCodec
import kekmech.ru.lib_bars_client.BarsSessionStore
import kekmech.ru.lib_bars_client.BarsStoredSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android [BarsSessionStore] that encrypts serialized BARS session cookies
 * with an AES-256-GCM key stored in `AndroidKeyStore`.
 *
 * The encrypted payload (`IV || ciphertext`) is persisted as Base64 inside private
 * [SharedPreferences]. Cookies, session IDs, and plaintext are never logged.
 */
public class AndroidBarsSessionStore(context: Context) : BarsSessionStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    override suspend fun load(): BarsStoredSession? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val encoded = prefs.getString(KEY_PAYLOAD, null) ?: return@synchronized null
            val plaintext = decryptOrClear(encoded) ?: return@synchronized null
            val session = BarsSessionCodec.decode(plaintext)
            if (session == null) {
                clearLocked()
            }
            session
        }
    }

    override suspend fun save(session: BarsStoredSession) {
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val encoded = encrypt(BarsSessionCodec.encode(session))
                prefs.edit().putString(KEY_PAYLOAD, encoded).commit()
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                clearLocked()
            }
        }
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        require(iv.size == GCM_IV_LENGTH_BYTES) { "Unexpected GCM IV length" }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        iv.copyInto(combined, destinationOffset = 0)
        ciphertext.copyInto(combined, destinationOffset = iv.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptOrClear(encoded: String): String? = try {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= GCM_IV_LENGTH_BYTES) {
            clearLocked()
            null
        } else {
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val key = getExistingKey() ?: run {
                clearLocked()
                return null
            }
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        }
    } catch (_: GeneralSecurityException) {
        clearLocked()
        null
    } catch (_: IllegalArgumentException) {
        clearLocked()
        null
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_SIZE_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun getExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun clearLocked() {
        prefs.edit().clear().commit()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mpei_hub_bars_session_v1"
        const val PREFS_NAME = "mpei_bars_session_enc"
        const val KEY_PAYLOAD = "payload"
        const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        const val AES_KEY_SIZE_BITS = 256
        const val GCM_IV_LENGTH_BYTES = 12
        const val GCM_TAG_LENGTH_BITS = 128
    }
}
