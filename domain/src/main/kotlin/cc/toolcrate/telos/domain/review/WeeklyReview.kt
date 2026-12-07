package cc.toolcrate.telos.domain.review

import cc.toolcrate.telos.domain.goals.GoalSummary
import cc.toolcrate.telos.domain.goals.Goals
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.views.Index
import cc.toolcrate.telos.domain.views.TaskItem
import java.time.LocalDate

/**
 * The five-minute weekly review: clear the Inbox, settle what's left from earlier, give every
 * active goal a next step, and decide on tasks nobody has touched in a while.
 */
data class WeeklyReview(
    val inbox: List<TaskItem>,
    val earlier: List<TaskItem>,
    val goalsWithoutStep: List<GoalSummary>,
    /** Open, not parked, untouched for [STALE_DAYS] days. */
    val stale: List<TaskItem>,
) {
    val clear: Boolean get() = inbox.isEmpty() && earlier.isEmpty() && goalsWithoutStep.isEmpty() && stale.isEmpty()

    companion object {
        const val STALE_DAYS = 60

        fun of(index: Index, goals: Goals, today: LocalDate, nowMillis: Long): WeeklyReview {
            val day = today.toEpochDay()
            val cutoff = nowMillis - STALE_DAYS * 86_400_000L
            return WeeklyReview(
                inbox = index.openTasks.filter { it.projectId == Project.INBOX_ID && !index.parked(it, day) && it.parentId == null }.map { index.item(it) },
                earlier = index.today(today).earlier,
                goalsWithoutStep = goals.active().filter { it.nextStep == null },
                stale = index.openTasks.filter {
                    !index.parked(it, day) && it.updatedAt < cutoff && it.recurrence == null && (it.dueDate == null || it.dueDate < day)
                }.sortedBy { it.updatedAt }.map { index.item(it) },
            )
        }
    }
}
