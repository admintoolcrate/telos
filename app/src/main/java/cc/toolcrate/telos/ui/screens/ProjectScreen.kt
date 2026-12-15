package cc.toolcrate.telos.ui.screens

import cc.toolcrate.telos.ui.theme.ScreenTitle
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import cc.toolcrate.telos.domain.views.Drop
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.Section
import cc.toolcrate.telos.domain.model.ViewMode
import cc.toolcrate.telos.domain.views.TaskItem
import cc.toolcrate.telos.ui.AppState
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.components.EmptyNote
import cc.toolcrate.telos.ui.components.GroupHeader
import cc.toolcrate.telos.ui.components.RowActions
import cc.toolcrate.telos.ui.components.TaskRow
import cc.toolcrate.telos.ui.theme.LocalPaper
import cc.toolcrate.telos.ui.theme.LocalReduceMotion
import kotlinx.coroutines.launch

/** A row of the flattened project list: a section header or a task. */
private sealed interface PRow {
    val key: String

    data class Header(val section: Section?) : PRow {
        override val key = "h-" + (section?.id ?: "none")
    }

    data class TaskR(val item: TaskItem, val section: Section?) : PRow {
        override val key = item.id
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectScreen(projectId: String, state: AppState, vm: AppViewModel, nav: Nav, selection: SelectionHandle) {
    val idx = state.index
    val project = idx.projects[projectId] ?: run { EmptyNote("This project no longer exists."); return }
    val groups = idx.project(projectId)
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var sectionDialog by remember { mutableStateOf<Section?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(project.name, style = ScreenTitle, modifier = Modifier.semantics { heading() }) },
            navigationIcon = { IconButton(onClick = nav.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            actions = {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Project options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val board = project.viewMode == ViewMode.BOARD
                    DropdownMenuItem(text = { Text(if (board) "Show as list" else "Show as board") }, onClick = {
                        menu = false
                        scope.launch { vm.repo.saveProject(project.copy(viewMode = if (board) ViewMode.LIST else ViewMode.BOARD)) }
                    })
                    DropdownMenuItem(text = { Text("Add section") }, onClick = { menu = false; dialog = "section" })
                    if (!project.isInbox) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; dialog = "rename" })
                        DropdownMenuItem(text = { Text("Link to a goal") }, onClick = { menu = false; dialog = "goal" })
                        DropdownMenuItem(text = { Text("Archive") }, onClick = {
                            menu = false
                            scope.launch { vm.repo.archiveProject(project.id, true) }
                            vm.notify("Project archived")
                            nav.back()
                        })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; dialog = "delete" })
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = LocalPaper.current.page),
        )
        project.goalId?.let { idx.goals[it] }?.let { goal ->
            TextButton(onClick = { nav.openGoal(goal.id) }, modifier = Modifier.padding(start = 8.dp)) { Text("Towards: ${goal.title}") }
        }
        if (project.viewMode == ViewMode.BOARD) {
            Board(project, groups, state, vm, nav)
        } else {
            ProjectList(project, groups, state, vm, nav, selection, onEditSection = { sectionDialog = it })
        }
    }

    when (dialog) {
        "section" -> NameDialog("New section", onDismiss = { dialog = null }) { name ->
            scope.launch { vm.repo.addSection(project.id, name) }; dialog = null
        }
        "rename" -> NameDialog("Rename project", initial = project.name, onDismiss = { dialog = null }) { name ->
            scope.launch { vm.repo.saveProject(project.copy(name = name)) }; dialog = null
        }
        "delete" -> ConfirmDialog(
            "Delete project?", "“${project.name}” and its tasks move to the trash, where you can restore them for 30 days.", "Delete",
            onDismiss = { dialog = null },
        ) { scope.launch { vm.repo.trashProject(project.id) }; nav.back() }
        "goal" -> GoalPickerDialog(state, current = project.goalId, onDismiss = { dialog = null }) { goalId ->
            scope.launch { vm.repo.saveProject(project.copy(goalId = goalId)) }; dialog = null
        }
    }
    sectionDialog?.let { s ->
        SectionDialog(s, onDismiss = { sectionDialog = null }, onRename = { name ->
            scope.launch { vm.repo.saveSection(s.copy(name = name)) }; sectionDialog = null
        }, onDelete = {
            scope.launch { vm.repo.deleteSection(s.id) }; sectionDialog = null
        })
    }
}

@Composable
private fun ProjectList(
    project: Project,
    groups: List<cc.toolcrate.telos.domain.views.ProjectGroup>,
    state: AppState,
    vm: AppViewModel,
    nav: Nav,
    selection: SelectionHandle,
    onEditSection: (Section) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    fun build(rootsOnly: Boolean): List<PRow> = groups.flatMap { g ->
        val header = if (g.section != null || groups.size > 1) listOf(PRow.Header(g.section)) else emptyList()
        header + (if (rootsOnly) g.items else g.items.flatMap { it.flatten() }).map { PRow.TaskR(it, g.section) }
    }

    // The working order: rebuilt when the data changes, rearranged in place while dragging.
    val working = remember(groups) { mutableStateListOf<PRow>().apply { addAll(build(rootsOnly = false)) } }
    fun reset() { working.clear(); working.addAll(build(rootsOnly = false)) }

    /** Siblings at the top level of the same section, in order. */
    fun rootsIn(rows: List<PRow>, section: Section?) =
        rows.filterIsInstance<PRow.TaskR>().filter { it.section?.id == section?.id && it.item.depth == 0 }

    fun moveBy(item: TaskItem, section: Section?, delta: Int) {
        val roots = rootsIn(build(true), section)
        val i = roots.indexOfFirst { it.key == item.id }
        val j = i + delta
        if (i < 0 || j !in roots.indices) return
        val others = roots.filter { it.key != item.id }
        val before = others.getOrNull(j - 1)?.item?.task?.orderKey
        val after = others.getOrNull(j)?.item?.task?.orderKey
        scope.launch { vm.repo.move(item.id, project.id, section?.id, null, before, after) }
    }

    fun commitDrag() {
        val key = draggingKey ?: return
        val i = working.indexOfFirst { it.key == key }
        val section = working.subList(0, maxOf(i, 0)).filterIsInstance<PRow.Header>().lastOrNull()?.section
        val before = working.subList(0, i).lastOrNull()?.let { (it as? PRow.TaskR)?.item?.task?.orderKey }
        val after = working.subList(i + 1, working.size).firstOrNull()?.let { (it as? PRow.TaskR)?.item?.task?.orderKey }
        scope.launch { vm.repo.move(key, project.id, section?.id, null, before, after) }
    }

    if (working.none { it is PRow.TaskR } && groups.all { it.section == null }) {
        EmptyNote("Nothing here yet. Tap + and type it the way you'd say it.")
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
        items(working.toList(), key = { it.key }) { row ->
            when (row) {
                is PRow.Header -> GroupHeader(row.section?.name ?: "No section") {
                    TextButton(onClick = { nav.quickAdd(QuickAddTarget(projectId = project.id, sectionId = row.section?.id)) }) { Text("Add") }
                    row.section?.let { s ->
                        IconButton(onClick = { onEditSection(s) }) { Icon(Icons.Default.MoreVert, contentDescription = "Section options for ${s.name}") }
                    }
                }
                is PRow.TaskR -> {
                    val item = row.item
                    val dragging = draggingKey == item.id
                    TaskRow(
                        item = item,
                        today = state.today,
                        showProject = false,
                        selectionMode = selection.active,
                        selected = item.id in selection.selected,
                        displayTitle = vm.titleFor(item.task, state),
                        modifier = Modifier
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (dragging) dragOffset else 0f
                                if (dragging && !reduceMotion) { scaleX = 1.02f; scaleY = 1.02f }
                            },
                        actions = RowActions(
                            open = { if (selection.active) selection.toggle(item.id) else nav.openTask(item.id) },
                            complete = { if (selection.active) selection.toggle(item.id) else vm.complete(item.id) },
                            toggleCollapse = if (item.subtasksOpen > 0) ({ vm.toggleCollapsed(item.task) }) else null,
                            longPress = { selection.toggle(item.id) },
                            extra = if (item.depth == 0) listOf("Move up" to { moveBy(item, row.section, -1) }, "Move down" to { moveBy(item, row.section, 1) }) else emptyList(),
                        ),
                        trailing = if (item.depth == 0 && !selection.active) ({
                            // Drag handle: hold and drag to reorder, including into another section.
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .pointerInput(item.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                working.clear(); working.addAll(build(rootsOnly = true))
                                                draggingKey = item.id; dragOffset = 0f
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount.y
                                                val infos = listState.layoutInfo.visibleItemsInfo
                                                val me = infos.firstOrNull { it.key == item.id } ?: return@detectDragGesturesAfterLongPress
                                                val center = me.offset + dragOffset + me.size / 2
                                                val target = infos.firstOrNull { it.key != item.id && center > it.offset && center < it.offset + it.size }
                                                    ?: return@detectDragGesturesAfterLongPress
                                                val from = working.indexOfFirst { it.key == item.id }
                                                val to = working.indexOfFirst { it.key == target.key }
                                                if (from < 0 || to < 0) return@detectDragGesturesAfterLongPress
                                                // Never above the first section header.
                                                if (to == 0 && working[0] is PRow.Header) return@detectDragGesturesAfterLongPress
                                                working.add(to, working.removeAt(from))
                                                dragOffset += me.offset - target.offset
                                            },
                                            onDragEnd = { commitDrag(); draggingKey = null; dragOffset = 0f },
                                            onDragCancel = { draggingKey = null; dragOffset = 0f; reset() },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = null, tint = LocalPaper.current.line)
                            }
                        }) else null,
                    )
                }
            }
        }
    }
}

/**
 * Sections side by side. Cards move by dragging their handle (to another place in the column or
 * to another column), and by the card's menu and TalkBack actions: Move up, Move down, Move to.
 * While dragging, a copy of the card follows the finger, a line marks where it will land, and
 * the board scrolls when the finger nears an edge.
 */
@Composable
private fun Board(
    project: Project,
    groups: List<cc.toolcrate.telos.domain.views.ProjectGroup>,
    state: AppState,
    vm: AppViewModel,
    nav: Nav,
) {
    val paper = LocalPaper.current
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val sections = groups.mapNotNull { it.section }
    val rowState = rememberLazyListState()
    fun colKey(section: Section?) = section?.id ?: "none"

    // Drag state, in root coordinates.
    var dragId by remember { mutableStateOf<String?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var ghostWidth by remember { mutableIntStateOf(0) }
    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    val columnBounds = remember { mutableStateMapOf<String, Rect>() }
    val cardBounds = remember { mutableStateMapOf<String, Rect>() }
    val columnLists = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }

    // Gesture callbacks outlive a composition; they read the latest data through this.
    val latest by rememberUpdatedState(groups)
    val dragged = dragId?.let { id -> groups.firstNotNullOfOrNull { g -> g.items.firstOrNull { it.id == id } } }
    fun orderIn(key: String) = latest.firstOrNull { colKey(it.section) == key }?.items.orEmpty().filter { it.id != dragId }

    /** The column under the finger and the place in it, read fresh from the drag state. */
    fun target(): Pair<String, Int>? {
        if (dragId == null) return null
        // The column under the finger, or the nearest one when it's beside them (past the last column).
        val key = columnBounds.entries.minByOrNull { (_, r) ->
            when {
                pointer.x < r.left -> r.left - pointer.x
                pointer.x > r.right -> pointer.x - r.right
                else -> 0f
            }
        }?.key ?: return null
        val order = orderIn(key)
        return key to Drop.index(order.map { it.id }, order.mapNotNull { i -> cardBounds[i.id]?.let { i.id to it.center.y } }.toMap(), pointer.y)
    }
    val drop = target()
    val targetCol = drop?.first
    val targetIndex = drop?.second

    fun moveTo(itemId: String, section: Section?, index: Int) {
        val keys = latest.firstOrNull { it.section?.id == section?.id }?.items.orEmpty().filter { it.id != itemId }.map { it.task.orderKey }
        val (before, after) = Drop.neighbours(keys, index)
        scope.launch { vm.repo.move(itemId, project.id, section?.id, null, before, after) }
    }

    fun endDrag(commit: Boolean) {
        val id = dragId
        val (key, index) = target() ?: (null to null)
        dragId = null
        if (!commit || id == null || key == null || index == null) return
        val section = latest.mapNotNull { it.section }.firstOrNull { it.id == key }
        val from = latest.firstOrNull { g -> g.items.any { it.id == id } } ?: return
        val fromIndex = from.items.indexOfFirst { it.id == id }
        // Dropped where it was: nothing to write.
        if (colKey(from.section) == key && fromIndex == index) return
        moveTo(id, section, index)
    }

    // Near an edge, scroll the board sideways and the column under the finger up or down.
    LaunchedEffect(dragId) {
        val edge = with(density) { 56.dp.toPx() }
        val step = with(density) { 12.dp.toPx() }
        while (dragId != null) {
            when {
                pointer.x < boardBounds.left + edge -> rowState.scrollBy(-step)
                pointer.x > boardBounds.right - edge -> rowState.scrollBy(step)
            }
            val key = target()?.first
            val col = key?.let { columnBounds[it] }
            val list = key?.let { columnLists[it] }
            if (col != null && list != null) when {
                pointer.y < col.top + edge -> list.scrollBy(-step)
                pointer.y > col.bottom - edge -> list.scrollBy(step)
            }
            kotlinx.coroutines.delay(16)
        }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { boardBounds = it.boundsInRoot() }) {
        LazyRow(
            Modifier.fillMaxSize(), state = rowState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(groups, key = { colKey(it.section) }) { g ->
                val key = colKey(g.section)
                val listState = rememberLazyListState()
                DisposableEffect(key) {
                    columnLists[key] = listState
                    onDispose { columnLists.remove(key); columnBounds.remove(key) }
                }
                val isTarget = dragId != null && targetCol == key
                // Keep the dragged card's column alive while the board scrolls it out of view.
                PinWhile(g.items.any { it.id == dragId })
                Column(
                    Modifier.width(290.dp).fillMaxHeight()
                        .onGloballyPositioned { columnBounds[key] = it.boundsInRoot() }
                        .background(if (isTarget) paper.accentSoft else Color.Transparent, MaterialTheme.shapes.large),
                ) {
                    GroupHeader(g.section?.name ?: "No section") {
                        Text(g.items.size.toString(), color = paper.muted, style = MaterialTheme.typography.labelMedium)
                    }
                    val others = g.items.filter { it.id != dragId }
                    LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(g.items, key = { it.id }) { item ->
                            PinWhile(item.id == dragId)
                            val position = others.indexOfFirst { it.id == item.id }
                            if (isTarget && position >= 0 && position == targetIndex) DropLine()
                            BoardCard(
                                item = item, state = state, vm = vm, nav = nav,
                                faded = item.id == dragId,
                                modifier = Modifier.onGloballyPositioned { cardBounds[item.id] = it.boundsInRoot() },
                                actions = buildList {
                                    val i = g.items.indexOfFirst { it.id == item.id }
                                    if (i > 0) add("Move up" to { moveTo(item.id, g.section, i - 1) })
                                    if (i < g.items.size - 1) add("Move down" to { moveTo(item.id, g.section, i + 1) })
                                    (listOf<Section?>(null) + sections).filter { it?.id != g.section?.id }.forEach { t ->
                                        add("Move to ${t?.name ?: "No section"}" to { moveTo(item.id, t, Int.MAX_VALUE) })
                                    }
                                },
                                onDragStart = { cardTopLeft, cardWidth, at ->
                                    dragId = item.id; pointer = at; grab = at - cardTopLeft; ghostWidth = cardWidth
                                },
                                onDrag = { pointer = it },
                                onDragEnd = { endDrag(commit = true) },
                                onDragCancel = { endDrag(commit = false) },
                            )
                            DisposableEffect(item.id) { onDispose { cardBounds.remove(item.id) } }
                        }
                        item("add") {
                            if (isTarget && targetIndex == others.size) DropLine()
                            TextButton(onClick = { nav.quickAdd(QuickAddTarget(projectId = project.id, sectionId = g.section?.id)) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Add task")
                            }
                        }
                    }
                }
            }
            item("new-section") {
                var naming by remember { mutableStateOf(false) }
                TextButton(onClick = { naming = true }, modifier = Modifier.padding(top = 18.dp)) { Text("Add section") }
                if (naming) NameDialog("New section", onDismiss = { naming = false }) { name ->
                    scope.launch { vm.repo.addSection(project.id, name) }; naming = false
                }
            }
        }

        // The card under the finger.
        if (dragged != null) {
            val topLeft = pointer - grab - boardBounds.topLeft
            Card(
                colors = CardDefaults.cardColors(containerColor = paper.card),
                border = androidx.compose.foundation.BorderStroke(1.dp, paper.line),
                modifier = Modifier
                    .offset { IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) }
                    .width(with(density) { ghostWidth.toDp() })
                    .clearAndSetSemantics { },
            ) {
                TaskRow(item = dragged, today = state.today, showProject = false, displayTitle = vm.titleFor(dragged.task, state), actions = RowActions(open = {}, complete = {}))
            }
        }
    }
}

/** Keeps a lazy list item composed (so a drag in it isn't cancelled) while [pinned]. */
@Composable
private fun PinWhile(pinned: Boolean) {
    val container = androidx.compose.ui.layout.LocalPinnableContainer.current
    DisposableEffect(pinned, container) {
        val handle = if (pinned) container?.pin() else null
        onDispose { handle?.release() }
    }
}

/** Where a dragged card will land. */
@Composable
private fun DropLine() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(2.dp).background(LocalPaper.current.accent))
}

@Composable
private fun BoardCard(
    item: TaskItem,
    state: AppState,
    vm: AppViewModel,
    nav: Nav,
    faded: Boolean,
    modifier: Modifier,
    actions: List<Pair<String, () -> Unit>>,
    onDragStart: (cardTopLeft: Offset, cardWidth: Int, at: Offset) -> Unit,
    /** The finger's position, in root coordinates. */
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val paper = LocalPaper.current
    var menu by remember { mutableStateOf(false) }
    var cardBox by remember { mutableStateOf(Rect.Zero) }
    // The drag gesture is set up once per card; these keep its callbacks current.
    val start by rememberUpdatedState(onDragStart)
    val move by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val cancel by rememberUpdatedState(onDragCancel)
    var handleOrigin by remember { mutableStateOf(Offset.Zero) }
    Card(
        colors = CardDefaults.cardColors(containerColor = paper.card),
        modifier = modifier.onGloballyPositioned { cardBox = it.boundsInRoot() }.graphicsLayer { alpha = if (faded) 0.3f else 1f },
    ) {
        Box {
            TaskRow(
                item = item, today = state.today, showProject = false,
                displayTitle = vm.titleFor(item.task, state),
                actions = RowActions(
                    open = { nav.openTask(item.id) },
                    complete = { vm.complete(item.id) },
                    longPress = { menu = true },
                    extra = actions,
                ),
                trailing = {
                    // Drag handle: drag to move the card, within its column or to another.
                    Box(
                        Modifier
                            .size(40.dp)
                            .testTag("drag-${item.id}")
                            .onGloballyPositioned { handleOrigin = it.boundsInRoot().topLeft }
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = { at -> start(cardBox.topLeft, cardBox.width.roundToInt(), handleOrigin + at) },
                                    // Where the finger is on screen: the handle itself may scroll under it.
                                    onDrag = { change, _ -> change.consume(); move(handleOrigin + change.position) },
                                    onDragEnd = { end() },
                                    onDragCancel = { cancel() },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = null, tint = paper.line)
                    }
                },
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                actions.forEach { (label, run) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; run() })
                }
            }
        }
    }
}

@Composable
fun SectionDialog(section: Section, onDismiss: () -> Unit, onRename: (String) -> Unit, onDelete: () -> Unit) {
    var renaming by remember { mutableStateOf(false) }
    if (renaming) {
        NameDialog("Rename section", initial = section.name, onDismiss = onDismiss, onConfirm = onRename)
    } else {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(section.name) },
            text = { Text("Deleting a section keeps its tasks in the project.") },
            confirmButton = { TextButton(onClick = { renaming = true }) { Text("Rename") } },
            dismissButton = { TextButton(onClick = onDelete) { Text("Delete section") } },
        )
    }
}

@Composable
fun GoalPickerDialog(state: AppState, current: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val goals = state.index.goals.values.filter { it.trashedAt == null && it.archivedAt == null }.sortedBy { it.orderKey }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Towards which goal?") },
        text = {
            Column {
                if (goals.isEmpty()) Text("No goals yet. A goal is the why behind your projects. Add one from the Goals tab.")
                goals.forEach { g ->
                    LinkRow(g.title + if (g.id == current) "  ✓" else "") { onPick(g.id) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text("No goal") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
