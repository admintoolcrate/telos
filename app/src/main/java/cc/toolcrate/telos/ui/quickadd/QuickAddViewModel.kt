package cc.toolcrate.telos.ui.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.toolcrate.telos.data.GoalRepository
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.Repository
import cc.toolcrate.telos.data.TimeSource
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.ReminderSpec
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.model.Task
import cc.toolcrate.telos.domain.model.TaskDraft
import cc.toolcrate.telos.domain.quickadd.Named
import cc.toolcrate.telos.domain.quickadd.NamedSection
import cc.toolcrate.telos.domain.quickadd.ParseContext
import cc.toolcrate.telos.domain.quickadd.ParsedTask
import cc.toolcrate.telos.domain.quickadd.QuickAddParser
import cc.toolcrate.telos.domain.quickadd.Ref
import cc.toolcrate.telos.domain.quickadd.TokenKind
import cc.toolcrate.telos.domain.recurrence.RecurrenceCodec
import cc.toolcrate.telos.domain.time.WallTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import javax.inject.Inject

/** Something picked by hand in the sheet; wins over what the text says. */
sealed interface Pick<out T> {
    data object None : Pick<Nothing>
    data object Cleared : Pick<Nothing>
    data class Value<T>(val value: T) : Pick<T>
}

data class QuickAddState(
    val text: String = "",
    /** Notes carried in from the share sheet (links, long text). */
    val notes: String = "",
    val ignore: Set<Pair<TokenKind, String>> = emptySet(),
    val date: Pick<LocalDate> = Pick.None,
    val time: Pick<LocalTime> = Pick.None,
    val projectId: Pick<String> = Pick.None,
    val important: Pick<Boolean> = Pick.None,
    val focus: Pick<Boolean> = Pick.None,
    /** Where the task goes when nothing else says: the screen it was added from. */
    val defaultProjectId: String = Project.INBOX_ID,
    val defaultSectionId: String? = null,
    val defaultDate: LocalDate? = null,
    val parentId: String? = null,
    val goalId: String? = null,
    /**
     * Capture while the app is locked: `#project`, `/section` and `^goal` stay plain text and the
     * task goes to the Inbox, so the panel never shows (or creates) what exists behind the lock.
     */
    val restricted: Boolean = false,
)

/** The parsed text with the hand-picked values applied: what Save will create. */
data class Preview(
    val parsed: ParsedTask,
    val date: LocalDate?,
    val time: LocalTime?,
    val projectName: String?,
    val projectId: String?,
    val important: Boolean,
    val focus: Boolean,
    val estimateMinutes: Int?,
)

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val repo: Repository,
    private val goals: GoalRepository,
    private val prefs: Prefs,
    private val time: TimeSource,
) : ViewModel() {
    fun today(): LocalDate = LocalDate.now(time.clock())

    private val _state = MutableStateFlow(QuickAddState())
    val state: StateFlow<QuickAddState> = _state.asStateFlow()

    private val snapshot: StateFlow<Snapshot> = repo.snapshot.stateIn(viewModelScope, SharingStarted.Eagerly, Snapshot())

    fun start(projectId: String? = null, sectionId: String? = null, date: LocalDate? = null, parentId: String? = null,
              goalId: String? = null, text: String = "", notes: String = "") {
        _state.value = QuickAddState(
            text = text, notes = notes, defaultProjectId = projectId ?: Project.INBOX_ID, defaultSectionId = sectionId,
            defaultDate = date, parentId = parentId, goalId = goalId,
        )
    }

    fun setRestricted(on: Boolean) = _state.update { it.copy(restricted = on, projectId = if (on) Pick.None else it.projectId) }
    fun setText(text: String) = _state.update { it.copy(text = text) }
    fun dismiss(kind: TokenKind, text: String) = _state.update { it.copy(ignore = it.ignore + (kind to text)) }
    fun pickDate(d: LocalDate?) = _state.update { it.copy(date = d?.let { v -> Pick.Value(v) } ?: Pick.Cleared) }
    fun pickTime(t: LocalTime?) = _state.update { it.copy(time = t?.let { v -> Pick.Value(v) } ?: Pick.Cleared) }
    fun pickProject(id: String) = _state.update { it.copy(projectId = Pick.Value(id)) }
    fun setImportant(on: Boolean) = _state.update { it.copy(important = Pick.Value(on)) }
    fun setFocus(on: Boolean) = _state.update { it.copy(focus = Pick.Value(on)) }

    fun context(s: QuickAddState = _state.value, snap: Snapshot = snapshot.value): ParseContext {
        if (s.restricted) {
            return ParseContext(
                now = LocalDateTime.now(time.clock()), dayFirst = dayFirst(), ignore = s.ignore,
                defaultProjectId = Project.INBOX_ID,
            )
        }
        val live = snap.projects.filter { it.deletedAt == null && it.trashedAt == null && it.archivedAt == null }
        return ParseContext(
            now = LocalDateTime.now(time.clock()),
            projects = live.map { Named(it.id, it.name) },
            sections = snap.sections.filter { it.deletedAt == null }.map { NamedSection(it.id, it.name, it.projectId) },
            labels = snap.labels.filter { it.deletedAt == null }.map { it.name },
            goals = snap.goals.filter { it.deletedAt == null }.map { Named(it.id, it.title) },
            dayFirst = dayFirst(),
            ignore = s.ignore,
            defaultProjectId = s.defaultProjectId,
        )
    }

    fun preview(s: QuickAddState, snap: Snapshot = snapshot.value): Preview {
        val parsed = QuickAddParser.parse(s.text, context(s, snap)).let { p ->
            if (!s.restricted) return@let p
            // Locked: names of projects, sections and goals are kept as text.
            val hidden = p.spans.filter { it.kind in RESTRICTED_KINDS }.map { it.kind to it.text }
            if (hidden.isEmpty()) p else QuickAddParser.parse(s.text, context(s.copy(ignore = s.ignore + hidden), snap))
        }
        val date = when (val d = s.date) {
            is Pick.Value -> d.value
            Pick.Cleared -> null
            Pick.None -> parsed.dueDate ?: s.defaultDate
        }
        val t = when (val v = s.time) {
            is Pick.Value -> v.value
            Pick.Cleared -> null
            Pick.None -> parsed.dueTime
        }
        val projects = snap.projects.associateBy { it.id }
        val (pid, pname) = when (val p = s.projectId) {
            is Pick.Value -> p.value to projects[p.value]?.name
            else -> when (val r = parsed.project) {
                is Ref.Existing -> r.id to r.name
                is Ref.New -> null to r.name
                null -> (if (s.restricted) Project.INBOX_ID else s.defaultProjectId).let { it to projects[it]?.name }
            }
        }
        val important = (s.important as? Pick.Value)?.value ?: parsed.important
        val focus = (s.focus as? Pick.Value)?.value ?: parsed.focus
        return Preview(parsed, date, t, pname, pid, important, focus, parsed.estimateMinutes)
    }

    /** Creates the task, and any new project, section, labels or goal it names. Null if the title is empty. */
    suspend fun save(): Task? {
        val s = _state.value
        val p = preview(s)
        val title = p.parsed.title.ifBlank { return null }
        val projectId = p.projectId ?: repo.addProject((p.parsed.project as Ref.New).name).id
        val sectionId = when (val sec = p.parsed.section) {
            is Ref.Existing -> sec.id
            is Ref.New -> repo.addSection(projectId, sec.name).id
            null -> s.defaultSectionId.takeIf { projectId == s.defaultProjectId }
        }
        val goalId = when (val g = p.parsed.goal) {
            is Ref.Existing -> g.id
            is Ref.New -> goals.add(g.name).id
            null -> s.goalId
        }
        val reminders = buildList<ReminderSpec> {
            addAll(p.parsed.reminders)
            if (isEmpty() && p.time != null) prefs.current().defaultReminder?.let { add(ReminderSpec.Before(it)) }
        }
        val task = repo.addTask(
            TaskDraft(
                title = title, notes = s.notes, projectId = projectId, sectionId = sectionId, parentId = s.parentId, goalId = goalId,
                important = p.important, focusOn = if (p.focus) java.time.LocalDate.now(time.clock()).toEpochDay() else null,
                estimateMinutes = p.estimateMinutes, dueDate = p.date?.toEpochDay(), dueMinute = p.time?.let(WallTime::minuteOf),
                recurrence = p.parsed.recurrence?.let { r -> RecurrenceCodec.encode(if (p.date != null) r.copy(anchor = p.date) else r) },
                labels = p.parsed.labels.map { it.name }, reminders = reminders,
                startDate = p.parsed.startDate?.toEpochDay(), waitingOn = p.parsed.waitingOn,
                waitingUntil = p.parsed.waitingUntil?.toEpochDay(),
            )
        )
        // Ready for the next one, keeping where it goes.
        _state.update { QuickAddState(defaultProjectId = it.defaultProjectId, defaultSectionId = it.defaultSectionId, defaultDate = it.defaultDate, parentId = it.parentId, goalId = it.goalId, restricted = it.restricted) }
        return task
    }

    private fun dayFirst(): Boolean {
        val pattern = (DateFormat.getDateInstance(DateFormat.SHORT, Locale.getDefault()) as? SimpleDateFormat)?.toPattern() ?: return true
        return pattern.indexOf('d') < pattern.indexOf('M')
    }
}

private val RESTRICTED_KINDS = setOf(TokenKind.PROJECT, TokenKind.SECTION, TokenKind.GOAL)
