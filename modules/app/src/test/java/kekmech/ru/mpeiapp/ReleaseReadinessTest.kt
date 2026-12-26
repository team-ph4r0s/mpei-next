package kekmech.ru.mpeiapp

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import java.security.MessageDigest
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Verifies Android and iOS release configuration invariants required before store submission.
 */
class ReleaseReadinessTest : StringSpec({

    val repoRoot = resolveRepoRoot()

    "iOS PrivacyInfo xcprivacy exists parses as XML disables tracking and declares UserDefaults CA92 1" {
        val privacyFile = File(repoRoot, IOS_PRIVACY_INFO_PATH)
        withClue("Expected privacy manifest at ${privacyFile.path}") {
            privacyFile.isFile shouldBe true
        }

        val root = parseXml(privacyFile, allowDoctype = true)
        withClue("PrivacyInfo.xcprivacy root element must be <plist>") {
            root.tagName shouldBe "plist"
        }

        val topDict = childElements(root).firstOrNull { it.tagName == "dict" }
        withClue("PrivacyInfo.xcprivacy must contain a top-level <dict>") {
            (topDict != null) shouldBe true
        }

        val entries = plistDictEntries(checkNotNull(topDict))
        withClue("NSPrivacyTracking must be <false/>") {
            entries["NSPrivacyTracking"]?.tagName shouldBe "false"
        }

        val apiTypesArray = entries["NSPrivacyAccessedAPITypes"]
        withClue("NSPrivacyAccessedAPITypes must be an <array>") {
            apiTypesArray?.tagName shouldBe "array"
        }

        val hasUserDefaultsReason = childElements(checkNotNull(apiTypesArray))
            .filter { it.tagName == "dict" }
            .any { dict -> declaresUserDefaultsReason(dict, USER_DEFAULTS_API_CATEGORY, USER_DEFAULTS_REASON_CODE) }

        withClue("PrivacyInfo.xcprivacy must declare $USER_DEFAULTS_API_CATEGORY with reason $USER_DEFAULTS_REASON_CODE") {
            hasUserDefaultsReason shouldBe true
        }
    }

    "iOS project yml declares localizations permissions and URL schemes without ATS bypass" {
        val projectYmlFile = File(repoRoot, IOS_PROJECT_YML_PATH)
        withClue("Expected XcodeGen spec at ${projectYmlFile.path}") {
            projectYmlFile.isFile shouldBe true
        }

        val rawText = projectYmlFile.readText(Charsets.UTF_8)
        withClue("iosApp/project.yml must not contain NSAllowsArbitraryLoads") {
            rawText.contains("NSAllowsArbitraryLoads") shouldBe false
        }

        val lines = rawText.lines()
        val localizations = extractYamlListItems(lines, "CFBundleLocalizations")
        withClue("CFBundleLocalizations must declare ru and en (found: $localizations)") {
            (REQUIRED_LOCALIZATIONS - localizations.toSet()).shouldBeEmpty()
        }

        val nonCommentLines = lines.filterNot { it.trimStart().startsWith("#") }
        REQUIRED_IOS_USAGE_KEYS.forEach { key ->
            val declared = nonCommentLines.any { line -> hasNonEmptyYamlKey(line, key) }
            withClue("iosApp/project.yml must declare $key with a non-empty description") {
                declared shouldBe true
            }
        }

        val urlSchemes = extractYamlListItems(lines, "CFBundleURLSchemes")
        withClue("CFBundleURLSchemes must declare mpeihub and mpeix (found: $urlSchemes)") {
            (REQUIRED_URL_SCHEMES - urlSchemes.toSet()).shouldBeEmpty()
        }
    }

    "AndroidManifest enforces secure flags FileProvider deeplink schemes and removes AD ID permission" {
        val manifestFile = File(repoRoot, ANDROID_MANIFEST_PATH)
        withClue("Expected AndroidManifest.xml at ${manifestFile.path}") {
            manifestFile.isFile shouldBe true
        }

        val manifest = parseXml(manifestFile, allowDoctype = false)
        val application = childElements(manifest).firstOrNull { it.tagName == "application" }
        withClue("AndroidManifest.xml must contain an <application> element") {
            (application != null) shouldBe true
        }
        val appElement = checkNotNull(application)

        withClue("android:usesCleartextTraffic must be false") {
            appElement.getAttribute("android:usesCleartextTraffic") shouldBe "false"
        }
        withClue("android:allowBackup must be false") {
            appElement.getAttribute("android:allowBackup") shouldBe "false"
        }

        val fileProvider = childElements(appElement)
            .firstOrNull { it.tagName == "provider" && it.getAttribute("android:name") == FILE_PROVIDER_CLASS }
        withClue("AndroidManifest.xml must declare $FILE_PROVIDER_CLASS") {
            (fileProvider != null) shouldBe true
        }
        val providerPathsMeta = childElements(checkNotNull(fileProvider)).firstOrNull { meta ->
            meta.tagName == "meta-data" &&
                meta.getAttribute("android:name") == FILE_PROVIDER_PATHS_META &&
                meta.getAttribute("android:resource") == "@xml/file_paths"
        }
        withClue("FileProvider must reference @xml/file_paths") {
            (providerPathsMeta != null) shouldBe true
        }

        val deeplinkSchemes = extractDeeplinkSchemes(appElement)
        withClue("DeeplinkActivity must handle mpeix and mpeihub schemes (found: $deeplinkSchemes)") {
            (REQUIRED_URL_SCHEMES - deeplinkSchemes).shouldBeEmpty()
        }

        val adIdPermissions = childElements(manifest).filter { element ->
            element.tagName in PERMISSION_TAG_NAMES &&
                element.getAttribute("android:name") == AD_ID_PERMISSION
        }
        withClue("Expected explicit tools:node=\"remove\" entry for $AD_ID_PERMISSION") {
            adIdPermissions.isNotEmpty() shouldBe true
        }
        val grantedAdId = adIdPermissions.filterNot { it.getAttribute("tools:node") == "remove" }
        withClue("$AD_ID_PERMISSION must only appear with tools:node=\"remove\"") {
            grantedAdId.shouldBeEmpty()
        }
    }

    "file_paths xml exposes shared cache directory matching PlatformShare android kt" {
        val filePathsFile = File(repoRoot, FILE_PATHS_XML_PATH)
        val platformShareFile = File(repoRoot, PLATFORM_SHARE_ANDROID_PATH)
        withClue("Expected file_paths.xml at ${filePathsFile.path}") {
            filePathsFile.isFile shouldBe true
        }
        withClue("Expected PlatformShare.android.kt at ${platformShareFile.path}") {
            platformShareFile.isFile shouldBe true
        }

        val shareSource = platformShareFile.readText(Charsets.UTF_8)
        val sharedCacheDirMatch = SHARED_CACHE_DIR_REGEX.find(shareSource)
        withClue("PlatformShare.android.kt must define SHARED_CACHE_DIR") {
            (sharedCacheDirMatch != null) shouldBe true
        }
        val expectedDirName = checkNotNull(sharedCacheDirMatch).groupValues[1]
        expectedDirName shouldBe EXPECTED_SHARED_CACHE_DIR

        val root = parseXml(filePathsFile, allowDoctype = false)
        withClue("file_paths.xml root element must be <paths>") {
            root.tagName shouldBe "paths"
        }

        val matchingCachePath = childElements(root).firstOrNull { element ->
            element.tagName == "cache-path" &&
                element.getAttribute("name") == expectedDirName &&
                element.getAttribute("path") == "$expectedDirName/"
        }
        withClue("file_paths.xml must expose <cache-path name=\"$expectedDirName\" path=\"$expectedDirName/\" />") {
            (matchingCachePath != null) shouldBe true
        }
    }

    "legacy activity_main and fragment_main layouts are removed from app res layout" {
        val layoutDir = File(repoRoot, APP_LAYOUT_DIR_PATH)
        val remaining = LEGACY_LAYOUT_FILES.filter { name -> File(layoutDir, name).exists() }
        withClue("Legacy layout files must be removed from ${layoutDir.path}: $remaining") {
            remaining.shouldBeEmpty()
        }
    }

    "markers json is present non-empty and byte-identical across statics Android and iOS" {
        val canonicalFile = File(repoRoot, CANONICAL_MARKERS_JSON_PATH)
        withClue("Expected canonical markers.json at ${canonicalFile.path}") {
            canonicalFile.isFile shouldBe true
        }
        val canonicalBytes = canonicalFile.readBytes()
        withClue("Canonical markers.json must be non-empty") {
            canonicalBytes.isNotEmpty() shouldBe true
        }
        val canonicalSha256 = sha256Hex(canonicalBytes)

        PLATFORM_MARKERS_JSON_PATHS.forEach { relativePath ->
            val file = File(repoRoot, relativePath)
            withClue("Expected markers.json at ${file.path}") {
                file.isFile shouldBe true
            }
            val bytes = file.readBytes()
            withClue("markers.json at $relativePath must be non-empty") {
                bytes.isNotEmpty() shouldBe true
            }
            withClue("markers.json at $relativePath must match canonical $CANONICAL_MARKERS_JSON_PATH") {
                sha256Hex(bytes) shouldBe canonicalSha256
                bytes.contentEquals(canonicalBytes) shouldBe true
            }
        }
    }
}) {
    private companion object {
        const val IOS_PROJECT_YML_PATH = "iosApp/project.yml"
        const val IOS_PRIVACY_INFO_PATH = "iosApp/iosApp/PrivacyInfo.xcprivacy"
        const val CANONICAL_MARKERS_JSON_PATH = "statics/map/markers.json"
        const val ANDROID_MARKERS_JSON_PATH = "modules/feature/map/impl/src/main/assets/markers.json"
        const val IOS_MARKERS_JSON_PATH = "iosApp/iosApp/markers.json"
        const val ANDROID_MANIFEST_PATH = "modules/app/src/main/AndroidManifest.xml"
        const val FILE_PATHS_XML_PATH = "modules/app/src/main/res/xml/file_paths.xml"
        const val PLATFORM_SHARE_ANDROID_PATH =
            "modules/shared/src/androidMain/kotlin/kekmech/ru/shared/platform/PlatformShare.android.kt"
        const val APP_LAYOUT_DIR_PATH = "modules/app/src/main/res/layout"

        const val USER_DEFAULTS_API_CATEGORY = "NSPrivacyAccessedAPICategoryUserDefaults"
        const val USER_DEFAULTS_REASON_CODE = "CA92.1"

        const val FILE_PROVIDER_CLASS = "androidx.core.content.FileProvider"
        const val FILE_PROVIDER_PATHS_META = "android.support.FILE_PROVIDER_PATHS"
        const val AD_ID_PERMISSION = "android.permission.ACCESS_ADSERVICES_AD_ID"
        const val EXPECTED_SHARED_CACHE_DIR = "shared"

        val REQUIRED_LOCALIZATIONS = setOf("ru", "en")
        val REQUIRED_URL_SCHEMES = setOf("mpeihub", "mpeix")
        val REQUIRED_IOS_USAGE_KEYS = listOf(
            "NSCameraUsageDescription",
            "NSLocationWhenInUseUsageDescription",
        )
        val PERMISSION_TAG_NAMES = setOf("uses-permission", "uses-permission-sdk-23")
        val LEGACY_LAYOUT_FILES = listOf("activity_main.xml", "fragment_main.xml")
        val PLATFORM_MARKERS_JSON_PATHS = listOf(
            ANDROID_MARKERS_JSON_PATH,
            IOS_MARKERS_JSON_PATH,
        )
        const val HEX_DIGITS = "0123456789abcdef"

        val SHARED_CACHE_DIR_REGEX = Regex("""const\s+val\s+SHARED_CACHE_DIR\s*=\s*"([^"]+)"""")

        fun resolveRepoRoot(): File {
            val startDir = File(System.getProperty("user.dir") ?: ".").absoluteFile.normalize()
            var current: File? = startDir
            while (current != null) {
                if (File(current, IOS_PROJECT_YML_PATH).isFile) {
                    return current
                }
                current = current.parentFile
            }
            error("Could not locate repository root containing $IOS_PROJECT_YML_PATH starting from $startDir")
        }

        fun parseXml(file: File, allowDoctype: Boolean): Element {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", !allowDoctype)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            val builder = factory.newDocumentBuilder()
            if (allowDoctype) {
                builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
            }
            return builder.parse(file).documentElement
        }

        fun childElements(parent: Element): List<Element> {
            val nodes = parent.childNodes
            val result = mutableListOf<Element>()
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                if (node.nodeType == Node.ELEMENT_NODE) {
                    result += node as Element
                }
            }
            return result
        }

        fun plistDictEntries(dict: Element): Map<String, Element> {
            val children = childElements(dict)
            val map = linkedMapOf<String, Element>()
            var index = 0
            while (index + 1 < children.size) {
                val keyElement = children[index]
                val valueElement = children[index + 1]
                if (keyElement.tagName == "key") {
                    map[keyElement.textContent.orEmpty().trim()] = valueElement
                    index += 2
                } else {
                    index += 1
                }
            }
            return map
        }

        fun declaresUserDefaultsReason(dict: Element, apiCategory: String, reasonCode: String): Boolean {
            val entries = plistDictEntries(dict)
            val typeElement = entries["NSPrivacyAccessedAPIType"] ?: return false
            if (typeElement.tagName != "string" || typeElement.textContent.orEmpty().trim() != apiCategory) {
                return false
            }
            val reasonsElement = entries["NSPrivacyAccessedAPITypeReasons"] ?: return false
            if (reasonsElement.tagName != "array") return false
            return childElements(reasonsElement).any { item ->
                item.tagName == "string" && item.textContent.orEmpty().trim() == reasonCode
            }
        }

        fun extractDeeplinkSchemes(appElement: Element): Set<String> {
            val deeplinkActivity = childElements(appElement).firstOrNull { element ->
                val name = element.getAttribute("android:name")
                element.tagName == "activity" && name.endsWith(".DeeplinkActivity")
            } ?: return emptySet()

            return childElements(deeplinkActivity)
                .filter { it.tagName == "intent-filter" }
                .flatMap { filter -> childElements(filter) }
                .filter { it.tagName == "data" }
                .mapNotNull { data -> data.getAttribute("android:scheme").takeIf { it.isNotBlank() } }
                .toSet()
        }

        fun extractYamlListItems(lines: List<String>, key: String): List<String> {
            val keyRegex = Regex("""^(\s*)"?${Regex.escape(key)}"?\s*:(.*)$""")
            val headerIndex = lines.indexOfFirst { line ->
                !line.trimStart().startsWith("#") && keyRegex.matches(line)
            }
            if (headerIndex < 0) return emptyList()

            val match = checkNotNull(keyRegex.matchEntire(lines[headerIndex]))
            val keyIndent = match.groupValues[1].length
            val inlineValue = stripYamlValue(match.groupValues[2])
            if (inlineValue.startsWith("[") && inlineValue.endsWith("]")) {
                return inlineValue
                    .removePrefix("[")
                    .removeSuffix("]")
                    .split(',')
                    .map(::stripYamlValue)
                    .filter { it.isNotEmpty() }
            }

            return collectIndentedListItems(lines, headerIndex + 1, keyIndent)
        }

        fun collectIndentedListItems(lines: List<String>, startIndex: Int, keyIndent: Int): List<String> {
            val items = mutableListOf<String>()
            var index = startIndex
            while (index < lines.size) {
                val line = lines[index]
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    index += 1
                    continue
                }
                val indent = line.indexOfFirst { !it.isWhitespace() }
                if (indent <= keyIndent || !trimmed.startsWith("-")) break
                val itemValue = stripYamlValue(trimmed.removePrefix("-"))
                if (itemValue.isNotEmpty()) {
                    items += itemValue
                }
                index += 1
            }
            return items
        }

        fun hasNonEmptyYamlKey(line: String, key: String): Boolean {
            val regex = Regex("""^\s*"?${Regex.escape(key)}"?\s*:(.*)$""")
            val match = regex.matchEntire(line) ?: return false
            return stripYamlValue(match.groupValues[1]).isNotEmpty()
        }

        fun stripYamlValue(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val quote = trimmed.first()
            if (quote == '"' || quote == '\'') {
                val endIndex = trimmed.indexOf(quote, startIndex = 1)
                if (endIndex > 0) return trimmed.substring(1, endIndex).trim()
            }
            return trimmed.substringBefore('#').trim()
        }

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val result = CharArray(digest.size * 2)
            digest.forEachIndexed { index, raw ->
                val value = raw.toInt() and 0xFF
                result[index * 2] = HEX_DIGITS[value ushr 4]
                result[index * 2 + 1] = HEX_DIGITS[value and 0x0F]
            }
            return String(result)
        }
    }
}
