package cc.toolcrate.telos.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.domain.recurrence.RecurrenceCodec
import cc.toolcrate.telos.domain.recurrence.describe
import cc.toolcrate.telos.domain.views.TaskItem
import cc.toolcrate.telos.ui.Format
import cc.toolcrate.telos.ui.theme.LocalPaper
import java.time.LocalDate

/** What a row can do; each one is also offered to TalkBack as a custom action. */
class RowActions(
    val open: () -> Unit,
    val complete: () -> Unit,
    val toggleCollapse: (() -> Unit)? = null,
    val longPress: (() -> Unit)? = null,
    val toggleImportant: (() -> Unit)? = null,
    val toggleFocus: (() -> Unit)? = null,
    val toggleLater: (() -> Unit)? = null,
    val extra: List<Pair<String, () -> Unit>> = emptyList(),
)

/**
 * The row's mark: a short ink dash, or an accent point for important work (marked by hand, or
 * serving an active goal). Shape as well as colour, so it reads without colour too.
 */
@Composable
fun TaskMark(important: Boolean, done: Boolean, modifier: Modifier = Modifier) {
    val paper = LocalPaper.current
    Box(modifier.size(24.dp), contentAlignment = Alignment.Center) {
        when {
            done -> Icon(Icons.Default.Check, contentDescription = null, tint = paper.muted, modifier = Modifier.size(16.dp))
            important -> Box(Modifier.size(9.dp).background(paper.accent, CircleShape))
            else -> Box(Modifier.width(12.dp).heightIn(min = 2.dp).background(paper.ink, RoundedCornerShape(1.dp)))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TaskRow(
    item: TaskItem,
    today: LocalDate,
    actions: RowActions,
    modifier: Modifier = Modifier,
    showProject: Boolean = true,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    /** Shown in place of the title (private titles). */
    displayTitle: String = item.task.title,
    displayGoal: String? = item.goal?.title,
    trailing: (@Composable () -> Unit)? = null,
) {
    val paper = LocalPaper.current
    val t = item.task
    val day = today.toEpochDay()
    val done = t.completedAt != null
    val due = Format.due(t.dueDate, t.dueMinute, today)
    val rule = t.recurrence?.let(RecurrenceCodec::decode)
    val goalName = displayGoal
    val starts = t.startDate?.takeIf { it > day }?.let { "From " + Format.day(LocalDate.ofEpochDay(it), today) }
    val waiting = t.waitingOn?.let { who -> "Waiting on $who" + (t.waitingUntil?.let { " · " + Format.day(LocalDate.ofEpochDay(it), today) } ?: "") }
    val meta = buildList {
        goalName?.let { add((if (t.focusOn == day) "for · $it" else it) to true) }
        waiting?.let { add(it to false) }
        due?.let { add(it to false) }
        starts?.let { add(it to false) }
        rule?.let { add("↻" to false) }
        t.estimateMinutes?.let { add(Format.estimate(it) to false) }
        if (item.subtasksTotal > 0) add("${item.subtasksTotal - item.subtasksOpen}/${item.subtasksTotal}" to false)
        item.project?.takeIf { showProject && !it.isInbox }?.let { add("#" + it.name to false) }
        item.labels.forEach { add("@" + it.name to false) }
    }
    val spoken = buildString {
        append(displayTitle)
        if (done) append(", done")
        if (item.important) append(", important")
        if (t.focusOn == day) append(", in Focus")
        goalName?.let { append(", for $it") }
        waiting?.let { append(", $it") }
        due?.let { append(", due $it") }
        starts?.let { append(", ${it.lowercase()}") }
        rule?.let { append(", repeats ${it.describe()}") }
        t.estimateMinutes?.let { append(", about ${Format.estimateSpoken(it)}") }
        if (item.hasReminder) append(", has a reminder")
        if (item.subtasksTotal > 0) append(", ${item.subtasksOpen} of ${item.subtasksTotal} subtasks open")
        item.project?.takeIf { showProject && !it.isInbox }?.let { append(", in ${it.name}") }
        if (item.labels.isNotEmpty()) append(", labels ${item.labels.joinToString { it.name }}")
    }
    val customActions = buildList {
        add(CustomAccessibilityAction(if (done) "Reopen" else "Done") { actions.complete(); true })
        actions.toggleFocus?.let { add(CustomAccessibilityAction(if (t.focusOn == day) "Remove from Focus" else "Add to Focus") { it(); true }) }
        actions.toggleImportant?.let { add(CustomAccessibilityAction(if (t.important) "Not important" else "Important") { it(); true }) }
        actions.toggleLater?.let { add(CustomAccessibilityAction(if (t.later) "Back from Later" else "Move to Later") { it(); true }) }
        actions.toggleCollapse?.let { add(CustomAccessibilityAction(if (t.collapsed) "Show subtasks" else "Hide subtasks") { it(); true }) }
        actions.longPress?.let { add(CustomAccessibilityAction("Select") { it(); true }) }
        actions.extra.forEach { (label, f) -> add(CustomAccessibilityAction(label) { f(); true }) }
    }

    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (selected) paper.accentSoft else Color.Transparent)
                .combinedClickable(onClick = actions.open, onLongClick = actions.longPress)
                .clearAndSetSemantics {
                    contentDescription = spoken
                    role = Role.Button
                    if (selectionMode) {
                        this.selected = selected
                        stateDescription = if (selected) "Selected" else "Not selected"
                    }
                    onClick(label = if (selectionMode) "Toggle selection" else "Open") { actions.open(); true }
                    this.customActions = customActions
                }
                .heightIn(min = 52.dp)
                .padding(start = (4 + 20 * item.depth).dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (actions.toggleCollapse != null && item.subtasksOpen > 0) {
                IconButton(onClick = actions.toggleCollapse, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (t.collapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                        contentDescription = null, tint = paper.muted,
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            // Tapping the mark finishes the task, like crossing out a line in a notebook.
            Box(
                Modifier.size(40.dp).combinedClickable(onClick = actions.complete),
                contentAlignment = Alignment.Center,
            ) {
                if (selectionMode) {
                    Box(
                        Modifier.size(20.dp).border(1.5.dp, if (selected) paper.accent else paper.ink, RoundedCornerShape(4.dp))
                            .background(if (selected) paper.accent else Color.Transparent, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Default.Check, null, tint = paper.onAccent, modifier = Modifier.size(14.dp))
                    }
                } else {
                    TaskMark(item.important, done)
                }
            }
            Column(Modifier.weight(1f).padding(start = 4.dp, top = 8.dp)) {
                Text(
                    displayTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (done) paper.muted else paper.ink,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (t.notes.isNotBlank()) {
                    Text(
                        t.notes.lineSequence().first(),
                        style = MaterialTheme.typography.bodySmall, color = paper.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (meta.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 2.dp)) {
                        meta.forEach { (m, isGoal) ->
                            Text(m, style = cc.toolcrate.telos.ui.theme.Meta, color = if (isGoal) paper.accent else paper.muted)
                        }
                    }
                }
            }
            trailing?.invoke()
        }
        HorizontalDivider(color = paper.hairline, thickness = 1.dp, modifier = Modifier.padding(start = (56 + 20 * item.depth).dp))
    }
}
