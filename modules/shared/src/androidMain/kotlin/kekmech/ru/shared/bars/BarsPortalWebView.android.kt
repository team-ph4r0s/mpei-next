package kekmech.ru.shared.bars

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kekmech.ru.lib_bars_client.BarsCookie
import kekmech.ru.lib_bars_client.BarsPortalRouter

private const val THEME_STYLE_ID = "mpeihub-portal-theme"
private const val SESSION_EXPIRED_PATH_MARKER = "/auth/login"
private const val COMPLETE_PROGRESS = 100
private const val MIN_PROGRESS = 0
private const val ASCII_CONTROL_LIMIT = 0x20
private const val ASCII_DELETE = 0x7F
private const val ASCII_CASE_DELTA = 32
private const val HEX_RADIX = 16
private const val HEX_PAD_LENGTH = 4
private const val HTTP_DATE_PATTERN = "EEE, dd MMM yyyy HH:mm:ss 'GMT'"
private const val GMT_TIME_ZONE_ID = "GMT"

private const val DARK_BG_RED = 0x12
private const val DARK_BG_GREEN = 0x14
private const val DARK_BG_BLUE = 0x18
private const val DARK_BG_HEX = "#121418"
private const val DARK_SURFACE_HEX = "#1A1E24"
private const val DARK_SURFACE_ALT_HEX = "#222730"
private const val DARK_BORDER_HEX = "#2E3440"
private const val OLED_BG_HEX = "#000000"
private const val OLED_SURFACE_HEX = "#0A0C0F"
private const val OLED_SURFACE_ALT_HEX = "#12151B"
private const val OLED_BORDER_HEX = "#22262E"
private const val DARK_TEXT_HEX = "#F3F4F6"
private const val DARK_TEXT_MUTED_HEX = "#9CA3AF"
private const val DARK_ACCENT_HEX = "#60A5FA"

/**
 * Android implementation of [BarsPortalWebView] backed by a sandboxed [WebView] with strict
 * `bars.mpei.ru` cookie filtering, navigation allowlisting via [BarsPortalRouter], dynamic
 * dark/OLED CSS injection, and JavaScript portal commands.
 */
@Composable
public actual fun BarsPortalWebView(
    url: String,
    cookies: List<BarsCookie>,
    darkMode: Boolean,
    oledMode: Boolean,
    command: PortalWebCommand?,
    onCommandConsumed: () -> Unit,
    onProgressChange: (Int) -> Unit,
    onUrlChange: (String) -> Unit,
    onSessionExpired: () -> Unit,
    onBlockedNavigation: (String) -> Unit,
    modifier: Modifier,
) {
    val latestOnCommandConsumed by rememberUpdatedState(onCommandConsumed)
    val latestOnProgressChange by rememberUpdatedState(onProgressChange)
    val latestOnUrlChange by rememberUpdatedState(onUrlChange)
    val latestOnSessionExpired by rememberUpdatedState(onSessionExpired)
    val latestOnBlockedNavigation by rememberUpdatedState(onBlockedNavigation)
    val latestDarkMode by rememberUpdatedState(darkMode)
    val latestOledMode by rememberUpdatedState(oledMode)

    val holder = remember { PortalAndroidWebViewHolder() }
    var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(holder) {
        onDispose {
            holder.dispose()
        }
    }

    LaunchedEffect(webView, darkMode, oledMode) {
        val activeWebView = webView ?: return@LaunchedEffect
        if (holder.released) return@LaunchedEffect
        applyThemeToWebView(activeWebView, darkMode = darkMode, oledMode = oledMode)
    }

    LaunchedEffect(webView, url, cookies) {
        val activeWebView = webView ?: return@LaunchedEffect
        if (holder.released) return@LaunchedEffect
        loadPortalUrlWithCookies(
            holder = holder,
            webView = activeWebView,
            url = url,
            cookies = cookies,
            onBlockedNavigation = { blockedUrl -> latestOnBlockedNavigation(blockedUrl) },
        )
    }

    LaunchedEffect(webView, command) {
        val activeCommand = command ?: return@LaunchedEffect
        val activeWebView = webView
        if (activeWebView != null && !holder.released) {
            executePortalCommand(activeWebView, activeCommand)
        }
        latestOnCommandConsumed()
    }

    AndroidView(
        factory = { context ->
            createSandboxedWebView(
                context = context,
                holder = holder,
                initialDarkMode = latestDarkMode,
                initialOledMode = latestOledMode,
                onProgressChange = { progress -> latestOnProgressChange(progress) },
                onUrlChange = { currentUrl -> latestOnUrlChange(currentUrl) },
                onSessionExpired = { latestOnSessionExpired() },
                onBlockedNavigation = { blockedUrl -> latestOnBlockedNavigation(blockedUrl) },
                currentTheme = { latestDarkMode to latestOledMode },
            ).also { created ->
                holder.webView = created
                webView = created
            }
        },
        modifier = modifier,
    )
}

private class PortalAndroidWebViewHolder(
    var webView: WebView? = null,
    var released: Boolean = false,
    var lastLoadedUrl: String? = null,
    var lastCookies: List<BarsCookie>? = null,
    var lastBlockedInitialUrl: String? = null,
    var sessionExpiredNotified: Boolean = false,
) {
    fun notifySessionExpiredOnce(onSessionExpired: () -> Unit) {
        if (released || sessionExpiredNotified) return
        sessionExpiredNotified = true
        onSessionExpired()
    }

    fun dispose() {
        if (released) return
        released = true
        val active = webView ?: return
        webView = null
        active.stopLoading()
        active.webChromeClient = null
        active.clearHistory()
        active.removeAllViews()
        active.destroy()
    }
}

private fun createSandboxedWebView(
    context: android.content.Context,
    holder: PortalAndroidWebViewHolder,
    initialDarkMode: Boolean,
    initialOledMode: Boolean,
    onProgressChange: (Int) -> Unit,
    onUrlChange: (String) -> Unit,
    onSessionExpired: () -> Unit,
    onBlockedNavigation: (String) -> Unit,
    currentTheme: () -> Pair<Boolean, Boolean>,
): WebView = WebView(context).apply {
    val portalWebView = this
    setBackgroundColor(portalBackgroundColor(darkMode = initialDarkMode, oledMode = initialOledMode))
    configureWebSettings(settings)
    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(portalWebView, false)
    }
    webViewClient = PortalWebViewClient(
        holder = holder,
        onProgressChange = onProgressChange,
        onUrlChange = onUrlChange,
        onSessionExpired = onSessionExpired,
        onBlockedNavigation = onBlockedNavigation,
        currentTheme = currentTheme,
    )
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            if (!holder.released) {
                onProgressChange(newProgress.coerceIn(MIN_PROGRESS, COMPLETE_PROGRESS))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Suppress("DEPRECATION")
private fun configureWebSettings(settings: WebSettings) {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.allowFileAccessFromFileURLs = false
    settings.allowUniversalAccessFromFileURLs = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    settings.setSupportMultipleWindows(false)
    settings.javaScriptCanOpenWindowsAutomatically = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        settings.safeBrowsingEnabled = true
    }
}

private class PortalWebViewClient(
    private val holder: PortalAndroidWebViewHolder,
    private val onProgressChange: (Int) -> Unit,
    private val onUrlChange: (String) -> Unit,
    private val onSessionExpired: () -> Unit,
    private val onBlockedNavigation: (String) -> Unit,
    private val currentTheme: () -> Pair<Boolean, Boolean>,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (holder.released) return true
        val target = request.url?.toString().orEmpty()
        if (!BarsPortalRouter.isAllowedPortalUrl(target)) {
            if (request.isForMainFrame && target.isNotEmpty()) {
                onBlockedNavigation(target)
            }
            return true
        }
        if (isSessionExpiredUrl(target)) {
            if (request.isForMainFrame) {
                holder.notifySessionExpiredOnce(onSessionExpired)
            }
            return true
        }
        if (request.isForMainFrame) {
            onUrlChange(target)
        }
        return false
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        if (holder.released) return
        val pageUrl = url.orEmpty()
        if (pageUrl.isEmpty()) return
        if (!BarsPortalRouter.isAllowedPortalUrl(pageUrl)) {
            view?.stopLoading()
            onBlockedNavigation(pageUrl)
            return
        }
        onUrlChange(pageUrl)
        if (isSessionExpiredUrl(pageUrl)) {
            view?.stopLoading()
            holder.notifySessionExpiredOnce(onSessionExpired)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        if (holder.released) return
        onProgressChange(COMPLETE_PROGRESS)
        val pageUrl = url.orEmpty()
        if (pageUrl.isNotEmpty() && BarsPortalRouter.isAllowedPortalUrl(pageUrl)) {
            onUrlChange(pageUrl)
            if (isSessionExpiredUrl(pageUrl)) {
                holder.notifySessionExpiredOnce(onSessionExpired)
                return
            }
        }
        val (darkMode, oledMode) = currentTheme()
        if (darkMode || oledMode) {
            view?.evaluateJavascript(buildThemeScript(darkMode = darkMode, oledMode = oledMode), null)
        }
    }
}

private fun loadPortalUrlWithCookies(
    holder: PortalAndroidWebViewHolder,
    webView: WebView,
    url: String,
    cookies: List<BarsCookie>,
    onBlockedNavigation: (String) -> Unit,
) {
    if (!BarsPortalRouter.isAllowedPortalUrl(url)) {
        if (holder.lastBlockedInitialUrl != url) {
            holder.lastBlockedInitialUrl = url
            onBlockedNavigation(url)
        }
        return
    }
    holder.lastBlockedInitialUrl = null

    val cookiesChanged = cookies != holder.lastCookies
    val urlChanged = url != holder.lastLoadedUrl
    if (!cookiesChanged && !urlChanged) return

    holder.lastLoadedUrl = url
    holder.lastCookies = cookies
    holder.sessionExpiredNotified = false

    if (cookiesChanged) {
        syncPortalCookies(webView = webView, cookies = cookies)
    }
    webView.loadUrl(url)
}

private fun syncPortalCookies(webView: WebView, cookies: List<BarsCookie>) {
    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(webView, false)
    val nowMillis = System.currentTimeMillis()
    cookies.mapNotNull { cookie -> buildSafeCookieHeader(cookie, nowMillis) }
        .forEach { headerValue ->
            cookieManager.setCookie(BarsPortalRouter.BASE_URL, headerValue)
        }
    cookieManager.flush()
}

private fun buildSafeCookieHeader(cookie: BarsCookie, nowMillis: Long): String? {
    if (cookie.name.isBlank() || hasInvalidCookieNameChars(cookie.name)) return null
    if (hasInvalidCookieValueChars(cookie.value)) return null
    val domain = lowercaseAscii(cookie.domain.trim()).removePrefix(".")
    if (domain !in BarsPortalRouter.ALLOWED_HOSTS) return null

    val expiresAtMillis = cookie.expiresAtMillis
    if (expiresAtMillis != null && expiresAtMillis <= nowMillis) return null

    val trimmedPath = cookie.path.trim()
    val path = if (trimmedPath.startsWith('/') && !hasInvalidCookieValueChars(trimmedPath)) {
        trimmedPath
    } else {
        "/"
    }

    return buildString {
        append(cookie.name)
        append('=')
        append(cookie.value)
        append("; Domain=")
        append(domain)
        append("; Path=")
        append(path)
        if (cookie.secure) {
            append("; Secure")
        }
        if (cookie.httpOnly) {
            append("; HttpOnly")
        }
        if (expiresAtMillis != null) {
            append("; Expires=")
            append(formatHttpDate(expiresAtMillis))
        }
    }
}

private fun formatHttpDate(epochMillis: Long): String {
    val formatter = SimpleDateFormat(HTTP_DATE_PATTERN, Locale.US).apply {
        timeZone = TimeZone.getTimeZone(GMT_TIME_ZONE_ID)
    }
    return formatter.format(Date(epochMillis))
}

private fun isSessionExpiredUrl(rawUrl: String): Boolean {
    val path = Uri.parse(rawUrl).path
        ?: rawUrl.substringAfter("://", rawUrl)
            .substringAfter('/', "")
            .substringBefore('?')
            .substringBefore('#')
    return lowercaseAscii(path).contains(SESSION_EXPIRED_PATH_MARKER)
}

private fun applyThemeToWebView(
    webView: WebView,
    darkMode: Boolean,
    oledMode: Boolean,
) {
    webView.setBackgroundColor(portalBackgroundColor(darkMode = darkMode, oledMode = oledMode))
    webView.evaluateJavascript(buildThemeScript(darkMode = darkMode, oledMode = oledMode), null)
}

private fun portalBackgroundColor(darkMode: Boolean, oledMode: Boolean): Int = when {
    oledMode -> Color.BLACK
    darkMode -> Color.rgb(DARK_BG_RED, DARK_BG_GREEN, DARK_BG_BLUE)
    else -> Color.TRANSPARENT
}

private fun buildThemeScript(darkMode: Boolean, oledMode: Boolean): String {
    if (!darkMode && !oledMode) {
        return """
            (function(){
              var existing = document.getElementById('$THEME_STYLE_ID');
              if (existing && existing.parentNode) {
                existing.parentNode.removeChild(existing);
              }
            })();
        """.trimIndent()
    }
    val bg = if (oledMode) OLED_BG_HEX else DARK_BG_HEX
    val surface = if (oledMode) OLED_SURFACE_HEX else DARK_SURFACE_HEX
    val surfaceAlt = if (oledMode) OLED_SURFACE_ALT_HEX else DARK_SURFACE_ALT_HEX
    val border = if (oledMode) OLED_BORDER_HEX else DARK_BORDER_HEX
    val escapedCss = escapeJsString(
        buildDarkThemeCss(bg = bg, surface = surface, surfaceAlt = surfaceAlt, border = border),
    )
    return """
        (function(){
          var root = document.head || document.documentElement;
          if (!root) return;
          var style = document.getElementById('$THEME_STYLE_ID');
          if (!style) {
            style = document.createElement('style');
            style.id = '$THEME_STYLE_ID';
            root.appendChild(style);
          }
          style.textContent = '$escapedCss';
        })();
    """.trimIndent()
}

private fun buildDarkThemeCss(
    bg: String,
    surface: String,
    surfaceAlt: String,
    border: String,
): String = """
    :root { color-scheme: dark !important; }
    html, body {
      background-color: $bg !important;
      color: $DARK_TEXT_HEX !important;
    }
    body * {
      color: $DARK_TEXT_HEX;
      border-color: $border !important;
    }
    div, main, section, article, aside, header, footer, nav, form, fieldset, .panel, .card, .well, .modal-content {
      background-color: $surface !important;
      color: $DARK_TEXT_HEX !important;
    }
    table, thead, tbody, tfoot, tr {
      background-color: $surface !important;
      color: $DARK_TEXT_HEX !important;
      border-color: $border !important;
    }
    th {
      background-color: $surfaceAlt !important;
      color: $DARK_TEXT_HEX !important;
    }
    td {
      background-color: $surface !important;
      color: $DARK_TEXT_HEX !important;
    }
    tr:nth-child(even) td {
      background-color: $surfaceAlt !important;
    }
    input, select, textarea {
      background-color: $surfaceAlt !important;
      color: $DARK_TEXT_HEX !important;
      border: 1px solid $border !important;
    }
    input::placeholder, textarea::placeholder {
      color: $DARK_TEXT_MUTED_HEX !important;
    }
    button, .btn {
      background-color: $surfaceAlt !important;
      color: $DARK_TEXT_HEX !important;
      border-color: $border !important;
    }
    a, a * {
      color: $DARK_ACCENT_HEX !important;
    }
""".trimIndent()

private fun executePortalCommand(webView: WebView, command: PortalWebCommand) {
    when (command) {
        PortalWebCommand.Back -> if (webView.canGoBack()) {
            webView.goBack()
        }
        PortalWebCommand.Reload -> webView.reload()
        is PortalWebCommand.InjectGrade -> webView.evaluateJavascript(
            buildInjectGradeScript(command.value),
            null,
        )
        PortalWebCommand.MoveNextInput -> webView.evaluateJavascript(MOVE_NEXT_INPUT_SCRIPT, null)
    }
}

private fun buildInjectGradeScript(value: String): String {
    val escapedValue = escapeJsString(value)
    return """
        (function(){
          var el = document.activeElement;
          if (!el) return;
          var tag = (el.tagName || '').toLowerCase();
          var val = '$escapedValue';
          if (tag === 'input' || tag === 'textarea' || tag === 'select') {
            var proto = tag === 'input'
              ? window.HTMLInputElement && window.HTMLInputElement.prototype
              : tag === 'textarea'
                ? window.HTMLTextAreaElement && window.HTMLTextAreaElement.prototype
                : null;
            var desc = proto ? Object.getOwnPropertyDescriptor(proto, 'value') : null;
            if (desc && desc.set) {
              desc.set.call(el, val);
            } else {
              el.value = val;
            }
            el.dispatchEvent(new Event('input', { bubbles: true }));
            el.dispatchEvent(new Event('change', { bubbles: true }));
          } else if (el.isContentEditable) {
            el.textContent = val;
            el.dispatchEvent(new Event('input', { bubbles: true }));
          }
        })();
    """.trimIndent()
}

private const val MOVE_NEXT_INPUT_SCRIPT = """
(function(){
  var selector = 'input:not([type="hidden"]):not([disabled]), select:not([disabled]), textarea:not([disabled])';
  var nodes = Array.prototype.slice.call(document.querySelectorAll(selector));
  var visible = nodes.filter(function(node) {
    if (node.offsetParent === null) return false;
    var rect = node.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  });
  if (visible.length === 0) return;
  var currentIndex = visible.indexOf(document.activeElement);
  var nextIndex = currentIndex >= 0 ? (currentIndex + 1) % visible.length : 0;
  var next = visible[nextIndex];
  next.focus();
  if (typeof next.scrollIntoView === 'function') {
    next.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }
  if (next.tagName && next.tagName.toLowerCase() === 'input' && typeof next.select === 'function') {
    var t = (next.type || 'text').toLowerCase();
    if (t === 'text' || t === 'number' || t === 'search' || t === 'tel') {
      next.select();
    }
  }
})();
"""

private fun escapeJsString(input: String): String = buildString(input.length) {
    for (ch in input) {
        when (ch) {
            '\\' -> append("\\\\")
            '\'' -> append("\\'")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\u2028' -> append("\\u2028")
            '\u2029' -> append("\\u2029")
            '<' -> append("\\u003C")
            '>' -> append("\\u003E")
            else -> if (ch.code < ASCII_CONTROL_LIMIT) {
                append("\\u")
                append(ch.code.toString(HEX_RADIX).padStart(HEX_PAD_LENGTH, '0'))
            } else {
                append(ch)
            }
        }
    }
}

private fun hasInvalidCookieNameChars(value: String): Boolean =
    value.any { ch -> ch.code < ASCII_CONTROL_LIMIT || ch.code == ASCII_DELETE || ch == ';' || ch == '=' }

private fun hasInvalidCookieValueChars(value: String): Boolean =
    value.any { ch -> ch.code < ASCII_CONTROL_LIMIT || ch.code == ASCII_DELETE || ch == ';' }

private fun lowercaseAscii(value: String): String = buildString(value.length) {
    for (ch in value) {
        append(if (ch in 'A'..'Z') ch + ASCII_CASE_DELTA else ch)
    }
}
