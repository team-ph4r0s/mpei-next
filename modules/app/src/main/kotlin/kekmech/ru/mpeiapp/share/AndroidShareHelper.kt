package kekmech.ru.mpeiapp.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import timber.log.Timber
import java.io.File

private const val DEFAULT_FILE_NAME = "export.ics"
private const val SHARED_CACHE_DIR = "shared"
private const val FILE_PROVIDER_SUFFIX = ".fileprovider"
private const val MIN_PRINTABLE_CHAR_CODE = 0x20
private const val DEL_CHAR_CODE = 0x7F

public object AndroidShareHelper {

    public fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
    ): Boolean {
        return try {
            val safeName = sanitizeFileName(fileName)
            val sharedDir = File(context.cacheDir, SHARED_CACHE_DIR)
            if (!sharedDir.exists() && !sharedDir.mkdirs()) {
                Timber.w("Failed to create shared cache directory")
                return false
            }
            val file = File(sharedDir, safeName)
            val canonicalDir = sharedDir.canonicalFile
            if (file.canonicalFile.parentFile != canonicalDir) {
                Timber.w("Rejected share file path outside shared cache directory")
                return false
            }
            file.writeText(content, Charsets.UTF_8)

            val authority = "${context.packageName}$FILE_PROVIDER_SUFFIX"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(safeName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, null).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Timber.w(e, "Failed to share text file")
            false
        }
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
}
