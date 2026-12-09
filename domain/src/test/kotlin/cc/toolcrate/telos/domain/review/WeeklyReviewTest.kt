package cc.toolcrate.telos.domain.review

import cc.toolcrate.telos.domain.goals.Goals
import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.views.Index
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

class WeeklyReviewTest {
    private val today = LocalDate.parse("2026-12-07")
    private val now = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    private val day = 86_400_000L
    private val inbox = Project(Project.INBOX_ID, "Inbox", orderKey = "0", isInbox = true, createdAt = 0, updatedAt = 0, deviceId = "d")
    private val work = Project("w", "Work", orderKey = "1", createdAt = 0, updatedAt = 0, deviceId = "d")

    private fun t(id: String, project: String = "w", due: Long? = null, updated: Long = now, later: Boolean = false, goal: String? = null) =
        Task(id = id, title = id, projectId = project, dueDate = due, later = later, goalId = goal, orderKey = id, createdAt = 0, updatedAt = updated, deviceId = "d")

    @Test
    fun `collects inbox, earlier, goals without a step and stale tasks`() {
        val snap = Snapshot(
            projects = listOf(inbox, work),
            goals = listOf(
                Goal("empty", "No steps", orderKey = "a", createdAt = now, updatedAt = now, deviceId = "d"),
                Goal("ok", "Has steps", orderKey = "b", createdAt = now, updatedAt = now, deviceId = "d"),
            ),
            tasks = listOf(
                t("unsorted", project = Project.INBOX_ID),
                t("late", due = today.minusDays(2).toEpochDay()),
                t("dusty", updated = now - 90 * day),
                t("dusty-but-later", updated = now - 90 * day, later = true),
                t("step", goal = "ok"),
            ),
        )
        val idx = Index(snap)
        val r = WeeklyReview.of(idx, Goals(idx, now, ZoneOffset.UTC), today, now)
        assertEquals(listOf("unsorted"), r.inbox.map { it.id })
        assertEquals(listOf("late"), r.earlier.map { it.id })
        assertEquals(listOf("empty"), r.goalsWithoutStep.map { it.goal.id })
        assertEquals(listOf("dusty"), r.stale.map { it.id })
    }

    @Test
    fun `an empty week is clear`() {
        val idx = Index(Snapshot(projects = listOf(inbox)))
        assertTrue(WeeklyReview.of(idx, Goals(idx, now, ZoneOffset.UTC), today, now).clear)
    }
}
