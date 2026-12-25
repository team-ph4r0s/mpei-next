package kekmech.ru.feature_bars_impl.data.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kekmech.ru.lib_bars_client.BarsSessionCodec
import kekmech.ru.lib_bars_client.BarsSessionStore
import kekmech.ru.lib_bars_client.BarsStoredSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.ProviderException
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the BARS session (the cookies are bearer secrets) in a private file of the app, encrypted with a key that never
 * leaves the Android Keystore. A session that cannot be read (the key is gone, the data is damaged) is wiped and
 * treated as signed out so the student gets a clean login screen.
 */
internal class KeystoreBarsSessionStore(context: Context) : BarsSessionStore {

    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val storeLock = Any()
    private val clearGeneration = AtomicLong(0L)

    override suspend fun load(): BarsStoredSession? = withContext(Dispatchers.IO) {
        synchronized(storeLock) { loadLocked() }
    }

    override suspend fun save(session: BarsStoredSession) {
        val generation = clearGeneration.get()
        withContext(Dispatchers.IO) {
            synchronized(storeLock) {
                // Skip writes that started before a concurrent clear()/clearNow() so logout cannot be resurrected.
                if (clearGeneration.get() != generation) return@synchronized
                saveLocked(session)
            }
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        clearNow()
    }

    /**
     * Synchronously removes the persisted session for callers that cannot suspend (for example, logout from UI).
     * Acquires the same lock as [load] and [save] and advances [clearGeneration] so an in-flight save cannot restore
     * the cleared session; the session is gone when this returns.
     */
    fun clearNow() {
        synchronized(storeLock) {
            clearGeneration.incrementAndGet()
            clearLocked()
        }
    }

    private fun saveLocked(session: BarsStoredSession) {
        val saved = try {
            val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
            val iv = cipher.iv
            check(iv.size == IV_BYTES) { "Unexpected GCM IV length: ${iv.size}" }
            val encrypted = cipher.doFinal(BarsSessionCodec.encode(session).toByteArray(Charsets.UTF_8))
            val value = Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
            preferences.edit().putString(KEY_SESSION, value).commit()
        } catch (e: KeyStoreException) {
            Timber.w(e, "Android Keystore error while saving BARS session; clearing stored entry")
            false
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Crypto error while saving BARS session; clearing stored entry")
            false
        } catch (e: ProviderException) {
            Timber.w(e, "Keystore provider error while saving BARS session; clearing stored entry")
            false
        } catch (e: IOException) {
            Timber.w(e, "I/O error while saving BARS session; clearing stored entry")
            false
        } catch (e: IllegalArgumentException) {
            Timber.w(e, "Invalid session payload while saving BARS session; clearing stored entry")
            false
        } catch (e: IllegalStateException) {
            Timber.w(e, "Invalid cipher state while saving BARS session; clearing stored entry")
            false
        }
        if (!saved) clearLocked()
    }

    private fun loadLocked(): BarsStoredSession? {
        val value = preferences.getString(KEY_SESSION, null) ?: return null
        return try {
            val bytes = Base64.decode(value, Base64.NO_WRAP)
            if (bytes.size < MIN_CIPHERTEXT_BYTES) {
                Timber.w("Corrupted BARS session ciphertext (too short); clearing stored entry")
                clearLocked()
                return null
            }
            val secretKey = existingKey() ?: run {
                Timber.w("BARS session Keystore key missing; clearing stored entry")
                clearLocked()
                return null
            }
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
            }
            val text = String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
            BarsSessionCodec.decode(text) ?: run {
                Timber.w("Unrecognized BARS session format; clearing stored entry")
                clearLocked()
                null
            }
        } catch (e: AEADBadTagException) {
            Timber.w(e, "BARS session authentication tag mismatch; clearing stored entry")
            clearLocked()
            null
        } catch (e: KeyStoreException) {
            Timber.w(e, "Android Keystore error while loading BARS session; clearing stored entry")
            clearLocked()
            null
        } catch (e: GeneralSecurityException) {
            Timber.w(e, "Crypto error while loading BARS session; clearing stored entry")
            clearLocked()
            null
        } catch (e: ProviderException) {
            Timber.w(e, "Keystore provider error while loading BARS session; clearing stored entry")
            clearLocked()
            null
        } catch (e: IllegalArgumentException) {
            Timber.w(e, "Corrupted BARS session encoding; clearing stored entry")
            clearLocked()
            null
        } catch (e: IOException) {
            Timber.w(e, "I/O error while accessing Android Keystore for BARS session")
            null
        }
    }

    private fun clearLocked() {
        preferences.edit().remove(KEY_SESSION).commit()
    }

    private fun existingKey(): SecretKey? = synchronized(storeLock) {
        loadKeyStore().getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun key(): SecretKey = synchronized(storeLock) {
        val keyStore = loadKeyStore()
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@synchronized it }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply {
                init(
                    KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(KEY_BITS)
                        .build(),
                )
            }
            .generateKey()
    }

    private fun loadKeyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private companion object {
        const val PREFERENCES = "bars_session_v2"
        const val KEY_SESSION = "session"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mpeix_bars_session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val TAG_BITS = 128
        const val IV_BYTES = 12
        const val MIN_CIPHERTEXT_BYTES = IV_BYTES + TAG_BITS / Byte.SIZE_BITS
    }
}
