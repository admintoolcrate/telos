package cc.toolcrate.telos.domain.views

import cc.toolcrate.telos.domain.filter.EvalContext
import cc.toolcrate.telos.domain.filter.FilterQuery
import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.Label
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Section
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.model.TaskLabel
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * A heavy user's data: years of tasks, deep subtasks, many projects. Every screen is rebuilt
 * from an [Index] on each change, so building one and reading every view must stay quick. The
 * budget is loose (CI machines are slow); it exists to catch a view that turns quadratic.
 */
class ScaleTest {
    private val today = LocalDate.parse("2026-11-19")

    private fun snapshot(tasks: Int): Snapshot {
        val r = Random(3)
        fun stamp() = r.nextLong(0, 1_000_000)
        val goals = (0 until 30).map { Goal(id = "g$it", title = "g$it", orderKey = "V$it", createdAt = 0, updatedAt = 0, deviceId = "d") }
        val projects = listOf(Project(id = Project.INBOX_ID, name = "Inbox", orderKey = "0", isInbox = true, createdAt = 0, updatedAt = 0, deviceId = "d")) +
            (0 until 300).map {
                Project(id = "p$it", name = "p$it", orderKey = "V$it", parentId = if (it > 10) "p${it % 10}" else null,
                    goalId = if (it % 7 == 0) "g${it % 30}" else null, createdAt = 0, updatedAt = 0, deviceId = "d")
            }
        val sections = (0 until 600).map { Section(id = "s$it", projectId = "p${it % 300}", name = "s", orderKey = "V$it", createdAt = 0, updatedAt = 0, deviceId = "d") }
        val labels = (0 until 60).map { Label(id = "l$it", name = "l$it", orderKey = "V$it", createdAt = 0, updatedAt = 0, deviceId = "d") }
        val list = ArrayList<Task>(tasks)
        repeat(tasks) { i ->
            val project = if (i % 5 == 0) Project.INBOX_ID else "p${r.nextInt(300)}"
            // Every tenth task starts a chain of subtasks under the one before it.
            val parent = if (i % 10 != 0 && i > 0) list[i - 1].id else null
            list += Task(
                id = "t$i", title = "task $i", projectId = parent?.let { p -> list[i - 1].projectId } ?: project,
                parentId = parent, sectionId = if (r.nextInt(3) == 0) "s${r.nextInt(600)}" else null,
                dueDate = if (r.nextBoolean()) today.toEpochDay() + r.nextInt(-400, 60) else null,
                dueMinute = if (r.nextInt(4) == 0) r.nextInt(1440) else null,
                completedAt = if (r.nextInt(3) == 0) stamp() else null, important = r.nextInt(8) == 0,
                later = r.nextInt(20) == 0, waitingOn = if (r.nextInt(30) == 0) "Alex" else null,
                waitingUntil = if (r.nextInt(30) == 0) today.toEpochDay() + r.nextInt(-5, 5) else null,
                orderKey = "V${i.toString(36)}", createdAt = stamp(), updatedAt = stamp(), deviceId = "d",
            )
        }
        val taskLabels = (0 until tasks / 2).map { TaskLabel(id = "tl$it", taskId = "t${r.nextInt(tasks)}", labelId = "l${r.nextInt(60)}", createdAt = 0, updatedAt = 0, deviceId = "d") }
        return Snapshot(projects = projects, sections = sections, labels = labels, goals = goals, tasks = list, taskLabels = taskLabels)
    }

    private fun everyView(s: Snapshot): Int {
        val idx = Index(s)
        var n = idx.today(today).let { it.focus.size + it.today.size + it.earlier.size + it.waiting.size }
        n += idx.upcoming(today, 60).sumOf { it.second.size }
        n += idx.inbox().size + idx.later().size + idx.waiting().size + idx.completed().size
        n += idx.projectTree().sumOf { (p, _) -> idx.openCount(p.id) }
        n += (0 until 300).sumOf { idx.project("p$it").sumOf { g -> g.items.size } }
        n += (0 until 60).sumOf { idx.withLabel("l$it").size }
        val ctx = EvalContext(idx, today, ZoneOffset.UTC)
        for (q in listOf("(today | overdue | next 7 days) & !@l3", "##p1 & important", "search: task 1 & goal")) {
            n += FilterQuery.run(FilterQuery.parse(q, today).getOrThrow(), ctx).size
        }
        return n
    }

    @Test
    fun `twenty thousand tasks build every view quickly`() {
        val s = snapshot(20_000)
        everyView(s) // warm the JIT
        val start = System.nanoTime()
        val n = everyView(s)
        val ms = (System.nanoTime() - start) / 1_000_000
        assertTrue(n > 0)
        assertTrue(ms < 3_000) { "Every view over 20,000 tasks took $ms ms" }
        println("ScaleTest: every view over 20,000 tasks in $ms ms")
    }
}
