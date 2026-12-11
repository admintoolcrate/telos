package cc.toolcrate.telos.domain.views

import cc.toolcrate.telos.domain.model.OrderKeys
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DropTest {
    private val order = listOf("a", "b", "c", "d")

    @Test
    fun `above the first card, between cards, below the last`() {
        val centres = mapOf("a" to 100f, "b" to 200f, "c" to 300f, "d" to 400f)
        assertEquals(0, Drop.index(order, centres, 50f))
        assertEquals(2, Drop.index(order, centres, 250f))
        assertEquals(4, Drop.index(order, centres, 999f))
    }

    @Test
    fun `cards scrolled out of view above are kept before the drop`() {
        // a and b are above the visible part of the column.
        val centres = mapOf("c" to 40f, "d" to 140f)
        assertEquals(2, Drop.index(order, centres, 10f))
        assertEquals(3, Drop.index(order, centres, 90f))
    }

    @Test
    fun `cards scrolled out of view below don't pull the drop to the end`() {
        val centres = mapOf("a" to 100f, "b" to 200f)
        assertEquals(2, Drop.index(order, centres, 900f))
    }

    @Test
    fun `an empty column, or one with nothing visible`() {
        assertEquals(0, Drop.index(emptyList(), emptyMap(), 10f))
        assertEquals(4, Drop.index(order, emptyMap(), 10f))
    }

    @Test
    fun `neighbours give a key that sorts in place`() {
        val keys = listOf(OrderKeys.between(null, null)).let { k -> k + OrderKeys.between(k[0], null) }.let { k -> k + OrderKeys.between(k[1], null) }
        for (i in 0..keys.size) {
            val (before, after) = Drop.neighbours(keys, i)
            val key = OrderKeys.between(before, after)
            val sorted = (keys + key).sorted()
            assertEquals(i, sorted.indexOf(key), "at $i")
        }
        assertEquals(null to null, Drop.neighbours(emptyList(), 0))
        assertTrue(Drop.neighbours(keys, 99).second == null)
    }
}
