package cc.toolcrate.telos.domain.views

/**
 * Where a dragged card lands in a column, and the order keys around that place.
 * Pure, so the board's drag and drop is tested without a screen.
 */
object Drop {
    /**
     * The index to insert at in [order] (the column's tasks, the dragged one left out), given the
     * vertical centres of the cards currently on screen ([centres]; cards scrolled out of view are
     * missing) and the finger's position [y]. The card goes before the first visible card whose
     * centre is below the finger; past the last visible card, it goes right after it.
     */
    fun index(order: List<String>, centres: Map<String, Float>, y: Float): Int {
        var lastVisible = -1
        for ((i, id) in order.withIndex()) {
            val c = centres[id] ?: continue
            if (c > y) return i
            lastVisible = i
        }
        return if (lastVisible >= 0) lastVisible + 1 else order.size
    }

    /** The keys to put the card between at [index]: (key before, key after). */
    fun neighbours(keys: List<String>, index: Int): Pair<String?, String?> {
        val i = index.coerceIn(0, keys.size)
        return keys.getOrNull(i - 1) to keys.getOrNull(i)
    }
}
