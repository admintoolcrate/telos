package cc.toolcrate.telos.domain.model

/**
 * Fractional indexing: string keys that sort lexicographically, with a key always available
 * between any two. Reordering writes only the moved row, which merges cleanly across devices.
 *
 * Keys use the digits 0-9A-Za-z (ASCII order) and never end in '0', so there is always room
 * between two keys.
 */
object OrderKeys {
    private const val DIGITS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    private const val BASE = 62

    /** The first key in an empty list. */
    const val FIRST = "V"

    /**
     * A key strictly between [before] and [after]; either may be null for an open end. Never
     * throws: a malformed key counts as an open end, and if [before] isn't below [after] (two
     * phones that each added a task at the end, then merged, hold the same key) the result goes
     * after [before] and the tie is left to the id, as it was; likewise when no key fits between.
     */
    fun between(before: String?, after: String?): String {
        val lowKey = before?.takeIf(::isValid)
        val highKey = after?.takeIf(::isValid)?.takeIf { (lowKey == null || lowKey < it) && hasRoom(lowKey, it) }
        return between0(lowKey, highKey)
    }

    fun isValid(key: String): Boolean =
        key.isNotEmpty() && key.length <= 512 && key.all { DIGITS.indexOf(it) >= 0 }

    /** False when no key fits strictly between: "V" and "V0", or nothing and "0". */
    fun hasRoom(before: String?, after: String): Boolean = after.trimEnd(DIGITS[0]) != (before ?: "")

    private fun between0(before: String?, after: String?): String {
        val sb = StringBuilder()
        var i = 0
        while (true) {
            val lo = before?.getOrNull(i)?.let { DIGITS.indexOf(it) } ?: 0
            // Once we've diverged below `after`, the upper bound is open.
            val hi = if (after != null && sb.toString() == after.substring(0, minOf(i, after.length)) && i < after.length) {
                DIGITS.indexOf(after[i])
            } else {
                BASE
            }
            if (hi - lo > 1) {
                sb.append(DIGITS[(lo + hi) / 2])
                return sb.toString()
            }
            // No room at this position: copy the lower digit and go one deeper.
            sb.append(DIGITS[lo])
            i++
            if (i > 600) return (before ?: "") + DIGITS[BASE / 2]
        }
    }

    /** [n] evenly spread keys after [before] (or from the start). */
    fun sequence(n: Int, before: String? = null): List<String> {
        val out = ArrayList<String>(n)
        var prev = before
        repeat(n) {
            val k = between(prev, null)
            out += k
            prev = k
        }
        return out
    }

}
