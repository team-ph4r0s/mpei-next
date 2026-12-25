package kekmech.ru.lib_persistent_cache.impl.data

import kekmech.ru.lib_persistent_cache.api.PersistentCacheKey
import java.io.InputStream
import java.io.OutputStream

internal interface PersistentCacheSource {

    fun inputStream(key: PersistentCacheKey): InputStream

    fun outputStream(key: PersistentCacheKey): OutputStream

    fun writeAtomically(key: PersistentCacheKey, writer: (OutputStream) -> Unit) {
        outputStream(key).use(writer)
    }

    fun delete(key: PersistentCacheKey)
}
