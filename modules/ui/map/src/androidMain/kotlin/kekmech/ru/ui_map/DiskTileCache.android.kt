package kekmech.ru.ui_map

import java.io.File
import java.io.IOException

@Volatile
private var androidTileCacheDir: File? = null

/**
 * Configures the root directory used by [createDiskTileCache] on Android.
 * Tiles are stored under `<cacheDir>/mpei_tiles`.
 */
public fun initAndroidTileCache(cacheDir: File) {
    androidTileCacheDir = File(cacheDir, TILE_CACHE_DIR_NAME)
}

/** Creates an Android filesystem-backed [DiskTileCache] bounded by [maxBytes]. */
public actual fun createDiskTileCache(maxBytes: Long): DiskTileCache =
    AndroidDiskTileCache(baseDir = resolveAndroidCacheDir(), maxBytes = maxBytes)

private fun resolveAndroidCacheDir(): File {
    androidTileCacheDir?.let { return it }
    val tmpDir = System.getProperty("java.io.tmpdir").orEmpty().ifBlank { "." }
    return File(tmpDir, TILE_CACHE_DIR_NAME)
}

private class AndroidDiskTileCache(
    private val baseDir: File,
    private val maxBytes: Long,
) : DiskTileCache {

    private val lock = Any()
    private val index = TileCacheIndex(maxBytes = maxBytes)
    private var writeSeq: Long = 0L

    init {
        synchronized(lock) {
            loadAndPruneIndexLocked()
        }
    }

    override fun get(key: String): ByteArray? {
        val fileName = tileCacheFileName(key) ?: return null
        synchronized(lock) {
            if (!index.contains(fileName)) return null
            val file = resolveFile(fileName) ?: return null
            if (!file.isFile) {
                index.remove(fileName)
                persistIndexLocked()
                return null
            }
            val bytes = readFileOrNull(file)
            if (bytes == null) {
                index.remove(fileName)
                persistIndexLocked()
                return null
            }
            index.recordHit(fileName)
            persistIndexLocked()
            return bytes
        }
    }

    override fun put(key: String, bytes: ByteArray) {
        val fileName = tileCacheFileName(key) ?: return
        synchronized(lock) {
            val sizeBytes = bytes.size.toLong()
            if (sizeBytes > maxBytes) {
                val removed = index.remove(fileName)
                deleteFileQuietly(fileName)
                if (removed != null) {
                    persistIndexLocked()
                }
                return
            }
            if (!ensureCacheDir()) return
            val target = resolveFile(fileName) ?: return
            if (!writeFileAtomically(target, bytes)) return
            val evicted = index.recordPut(fileName, sizeBytes)
            for (evictedFileName in evicted) {
                if (evictedFileName != fileName) {
                    deleteFileQuietly(evictedFileName)
                }
            }
            persistIndexLocked()
        }
    }

    override fun contains(key: String): Boolean {
        val fileName = tileCacheFileName(key) ?: return false
        synchronized(lock) {
            if (!index.contains(fileName)) return false
            val file = resolveFile(fileName) ?: return false
            return file.isFile
        }
    }

    override fun sizeBytes(): Long = synchronized(lock) {
        index.totalBytes()
    }

    override fun clear() {
        synchronized(lock) {
            val canonicalRoot = canonicalRootOrNull()
            val children = canonicalRoot?.listFiles()
            if (children != null) {
                for (child in children) {
                    val childCanonical = try {
                        child.canonicalFile
                    } catch (_: IOException) {
                        continue
                    }
                    if (child.isFile && childCanonical.parentFile == canonicalRoot) {
                        child.delete()
                    }
                }
            } else {
                for (fileName in index.keys()) {
                    deleteFileQuietly(fileName)
                }
                deleteFileQuietly(TILE_INDEX_FILE_NAME)
            }
            index.clear()
        }
    }

    private fun loadAndPruneIndexLocked() {
        val indexFile = resolveFile(TILE_INDEX_FILE_NAME) ?: return
        if (!indexFile.isFile) return
        val raw = readFileOrNull(indexFile)?.decodeToString() ?: return
        index.loadFrom(raw)
        var pruned = false
        for (fileName in index.keys()) {
            val file = resolveFile(fileName)
            if (file == null || !file.isFile) {
                index.remove(fileName)
                pruned = true
            }
        }
        if (pruned) {
            persistIndexLocked()
        }
    }

    private fun persistIndexLocked() {
        if (!ensureCacheDir()) return
        val indexFile = resolveFile(TILE_INDEX_FILE_NAME) ?: return
        val bytes = index.serialize().encodeToByteArray()
        writeFileAtomically(indexFile, bytes)
    }

    private fun ensureCacheDir(): Boolean = baseDir.exists() || baseDir.mkdirs()

    private fun canonicalRootOrNull(): File? = try {
        baseDir.canonicalFile
    } catch (_: IOException) {
        null
    }

    private fun resolveFile(fileName: String): File? {
        val canonicalRoot = canonicalRootOrNull() ?: return null
        val candidate = try {
            File(canonicalRoot, fileName).canonicalFile
        } catch (_: IOException) {
            return null
        }
        if (candidate.parentFile != canonicalRoot) return null
        return candidate
    }

    private fun readFileOrNull(file: File): ByteArray? = try {
        file.readBytes()
    } catch (_: IOException) {
        null
    }

    private fun writeFileAtomically(target: File, bytes: ByteArray): Boolean {
        val parent = target.parentFile ?: return false
        val tempFile = File(parent, "${target.name}.${writeSeq++}.tmp")
        return try {
            tempFile.writeBytes(bytes)
            if (tempFile.renameTo(target)) {
                true
            } else {
                if (target.exists()) {
                    target.delete()
                }
                val renamed = tempFile.renameTo(target)
                if (!renamed) {
                    tempFile.delete()
                }
                renamed
            }
        } catch (_: IOException) {
            tempFile.delete()
            false
        }
    }

    private fun deleteFileQuietly(fileName: String) {
        val file = resolveFile(fileName) ?: return
        if (file.isFile) {
            file.delete()
        }
    }
}
