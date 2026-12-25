@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package kekmech.ru.ui_map

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSLock
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.stringByStandardizingPath
import platform.Foundation.writeToFile
import platform.posix.memcpy

/** Creates an iOS filesystem-backed [DiskTileCache] bounded by [maxBytes]. */
public actual fun createDiskTileCache(maxBytes: Long): DiskTileCache {
    val cacheDir = resolveIosCacheDir() ?: return NoOpDiskTileCache()
    return IosDiskTileCache(baseDir = cacheDir, maxBytes = maxBytes)
}

private fun resolveIosCacheDir(): String? {
    val paths = NSSearchPathForDirectoriesInDomains(
        directory = NSCachesDirectory,
        domainMask = NSUserDomainMask,
        expandTilde = true,
    )
    val cachesDir = (paths.firstOrNull() as? String)?.trimEnd('/') ?: return null
    if (cachesDir.isBlank()) return null
    return "$cachesDir/$TILE_CACHE_DIR_NAME"
}

private class IosDiskTileCache(
    baseDir: String,
    private val maxBytes: Long,
) : DiskTileCache {

    private val fileManager: NSFileManager = NSFileManager.defaultManager
    private val standardizedRoot: String = standardizePath(baseDir)
    private val lock = NSLock()
    private val index = TileCacheIndex(maxBytes = maxBytes)

    init {
        lock.withLock {
            loadAndPruneIndexLocked()
        }
    }

    override fun get(key: String): ByteArray? {
        val fileName = tileCacheFileName(key) ?: return null
        return lock.withLock {
            if (!index.contains(fileName)) return@withLock null
            val path = resolvePath(fileName) ?: return@withLock null
            if (!fileManager.fileExistsAtPath(path)) {
                index.remove(fileName)
                persistIndexLocked()
                return@withLock null
            }
            val bytes = NSData.dataWithContentsOfFile(path)?.toByteArray()
            if (bytes == null) {
                index.remove(fileName)
                persistIndexLocked()
                return@withLock null
            }
            index.recordHit(fileName)
            persistIndexLocked()
            bytes
        }
    }

    override fun put(key: String, bytes: ByteArray) {
        val fileName = tileCacheFileName(key) ?: return
        lock.withLock {
            val sizeBytes = bytes.size.toLong()
            if (sizeBytes > maxBytes) {
                val removed = index.remove(fileName)
                deleteFileQuietly(fileName)
                if (removed != null) {
                    persistIndexLocked()
                }
                return@withLock
            }
            if (!ensureCacheDir()) return@withLock
            val targetPath = resolvePath(fileName) ?: return@withLock
            if (!bytes.toNSData().writeToFile(path = targetPath, atomically = true)) return@withLock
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
        return lock.withLock {
            if (!index.contains(fileName)) return@withLock false
            val path = resolvePath(fileName) ?: return@withLock false
            fileManager.fileExistsAtPath(path)
        }
    }

    override fun sizeBytes(): Long = lock.withLock {
        index.totalBytes()
    }

    override fun clear() {
        lock.withLock {
            val entries = fileManager.contentsOfDirectoryAtPath(standardizedRoot, error = null)
            if (entries != null) {
                for (entry in entries) {
                    val name = entry as? String ?: continue
                    val childPath = resolvePath(name) ?: continue
                    fileManager.removeItemAtPath(childPath, error = null)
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
        val indexPath = resolvePath(TILE_INDEX_FILE_NAME) ?: return
        if (!fileManager.fileExistsAtPath(indexPath)) return
        val raw = NSData.dataWithContentsOfFile(indexPath)?.toByteArray()?.decodeToString() ?: return
        index.loadFrom(raw)
        var pruned = false
        for (fileName in index.keys()) {
            val path = resolvePath(fileName)
            if (path == null || !fileManager.fileExistsAtPath(path)) {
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
        val indexPath = resolvePath(TILE_INDEX_FILE_NAME) ?: return
        val data = index.serialize().encodeToByteArray().toNSData()
        data.writeToFile(path = indexPath, atomically = true)
    }

    private fun ensureCacheDir(): Boolean =
        fileManager.fileExistsAtPath(standardizedRoot) ||
            fileManager.createDirectoryAtPath(
                standardizedRoot,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            )

    private fun resolvePath(fileName: String): String? {
        val candidate = standardizePath("$standardizedRoot/$fileName")
        val expectedPrefix = "$standardizedRoot/"
        if (!candidate.startsWith(expectedPrefix)) return null
        val remainder = candidate.removePrefix(expectedPrefix)
        if (remainder.isEmpty() || '/' in remainder) return null
        return candidate
    }

    private fun deleteFileQuietly(fileName: String) {
        val path = resolvePath(fileName) ?: return
        if (fileManager.fileExistsAtPath(path)) {
            fileManager.removeItemAtPath(path, error = null)
        }
    }
}

private fun standardizePath(path: String): String =
    NSString.create(string = path).stringByStandardizingPath.trimEnd('/')

private inline fun <T> NSLock.withLock(block: () -> T): T {
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}

private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) {
        NSData()
    } else {
        usePinned { pinned ->
            NSData.create(
                bytes = pinned.addressOf(0),
                length = size.toULong(),
            )
        }
    }

private fun NSData.toByteArray(): ByteArray? {
    val rawLength = length
    if (rawLength > Int.MAX_VALUE.toULong()) return null
    val size = rawLength.toInt()
    if (size == 0) return ByteArray(0)
    val source = bytes ?: return null
    val result = ByteArray(size)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), source, rawLength)
    }
    return result
}
