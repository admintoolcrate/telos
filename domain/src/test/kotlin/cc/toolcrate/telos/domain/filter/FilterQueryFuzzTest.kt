package cc.toolcrate.telos.domain.filter

import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.Label
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.model.TaskLabel
import cc.toolcrate.telos.domain.views.Index
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/**
 * A saved view is typed by hand and then run on every redraw, so neither step may throw, whatever
 * was typed: a bad query is a [FilterQuery.ParseException] with a message, and a good one runs.
 */
class FilterQueryFuzzTest {
    private val words = listOf(
        "today", "tomorrow", "overdue", "od", "no date", "no time", "important", "focus", "waiting", "later",
        "goal", "no goal", "no estimate", "no labels", "recurring", "subtask", "all", "7 days", "next 999 days",
        "0 days", "@phone", "@ph*", "@", "#Work", "#", "##Work", "##", "/Next", "/", "^Ship the book", "^",
        "search:", "search: book", "due: today", "due before: +3d", "due after: -9999d", "due: feb 29",
        "due: 31/2", "created after: yesterday", "created: every day", "due before:", "due:", "due: x",
        "&", "|", "!", "(", ")", "&&", "||", "!!", "()", " ", "é", "🙂", "\"", ":",
    )

    private fun task(i: Int, today: LocalDate) = Task(
        id = "t$i", title = "Task $i", projectId = listOf("inbox", "work", "w2")[i % 3], important = i % 4 == 0,
        dueDate = if (i % 5 == 0) null else today.plusDays((i % 9 - 4).toLong()).toEpochDay(),
        dueMinute = if (i % 2 == 0) 600 else null, later = i % 7 == 0, waitingOn = if (i % 6 == 0) "Alex" else null,
        parentId = if (i % 8 == 1) "t0" else null, goalId = if (i % 10 == 3) "g" else null, focusOn = today.toEpochDay().takeIf { i % 3 == 0 },
        recurrence = null, orderKey = "k$i", createdAt = 1_700_000_000_000L + i * 86_400_000L, updatedAt = 0, deviceId = "d",
    )

    private fun index(today: LocalDate) = Index(
        Snapshot(
            projects = listOf(
                Project("inbox", "Inbox", orderKey = "0", isInbox = true, createdAt = 0, updatedAt = 0, deviceId = "d"),
                Project("work", "Work", goalId = "g", orderKey = "1", createdAt = 0, updatedAt = 0, deviceId = "d"),
                Project("w2", "Clients", parentId = "work", orderKey = "2", createdAt = 0, updatedAt = 0, deviceId = "d"),
            ),
            goals = listOf(Goal("g", "Ship the book", orderKey = "A", createdAt = 0, updatedAt = 0, deviceId = "d")),
            labels = listOf(Label("l", "phone", orderKey = "A", createdAt = 0, updatedAt = 0, deviceId = "d")),
            taskLabels = listOf(TaskLabel("tl", "t1", "l", createdAt = 0, updatedAt = 0, deviceId = "d")),
            tasks = (0 until 40).map { task(it, today) },
        )
    )

    private val days = listOf("2026-03-08", "2026-12-31", "2028-02-29", "2026-01-31").map(LocalDate::parse)

    private fun check(q: String, today: LocalDate, idx: Index) {
        val parsed = FilterQuery.parse(q, today)
        parsed.exceptionOrNull()?.let { e ->
            if (e !is FilterQuery.ParseException) fail<Unit>("\"$q\" failed with $e, not a message")
            return
        }
        try {
            FilterQuery.run(parsed.getOrThrow(), EvalContext(idx, today, ZoneId.of("Europe/London")))
        } catch (e: Throwable) {
            fail<Unit>("Running \"$q\" on $today threw $e")
        }
    }

    @Test
    fun `random queries parse to a result or a message, and run`() {
        val r = Random(99)
        val indexes = days.associateWith(::index)
        repeat(20_000) {
            val q = (0 until r.nextInt(1, 7)).joinToString(listOf(" ", "", " & ", " | ")[r.nextInt(4)]) { words[r.nextInt(words.size)] }
            val day = days[r.nextInt(days.size)]
            check(q, day, indexes.getValue(day))
        }
    }

    @Test
    fun `deep nesting is refused with a message, not a crash`() {
        val day = days[0]
        check("(".repeat(5_000) + "today" + ")".repeat(5_000), day, index(day))
        check("!".repeat(20_000) + "today", day, index(day))
        assertEquals("Too many brackets inside each other", FilterQuery.parse("(".repeat(40) + "today" + ")".repeat(40)).exceptionOrNull()?.filterError()?.message)
        // Ordinary nesting still works.
        assertTrue(FilterQuery.parse("!(today & (important | !(focus | (waiting))))").isSuccess)
    }
}
