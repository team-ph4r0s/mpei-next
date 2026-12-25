package kekmech.ru.lib_persistent_cache.impl

import kekmech.ru.lib_coroutines.CoroutineDispatchers
import kekmech.ru.lib_persistent_cache.api.PersistentCache
import kekmech.ru.lib_persistent_cache.api.PersistentCacheKey
import kekmech.ru.lib_persistent_cache.impl.data.PersistentCacheSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.InvalidObjectException
import java.io.ObjectOutputStream
import java.io.Serializable

internal class PersistentCacheImpl(
    private val dispatchers: CoroutineDispatchers,
    private val source: PersistentCacheSource,
) : PersistentCache {

    private val globalSharedFlow = MutableSharedFlow<PersistentCache.Entry<*>>(
        replay = 0,
        extraBufferCapacity = UPDATE_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val globalMutex = Mutex()

    override suspend fun <T : Serializable> save(
        key: PersistentCacheKey,
        value: T,
    ): Result<Unit> =
        withContext(dispatchers.io()) {
            try {
                globalMutex.withLock {
                    source.writeAtomically(key) { output ->
                        ObjectOutputStream(output).use { it.writeObject(value) }
                    }
                }
                globalSharedFlow.emit(EntryImpl(key, value))
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun <T : Serializable> restore(key: PersistentCacheKey): Result<T> =
        withContext(dispatchers.io()) {
            globalMutex.withLock {
                try {
                    val value = source.inputStream(key).use { input ->
                        SafeObjectInputStream(input).use { ois ->
                            ois.readObject()
                        }
                    } ?: throw InvalidObjectException("Cached object for ${key.name} is null")
                    if (!key.valueClass.isInstance(value)) {
                        throw ClassCastException(
                            "Cached object ${value.javaClass.name} does not match expected ${key.valueClass.name}"
                        )
                    }
                    @Suppress("UNCHECKED_CAST")
                    Result.success(value as T)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FileNotFoundException) {
                    Result.failure(e)
                } catch (e: Exception) {
                    // Self-heal corrupted, mismatched, or disallowed cache entries under the same lock
                    runCatching { source.delete(key) }
                    Result.failure(e)
                }
            }
        }

    override suspend fun invalidate(key: PersistentCacheKey): Result<Unit> =
        withContext(dispatchers.io()) {
            try {
                globalMutex.withLock {
                    source.delete(key)
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Serializable> observe(
        key: PersistentCacheKey,
    ): Flow<PersistentCache.Entry<T>> =
        globalSharedFlow
            .onSubscription {
                restore<T>(key).onSuccess { value ->
                    emit(EntryImpl(key, value))
                }
            }
            .filter { it.key == key }
            .map { it as PersistentCache.Entry<T> }
            .flowOn(dispatchers.io())

    class EntryImpl<T : Serializable>(
        override val key: PersistentCacheKey,
        override val value: T,
    ) : PersistentCache.Entry<T>

    private companion object {
        const val UPDATE_BUFFER_CAPACITY = 64
    }
}
