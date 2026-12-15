package cc.toolcrate.telos.domain.views

import cc.toolcrate.telos.domain.model.Completion
import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.GoalStatus
import cc.toolcrate.telos.domain.model.Label
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Section
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import java.time.LocalDate

/** A task with what a row needs to show, and its open subtasks when shown as a tree. */
data class TaskItem(
    val task: Task,
    val labels: List<Label> = emptyList(),
    val project: Project? = null,
    val section: Section? = null,
    val goal: Goal? = null,
    val children: List<TaskItem> = emptyList(),
    val depth: Int = 0,
    val hasReminder: Boolean = false,
    /** Open subtasks / all subtasks, for the "2/5" hint on collapsed or flat rows. */
    val subtasksOpen: Int = 0,
    val subtasksTotal: Int = 0,
    /** Marked Important, or serving an active goal. */
    val important: Boolean = false,
) {
    val id: String get() = task.id

    /** The tree flattened for a list, skipping the children of collapsed tasks. */
    fun flatten(): List<TaskItem> =
        if (task.collapsed) listOf(this) else listOf(this) + children.flatMap { it.flatten() }
}

data class ProjectGroup(val section: Section?, val items: List<TaskItem>)

/**
 * Today, top to bottom: Focus (chosen for today), what's due today, waiting items due a check,
 * and anything from earlier.
 */
data class TodayView(
    val focus: List<TaskItem>,
    val today: List<TaskItem>,
    val waiting: List<TaskItem>,
    val earlier: List<TaskItem>,
)

/** Only work picked for Focus counts against the time set aside for it. */
data class FocusTime(val minutes: Int, val missing: Int, val available: Int?) {
    val fraction: Float? get() = available?.let { (minutes.toFloat() / it).coerceAtMost(1f) }
    val over: Int get() = available?.let { (minutes - it).coerceAtLeast(0) } ?: 0

    companion object {
        const val MAX_MINUTES = 24 * 60

        fun of(picks: List<TaskItem>, available: Int?): FocusTime {
            val estimates = picks.mapNotNull { it.task.estimateMinutes }
            return FocusTime(estimates.sum(), picks.size - estimates.size, available?.takeIf { it in 1..MAX_MINUTES })
        }
    }
}

/** How often a repeating task has been done, and when last. */
data class RepeatHistory(val count: Int, val last: Long?)

data class CompletedEntry(val completion: Completion, val task: Task?, val project: Project?)

/**
 * The in-memory index the screens work from. Built once per snapshot; "live" means not trashed,
 * not deleted, and not in an archived or trashed project.
 */
class Index(val snapshot: Snapshot) {
    val projects: Map<String, Project> = snapshot.projects.filter { it.deletedAt == null }.associateBy { it.id }
    val sections: Map<String, Section> = snapshot.sections.filter { it.deletedAt == null }.associateBy { it.id }
    val labels: Map<String, Label> = snapshot.labels.filter { it.deletedAt == null }.associateBy { it.id }
    val goals: Map<String, Goal> = snapshot.goals.filter { it.deletedAt == null }.associateBy { it.id }
    val labelsByTask: Map<String, List<Label>> = snapshot.taskLabels.filter { it.deletedAt == null }
        .groupBy({ it.taskId }, { labels[it.labelId] }).mapValues { (_, v) -> v.filterNotNull().sortedBy { it.orderKey } }
    private val reminderTasks: Set<String> = snapshot.reminders.filter { it.deletedAt == null }.map { it.taskId }.toSet()

    fun projectLive(id: String): Boolean = projects[id]?.let { it.archivedAt == null && it.trashedAt == null } ?: false

    val liveTasks: List<Task> = snapshot.tasks.filter { it.deletedAt == null && it.trashedAt == null && projectLive(it.projectId) }
    val openTasks: List<Task> = liveTasks.filter { it.completedAt == null }
    val tasksById: Map<String, Task> = snapshot.tasks.associateBy { it.id }
    private val openChildren: Map<String?, List<Task>> = openTasks.groupBy { it.parentId }
    private val liveChildren: Map<String?, List<Task>> = liveTasks.groupBy { it.parentId }

    fun item(t: Task, depth: Int = 0, withChildren: Boolean = false): TaskItem {
        val all = liveChildren[t.id].orEmpty()
        val kids = if (withChildren) openChildren[t.id].orEmpty().sortedBy { it.orderKey }.map { item(it, depth + 1, true) } else emptyList()
        return TaskItem(
            task = t, labels = labelsByTask[t.id].orEmpty(), project = projects[t.projectId],
            section = t.sectionId?.let(sections::get), goal = goalOf(t)?.let(goals::get), children = kids, depth = depth,
            hasReminder = t.id in reminderTasks, subtasksOpen = all.count { it.completedAt == null }, subtasksTotal = all.size,
            important = isImportant(t),
        )
    }

    /** Roots of [tasks] (those whose parent isn't among them) as trees, in list order. */
    fun trees(tasks: List<Task>): List<TaskItem> {
        val ids = tasks.map { it.id }.toSet()
        return tasks.filter { it.parentId == null || it.parentId !in ids }.sortedBy { it.orderKey }.map { item(it, 0, true) }
    }

    /** Marked Important by hand, or serving a goal that's active. */
    fun isImportant(t: Task): Boolean =
        t.important || goalOf(t)?.let { goals[it] }?.let { it.status == GoalStatus.ACTIVE && it.trashedAt == null && it.archivedAt == null } == true

    /** Out of the day-to-day lists: parked in Later, or waiting with no check-back due. */
    fun parked(t: Task, today: Long): Boolean =
        t.later || (t.waitingOn != null && (t.waitingUntil == null || t.waitingUntil > today))

    /** Can be acted on [today]: not parked and not starting later. */
    fun available(t: Task, today: Long): Boolean = !parked(t, today) && (t.startDate == null || t.startDate <= today)

    fun inbox(): List<TaskItem> = trees(openTasks.filter { it.projectId == Project.INBOX_ID && !it.later })

    fun today(today: LocalDate): TodayView {
        val day = today.toEpochDay()
        val focus = openTasks.filter { it.focusOn == day }
        val focusIds = focus.map { it.id }.toSet()
        val rest = openTasks.filter { it.id !in focusIds }
        val waiting = rest.filter { it.waitingOn != null && it.waitingUntil != null && it.waitingUntil <= day && !it.later }
        val due = rest.filter { it.dueDate != null && it.dueDate <= day && available(it, day) && it.waitingOn == null }
        val todays = due.filter { it.dueDate == day }
        return TodayView(
            focus = focus.sortedWith(dayOrder).map { item(it) },
            today = todays.sortedWith(dayOrder).map { item(it) },
            waiting = waiting.sortedBy { it.waitingUntil }.map { item(it) },
            earlier = due.filter { it.dueDate!! < day }.sortedWith(dayOrder).map { item(it) },
        )
    }

    /** Open tasks due on each day from [from] for [days] days (empty days included). Parked tasks are left out. */
    fun upcoming(from: LocalDate, days: Int): List<Pair<LocalDate, List<TaskItem>>> {
        val byDay = openTasks.filter { it.dueDate != null && !it.later && it.waitingOn == null }.groupBy { it.dueDate!! }
        return (0 until days).map { i ->
            val date = from.plusDays(i.toLong())
            date to byDay[date.toEpochDay()].orEmpty().sortedWith(dayOrder).map { item(it) }
        }
    }

    /** Everything in Later, newest first. */
    fun later(): List<TaskItem> = openTasks.filter { it.later }.sortedByDescending { it.updatedAt }.map { item(it) }

    /** Everything waiting on someone, soonest check-back first. */
    fun waiting(): List<TaskItem> = openTasks.filter { it.waitingOn != null && !it.later }
        .sortedWith(compareBy({ it.waitingUntil ?: Long.MAX_VALUE }, { it.orderKey })).map { item(it) }

    fun repeatHistory(taskId: String): RepeatHistory {
        val done = snapshot.completions.filter { it.taskId == taskId && it.deletedAt == null }
        return RepeatHistory(done.size, done.maxOfOrNull { it.completedAt })
    }

    /** Within a day: timed tasks first by time, then Important, then the user's order. */
    val dayOrder: Comparator<Task> = compareBy<Task>(
        { it.dueDate ?: Long.MAX_VALUE },
        { it.dueMinute ?: Int.MAX_VALUE },
        { if (isImportant(it)) 0 else 1 },
        { it.orderKey },
    )

    /** Dated tasks first (soonest), then undated; Important before the rest. */
    val dueOrder: Comparator<Task> get() = dayOrder

    fun project(projectId: String): List<ProjectGroup> {
        val tasks = openTasks.filter { it.projectId == projectId && !it.later }
        val sectionList = snapshot.sections.filter { it.projectId == projectId && it.deletedAt == null && it.archivedAt == null }
            .sortedBy { it.orderKey }
        val sectionIds = sectionList.map { it.id }.toSet()
        // A task whose section was removed shows outside any section.
        val loose = tasks.filter { it.sectionId == null || it.sectionId !in sectionIds }
        return listOf(ProjectGroup(null, trees(loose))) + sectionList.map { s -> ProjectGroup(s, trees(tasks.filter { it.sectionId == s.id })) }
    }

    fun withLabel(labelId: String): List<TaskItem> =
        openTasks.filter { t -> labelsByTask[t.id].orEmpty().any { it.id == labelId } }.sortedWith(dueOrder).map { item(it) }

    /** Projects as a tree (parent before children) with their depth; Inbox excluded. */
    fun projectTree(includeArchived: Boolean = false): List<Pair<Project, Int>> {
        val visible = projects.values.filter { !it.isInbox && it.trashedAt == null && (includeArchived || it.archivedAt == null) }
        val ids = visible.map { it.id }.toSet()
        val byParent = visible.groupBy { it.parentId?.takeIf { p -> p in ids } }
        val out = mutableListOf<Pair<Project, Int>>()
        fun walk(parent: String?, depth: Int) {
            for (p in byParent[parent].orEmpty().sortedBy { it.orderKey }) {
                out += p to depth
                walk(p.id, depth + 1)
            }
        }
        walk(null, 0)
        return out
    }

    /**
     * The goal a task serves: its own link, else its parent task's, else its project's or the
     * nearest linked ancestor project's.
     */
    fun goalOf(task: Task): String? {
        task.goalId?.let { return it }
        var parent = task.parentId?.let(tasksById::get)
        val seen = mutableSetOf(task.id)
        while (parent != null && seen.add(parent.id)) {
            parent.goalId?.let { return it }
            parent = parent.parentId?.let(tasksById::get)
        }
        var project = projects[task.projectId]
        val seenP = mutableSetOf<String>()
        while (project != null && seenP.add(project.id)) {
            project.goalId?.let { return it }
            project = project.parentId?.let(projects::get)
        }
        return null
    }

    fun openCount(projectId: String): Int = openTasks.count { it.projectId == projectId }

    fun completed(): List<CompletedEntry> = snapshot.completions.filter { it.deletedAt == null }
        .sortedByDescending { it.completedAt }
        .map { c -> CompletedEntry(c, tasksById[c.taskId], tasksById[c.taskId]?.let { projects[it.projectId] }) }

    fun trashedTasks(): List<Task> = snapshot.tasks.filter { it.trashedAt != null && it.deletedAt == null }
        .let { trashed ->
            val ids = trashed.map { it.id }.toSet()
            trashed.filter { it.parentId == null || it.parentId !in ids }
        }.sortedByDescending { it.trashedAt }

    fun trashedProjects(): List<Project> = projects.values.filter { it.trashedAt != null }.sortedByDescending { it.trashedAt }

    fun trashedGoals(): List<Goal> = goals.values.filter { it.trashedAt != null && it.deletedAt == null }.sortedByDescending { it.trashedAt }

    fun archivedProjects(): List<Project> = projects.values.filter { it.archivedAt != null && it.trashedAt == null }

    companion object {
        const val TRASH_DAYS = 30

        fun daysLeftInTrash(t: Task, nowMillis: Long): Long = daysLeft(t.trashedAt, nowMillis)

        /** Days until something trashed at [trashedAt] is removed for good. */
        fun daysLeft(trashedAt: Long?, nowMillis: Long): Long {
            val trashed = trashedAt ?: return TRASH_DAYS.toLong()
            return maxOf(0, TRASH_DAYS - (nowMillis - trashed) / 86_400_000L)
        }

    }
}
