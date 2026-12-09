package cc.toolcrate.telos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.domain.goals.Goals
import cc.toolcrate.telos.domain.views.TaskItem
import cc.toolcrate.telos.ui.AppState
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.Format
import cc.toolcrate.telos.ui.components.EmptyNote
import cc.toolcrate.telos.ui.components.GroupHeader
import cc.toolcrate.telos.ui.components.PageTitle
import cc.toolcrate.telos.ui.theme.Garamond
import cc.toolcrate.telos.ui.theme.LocalPaper
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun TodayScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val view = state.index.today(state.today)
    val paper = LocalPaper.current
    ListBody {
        // Today opens under Telos's cover, a slim band of its cloth (docs/family-look.md, "The cover").
        item("cover") { cc.toolcrate.telos.ui.components.CoverBand(cc.toolcrate.telos.ui.components.TelosCover, underStatusBar = false) }
        item("title") { PageTitle("Today", subtitle = Format.longDay(state.today, state.today)) }
        item("focus-h") {
            GroupHeader("Focus") {
                if (view.plannedMinutes > 0) {
                    Text(
                        Format.estimate(view.plannedMinutes) + " planned",
                        style = MaterialTheme.typography.labelMedium, color = paper.muted,
                        modifier = Modifier.semantics { contentDescription = Format.estimateSpoken(view.plannedMinutes) + " planned" },
                    )
                }
                TextButton(onClick = { nav.go("plan") }) { Text("Plan") }
            }
        }
        if (view.focus.isEmpty()) {
            item("focus-empty") {
                Text(
                    "Pick a few things that matter today.",
                    fontFamily = Garamond, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.titleMedium,
                    color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        } else {
            taskRows(view.focus, state, vm, nav, selection, keyPrefix = "f")
        }
        if (view.today.isNotEmpty()) {
            header("Also today", "today")
            taskRows(view.today, state, vm, nav, selection, keyPrefix = "t")
        }
        if (view.waiting.isNotEmpty()) {
            header("Check back", "waiting")
            taskRows(view.waiting, state, vm, nav, selection, keyPrefix = "w")
        }
        if (view.earlier.isNotEmpty()) {
            // Left over from earlier days, shown plainly: no red, no count, no reproach.
            item("earlier") {
                GroupHeader("Earlier") {
                    TextButton(onClick = { vm.reschedule(view.earlier.map { it.id }, state.today.toEpochDay()) }) { Text("Move to today") }
                }
            }
            taskRows(view.earlier, state, vm, nav, selection, keyPrefix = "e")
        }
        if (view.focus.isEmpty() && view.today.isEmpty() && view.earlier.isEmpty() && view.waiting.isEmpty()) {
            item("empty") { EmptyNote("Nothing due today.") }
        }
    }
}

/**
 * Plan: pick up to a few tasks for today's Focus. Goal next steps come first (with their why),
 * then what's due, then anything marked Important.
 */
@Composable
fun PlanScreen(state: AppState, vm: AppViewModel, nav: Nav) {
    val paper = LocalPaper.current
    val scope = rememberCoroutineScope()
    val idx = state.index
    val day = state.today.toEpochDay()
    val limit = state.settings.focusSize
    val goals = remember(idx) { Goals(idx, vm.now(), vm.zone()) }
    val steps = goals.active().mapNotNull { s -> s.nextStep?.let { it to s.goal.why } }
    val stepIds = steps.map { it.first.id }.toSet()
    val view = idx.today(state.today)
    val due = (view.focus + view.today + view.earlier + view.waiting).filter { it.id !in stepIds }.distinctBy { it.id }
    val dueIds = due.map { it.id }.toSet()
    val important = idx.openTasks.filter { it.important && it.id !in stepIds && it.id !in dueIds && idx.available(it, day) }
        .sortedWith(idx.dueOrder).take(8).map { idx.item(it) }
    var chosen by remember { mutableStateOf(view.focus.map { it.id }.toSet()) }
    val planned = (steps.map { it.first } + due + important).filter { it.id in chosen }.sumOf { it.task.estimateMinutes ?: 0 }

    @Composable
    fun Candidate(item: TaskItem, why: String?) {
        val on = item.id in chosen
        val full = !on && chosen.size >= limit
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(enabled = !full) { chosen = if (on) chosen - item.id else chosen + item.id }
                .semantics(mergeDescendants = true) {
                    role = Role.Checkbox
                    selected = on
                    stateDescription = if (on) "In Focus" else if (full) "Focus is full" else "Not in Focus"
                }
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(22.dp)
                    .border(1.5.dp, if (full) paper.rule else paper.ink, RoundedCornerShape(6.dp))
                    .background(if (on) paper.ink else Color.Transparent, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (on) Icon(Icons.Default.Check, null, tint = paper.page, modifier = Modifier.size(16.dp))
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(vm.titleFor(item.task, state), style = MaterialTheme.typography.bodyLarge, color = if (full) paper.muted else paper.ink)
                val meta = listOfNotNull(
                    Format.due(item.task.dueDate, item.task.dueMinute, state.today),
                    item.task.estimateMinutes?.let(Format::estimate),
                ).joinToString(" · ")
                if (why != null && why.isNotBlank()) {
                    Text(why, fontFamily = Garamond, fontStyle = FontStyle.Italic, style = MaterialTheme.typography.titleSmall, color = paper.muted)
                } else if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = paper.muted)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BackTitle("Plan", nav)
            Text(
                "Pick up to $limit for Focus. The rest stays where it is.",
                color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (steps.isNotEmpty()) {
                GroupHeader("Next steps")
                steps.forEach { (item, why) -> Candidate(item, why) }
            }
            if (due.isNotEmpty()) {
                GroupHeader("Due")
                due.forEach { Candidate(it, null) }
            }
            if (important.isNotEmpty()) {
                GroupHeader("Important")
                important.forEach { Candidate(it, null) }
            }
            if (steps.isEmpty() && due.isEmpty() && important.isEmpty()) {
                EmptyNote("Nothing to choose from yet. Add a task, or a goal with a next step.")
            }
        }
        Row(
            Modifier.fillMaxWidth().background(paper.card).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${chosen.size} of $limit" + if (planned > 0) " · ${Format.estimate(planned)}" else "",
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                color = paper.muted,
            )
            Button(onClick = {
                scope.launch {
                    val undo = vm.repo.planFocus(chosen, day)
                    vm.notify("Focus set", undo)
                    nav.back()
                }
            }) { Text("Done") }
        }
    }
}

@Composable
fun InboxScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val items = state.index.inbox()
    ListBody {
        item("title") { BackTitle("Inbox", nav) }
        taskRows(items, state, vm, nav, selection, showProject = false, tree = true)
        if (items.isEmpty()) item("empty") { EmptyNote("Your inbox is clear.") }
    }
}

@Composable
fun LaterScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val items = state.index.later()
    ListBody {
        item("title") {
            BackTitle("Later", nav)
            Text("Kept, but out of your lists until you bring them back.", color = LocalPaper.current.muted, modifier = Modifier.padding(horizontal = 20.dp))
        }
        taskRows(items, state, vm, nav, selection)
        if (items.isEmpty()) item("empty") { EmptyNote("Nothing set aside.") }
    }
}

@Composable
fun WaitingScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val items = state.index.waiting()
    ListBody {
        item("title") {
            BackTitle("Waiting", nav)
            Text("Each comes back to Today on its check-back date.", color = LocalPaper.current.muted, modifier = Modifier.padding(horizontal = 20.dp))
        }
        taskRows(items, state, vm, nav, selection, extra = { listOf("No longer waiting" to { vm.viewModelScopeLaunch { vm.repo.setWaiting(it.id, null, null) }; Unit }) })
        if (items.isEmpty()) item("empty") { EmptyNote("Not waiting on anyone.") }
    }
}

@Composable
fun UpcomingScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val paper = LocalPaper.current
    var selectedEpoch by rememberSaveable { mutableStateOf(state.today.toEpochDay()) }
    var weekMode by rememberSaveable { mutableStateOf(true) }
    val selected = LocalDate.ofEpochDay(selectedEpoch)
    val weekStart = selected.with(TemporalAdjusters.previousOrSame(state.settings.weekStart))
    val week = state.index.upcoming(weekStart, 7)
    val counts = week.associate { it.first to it.second.size }

    ListBody {
        item("title") {
            Column {
                PageTitle("Ahead", subtitle = selected.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + selected.year)
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedEpoch -= 7 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                        week.forEach { (date, _) ->
                            val isSel = date == selected
                            val isToday = date == state.today
                            val n = counts[date] ?: 0
                            Column(
                                Modifier
                                    .heightIn(min = 56.dp)
                                    .background(if (isSel) paper.accentSoft else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { selectedEpoch = date.toEpochDay() }
                                    .semantics {
                                        role = Role.Tab
                                        this.selected = isSel
                                        contentDescription = Format.longDay(date, state.today) + (if (isToday) ", today" else "") + ", $n tasks"
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelSmall, color = paper.muted)
                                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, color = if (isToday) paper.accent else paper.ink)
                                Box(Modifier.size(5.dp).background(if (n > 0) paper.muted else Color.Transparent, CircleShape))
                            }
                        }
                    }
                    IconButton(onClick = { selectedEpoch += 7 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(selected = !weekMode, onClick = { weekMode = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Day") }
                        SegmentedButton(selected = weekMode, onClick = { weekMode = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Week") }
                    }
                    if (selected != state.today) {
                        TextButton(onClick = { selectedEpoch = state.today.toEpochDay() }) { Text("Today") }
                    }
                }
            }
        }
        val days = if (weekMode) week else week.filter { it.first == selected }
        days.forEach { (date, items) ->
            if (date.isBefore(state.today) && items.isEmpty()) return@forEach
            item("d-$date") {
                val label = Format.day(date, state.today)
                GroupHeader(label + if (label in setOf("Today", "Tomorrow")) " · " + Format.longDay(date, state.today) else "") {
                    val minutes = items.sumOf { it.task.estimateMinutes ?: 0 }
                    if (minutes > 0) Text(Format.estimate(minutes), style = MaterialTheme.typography.labelMedium, color = paper.muted)
                    TextButton(onClick = { nav.quickAdd(QuickAddTarget(date = date)) }) { Text("Add") }
                }
            }
            taskRows(items, state, vm, nav, selection, keyPrefix = "$date-")
            if (items.isEmpty()) item("empty-$date") { Text("—", color = paper.muted, modifier = Modifier.padding(start = 24.dp, bottom = 4.dp)) }
        }
    }
}
