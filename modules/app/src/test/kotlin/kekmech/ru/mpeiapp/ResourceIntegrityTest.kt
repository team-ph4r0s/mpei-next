package kekmech.ru.mpeiapp

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

class ResourceIntegrityTest : StringSpec({

    val repoRoot = resolveRepoRoot()

    "no legacy onboarding screenshot files exist under modules feature onboarding" {
        val onboardingDir = File(repoRoot, "modules/feature/onboarding")
        withClue("Expected onboarding directory to exist at ${onboardingDir.path}") {
            onboardingDir.isDirectory shouldBe true
        }

        val violations = onboardingDir.walkTopDown()
            .onEnter { dir -> dir.name != BUILD_DIR_NAME }
            .filter { file ->
                file.isFile && file.nameWithoutExtension in BANNED_ONBOARDING_SCREENSHOTS
            }
            .map { file -> file.toRelativeString(repoRoot) }
            .sorted()
            .toList()

        withClue("Legacy onboarding screenshots found:\n${violations.joinToString("\n")}") {
            violations.shouldBeEmpty()
        }
    }

    "no leaked personal developer surname appears in module source or config files" {
        val modulesDir = File(repoRoot, "modules")
        val target = BANNED_PERSONAL_SURNAME.lowercase(Locale.ROOT)

        val violations = modulesDir.walkTopDown()
            .onEnter { dir -> dir.name != BUILD_DIR_NAME }
            .filter { file -> file.isFile && file.extension.lowercase(Locale.ROOT) in SCANNED_EXTENSIONS }
            .flatMap { file -> findSubstringHits(file, repoRoot, target) }
            .sorted()
            .toList()

        withClue("Banned personal name found:\n${violations.joinToString("\n")}") {
            violations.shouldBeEmpty()
        }
    }

    "no emoji characters appear in UI string resources" {
        val xmlFiles = collectStringXmlFiles(repoRoot)
        withClue("Expected string XML files to exist") {
            xmlFiles.isNotEmpty() shouldBe true
        }

        val violations = xmlFiles.flatMap { file ->
            val relPath = file.toRelativeString(repoRoot)
            parseStringEntries(file).flatMap { entry ->
                findEmojiCodePoints(entry.text).map { codePoint ->
                    val hex = codePoint.toString(HEX_RADIX).uppercase(Locale.ROOT).padStart(MIN_HEX_DIGITS, '0')
                    "$relPath [${entry.key}]: U+$hex"
                }
            }
        }

        withClue("Emoji characters found in string resources:\n${violations.joinToString("\n")}") {
            violations.shouldBeEmpty()
        }
    }

    "no banned marketing slop phrases appear in UI string resources" {
        val xmlFiles = collectStringXmlFiles(repoRoot)
        withClue("Expected string XML files to exist") {
            xmlFiles.isNotEmpty() shouldBe true
        }

        val violations = xmlFiles.flatMap { file ->
            val relPath = file.toRelativeString(repoRoot)
            parseStringEntries(file).flatMap { entry ->
                val normalized = entry.text.lowercase(Locale.ROOT)
                BANNED_SLOP_PHRASES
                    .filter { phrase -> phrase in normalized }
                    .map { phrase -> "$relPath [${entry.key}]: matched \"$phrase\"" }
            }
        }

        withClue("Banned marketing slop found in string resources:\n${violations.joinToString("\n")}") {
            violations.shouldBeEmpty()
        }
    }

    "res_strings_cmp has strict RU and EN parity for strings and plurals when present" {
        val cmpResDir = File(repoRoot, CMP_RESOURCES_PATH)
        if (cmpResDir.isDirectory) {
            val ruFile = File(cmpResDir, "values/strings.xml")
            val enFile = File(cmpResDir, "values-en/strings.xml")
            withClue("Both ${ruFile.path} and ${enFile.path} must exist for parity") {
                ruFile.isFile shouldBe true
                enFile.isFile shouldBe true
            }

            val ruKeys = parseStringKeys(ruFile)
            val enKeys = parseStringKeys(enFile)

            withClue("String keys missing in EN: ${(ruKeys.strings - enKeys.strings).sorted()}") {
                (ruKeys.strings - enKeys.strings).shouldBeEmpty()
            }
            withClue("String keys missing in RU: ${(enKeys.strings - ruKeys.strings).sorted()}") {
                (enKeys.strings - ruKeys.strings).shouldBeEmpty()
            }
            withClue("Plural keys missing in EN: ${(ruKeys.plurals - enKeys.plurals).sorted()}") {
                (ruKeys.plurals - enKeys.plurals).shouldBeEmpty()
            }
            withClue("Plural keys missing in RU: ${(enKeys.plurals - ruKeys.plurals).sorted()}") {
                (enKeys.plurals - ruKeys.plurals).shouldBeEmpty()
            }
        }
    }

    "legacy res_strings maintains RU and EN parity outside documented allowlist" {
        val ruFile = File(repoRoot, LEGACY_RU_STRINGS_PATH)
        val enFile = File(repoRoot, LEGACY_EN_STRINGS_PATH)
        val ruKeys = parseStringKeys(ruFile)
        val enKeys = parseStringKeys(enFile)

        val missingInEn = (ruKeys.strings - enKeys.strings - LEGACY_MISSING_IN_EN_ALLOWLIST).sorted()
        val missingInRu = (enKeys.strings - ruKeys.strings).sorted()
        val pluralsMissingInEn = (ruKeys.plurals - enKeys.plurals).sorted()
        val pluralsMissingInRu = (enKeys.plurals - ruKeys.plurals).sorted()

        withClue("Unexpected legacy string keys missing in EN: $missingInEn") {
            missingInEn.shouldBeEmpty()
        }
        withClue("Unexpected legacy string keys missing in RU: $missingInRu") {
            missingInRu.shouldBeEmpty()
        }
        withClue("Legacy plural keys missing in EN: $pluralsMissingInEn") {
            pluralsMissingInEn.shouldBeEmpty()
        }
        withClue("Legacy plural keys missing in RU: $pluralsMissingInRu") {
            pluralsMissingInRu.shouldBeEmpty()
        }
    }
}) {
    private data class StringEntry(val key: String, val text: String)

    private data class StringKeys(val strings: Set<String>, val plurals: Set<String>)

    private companion object {
        const val BUILD_DIR_NAME = "build"
        const val HEX_RADIX = 16
        const val MIN_HEX_DIGITS = 4

        const val LEGACY_DEFAULT_STRINGS_PATH = "modules/res/strings/src/main/res/values/strings.xml"
        const val LEGACY_RU_STRINGS_PATH = "modules/res/strings/src/main/res/values-ru/strings.xml"
        const val LEGACY_EN_STRINGS_PATH = "modules/res/strings/src/main/res/values-en/strings.xml"
        const val CMP_RESOURCES_PATH = "modules/res/strings_cmp/src/commonMain/composeResources"

        // Encoded as Unicode escapes so this test file itself never trips personal-name checks.
        const val BANNED_PERSONAL_SURNAME = "\u041A\u043E\u043B\u043E\u043C\u0435\u0439\u0446\u0435\u0432"

        val BANNED_ONBOARDING_SCREENSHOTS = setOf(
            "ill_schedule",
            "ill_map",
            "ill_notes",
            "ill_bars",
        )

        val SCANNED_EXTENSIONS = setOf("kt", "xml", "swift", "toml")

        val BANNED_SLOP_PHRASES = listOf(
            "\u0443\u0440\u0430!",
            "\u0432\u0430\u0443!",
            "let's go!",
            "\u043F\u043E\u0435\u0445\u0430\u043B\u0438!",
            "coffee",
            "\u043A\u043E\u0444\u0435",
            "\u043C\u0430\u0433\u0438\u0447\u0435\u0441\u043A\u0438",
            "\u0441\u0443\u043F\u0435\u0440-\u043F\u0440\u0438\u043B\u043E\u0436\u0435\u043D\u0438\u0435",
        )

        // Legacy :res_strings RU/EN parity is now 100%.
        val LEGACY_MISSING_IN_EN_ALLOWLIST: Set<String> = emptySet()

        const val EMOJI_MISC_START = 0x2600
        const val EMOJI_MISC_END = 0x27BF
        const val EMOJI_SUPPLEMENT_START = 0x1F000
        const val EMOJI_SUPPLEMENT_END = 0x1FAFF
        const val VARIATION_SELECTOR_16 = 0xFE0F

        fun resolveRepoRoot(): File {
            var current: File? = File(".").absoluteFile.normalize()
            while (current != null) {
                if (File(current, "settings.gradle").isFile) {
                    return current
                }
                current = current.parentFile
            }
            error("Could not locate repository root containing settings.gradle")
        }

        fun collectStringXmlFiles(repoRoot: File): List<File> {
            val legacyFiles = listOf(
                LEGACY_DEFAULT_STRINGS_PATH,
                LEGACY_RU_STRINGS_PATH,
                LEGACY_EN_STRINGS_PATH,
            ).map { path -> File(repoRoot, path) }.filter { file -> file.isFile }

            val cmpDir = File(repoRoot, CMP_RESOURCES_PATH)
            val cmpFiles = if (cmpDir.isDirectory) {
                cmpDir.listFiles()
                    .orEmpty()
                    .filter { dir -> dir.isDirectory && dir.name.startsWith("values") }
                    .map { dir -> File(dir, "strings.xml") }
                    .filter { file -> file.isFile }
                    .sortedBy { file -> file.path }
            } else {
                emptyList()
            }

            return legacyFiles + cmpFiles
        }

        fun findSubstringHits(file: File, repoRoot: File, lowercaseTarget: String): Sequence<String> {
            val relPath = file.toRelativeString(repoRoot)
            return file.useLines(Charsets.UTF_8) { lines ->
                lines.mapIndexedNotNull { index, line ->
                    if (lowercaseTarget in line.lowercase(Locale.ROOT)) {
                        "$relPath:${index + 1}"
                    } else {
                        null
                    }
                }.toList().asSequence()
            }
        }

        fun findEmojiCodePoints(text: String): List<Int> {
            val hits = mutableListOf<Int>()
            val iterator = text.codePoints().iterator()
            while (iterator.hasNext()) {
                val cp = iterator.nextInt()
                if (isEmojiCodePoint(cp)) {
                    hits += cp
                }
            }
            return hits
        }

        fun isEmojiCodePoint(codePoint: Int): Boolean =
            codePoint in EMOJI_MISC_START..EMOJI_MISC_END ||
                codePoint in EMOJI_SUPPLEMENT_START..EMOJI_SUPPLEMENT_END ||
                codePoint == VARIATION_SELECTOR_16

        fun newSecureDocumentBuilderFactory(): DocumentBuilderFactory =
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                isXIncludeAware = false
                isExpandEntityReferences = false
            }

        fun parseStringEntries(file: File): List<StringEntry> {
            val root: Element = newSecureDocumentBuilderFactory().newDocumentBuilder().parse(file).documentElement
            val children = root.childNodes
            val entries = mutableListOf<StringEntry>()
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val element = node as Element
                val name: String = element.getAttribute("name").orEmpty()
                when (element.tagName) {
                    "string" -> entries += StringEntry(key = name, text = element.textContent.orEmpty())
                    "plurals" -> entries += parsePluralEntries(name, element)
                }
            }
            return entries
        }

        fun parsePluralEntries(name: String, pluralsElement: Element): List<StringEntry> {
            val items = pluralsElement.childNodes
            val result = mutableListOf<StringEntry>()
            for (i in 0 until items.length) {
                val itemNode = items.item(i)
                if (itemNode.nodeType != Node.ELEMENT_NODE) continue
                val item = itemNode as Element
                if (item.tagName == "item") {
                    val quantity: String = item.getAttribute("quantity").orEmpty()
                    result += StringEntry(key = "$name[$quantity]", text = item.textContent.orEmpty())
                }
            }
            return result
        }

        fun parseStringKeys(file: File): StringKeys {
            val root: Element = newSecureDocumentBuilderFactory().newDocumentBuilder().parse(file).documentElement
            val children = root.childNodes
            val strings = mutableSetOf<String>()
            val plurals = mutableSetOf<String>()
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val element = node as Element
                val name: String = element.getAttribute("name").orEmpty()
                when (element.tagName) {
                    "string" -> strings += name
                    "plurals" -> plurals += name
                }
            }
            return StringKeys(strings = strings, plurals = plurals)
        }
    }
}
