package kekmech.ru.feature_schedule_shared

import kotlin.test.Test
import kotlin.test.assertEquals

internal class GroupListExpanderTest {

    @Test
    fun `shared prefix and suffix expand two shorthand groups`() {
        assertEquals(
            listOf("ИЭ-20-24", "ИЭ-21-24"),
            expandMpeiGroups("ИЭ-20,21-24"),
        )
    }

    @Test
    fun `shared prefix and suffix expand three shorthand groups`() {
        assertEquals(
            listOf("ИЭ-20-24", "ИЭ-21-24", "ИЭ-22-24"),
            expandMpeiGroups("ИЭ-20,21,22-24"),
        )
    }

    @Test
    fun `trailing comma item inherits prefix from preceding full group`() {
        assertEquals(
            listOf("А-01-22", "А-02-22"),
            expandMpeiGroups("А-01-22, 02-22"),
        )
    }

    @Test
    fun `semicolon separates independent group clauses`() {
        assertEquals(
            listOf("ЭЛ-01-23", "ИЭ-21-24"),
            expandMpeiGroups("ЭЛ-01-23; ИЭ-21-24"),
        )
    }

    @Test
    fun `single full group is returned as is`() {
        assertEquals(
            listOf("ИЭ-21-24"),
            expandMpeiGroups("ИЭ-21-24"),
        )
    }

    @Test
    fun `duplicate entries after expansion are deduplicated in order`() {
        assertEquals(
            listOf("ИЭ-20-24", "ИЭ-21-24"),
            expandMpeiGroups("ИЭ-20,21-24; ИЭ-20-24, ИЭ-21-24"),
        )
    }

    @Test
    fun `blank and whitespace input returns empty list`() {
        assertEquals(emptyList(), expandMpeiGroups(""))
        assertEquals(emptyList(), expandMpeiGroups("   \t\n  "))
    }

    @Test
    fun `parenthetical annotation is preserved without splitting inside parens`() {
        assertEquals(
            listOf("ИЭ-21-24 (подгр. 1)"),
            expandMpeiGroups("ИЭ-21-24 (подгр. 1)"),
        )
    }
}
