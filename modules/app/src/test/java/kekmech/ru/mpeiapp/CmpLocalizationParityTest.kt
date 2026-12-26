package kekmech.ru.mpeiapp

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Verifies structural, key, CLDR plural quantity, script, and format placeholder
 * parity between Russian (`values`) and English (`values-en`) CMP string resources.
 */
class CmpLocalizationParityTest : StringSpec({

    val resourcesRoot = File(resolveRepoRoot(), RESOURCES_RELATIVE_PATH)
    val ruDir = File(resourcesRoot, "values")
    val enDir = File(resourcesRoot, "values-en")

    "values and values-en have exact matching non-empty xml file lists" {
        val ruFiles = listXmlFiles(ruDir)
        val enFiles = listXmlFiles(enDir)

        withClue("Expected non-empty XML file list in ${ruDir.path}") {
            ruFiles.shouldNotBeEmpty()
        }
        withClue("Expected non-empty XML file list in ${enDir.path}") {
            enFiles.shouldNotBeEmpty()
        }
        withClue("File lists in values and values-en must match") {
            enFiles.map { it.name } shouldBe ruFiles.map { it.name }
        }
    }

    "all cmp resource xml files parse cleanly without syntax errors" {
        val allFiles = listXmlFiles(ruDir) + listXmlFiles(enDir)
        withClue("Expected XML files under ${resourcesRoot.path}") {
            allFiles.shouldNotBeEmpty()
        }
        allFiles.forEach { file ->
            val doc = parseXml(file)
            withClue("Root element of ${file.path} must be <resources>") {
                doc.documentElement.tagName shouldBe "resources"
            }
        }
    }

    "no duplicate string or plural keys exist within any file or across a locale" {
        val ruParsed = loadLocaleResources(ruDir, "values")
        val enParsed = loadLocaleResources(enDir, "values-en")

        withClue("Duplicate keys or plural quantities found: ${ruParsed.duplicates + enParsed.duplicates}") {
            (ruParsed.duplicates + enParsed.duplicates).shouldBeEmpty()
        }
    }

    "values and values-en have exact string and plural key parity with valid cldr quantities" {
        val ruParsed = loadLocaleResources(ruDir, "values")
        val enParsed = loadLocaleResources(enDir, "values-en")

        val stringsOnlyInRu = (ruParsed.strings.keys - enParsed.strings.keys).sorted()
        val stringsOnlyInEn = (enParsed.strings.keys - ruParsed.strings.keys).sorted()
        withClue("String keys missing in values-en: $stringsOnlyInRu") {
            stringsOnlyInRu.shouldBeEmpty()
        }
        withClue("String keys missing in values: $stringsOnlyInEn") {
            stringsOnlyInEn.shouldBeEmpty()
        }

        val pluralsOnlyInRu = (ruParsed.plurals.keys - enParsed.plurals.keys).sorted()
        val pluralsOnlyInEn = (enParsed.plurals.keys - ruParsed.plurals.keys).sorted()
        withClue("Plural keys missing in values-en: $pluralsOnlyInRu") {
            pluralsOnlyInRu.shouldBeEmpty()
        }
        withClue("Plural keys missing in values: $pluralsOnlyInEn") {
            pluralsOnlyInEn.shouldBeEmpty()
        }

        val quantityMismatches = collectPluralQuantityMismatches(ruParsed.plurals, enParsed.plurals)
        withClue("CLDR plural quantity mismatches: $quantityMismatches") {
            quantityMismatches.shouldBeEmpty()
        }
    }

    "values-en contains zero cyrillic characters in string or plural text values" {
        val enParsed = loadLocaleResources(enDir, "values-en")
        val violations = mutableListOf<String>()

        enParsed.strings.forEach { (key, value) ->
            if (key !in EN_CYRILLIC_ALLOWLIST && CYRILLIC_REGEX.containsMatchIn(value)) {
                violations += "string/$key"
            }
        }
        enParsed.plurals.forEach { (key, items) ->
            if (key !in EN_CYRILLIC_ALLOWLIST) {
                items.forEach { (quantity, value) ->
                    if (CYRILLIC_REGEX.containsMatchIn(value)) {
                        violations += "plurals/$key[$quantity]"
                    }
                }
            }
        }

        withClue("Cyrillic text found in values-en entries: $violations") {
            violations.shouldBeEmpty()
        }
    }

    "format placeholders match between ru and en for all strings and plurals" {
        val ruParsed = loadLocaleResources(ruDir, "values")
        val enParsed = loadLocaleResources(enDir, "values-en")
        val mismatches = mutableListOf<String>()

        ruParsed.strings.forEach { (key, ruValue) ->
            val enValue = enParsed.strings[key] ?: return@forEach
            val ruPlaceholders = extractPlaceholders(ruValue)
            val enPlaceholders = extractPlaceholders(enValue)
            if (ruPlaceholders != enPlaceholders) {
                mismatches += "string/$key: RU=$ruPlaceholders EN=$enPlaceholders"
            }
        }

        ruParsed.plurals.forEach { (key, ruItems) ->
            val enItems = enParsed.plurals[key] ?: return@forEach
            mismatches += collectPluralPlaceholderMismatches(key, ruItems, enItems)
        }

        withClue("Format placeholder mismatches between RU and EN: $mismatches") {
            mismatches.shouldBeEmpty()
        }
    }
}) {
    private data class LocaleResources(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>,
        val duplicates: List<String>,
    )

    private companion object {
        const val RESOURCES_RELATIVE_PATH = "modules/res/strings_cmp/src/commonMain/composeResources"

        val EXPECTED_RU_PLURAL_QUANTITIES = setOf("one", "few", "many", "other")
        val EXPECTED_EN_PLURAL_QUANTITIES = setOf("one", "other")
        val EN_CYRILLIC_ALLOWLIST = emptySet<String>()

        val CYRILLIC_REGEX = Regex("[\\u0400-\\u04FF]")
        val FORMAT_PLACEHOLDER_REGEX = Regex("""%(?:\d+\$)?[-+#0,]*\d*(?:\.\d+)?[sdfoxegcSDFOXEGC]""")

        fun resolveRepoRoot(): File {
            val startDir = File(System.getProperty("user.dir") ?: ".").absoluteFile.normalize()
            val marker = "$RESOURCES_RELATIVE_PATH/values"
            var current: File? = startDir
            while (current != null) {
                if (File(current, marker).isDirectory) {
                    return current
                }
                current = current.parentFile
            }
            error("Could not locate repository root containing $marker starting from $startDir")
        }

        fun listXmlFiles(dir: File): List<File> {
            withClue("Expected directory at ${dir.path}") {
                dir.isDirectory shouldBe true
            }
            return dir.listFiles { file -> file.isFile && file.extension == "xml" }
                .orEmpty()
                .sortedBy { it.name }
        }

        fun parseXml(file: File): Document {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            return factory.newDocumentBuilder().parse(file).also { it.documentElement.normalize() }
        }

        fun loadLocaleResources(dir: File, localeLabel: String): LocaleResources {
            val strings = linkedMapOf<String, String>()
            val plurals = linkedMapOf<String, Map<String, String>>()
            val duplicates = mutableListOf<String>()

            listXmlFiles(dir).forEach { file ->
                val doc = parseXml(file)
                readStringEntries(doc, "$localeLabel/${file.name}", strings, duplicates)
                readPluralEntries(doc, "$localeLabel/${file.name}", plurals, duplicates)
            }
            return LocaleResources(
                strings = strings.toMap(),
                plurals = plurals.toMap(),
                duplicates = duplicates.toList(),
            )
        }

        fun readStringEntries(
            doc: Document,
            sourceLabel: String,
            target: MutableMap<String, String>,
            duplicates: MutableList<String>,
        ) {
            val seenInFile = mutableSetOf<String>()
            doc.documentElement.childElements("string").forEach { element ->
                val name = element.getAttribute("name").trim()
                withClue("Blank <string name> in $sourceLabel") {
                    name.isNotEmpty() shouldBe true
                }
                if (!seenInFile.add(name)) {
                    duplicates += "$sourceLabel: duplicate string '$name' in file"
                } else if (name in target) {
                    duplicates += "$sourceLabel: duplicate string '$name' across locale"
                }
                target[name] = element.textContent
            }
        }

        fun readPluralEntries(
            doc: Document,
            sourceLabel: String,
            target: MutableMap<String, Map<String, String>>,
            duplicates: MutableList<String>,
        ) {
            val seenInFile = mutableSetOf<String>()
            doc.documentElement.childElements("plurals").forEach { element ->
                val name = element.getAttribute("name").trim()
                withClue("Blank <plurals name> in $sourceLabel") {
                    name.isNotEmpty() shouldBe true
                }
                if (!seenInFile.add(name)) {
                    duplicates += "$sourceLabel: duplicate plurals '$name' in file"
                } else if (name in target) {
                    duplicates += "$sourceLabel: duplicate plurals '$name' across locale"
                }
                val items = linkedMapOf<String, String>()
                element.childElements("item").forEach { item ->
                    val quantity = item.getAttribute("quantity").trim()
                    if (quantity in items) {
                        duplicates += "$sourceLabel: duplicate plural quantity '$quantity' in '$name'"
                    }
                    items[quantity] = item.textContent
                }
                target[name] = items.toMap()
            }
        }

        fun Element.childElements(tagName: String): List<Element> {
            val children = childNodes
            val result = mutableListOf<Element>()
            for (index in 0 until children.length) {
                val node = children.item(index)
                if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == tagName) {
                    result += node as Element
                }
            }
            return result
        }

        fun collectPluralQuantityMismatches(
            ruPlurals: Map<String, Map<String, String>>,
            enPlurals: Map<String, Map<String, String>>,
        ): List<String> {
            val mismatches = mutableListOf<String>()
            ruPlurals.forEach { (key, ruItems) ->
                val ruQuantities = ruItems.keys
                if (ruQuantities != EXPECTED_RU_PLURAL_QUANTITIES) {
                    mismatches += "values/plurals/$key: expected $EXPECTED_RU_PLURAL_QUANTITIES got $ruQuantities"
                }
                val enItems = enPlurals[key] ?: return@forEach
                val enQuantities = enItems.keys
                if (enQuantities != EXPECTED_EN_PLURAL_QUANTITIES) {
                    mismatches += "values-en/plurals/$key: expected $EXPECTED_EN_PLURAL_QUANTITIES got $enQuantities"
                }
            }
            return mismatches
        }

        fun collectPluralPlaceholderMismatches(
            key: String,
            ruItems: Map<String, String>,
            enItems: Map<String, String>,
        ): List<String> {
            val mismatches = mutableListOf<String>()
            val sharedQuantities = ruItems.keys.intersect(enItems.keys).sorted()
            sharedQuantities.forEach { quantity ->
                val ruPlaceholders = extractPlaceholders(ruItems.getValue(quantity))
                val enPlaceholders = extractPlaceholders(enItems.getValue(quantity))
                if (ruPlaceholders != enPlaceholders) {
                    mismatches += "plurals/$key[$quantity]: RU=$ruPlaceholders EN=$enPlaceholders"
                }
            }
            val referencePlaceholders = enItems["other"]?.let(::extractPlaceholders)
                ?: ruItems["other"]?.let(::extractPlaceholders)
                ?: return mismatches
            ruItems.forEach { (quantity, value) ->
                val ruPlaceholders = extractPlaceholders(value)
                if (ruPlaceholders != referencePlaceholders) {
                    mismatches += "plurals/$key[ru:$quantity]: got $ruPlaceholders expected $referencePlaceholders"
                }
            }
            return mismatches
        }

        fun extractPlaceholders(value: String): List<String> =
            FORMAT_PLACEHOLDER_REGEX.findAll(value.replace("%%", ""))
                .map { it.value }
                .sorted()
                .toList()
    }
}
