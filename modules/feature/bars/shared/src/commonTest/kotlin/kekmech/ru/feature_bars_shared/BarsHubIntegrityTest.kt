package kekmech.ru.feature_bars_shared

import kekmech.ru.lib_bars_client.BarsPortalCategory
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_parser.BarsRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BarsHubIntegrityTest {

    @Test
    fun `portal catalog is non empty with unique ids and non blank text`() {
        val catalog = BarsPortalRouter.CATALOG
        assertTrue(catalog.isNotEmpty(), "Portal catalog must not be empty")

        val ids = catalog.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Portal catalog ids must be unique")

        for (entry in catalog) {
            assertTrue(entry.id.isNotBlank(), "Portal entry id must not be blank")
            assertTrue(entry.title.isNotBlank(), "Portal entry ${entry.id} title must not be blank")
            assertTrue(entry.subtitle.isNotBlank(), "Portal entry ${entry.id} subtitle must not be blank")
        }
    }

    @Test
    fun `every portal catalog entry passes url allowlist and resolves safely`() {
        for (entry in BarsPortalRouter.CATALOG) {
            assertTrue(
                BarsPortalRouter.isAllowedPortalUrl(entry.url),
                "Portal entry ${entry.id} failed allowlist check: ${entry.url}",
            )
            assertNotNull(
                BarsPortalRouter.resolveSafeUrl(entry.url),
                "Portal entry ${entry.id} did not resolve safely: ${entry.url}",
            )
        }
    }

    @Test
    fun `every portal category has at least one catalog entry`() {
        for (category in BarsPortalCategory.entries) {
            val entries = BarsPortalRouter.entriesFor(category)
            assertTrue(entries.isNotEmpty(), "Category $category must have at least one entry")
            assertTrue(entries.all { it.category == category })
        }
    }

    @Test
    fun `cheatsheet items are non empty with unique ids and non blank fields`() {
        val items = BarsEmployeeCheatsheet.ITEMS
        assertTrue(items.isNotEmpty(), "Cheatsheet items must not be empty")

        val ids = items.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Cheatsheet item ids must be unique")

        for (item in items) {
            assertTrue(item.id.isNotBlank(), "Cheatsheet item id must not be blank")
            assertTrue(item.section.isNotBlank(), "Cheatsheet item ${item.id} section must not be blank")
            assertTrue(item.title.isNotBlank(), "Cheatsheet item ${item.id} title must not be blank")
            assertTrue(item.summary.isNotBlank(), "Cheatsheet item ${item.id} summary must not be blank")
            assertTrue(item.steps.isNotEmpty(), "Cheatsheet item ${item.id} must have at least one step")
            for ((index, step) in item.steps.withIndex()) {
                assertTrue(step.isNotBlank(), "Cheatsheet item ${item.id} step $index must not be blank")
            }
        }
    }

    @Test
    fun `cheatsheet covers all staff roles and common items`() {
        val rolesPresent = BarsEmployeeCheatsheet.ITEMS.map { it.role }.toSet()

        assertTrue(null in rolesPresent, "Cheatsheet must include common items with role == null")
        for (role in STAFF_ROLES) {
            assertTrue(role in rolesPresent, "Cheatsheet must include items for role $role")
        }
    }

    @Test
    fun `forRole returns only matching role and common items without leakage`() {
        assertEquals(BarsEmployeeCheatsheet.ITEMS, BarsEmployeeCheatsheet.forRole(null))

        for (role in BarsRole.entries) {
            val filtered = BarsEmployeeCheatsheet.forRole(role)
            assertTrue(
                filtered.all { it.role == null || it.role == role },
                "forRole($role) leaked items from another role",
            )
            val expectedIds = BarsEmployeeCheatsheet.ITEMS
                .filter { it.role == null || it.role == role }
                .map { it.id }
                .toSet()
            assertEquals(expectedIds, filtered.map { it.id }.toSet())
        }
    }

    @Test
    fun `search returns forRole for blank and whitespace queries`() {
        for (query in BLANK_QUERIES) {
            assertEquals(
                BarsEmployeeCheatsheet.forRole(null),
                BarsEmployeeCheatsheet.search(query),
                "Blank query '$query' with null role must return all items",
            )
            for (role in STAFF_ROLES) {
                assertEquals(
                    BarsEmployeeCheatsheet.forRole(role),
                    BarsEmployeeCheatsheet.search(query, role),
                    "Blank query '$query' with role $role must return forRole($role)",
                )
            }
        }
    }

    @Test
    fun `search matches core keywords case insensitively`() {
        for (keyword in REQUIRED_SEARCH_KEYWORDS) {
            val lowerResults = BarsEmployeeCheatsheet.search(keyword.lowercase())
            val upperResults = BarsEmployeeCheatsheet.search(keyword.uppercase())

            assertTrue(lowerResults.isNotEmpty(), "Search must find matches for '$keyword'")
            assertEquals(
                lowerResults.map { it.id },
                upperResults.map { it.id },
                "Search for '$keyword' must be case insensitive",
            )
        }
    }

    @Test
    fun `search returns empty list for unknown gibberish query`() {
        val results = BarsEmployeeCheatsheet.search(GIBBERISH_QUERY)
        assertTrue(results.isEmpty(), "Expected no matches for gibberish query '$GIBBERISH_QUERY'")
    }

    @Test
    fun `search scopes results by role filter`() {
        for (role in STAFF_ROLES) {
            val roleOnlyItem = BarsEmployeeCheatsheet.ITEMS.firstOrNull { it.role == role }
            assertNotNull(roleOnlyItem, "Expected at least one cheatsheet item for role $role")

            val scopedMatches = BarsEmployeeCheatsheet.search(roleOnlyItem.title, role)
            assertTrue(
                scopedMatches.any { it.id == roleOnlyItem.id },
                "Scoped search for role $role must find its own item ${roleOnlyItem.id}",
            )
            assertTrue(
                scopedMatches.all { it.role == null || it.role == role },
                "Scoped search for role $role must not return items from other roles",
            )

            val otherRoles = STAFF_ROLES.filter { it != role }
            for (otherRole in otherRoles) {
                val crossRoleMatches = BarsEmployeeCheatsheet.search(roleOnlyItem.title, otherRole)
                assertFalse(
                    crossRoleMatches.any { it.id == roleOnlyItem.id },
                    "Scoped search for role $otherRole must exclude item ${roleOnlyItem.id} of role $role",
                )
            }
        }
    }

    @Test
    fun `catalog and cheatsheet texts contain zero emoji or pictograph codepoints`() {
        for (entry in BarsPortalRouter.CATALOG) {
            assertNoEmoji("catalog:${entry.id}.title", entry.title)
            assertNoEmoji("catalog:${entry.id}.subtitle", entry.subtitle)
        }

        for (item in BarsEmployeeCheatsheet.ITEMS) {
            assertNoEmoji("cheatsheet:${item.id}.section", item.section)
            assertNoEmoji("cheatsheet:${item.id}.title", item.title)
            assertNoEmoji("cheatsheet:${item.id}.summary", item.summary)
            for ((index, step) in item.steps.withIndex()) {
                assertNoEmoji("cheatsheet:${item.id}.steps[$index]", step)
            }
        }
    }

    private fun assertNoEmoji(label: String, text: String) {
        assertFalse(
            containsEmojiOrPictograph(text),
            "Unexpected emoji or pictograph codepoint in $label: '$text'",
        )
    }

    private fun containsEmojiOrPictograph(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            val codePoint = if (
                ch.isHighSurrogate() &&
                index + 1 < text.length &&
                text[index + 1].isLowSurrogate()
            ) {
                val high = ch.code
                val low = text[index + 1].code
                index += 2
                ((high - HIGH_SURROGATE_START) shl SURROGATE_SHIFT) +
                    (low - LOW_SURROGATE_START) +
                    SUPPLEMENTARY_CODEPOINT_OFFSET
            } else {
                index += 1
                ch.code
            }
            if (codePoint in EMOJI_SUPPLEMENTARY_RANGE || codePoint in MISC_SYMBOLS_DINGBATS_RANGE) {
                return true
            }
        }
        return false
    }

    private companion object {
        val STAFF_ROLES: List<BarsRole> = listOf(
            BarsRole.TEACHER,
            BarsRole.CURATOR,
            BarsRole.DEPARTMENT_HEAD,
            BarsRole.GEK,
        )
        val BLANK_QUERIES: List<String> = listOf("", "   ", "\t\n ")
        val REQUIRED_SEARCH_KEYWORDS: List<String> = listOf("2fa", "qr", "ведомост")
        const val GIBBERISH_QUERY: String = "zxqvwjkp_nonexistent_987654"
        const val HIGH_SURROGATE_START: Int = 0xD800
        const val LOW_SURROGATE_START: Int = 0xDC00
        const val SURROGATE_SHIFT: Int = 10
        const val SUPPLEMENTARY_CODEPOINT_OFFSET: Int = 0x10000
        val EMOJI_SUPPLEMENTARY_RANGE: IntRange = 0x1F300..0x1FAFF
        val MISC_SYMBOLS_DINGBATS_RANGE: IntRange = 0x2600..0x27BF
    }
}
