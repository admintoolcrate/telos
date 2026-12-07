package cc.toolcrate.telos.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.domain.goals.Goals
import cc.toolcrate.telos.domain.review.WeeklyReview
import cc.toolcrate.telos.ui.AppState
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.components.EmptyNote
import cc.toolcrate.telos.ui.theme.LocalPaper
import kotlinx.coroutines.launch
import java.time.ZoneId

/** Five minutes, one screen: Inbox, Earlier, goals without a next step, and tasks gone quiet. */
@Composable
fun WeeklyReviewScreen(state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val now = System.currentTimeMillis()
    val r = WeeklyReview.of(state.index, Goals(state.index, now, ZoneId.systemDefault()), state.today, now)
    val paper = LocalPaper.current
    val scope = rememberCoroutineScope()
    ListBody {
        item("title") {
            BackTitle("Weekly review", nav)
            Text("Sort the Inbox, settle what's left, give each goal a next step.", color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp))
        }
        if (r.inbox.isNotEmpty()) {
            header("Inbox", "inbox")
            taskRows(r.inbox, state, vm, nav, selection, showProject = false, keyPrefix = "i")
        }
        if (r.earlier.isNotEmpty()) {
            item("earlier-h") {
                cc.toolcrate.telos.ui.components.GroupHeader("Earlier") {
                    TextButton(onClick = { vm.reschedule(r.earlier.map { it.id }, state.today.toEpochDay()) }) { Text("Move to today") }
                }
            }
            taskRows(r.earlier, state, vm, nav, selection, keyPrefix = "e")
        }
        if (r.goalsWithoutStep.isNotEmpty()) {
            header("Goals without a next step", "goals")
            r.goalsWithoutStep.forEach { s ->
                item("g" + s.goal.id) {
                    Row {
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { LinkRow(vm.goalTitle(s.goal, state)) { nav.openGoal(s.goal.id) } }
                        TextButton(onClick = { nav.quickAdd(QuickAddTarget(goalId = s.goal.id)) }, modifier = Modifier.padding(end = 8.dp)) { Text("Add step") }
                    }
                }
            }
        }
        if (r.stale.isNotEmpty()) {
            header("Untouched for ${WeeklyReview.STALE_DAYS} days", "stale")
            item("stale-note") { Text("Still want these? Keep, move to Later, or delete.", style = MaterialTheme.typography.bodySmall, color = paper.muted, modifier = Modifier.padding(horizontal = 20.dp)) }
            taskRows(r.stale, state, vm, nav, selection, keyPrefix = "s", extra = { item ->
                listOf(
                    "Keep" to { vm.viewModelScopeLaunch { vm.repo.updateTask(item.task) }; Unit },
                    "Delete" to { vm.trash(listOf(item.id)); Unit },
                )
            })
        }
        if (r.clear) item("clear") { EmptyNote("All clear. Nothing to tidy this week.") }
        item("done") {
            Button(onClick = {
                scope.launch { vm.prefs.update { copy(lastWeeklyReview = state.today.toEpochDay()) } }
                vm.notify("Review done")
                nav.back()
            }, modifier = Modifier.padding(20.dp)) { Text("Done") }
        }
    }
}
