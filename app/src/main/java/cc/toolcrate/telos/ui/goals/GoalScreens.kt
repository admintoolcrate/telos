package cc.toolcrate.telos.ui.goals

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.LayoutDirection
import cc.toolcrate.telos.ui.components.Mark
import cc.toolcrate.telos.ui.components.TelosIdentity
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.domain.goals.GoalSummary
import cc.toolcrate.telos.domain.goals.Goals
import cc.toolcrate.telos.domain.goals.Quarter
import cc.toolcrate.telos.domain.model.Goal
import cc.toolcrate.telos.domain.model.GoalKind
import cc.toolcrate.telos.domain.model.GoalStatus
import cc.toolcrate.telos.ui.AppState
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.Format
import cc.toolcrate.telos.ui.components.TaskMark
import cc.toolcrate.telos.ui.components.EmptyNote
import cc.toolcrate.telos.ui.components.GroupHeader
import cc.toolcrate.telos.ui.components.PageTitle
import cc.toolcrate.telos.ui.screens.BackTitle
import cc.toolcrate.telos.ui.screens.ConfirmDialog
import cc.toolcrate.telos.ui.screens.LinkRow
import cc.toolcrate.telos.ui.screens.ListBody
import cc.toolcrate.telos.ui.screens.Nav
import cc.toolcrate.telos.ui.screens.QuickAddTarget
import cc.toolcrate.telos.ui.screens.SelectionHandle
import cc.toolcrate.telos.ui.screens.header
import cc.toolcrate.telos.ui.screens.taskRows
import cc.toolcrate.telos.ui.theme.LocalPaper
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** A quotation, set quietly: a passage with its source underneath in mono. */
@Composable
fun QuoteBlock(q: cc.toolcrate.telos.domain.quotes.Quote, modifier: Modifier = Modifier) {
    val paper = LocalPaper.current
    cc.toolcrate.telos.ui.components.PassageLine(modifier.padding(horizontal = 20.dp, vertical = 8.dp).semantics(mergeDescendants = true) {}) {
        Column {
            Text("“${q.text}”", style = cc.toolcrate.telos.ui.theme.PassageStyle, color = paper.ink)
            Text(q.citation, style = cc.toolcrate.telos.ui.theme.Meta, color = paper.muted, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** "4 things done this month · last on Tuesday", or a quiet prompt when nothing yet. */
private fun ongoingLine(s: GoalSummary, today: LocalDate, zone: ZoneId): String {
    val last = s.lastDone?.let { Format.day(LocalDate.ofInstant(Instant.ofEpochMilli(it), zone), today) }
    return when {
        s.recentDone > 0 -> "${s.recentDone} done in the last 30 days" + (last?.let { " · last $it" } ?: "")
        last != null -> "Last done $last"
        else -> "Nothing done for it yet"
    }
}

/** Measured from the end of the app's today, not the wall clock, so a screen agrees with its date. */
private fun goals(state: AppState): Goals {
    val zone = state.zone
    return Goals(state.index, state.today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1, zone)
}

/** A Finish goal's progress as tally ticks. The numbers are there for TalkBack and beside it. */
@Composable
fun GoalTicks(done: Int, total: Int, modifier: Modifier = Modifier) {
    val fraction = if (total == 0) 0f else done.toFloat() / total
    cc.toolcrate.telos.ui.components.TickBar(
        fraction,
        modifier.semantics { contentDescription = if (total == 0) "No tasks yet" else "$done of $total tasks done" },
    )
}

@Composable
private fun Why(text: String, maxLines: Int = Int.MAX_VALUE) {
    if (text.isBlank()) return
    // A goal's reason is a passage: the accent line runs down its left side.
    cc.toolcrate.telos.ui.components.PassageLine(Modifier.padding(top = 6.dp)) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = LocalPaper.current.muted, maxLines = maxLines)
    }

}

/** A goal in the list: title, its reason, the next step, mono meta, and ticks across the foot. A hairline below. */
@Composable
private fun GoalCard(s: GoalSummary, state: AppState, vm: AppViewModel, nav: Nav) {
    val paper = LocalPaper.current
    val title = vm.goalTitle(s.goal, state)
    Column(
        Modifier.fillMaxWidth()
            .clickable { nav.openGoal(s.goal.id) }
            .semantics(mergeDescendants = true) { role = Role.Button },
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = paper.ink, modifier = Modifier.weight(1f))
                if (!s.ongoing && s.total > 0) {
                    Text("${s.done}/${s.total}", style = cc.toolcrate.telos.ui.theme.Meta, color = paper.muted, modifier = Modifier.padding(start = 12.dp, top = 3.dp))
                }
            }
            Why(s.goal.why, maxLines = 2)
            s.nextStep?.let { Text("Next: " + vm.titleFor(it.task, state), style = MaterialTheme.typography.bodyMedium, color = paper.ink, modifier = Modifier.padding(top = 8.dp)) }
            s.goal.targetDate?.takeIf { !s.ongoing }?.let { Text("by " + Format.day(LocalDate.ofEpochDay(it), state.today).lowercase(), style = cc.toolcrate.telos.ui.theme.Meta, color = paper.muted, modifier = Modifier.padding(top = 6.dp)) }
            if (s.ongoing) Text(ongoingLine(s, state.today, state.zone), style = MaterialTheme.typography.bodySmall, color = paper.muted, modifier = Modifier.padding(top = 6.dp))
            if (!s.ongoing) GoalTicks(s.done, s.total, Modifier.padding(top = 12.dp))
        }
        androidx.compose.material3.HorizontalDivider(color = paper.hairline)
    }
}

@Composable
fun GoalsScreen(state: AppState, vm: AppViewModel, nav: Nav) {
    val g = goals(state)
    val visible = g.visible().map(g::summary)
    val quarter = Quarter.of(state.today)
    val reviewDue = state.settings.lastReviewQuarter != quarter.toString() && visible.isNotEmpty() && state.today.plusDays(21) > quarter.end
    ListBody {
        item("title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { PageTitle("Goals", subtitle = "The why behind the work") }
                TextButton(onClick = { nav.go("goaledit/new") }, modifier = Modifier.padding(end = 8.dp)) { Text("New goal") }
            }
        }
        if (state.settings.quotes) item("quote") { QuoteBlock(cc.toolcrate.telos.domain.quotes.Quotes.goals) }
        item("links") {
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { nav.go("next") }, label = { Text("Next steps") })
                AssistChip(onClick = { nav.go("review") }, label = { Text(if (reviewDue) "Quarterly review · ${quarter.label}" else "Quarterly review") })
            }
        }
        val byStatus = visible.groupBy { it.goal.status }
        for ((status, label) in listOf(GoalStatus.ACTIVE to "Active", GoalStatus.PAUSED to "Paused", GoalStatus.ACHIEVED to "Achieved")) {
            val list = byStatus[status].orEmpty()
            if (list.isEmpty()) continue
            if (byStatus.size > 1 || status != GoalStatus.ACTIVE) header(label, "s$status")
            list.forEach { s -> item(s.goal.id) { GoalCard(s, state, vm, nav) } }
        }
        if (visible.isEmpty()) item("empty") { EmptyNote("A goal is a reason for the work. Name one, say why it matters, and link the projects that serve it.") }
    }
}

@Composable
fun NextStepsScreen(state: AppState, vm: AppViewModel, nav: Nav) {
    val active = goals(state).active()
    val paper = LocalPaper.current
    ListBody {
        item("title") { BackTitle("Next steps", nav) }
        item("sub") { Text("One concrete action for each active goal.", color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp)) }
        active.forEach { s ->
            item(s.goal.id) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(vm.goalTitle(s.goal, state), style = MaterialTheme.typography.titleLarge, modifier = Modifier.clickable { nav.openGoal(s.goal.id) })
                    val step = s.nextStep
                    if (step == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("No next step yet. What's the smallest thing that would move it?", color = paper.muted, modifier = Modifier.weight(1f))
                            TextButton(onClick = { nav.quickAdd(QuickAddTarget(goalId = s.goal.id)) }) { Text("Add one") }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp).semantics(mergeDescendants = true) {},
                        ) {
                            Box(
                                Modifier.size(44.dp).clickable(onClickLabel = "Complete") { vm.complete(step.id) }
                                    .semantics { contentDescription = "Complete ${vm.titleFor(step.task, state)}" },
                                contentAlignment = Alignment.Center,
                            ) { TaskMark(important = true, done = false) }
                            Column(Modifier.weight(1f).clickable { nav.openTask(step.id) }) {
                                Text(vm.titleFor(step.task, state), style = MaterialTheme.typography.bodyLarge)
                                Format.due(step.task.dueDate, step.task.dueMinute, state.today)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = paper.muted) }
                            }
                        }
                    }
                }
            }
        }
        if (active.isEmpty()) item("empty") { EmptyNote("No active goals.") }
    }
}

// Draw through each lazy row so the line follows wrapped text and stops at the last ring.
private fun Modifier.threadLine(
    color: androidx.compose.ui.graphics.Color,
    knot: Boolean = false,
    first: Boolean = false,
    last: Boolean = false,
) = drawBehind {
    val inset = 28.dp.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) inset else size.width - inset
    fun segment(from: Float, to: Float) {
        drawLine(color, Offset(x, from), Offset(x, to), strokeWidth = 1.5.dp.toPx())
    }
    if (!knot) segment(0f, size.height) else {
        if (!first) segment(0f, center.y - 8.dp.toPx())
        if (!last) segment(center.y + 8.dp.toPx(), size.height)
    }
}

@Composable
private fun ThreadHeading(label: String, first: Boolean = false, last: Boolean = false) {
    val accent = LocalPaper.current.accent
    Row(
        Modifier.fillMaxWidth().threadLine(accent, knot = true, first = first, last = last)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mark(TelosIdentity, 16.dp, accent)
        Text(label, style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 12.dp).semantics { heading() })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalDetailScreen(id: String, state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val goal = state.index.goals[id] ?: return EmptyNote("This goal no longer exists.")
    val summaries = goals(state)
    val s = summaries.summary(goal)
    val tasks = summaries.threadTasks(goal, state.today, state.settings.weekStart)
    val paper = LocalPaper.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<String?>(null) }
    ListBody {
        item("title") {
            BackTitle("", nav) { TextButton(onClick = { nav.go("goaledit/${goal.id}") }) { Text("Edit") } }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(vm.goalTitle(goal, state), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                goal.targetDate?.let { Text("By " + Format.longDay(LocalDate.ofEpochDay(it), state.today), style = MaterialTheme.typography.bodySmall, color = paper.muted, modifier = Modifier.padding(top = 4.dp)) }
                if (s.ongoing) {
                    Text(ongoingLine(s, state.today, state.zone), color = paper.muted, modifier = Modifier.padding(top = 16.dp))
                } else if (s.total > 0) {
                    Column(Modifier.padding(top = 16.dp)) {
                        Text("${s.done} of ${s.total} tasks done", color = paper.muted, modifier = Modifier.padding(bottom = 8.dp))
                        cc.toolcrate.telos.ui.components.TickBar(s.progress)
                    }
                }
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Ongoing goals are kept up, not finished, so they have no "Achieved".
                    GoalStatus.entries.filter { !(s.ongoing && it == GoalStatus.ACHIEVED) }.forEach { st ->
                        FilterChip(selected = goal.status == st, onClick = { scope.launch { vm.goals.setStatus(goal.id, st) } },
                            label = { Text(st.name.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
            }
        }
        val line = Modifier.threadLine(paper.accent)
        val note = line.fillMaxWidth().padding(start = 48.dp, end = 20.dp, bottom = 8.dp)
        val row = line.padding(start = 32.dp)
        item("why") {
            ThreadHeading("Why", first = true)
            Text(goal.why.ifBlank { "No reason added yet." }, modifier = note, color = paper.muted)
        }
        item("next") {
            ThreadHeading("Next step")
            if (s.nextStep == null) {
                Text(if (s.open.isEmpty()) "No open tasks." else "No step available yet.", note, color = paper.muted)
                Box(line.fillMaxWidth().padding(start = 36.dp)) {
                    TextButton(onClick = { nav.quickAdd(QuickAddTarget(goalId = goal.id)) }) {
                        Text(if (s.open.isEmpty()) "Add a first step" else "Add a step")
                    }
                }
            }
        }
        s.nextStep?.let { taskRows(listOf(it), state, vm, nav, selection, keyPrefix = "next-", rowModifier = row) }
        item("week") {
            ThreadHeading("This week")
            if (tasks.week.isEmpty()) Text("Nothing due later this week.", note, color = paper.muted)
        }
        taskRows(tasks.week, state, vm, nav, selection, keyPrefix = "week-", rowModifier = row)
        item("today") {
            ThreadHeading("Today", last = true)
            if (tasks.today.isEmpty()) Text("Nothing planned for today.", color = paper.muted,
                modifier = Modifier.padding(start = 48.dp, end = 20.dp))
        }
        taskRows(tasks.today, state, vm, nav, selection, keyPrefix = "today-", rowModifier = Modifier.padding(start = 32.dp))
        item("projects") {
            GroupHeader("Projects") { TextButton(onClick = { dialog = "link" }) { Text("Link") } }
            if (s.projects.isEmpty()) Text("No projects linked yet.", color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp))
            s.projects.forEach { p -> LinkRow(p.name, count = state.index.openCount(p.id)) { nav.openProject(p.id) } }
        }
        header("Open tasks", "open")
        taskRows(s.open, state, vm, nav, selection, tree = true, keyPrefix = "o-", extra = { item ->
            listOf((if (item.task.pinnedNext) "Unpin as next step" else "Pin as next step") to {
                scope.launch {
                    state.index.liveTasks.filter { it.pinnedNext && state.index.goalOf(it) == goal.id && it.id != item.id }
                        .forEach { vm.repo.updateTask(it.copy(pinnedNext = false)) }
                    vm.repo.updateTask(item.task.copy(pinnedNext = !item.task.pinnedNext))
                }
                Unit
            })
        })
        item("actions") {
            FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { nav.quickAdd(QuickAddTarget(goalId = goal.id)) }) { Text("Add task") }
                TextButton(onClick = { scope.launch { vm.goals.archive(goal.id, goal.archivedAt == null) }; if (goal.archivedAt == null) nav.back() }) {
                    Text(if (goal.archivedAt == null) "Archive" else "Unarchive")
                }
                TextButton(onClick = { dialog = "delete" }) { Text("Delete") }
            }
        }
    }
    when (dialog) {
        "link" -> {
            val candidates = state.index.projectTree().map { it.first }
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Link a project") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        if (candidates.isEmpty()) Text("No projects yet.")
                        candidates.forEach { p ->
                            LinkRow(p.name + if (p.goalId == goal.id) "  ✓" else "") {
                                scope.launch { vm.repo.saveProject(p.copy(goalId = if (p.goalId == goal.id) null else goal.id)) }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text("Done") } },
            )
        }
        "delete" -> ConfirmDialog("Delete goal?", "Its projects and tasks stay; they just won't be linked to it. You can restore the goal from the trash.", "Delete",
            onDismiss = { dialog = null }) { scope.launch { vm.goals.trash(goal.id) }; nav.back() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditScreen(id: String?, state: AppState, vm: AppViewModel, nav: Nav) {
    val existing = id?.takeIf { it != "new" }?.let { state.index.goals[it] }
    var title by rememberSaveable(id) { mutableStateOf(existing?.title.orEmpty()) }
    var why by rememberSaveable(id) { mutableStateOf(existing?.why.orEmpty()) }
    var target by rememberSaveable(id) { mutableStateOf(existing?.targetDate) }
    var cover by rememberSaveable(id) { mutableStateOf(existing?.coverTitle.orEmpty()) }
    var kind by rememberSaveable(id) { mutableStateOf(existing?.kind ?: GoalKind.FINISH) }
    var pick by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackTitle(if (existing == null) "New goal" else "Edit goal", nav)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Goal") }, placeholder = { Text(if (kind == GoalKind.FINISH) "Run a marathon" else "Stay fit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = kind == GoalKind.FINISH, onClick = { kind = GoalKind.FINISH }, shape = SegmentedButtonDefaults.itemShape(0, 2, MaterialTheme.shapes.medium)) { Text("Finish") }
                SegmentedButton(selected = kind == GoalKind.ONGOING, onClick = { kind = GoalKind.ONGOING }, shape = SegmentedButtonDefaults.itemShape(1, 2, MaterialTheme.shapes.medium)) { Text("Ongoing") }
            }
            Text(
                if (kind == GoalKind.FINISH) "Has an end: progress, and a day it's done." else "Kept up over time: no finish line, just what you've done lately.",
                style = MaterialTheme.typography.bodySmall, color = LocalPaper.current.muted,
            )
            OutlinedTextField(why, { why = it }, label = { Text("Why it matters") }, placeholder = { Text("To prove to myself I can keep a long promise") },
                minLines = 3, modifier = Modifier.fillMaxWidth())
            if (kind == GoalKind.FINISH) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(target?.let { "Target: " + Format.longDay(LocalDate.ofEpochDay(it), state.today) } ?: "No target date", modifier = Modifier.weight(1f))
                TextButton(onClick = { pick = true }) { Text("Set") }
                if (target != null) TextButton(onClick = { target = null }) { Text("Clear") }
            }
            OutlinedTextField(cover, { cover = it }, label = { Text("Cover title") },
                supportingText = { Text("Shown instead of the goal's name in widgets and notifications.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(enabled = title.isNotBlank(), onClick = {
                scope.launch {
                    if (existing == null) {
                        val g = vm.goals.add(title, why, target.takeIf { kind == GoalKind.FINISH })
                        vm.goals.save(g.copy(kind = kind, coverTitle = cover.trim().ifBlank { null }))
                        nav.back(); nav.openGoal(g.id)
                    } else {
                        vm.goals.save(existing.copy(
                            title = title.trim(), why = why.trim(), kind = kind,
                            targetDate = target.takeIf { kind == GoalKind.FINISH }, coverTitle = cover.trim().ifBlank { null },
                            // An ongoing goal can't be "achieved"; if it was, it's simply active again.
                            status = if (kind == GoalKind.ONGOING && existing.status == GoalStatus.ACHIEVED) GoalStatus.ACTIVE else existing.status,
                            achievedAt = if (kind == GoalKind.ONGOING) null else existing.achievedAt,
                        ))
                        nav.back()
                    }
                }
            }, modifier = Modifier.align(Alignment.End)) { Text("Save") }
        }
    }
    if (pick) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = (target?.let(LocalDate::ofEpochDay) ?: state.today.plusMonths(3)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { pick = false }, confirmButton = {
            TextButton(onClick = { target = picker.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }; pick = false }) { Text("Set") }
        }) { DatePicker(picker) }
    }
}

@Composable
fun ReviewScreen(state: AppState, vm: AppViewModel, nav: Nav) {
    val review = goals(state).review(state.today)
    val paper = LocalPaper.current
    val scope = rememberCoroutineScope()
    var note by rememberSaveable { mutableStateOf("") }
    val notes = state.index.snapshot.reviews.filter { it.deletedAt == null }.sortedByDescending { it.createdAt }
    ListBody {
        item("title") {
            BackTitle("${review.quarter.label} review", nav)
            if (state.settings.quotes) QuoteBlock(cc.toolcrate.telos.domain.quotes.Quotes.review)
            Text(
                "A look back, not a report card. Keep what still matters, rest what doesn't, and change anything that has drifted.",
                color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        header("Achieved this quarter", "achieved")
        if (review.achieved.isEmpty()) item("a-none") { Text("None yet this quarter, and that's fine.", color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp)) }
        review.achieved.forEach { s -> item("a" + s.goal.id) { LinkRow(vm.goalTitle(s.goal, state), sub = s.goal.why.ifBlank { null }) { nav.openGoal(s.goal.id) } } }

        header("Quiet for 30 days or more", "stalled")
        if (review.stalled.isEmpty()) item("s-none") { Text("Every active goal has seen some movement.", color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp)) }
        review.stalled.forEach { s ->
            item("s" + s.goal.id) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(vm.goalTitle(s.goal, state), style = MaterialTheme.typography.titleLarge, modifier = Modifier.clickable { nav.openGoal(s.goal.id) })
                    Why(s.goal.why, 2)
                    Text("Is this still the right goal?", style = MaterialTheme.typography.bodySmall, color = paper.muted, modifier = Modifier.padding(top = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { scope.launch { vm.goals.save(s.goal) }; vm.notify("Kept") }) { Text("Keep") }
                        TextButton(onClick = { scope.launch { vm.goals.setStatus(s.goal.id, GoalStatus.PAUSED) } }) { Text("Pause") }
                        TextButton(onClick = { nav.go("goaledit/${s.goal.id}") }) { Text("Adjust why") }
                        TextButton(onClick = { scope.launch { vm.goals.setStatus(s.goal.id, GoalStatus.ACHIEVED) } }) { Text("Achieved") }
                    }
                }
            }
        }
        if (review.moving.isNotEmpty()) {
            header("Moving", "moving")
            review.moving.forEach { s -> item("m" + s.goal.id) { LinkRow(vm.goalTitle(s.goal, state), sub = "${s.done} of ${s.total} done") { nav.openGoal(s.goal.id) } } }
        }
        if (review.paused.isNotEmpty()) {
            header("Resting", "paused")
            review.paused.forEach { s -> item("p" + s.goal.id) { LinkRow(vm.goalTitle(s.goal, state), sub = "Paused") { nav.openGoal(s.goal.id) } } }
        }
        item("note") {
            GroupHeader("A note to yourself")
            Column(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(note, { note = it }, placeholder = { Text("What would you like to change next quarter?") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    scope.launch {
                        if (note.isNotBlank()) vm.goals.addReview(review.quarter.toString(), note)
                        vm.prefs.update { copy(lastReviewQuarter = review.quarter.toString()) }
                        note = ""
                        vm.notify("Review saved")
                    }
                }, modifier = Modifier.align(Alignment.End).padding(top = 8.dp)) { Text("Finish review") }
            }
        }
        if (notes.isNotEmpty()) {
            header("Earlier notes", "notes")
            notes.forEach { n ->
                item(n.id) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(Quarter.parse(n.quarter)?.label ?: n.quarter, style = MaterialTheme.typography.labelMedium, color = paper.muted)
                        Text(n.note, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

