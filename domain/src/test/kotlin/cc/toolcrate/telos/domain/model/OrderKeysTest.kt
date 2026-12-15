package cc.toolcrate.telos.domain.model

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class OrderKeysTest {
    @Test
    fun `a key fits between any two`() {
        val keys = mutableListOf(OrderKeys.between(null, null))
        val rnd = Random(7)
        repeat(2000) {
            val i = rnd.nextInt(keys.size + 1)
            val before = keys.getOrNull(i - 1)
            val after = keys.getOrNull(i)
            val k = OrderKeys.between(before, after)
            before?.let { assertTrue(it < k, "$it < $k") }
            after?.let { assertTrue(k < it, "$k < $it") }
            assertTrue(!k.endsWith("0"))
            keys.add(i, k)
        }
        assertTrue(keys == keys.sorted())
        assertTrue(keys.maxOf { it.length } < 40)
    }

    @Test
    fun `repeatedly inserting at the front and back`() {
        var first = OrderKeys.FIRST
        var last = OrderKeys.FIRST
        repeat(300) {
            val f = OrderKeys.between(null, first)
            assertTrue(f < first)
            first = f
            val l = OrderKeys.between(last, null)
            assertTrue(l > last)
            last = l
        }
    }

    @Test
    fun `sequence is increasing`() {
        val s = OrderKeys.sequence(100)
        assertTrue(s == s.sorted() && s.toSet().size == 100)
    }

    @Test
    fun `never throws, whatever the neighbours`() {
        val r = kotlin.random.Random(5)
        val samples = listOf(null, "", "V", "V", "0", "z", "zzz", "a b", "é", "V0", "1", "ZZ", "U")
        repeat(5_000) {
            val a = samples[r.nextInt(samples.size)] ?: OrderKeys.sequence(r.nextInt(1, 4)).last()
            val b = samples[r.nextInt(samples.size)]
            val k = OrderKeys.between(a, b)
            org.junit.jupiter.api.Assertions.assertTrue(OrderKeys.isValid(k)) { "Bad key '$k' between '$a' and '$b'" }
            if (OrderKeys.isValid(a)) org.junit.jupiter.api.Assertions.assertTrue(k > a) { "'$k' not after '$a'" }
            if (OrderKeys.isValid(a) && b != null && OrderKeys.isValid(b) && a < b && OrderKeys.hasRoom(a, b)) {
                org.junit.jupiter.api.Assertions.assertTrue(k < b) { "'$k' not before '$b'" }
            }
        }
    }

    @Test
    fun `two phones that each added at the end can still reorder`() {
        val same = OrderKeys.between("V", null)
        // Moving a task between the two equal keys, and before and after them, all work.
        val k = OrderKeys.between(same, same)
        org.junit.jupiter.api.Assertions.assertTrue(k > same)
        org.junit.jupiter.api.Assertions.assertTrue(OrderKeys.between(null, same) < same)
    }
}
