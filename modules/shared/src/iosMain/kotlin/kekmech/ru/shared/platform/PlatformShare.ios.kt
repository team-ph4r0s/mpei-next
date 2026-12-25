@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package kekmech.ru.shared.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSThread
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private const val DEFAULT_FILE_NAME = "export.ics"
private const val MIN_PRINTABLE_CHAR_CODE = 0x20
private const val DEL_CHAR_CODE = 0x7F
private const val CENTER_DIVISOR = 2.0

/**
 * iOS implementation using [UIActivityViewController] over a UTF-8 file in [NSTemporaryDirectory].
 * [mimeType] is intentionally ignored because iOS infers the UTI from the file URL extension.
 */
public actual fun shareTextFile(fileName: String, mimeType: String, content: String): Boolean {
    val fileUrl = writeTempFile(fileName, content) ?: return false
    return if (NSThread.isMainThread) {
        val presenter = findTopViewController() ?: return false
        presentShareSheet(presenter, fileUrl)
        true
    } else {
        dispatch_async(dispatch_get_main_queue()) {
            val presenter = findTopViewController() ?: return@dispatch_async
            presentShareSheet(presenter, fileUrl)
        }
        true
    }
}

private fun writeTempFile(fileName: String, content: String): NSURL? {
    val safeName = sanitizeFileName(fileName)
    val tempDir = NSTemporaryDirectory().trimEnd('/')
    val path = "$tempDir/$safeName"
    val bytes = content.encodeToByteArray()
    val data = if (bytes.isEmpty()) {
        NSData()
    } else {
        bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
    }
    return if (data.writeToFile(path = path, atomically = true)) {
        NSURL.fileURLWithPath(path)
    } else {
        null
    }
}

private fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
        .mapNotNull { it as? UIWindowScene }
    val sceneWindows = scenes
        .sortedByDescending { it.activationState == UISceneActivationStateForegroundActive }
        .flatMap { scene -> scene.windows.mapNotNull { window -> window as? UIWindow } }
    val allWindows = sceneWindows.ifEmpty {
        @Suppress("DEPRECATION")
        UIApplication.sharedApplication.windows.mapNotNull { it as? UIWindow }
    }
    val root = (allWindows.firstOrNull { it.keyWindow } ?: allWindows.firstOrNull())?.rootViewController
        ?: return null
    var top = root
    while (top.presentedViewController != null) {
        top = top.presentedViewController ?: break
    }
    return top
}

private fun presentShareSheet(presenter: UIViewController, fileUrl: NSURL) {
    val activityController = UIActivityViewController(
        activityItems = listOf(fileUrl),
        applicationActivities = null,
    )
    activityController.popoverPresentationController?.let { popover ->
        val anchorView = presenter.view
        popover.sourceView = anchorView
        popover.sourceRect = anchorView.bounds.useContents {
            CGRectMake(
                x = origin.x + size.width / CENTER_DIVISOR,
                y = origin.y + size.height / CENTER_DIVISOR,
                width = 0.0,
                height = 0.0,
            )
        }
    }
    presenter.presentViewController(
        viewControllerToPresent = activityController,
        animated = true,
        completion = null,
    )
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
