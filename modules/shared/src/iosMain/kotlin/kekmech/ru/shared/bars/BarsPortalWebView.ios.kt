@file:OptIn(ExperimentalForeignApi::class)

package kekmech.ru.shared.bars

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kekmech.ru.lib_bars_client.BarsCookie
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.delay
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieExpires
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieSecure
import platform.Foundation.NSHTTPCookieValue
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIColor
import platform.WebKit.WKHTTPCookieStore
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private const val THEME_STYLE_ID = "mpeihub-portal-theme"
private const val SESSION_EXPIRED_PATH_MARKER = "/auth/login"
private const val COOKIE_KEY_HTTP_ONLY = "HttpOnly"
private const val COOKIE_TRUE_VALUE = "TRUE"
private const val MILLIS_PER_SECOND = 1000.0
private const val ASCII_CONTROL_LIMIT = 0x20
private const val ASCII_DELETE = 0x7F
private const val INITIAL_PROGRESS = 15
private const val COMMIT_PROGRESS = 55
private const val COMPLETE_PROGRESS = 100
private const val MIN_ACTIVE_PROGRESS = 10
private const val MAX_ACTIVE_PROGRESS = 99
private const val PROGRESS_SCALE = 100.0
private const val PROGRESS_POLL_INTERVAL_MS = 100L
private const val HEX_RADIX = 16
private const val HEX_PAD_LENGTH = 4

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
private const val DARK_RED_COMPONENT = 18.0 / 255.0
private const val DARK_GREEN_COMPONENT = 20.0 / 255.0
private const val DARK_BLUE_COMPONENT = 24.0 / 255.0

/**
 * iOS implementation of [BarsPortalWebView] backed by a sandboxed [WKWebView] with a
 * non-persistent [WKWebsiteDataStore], strict `bars.mpei.ru` cookie filtering, navigation
 * allowlisting via [BarsPortalRouter], dynamic dark/OLED CSS injection, and JS commands.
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

    var isLoading by remember { mutableStateOf(false) }

    val holder = remember {
        createPortalWebViewHolder(
            initialDarkMode = darkMode,
            initialOledMode = oledMode,
            onLoadingChange = { loading -> isLoading = loading },
            onProgressChange = { progress -> latestOnProgressChange(progress) },
            onUrlChange = { currentUrl -> latestOnUrlChange(currentUrl) },
            onSessionExpired = { latestOnSessionExpired() },
            onBlockedNavigation = { blockedUrl -> latestOnBlockedNavigation(blockedUrl) },
            currentTheme = { latestDarkMode to latestOledMode },
        )
    }

    LaunchedEffect(holder, darkMode, oledMode) {
        if (holder.released) return@LaunchedEffect
        applyThemeToWebView(holder.webView, darkMode = darkMode, oledMode = oledMode)
    }

    LaunchedEffect(holder, url, cookies) {
        if (holder.released) return@LaunchedEffect
        loadPortalUrlWithCookies(
            holder = holder,
            url = url,
            cookies = cookies,
            onBlockedNavigation = { blockedUrl -> latestOnBlockedNavigation(blockedUrl) },
        )
    }

    LaunchedEffect(holder, isLoading) {
        if (!isLoading) return@LaunchedEffect
        while (isLoading && !holder.released) {
            val progress = (holder.webView.estimatedProgress * PROGRESS_SCALE)
                .toInt()
                .coerceIn(MIN_ACTIVE_PROGRESS, MAX_ACTIVE_PROGRESS)
            latestOnProgressChange(progress)
            delay(PROGRESS_POLL_INTERVAL_MS)
        }
    }

    LaunchedEffect(holder, command) {
        val activeCommand = command ?: return@LaunchedEffect
        if (!holder.released) {
            executePortalCommand(holder.webView, activeCommand)
        }
        latestOnCommandConsumed()
    }

    UIKitView(
        factory = { holder.webView },
        modifier = modifier,
        onRelease = { webView ->
            holder.released = true
            isLoading = false
            webView.stopLoading()
            webView.navigationDelegate = null
            webView.configuration.userContentController.removeAllUserScripts()
        },
    )
}

private class PortalWebViewHolder(
    val webView: WKWebView,
    // Strongly retained because WKWebView.navigationDelegate is a weak ObjC reference.
    val navigationDelegate: PortalNavigationDelegate,
    var released: Boolean = false,
    var requestGeneration: Long = 0L,
    var lastLoadedUrl: String? = null,
    var lastCookies: List<BarsCookie>? = null,
    var lastBlockedInitialUrl: String? = null,
    var sessionExpiredNotified: Boolean = false,
)

private fun createPortalWebViewHolder(
    initialDarkMode: Boolean,
    initialOledMode: Boolean,
    onLoadingChange: (Boolean) -> Unit,
    onProgressChange: (Int) -> Unit,
    onUrlChange: (String) -> Unit,
    onSessionExpired: () -> Unit,
    onBlockedNavigation: (String) -> Unit,
    currentTheme: () -> Pair<Boolean, Boolean>,
): PortalWebViewHolder {
    val contentController = WKUserContentController()
    updateThemeUserScript(contentController, darkMode = initialDarkMode, oledMode = initialOledMode)

    val configuration = WKWebViewConfiguration().apply {
        websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
        userContentController = contentController
        preferences.javaScriptCanOpenWindowsAutomatically = false
        defaultWebpagePreferences.allowsContentJavaScript = true
        allowsInlineMediaPlayback = false
    }

    val webView = WKWebView(
        frame = CGRectMake(x = 0.0, y = 0.0, width = 0.0, height = 0.0),
        configuration = configuration,
    ).apply {
        allowsBackForwardNavigationGestures = true
        val bgColor = portalBackgroundColor(darkMode = initialDarkMode, oledMode = initialOledMode)
        opaque = false
        backgroundColor = bgColor
        scrollView.backgroundColor = bgColor
    }

    lateinit var holder: PortalWebViewHolder
    val delegate = PortalNavigationDelegate(
        onLoadingChange = onLoadingChange,
        onProgressChange = onProgressChange,
        onUrlChange = onUrlChange,
        onBlockedNavigation = onBlockedNavigation,
        onCheckSessionExpired = { targetUrl ->
            if (isSessionExpiredUrl(targetUrl)) {
                if (!holder.sessionExpiredNotified) {
                    holder.sessionExpiredNotified = true
                    onSessionExpired()
                }
                true
            } else {
                false
            }
        },
        onApplyTheme = { targetWebView ->
            val (dark, oled) = currentTheme()
            targetWebView.evaluateJavaScript(
                javaScriptString = buildThemeScript(darkMode = dark, oledMode = oled),
                completionHandler = null,
            )
        },
    )

    holder = PortalWebViewHolder(webView = webView, navigationDelegate = delegate)
    webView.navigationDelegate = delegate
    return holder
}

private class PortalNavigationDelegate(
    private val onLoadingChange: (Boolean) -> Unit,
    private val onProgressChange: (Int) -> Unit,
    private val onUrlChange: (String) -> Unit,
    private val onBlockedNavigation: (String) -> Unit,
    private val onCheckSessionExpired: (String) -> Boolean,
    private val onApplyTheme: (WKWebView) -> Unit,
) : NSObject(), WKNavigationDelegateProtocol {

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val targetUrl = decidePolicyForNavigationAction.request.URL?.absoluteString.orEmpty()
        val isMainFrame = decidePolicyForNavigationAction.targetFrame?.mainFrame ?: true
        if (!BarsPortalRouter.isAllowedPortalUrl(targetUrl)) {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            if (isMainFrame && targetUrl.isNotEmpty()) {
                onBlockedNavigation(targetUrl)
            }
            return
        }
        if (isMainFrame) {
            onUrlChange(targetUrl)
            if (onCheckSessionExpired(targetUrl)) {
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
                return
            }
        }
        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didStartProvisionalNavigation: WKNavigation?,
    ) {
        onLoadingChange(true)
        onProgressChange(INITIAL_PROGRESS)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didCommitNavigation: WKNavigation?,
    ) {
        val currentUrl = webView.URL?.absoluteString.orEmpty()
        if (currentUrl.isNotEmpty() && BarsPortalRouter.isAllowedPortalUrl(currentUrl)) {
            onUrlChange(currentUrl)
            if (onCheckSessionExpired(currentUrl)) {
                webView.stopLoading()
                return
            }
        }
        val estimated = (webView.estimatedProgress * PROGRESS_SCALE)
            .toInt()
            .coerceIn(COMMIT_PROGRESS, MAX_ACTIVE_PROGRESS)
        onProgressChange(estimated)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFinishNavigation: WKNavigation?,
    ) {
        onLoadingChange(false)
        onProgressChange(COMPLETE_PROGRESS)
        val currentUrl = webView.URL?.absoluteString.orEmpty()
        if (currentUrl.isNotEmpty() && BarsPortalRouter.isAllowedPortalUrl(currentUrl)) {
            onUrlChange(currentUrl)
            if (onCheckSessionExpired(currentUrl)) return
        }
        onApplyTheme(webView)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onLoadingChange(false)
        onProgressChange(COMPLETE_PROGRESS)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) {
        onLoadingChange(false)
        onProgressChange(COMPLETE_PROGRESS)
    }
}

private fun loadPortalUrlWithCookies(
    holder: PortalWebViewHolder,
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

    val generation = holder.requestGeneration + 1L
    holder.requestGeneration = generation
    holder.lastLoadedUrl = url
    holder.lastCookies = cookies
    holder.sessionExpiredNotified = false

    val nsUrl = NSURL.URLWithString(url) ?: run {
        onBlockedNavigation(url)
        return
    }
    val request = NSURLRequest.requestWithURL(nsUrl)
    val shouldLoad = { !holder.released && holder.requestGeneration == generation }

    if (!cookiesChanged) {
        holder.webView.loadRequest(request)
        return
    }

    val safeCookies = cookies.mapNotNull(::toSafeBarsNsCookie)
    val cookieStore = holder.webView.configuration.websiteDataStore.httpCookieStore
    replaceCookiesThen(
        cookieStore = cookieStore,
        cookies = safeCookies,
        isActive = shouldLoad,
        onComplete = {
            dispatch_async(dispatch_get_main_queue()) {
                if (shouldLoad()) {
                    holder.webView.loadRequest(request)
                }
            }
        },
    )
}

private fun replaceCookiesThen(
    cookieStore: WKHTTPCookieStore,
    cookies: List<NSHTTPCookie>,
    isActive: () -> Boolean,
    onComplete: () -> Unit,
) {
    cookieStore.getAllCookies { existing ->
        if (!isActive()) return@getAllCookies
        val staleCookies = existing?.filterIsInstance<NSHTTPCookie>().orEmpty()
        deleteCookiesThen(cookieStore, staleCookies, isActive) {
            setCookiesThen(cookieStore, cookies, isActive, onComplete)
        }
    }
}

private fun deleteCookiesThen(
    cookieStore: WKHTTPCookieStore,
    cookies: List<NSHTTPCookie>,
    isActive: () -> Boolean,
    onComplete: () -> Unit,
) {
    if (!isActive()) return
    if (cookies.isEmpty()) {
        onComplete()
        return
    }
    var remaining = cookies.size
    cookies.forEach { cookie ->
        cookieStore.deleteCookie(cookie) {
            if (!isActive()) return@deleteCookie
            remaining -= 1
            if (remaining == 0) {
                onComplete()
            }
        }
    }
}

private fun setCookiesThen(
    cookieStore: WKHTTPCookieStore,
    cookies: List<NSHTTPCookie>,
    isActive: () -> Boolean,
    onComplete: () -> Unit,
) {
    if (!isActive()) return
    if (cookies.isEmpty()) {
        onComplete()
        return
    }
    var remaining = cookies.size
    cookies.forEach { cookie ->
        cookieStore.setCookie(cookie) {
            if (!isActive()) return@setCookie
            remaining -= 1
            if (remaining == 0) {
                onComplete()
            }
        }
    }
}

private fun toSafeBarsNsCookie(cookie: BarsCookie): NSHTTPCookie? {
    if (cookie.name.isBlank() || hasControlChars(cookie.name) || hasControlChars(cookie.value)) {
        return null
    }
    val domain = lowercaseAscii(cookie.domain.trim()).removePrefix(".")
    if (domain !in BarsPortalRouter.ALLOWED_HOSTS) return null

    val trimmedPath = cookie.path.trim()
    val path = if (trimmedPath.startsWith('/') && !hasControlChars(trimmedPath)) trimmedPath else "/"

    val properties = mutableMapOf<Any?, Any>()
    NSHTTPCookieName?.let { properties[it] = cookie.name } ?: return null
    NSHTTPCookieValue?.let { properties[it] = cookie.value } ?: return null
    NSHTTPCookieDomain?.let { properties[it] = domain } ?: return null
    NSHTTPCookiePath?.let { properties[it] = path } ?: return null

    if (cookie.secure) {
        NSHTTPCookieSecure?.let { properties[it] = COOKIE_TRUE_VALUE }
    }
    if (cookie.httpOnly) {
        properties[COOKIE_KEY_HTTP_ONLY] = COOKIE_TRUE_VALUE
    }

    val expiresAtMillis = cookie.expiresAtMillis
    if (expiresAtMillis != null) {
        val nowMillis = NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND
        if (expiresAtMillis <= nowMillis) return null
        NSHTTPCookieExpires?.let {
            properties[it] = NSDate.dateWithTimeIntervalSince1970(expiresAtMillis / MILLIS_PER_SECOND)
        }
    }

    return NSHTTPCookie.cookieWithProperties(properties)
}

private fun isSessionExpiredUrl(rawUrl: String): Boolean {
    val path = NSURL.URLWithString(rawUrl)?.path
        ?: rawUrl.substringAfter("://", rawUrl)
            .substringAfter('/', "")
            .substringBefore('?')
            .substringBefore('#')
    return lowercaseAscii(path).contains(SESSION_EXPIRED_PATH_MARKER)
}

private fun applyThemeToWebView(
    webView: WKWebView,
    darkMode: Boolean,
    oledMode: Boolean,
) {
    val bgColor = portalBackgroundColor(darkMode = darkMode, oledMode = oledMode)
    webView.backgroundColor = bgColor
    webView.scrollView.backgroundColor = bgColor
    updateThemeUserScript(webView.configuration.userContentController, darkMode = darkMode, oledMode = oledMode)
    webView.evaluateJavaScript(
        javaScriptString = buildThemeScript(darkMode = darkMode, oledMode = oledMode),
        completionHandler = null,
    )
}

private fun portalBackgroundColor(darkMode: Boolean, oledMode: Boolean): UIColor = when {
    oledMode -> UIColor.blackColor
    darkMode -> UIColor.colorWithRed(
        red = DARK_RED_COMPONENT,
        green = DARK_GREEN_COMPONENT,
        blue = DARK_BLUE_COMPONENT,
        alpha = 1.0,
    )
    else -> UIColor.clearColor
}

private fun updateThemeUserScript(
    contentController: WKUserContentController,
    darkMode: Boolean,
    oledMode: Boolean,
) {
    contentController.removeAllUserScripts()
    if (!darkMode && !oledMode) return
    val script = WKUserScript(
        source = buildThemeScript(darkMode = darkMode, oledMode = oledMode),
        injectionTime = WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentEnd,
        forMainFrameOnly = true,
    )
    contentController.addUserScript(script)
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
    val css = buildDarkThemeCss(bg = bg, surface = surface, surfaceAlt = surfaceAlt, border = border)
    val escapedCss = escapeJsString(css)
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

private fun executePortalCommand(webView: WKWebView, command: PortalWebCommand) {
    when (command) {
        PortalWebCommand.Back -> if (webView.canGoBack) {
            webView.goBack()
        }
        PortalWebCommand.Reload -> webView.reload()
        is PortalWebCommand.InjectGrade -> webView.evaluateJavaScript(
            javaScriptString = buildInjectGradeScript(command.value),
            completionHandler = null,
        )
        PortalWebCommand.MoveNextInput -> webView.evaluateJavaScript(
            javaScriptString = MOVE_NEXT_INPUT_SCRIPT,
            completionHandler = null,
        )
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

private fun hasControlChars(value: String): Boolean =
    value.any { it.code < ASCII_CONTROL_LIMIT || it.code == ASCII_DELETE }

private fun lowercaseAscii(value: String): String = buildString(value.length) {
    for (ch in value) {
        append(if (ch in 'A'..'Z') ch + 32 else ch)
    }
}
