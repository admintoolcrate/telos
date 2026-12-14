package cc.toolcrate.telos.domain.io

import cc.toolcrate.telos.domain.model.Reminder
import cc.toolcrate.telos.domain.model.ReminderKind
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.random.Random

/**
 * Two phones merging each other's backups must end up the same whichever merges first, and
 * merging again must change nothing. Random copies share ids, times and devices on purpose, so
 * ties (even full ties with different content) and tombstones come up often.
 */
class MergePropertyTest {
    private fun task(r: Random, id: Int) = Task(
        id = "t$id", title = listOf("a", "b", "c")[r.nextInt(3)], orderKey = "V",
        completedAt = if (r.nextBoolean()) 5L else null,
        createdAt = 0, updatedAt = r.nextLong(1, 4), deviceId = listOf("A", "B")[r.nextInt(2)],
        deletedAt = if (r.nextInt(4) == 0) 3L else null,
    )

    private fun reminder(r: Random, id: Int) = Reminder(
        id = "r$id", taskId = "t$id", kind = ReminderKind.BEFORE, minutesBefore = 10,
        lastFiredFor = if (r.nextBoolean()) 100L else null,
        createdAt = 0, updatedAt = r.nextLong(1, 3), deviceId = listOf("A", "B")[r.nextInt(2)],
    )

    private fun copy(r: Random) = Snapshot(
        tasks = (0 until 12).filter { r.nextInt(3) > 0 }.map { task(r, it) },
        reminders = (0 until 6).filter { r.nextBoolean() }.map { reminder(r, it) },
    )

    private fun Snapshot.key() = tasks.sortedBy { it.id } to reminders.sortedBy { it.id }

    @Test
    fun `order doesn't matter and merging twice changes nothing`() {
        val r = Random(7)
        repeat(5_000) {
            val a = copy(r)
            val b = copy(r)
            val ab = Merge.merge(a, b).snapshot
            val ba = Merge.merge(b, a).snapshot
            assertEquals(ab.key(), ba.key()) { "merge(a, b) != merge(b, a)\na=$a\nb=$b" }
            assertEquals(ab.key(), Merge.merge(ab, b).snapshot.key())
            assertEquals(ab.key(), Merge.merge(ab, ab).snapshot.key())
            val c = copy(r)
            assertEquals(Merge.merge(ab, c).snapshot.key(), Merge.merge(a, Merge.merge(b, c).snapshot).snapshot.key())
        }
    }
}
