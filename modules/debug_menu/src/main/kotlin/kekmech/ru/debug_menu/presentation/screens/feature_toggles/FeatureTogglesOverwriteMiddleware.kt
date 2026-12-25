package kekmech.ru.debug_menu.presentation.screens.feature_toggles

import android.content.Context
import kekmech.ru.lib_feature_toggles.RemoteConfigWrapper
import kekmech.ru.lib_feature_toggles.RemoteVariableValueHolder
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

internal class FeatureTogglesOverwriteMiddleware(
    private val remoteConfigWrapper: RemoteConfigWrapper,
    context: Context,
) : RemoteVariableValueHolder.Middleware {

    private val json = Json { ignoreUnknownKeys = true }
    private val mapSerializer = MapSerializer(String.serializer(), String.serializer())
    private val ioLock = Any()
    private val overwritten by lazy { restoreFromCache() }
    private val cacheFile = context.cacheDir.resolve("feature-toggles.json")

    override fun get(name: String): String =
        overwritten[name]
            ?: remoteConfigWrapper.getUntyped(name)

    fun overwrite(name: String, value: String?) {
        if (value == null) {
            overwritten.remove(name)
        } else {
            overwritten[name] = value
        }
        saveToCache()
    }

    fun isOverwritten(name: String): Boolean =
        overwritten.containsKey(name) &&
            remoteConfigWrapper.getAll().let {
                it.containsKey(name) && it[name] != overwritten[name]
            }

    fun reset() {
        overwritten.clear()
        saveToCache()
    }

    private fun saveToCache() {
        synchronized(ioLock) {
            runCatching {
                val payload = json.encodeToString(mapSerializer, overwritten.toMap())
                writeFileAtomically(cacheFile, payload.toByteArray(Charsets.UTF_8))
            }.onFailure { error ->
                Timber.e(error, "FeatureTogglesOverwriteMiddleware: Failed to persist overrides")
            }
        }
    }

    private fun restoreFromCache(): ConcurrentHashMap<String, String> =
        synchronized(ioLock) {
            if (!cacheFile.exists()) {
                return@synchronized ConcurrentHashMap()
            }
            runCatching {
                val payload = cacheFile.readText(Charsets.UTF_8)
                val decoded = json.decodeFromString(mapSerializer, payload)
                ConcurrentHashMap(decoded)
            }.getOrElse { error ->
                Timber.e(error, "FeatureTogglesOverwriteMiddleware: Corrupted overrides file, resetting")
                runCatching { cacheFile.delete() }
                ConcurrentHashMap()
            }
        }

    private fun writeFileAtomically(targetFile: File, bytes: ByteArray) {
        val parentDir = targetFile.parentFile
            ?: throw IOException("Cache file has no parent directory: ${targetFile.path}")
        if (!parentDir.exists() && !parentDir.mkdirs()) {
            throw IOException("Failed to create cache directory: ${parentDir.path}")
        }
        val tempFile = File.createTempFile("feature_toggles_", ".tmp", parentDir)
        var moved = false
        try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.fd.sync()
            }
            moveAtomically(tempFile, targetFile)
            moved = true
        } finally {
            if (!moved && tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun moveAtomically(sourceFile: File, targetFile: File) {
        if (sourceFile.renameTo(targetFile)) {
            return
        }
        val backupFile = File(targetFile.parentFile, "${targetFile.name}.bak")
        if (backupFile.exists()) {
            backupFile.delete()
        }
        val hadExisting = targetFile.exists()
        if (hadExisting && !targetFile.renameTo(backupFile)) {
            throw IOException("Failed to prepare atomic replacement for ${targetFile.name}")
        }
        if (sourceFile.renameTo(targetFile)) {
            if (hadExisting) {
                backupFile.delete()
            }
        } else {
            if (hadExisting) {
                backupFile.renameTo(targetFile)
            }
            throw IOException("Failed to replace cache file ${targetFile.name}")
        }
    }
}
