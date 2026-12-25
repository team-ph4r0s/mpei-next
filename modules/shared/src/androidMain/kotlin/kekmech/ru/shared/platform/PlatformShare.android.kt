package kekmech.ru.shared.platform

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

private const val SHARED_CACHE_DIR = "shared"
private const val FILE_PROVIDER_AUTHORITY_SUFFIX = ".fileprovider"
private const val DEFAULT_FILE_NAME = "export.ics"
private const val DEFAULT_MIME_TYPE = "text/plain"
private const val MIN_PRINTABLE_CHAR_CODE = 0x20
private const val DEL_CHAR_CODE = 0x7F

@Volatile
private var appContext: Context? = null

/**
 * Initializes the application context used by [shareTextFile] on Android.
 * Stores [Context.getApplicationContext] to avoid leaking an Activity reference.
 */
public fun initAndroidShare(context: Context) {
    appContext = context.applicationContext
}

/**
 * Android implementation using [FileProvider] and an [Intent.ACTION_SEND] chooser
 * over a UTF-8 file written to `cacheDir/shared/`.
 */
public actual fun shareTextFile(fileName: String, mimeType: String, content: String): Boolean {
    val ctx = appContext ?: return false
    return try {
        val file = writeSharedCacheFile(ctx, fileName, content) ?: return false
        val authority = "${ctx.packageName}$FILE_PROVIDER_AUTHORITY_SUFFIX"
        val uri = FileProvider.getUriForFile(ctx, authority, file)
        val safeMimeType = mimeType.ifBlank { DEFAULT_MIME_TYPE }
        val clipData = ClipData.newRawUri(file.name, uri)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = safeMimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            this.clipData = clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, null).apply {
            this.clipData = clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }
}

private fun writeSharedCacheFile(context: Context, fileName: String, content: String): File? {
    val sharedDir = File(context.cacheDir, SHARED_CACHE_DIR)
    if (!sharedDir.exists() && !sharedDir.mkdirs()) return null
    val safeName = sanitizeFileName(fileName)
    val file = File(sharedDir, safeName)
    if (file.canonicalFile.parentFile != sharedDir.canonicalFile) return null
    file.writeText(content, Charsets.UTF_8)
    return file
}

private fun sanitizeFileName(fileName: String): String {
    val baseName = fileName
        .substringAfterLast('/')
        .substringAfterLast('\\')
    val stripped = buildString(baseName.length) {
        for (ch in baseName) {
            val code = ch.code
            if (code >= MIN_PRINTABLE_CHAR_CODE && code != DEL_CHAR_CODE) {
                append(ch)
            }
        }
    }
    val safe = stripped
        .replace("..", "")
        .trim()
        .trimStart('.')
    return safe.ifBlank { DEFAULT_FILE_NAME }
}
