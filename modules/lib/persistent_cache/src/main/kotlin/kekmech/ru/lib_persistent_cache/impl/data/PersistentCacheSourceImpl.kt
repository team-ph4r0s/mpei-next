package kekmech.ru.lib_persistent_cache.impl.data

import kekmech.ru.lib_persistent_cache.api.PersistentCacheKey
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal class PersistentCacheSourceImpl(
    private val cacheDir: PersistentCacheDir,
) : PersistentCacheSource {

    override fun inputStream(key: PersistentCacheKey): InputStream =
        File(cacheDir.dir, key.filename())
            .inputStream()
            .buffered()

    override fun outputStream(key: PersistentCacheKey): OutputStream =
        File(cacheDir.dir, key.filename())
            .outputStream()
            .buffered()

    override fun writeAtomically(key: PersistentCacheKey, writer: (OutputStream) -> Unit) {
        val dir = cacheDir.dir
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Failed to create cache directory: ${dir.absolutePath}")
        }
        val targetFile = File(dir, key.filename())
        val tempPrefix = "cache_${key.filename().take(TEMP_PREFIX_MAX_LENGTH)}_"
        val tempFile = File.createTempFile(tempPrefix, ".tmp", dir)
        var moved = false
        try {
            FileOutputStream(tempFile).use { fos ->
                val buffered = BufferedOutputStream(fos)
                val nonClosing = object : FilterOutputStream(buffered) {
                    override fun close() {
                        flush()
                    }
                }
                writer(nonClosing)
                buffered.flush()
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

    override fun delete(key: PersistentCacheKey) {
        File(cacheDir.dir, key.filename()).delete()
    }

    private fun moveAtomically(sourceFile: File, targetFile: File) {
        if (sourceFile.renameTo(targetFile)) {
            return
        }
        // On platforms where renameTo refuses to overwrite an existing file (e.g. Windows),
        // swap via a backup file so failures keep the previous cache entry intact.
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

    private companion object {
        const val TEMP_PREFIX_MAX_LENGTH = 24
    }
}
