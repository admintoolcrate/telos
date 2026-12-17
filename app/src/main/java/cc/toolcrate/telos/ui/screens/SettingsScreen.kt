package cc.toolcrate.telos.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.data.Settings
import cc.toolcrate.telos.reminders.ReminderAccess
import cc.toolcrate.telos.reminders.describeBefore
import cc.toolcrate.telos.security.AppLock
import cc.toolcrate.telos.ui.AppState
import cc.toolcrate.telos.ui.AppViewModel
import cc.toolcrate.telos.ui.components.GroupHeader
import cc.toolcrate.telos.ui.theme.Accent
import cc.toolcrate.telos.ui.theme.LocalPaper
import cc.toolcrate.telos.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun ToggleRow(title: String, sub: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(enabled = enabled) { onChange(!checked) }
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            sub?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalPaper.current.muted) }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun <T> ChoiceRow(title: String, current: T, options: List<Pair<T, String>>, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == current }?.second.orEmpty()
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { open = true }
                .semantics(mergeDescendants = true) { role = Role.DropdownList; contentDescription = "$title: $label" }
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(label, color = LocalPaper.current.muted)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (v, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { onPick(v); open = false }) }
        }
    }
}

@Composable
fun SettingsScreen(state: AppState, vm: AppViewModel, nav: Nav, lock: AppLock) {
    val s = state.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pinDialog by remember { mutableStateOf(false) }
    var planTime by remember { mutableStateOf(false) }
    val notifyPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
    fun set(change: Settings.() -> Settings) = vm.setTheme(change)
    val scheduler = remember { ReminderAccess.scheduler(context) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
        BackTitle("Settings", nav)

        GroupHeader("Appearance")
        // Until you choose, Telos follows the phone: show whichever it is drawing.
        val shownTheme = if (s.theme == ThemeMode.System) { if (LocalPaper.current.isDark) ThemeMode.Dark else ThemeMode.Light } else s.theme
        ChoiceRow("Theme", shownTheme, listOf(ThemeMode.Light to "Light", ThemeMode.Dark to "Dark")) { t -> vm.setWidgetLook(context) { copy(theme = t) } }
        AccentRow(s.accent) { a -> vm.setWidgetLook(context) { copy(accent = a) } }
        ToggleRow("Cover on opening", "Open on Telos's cover for a moment. Tap it to go straight in.", s.coverAtStart) { set { copy(coverAtStart = it) } }
        WidgetTransparencyRow(s.widgetTransparency) { v -> vm.setWidgetLook(context) { copy(widgetTransparency = v) } }

        GroupHeader("Tasks")
        ChoiceRow("Week starts on", s.weekStart, listOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).map { it to it.getDisplayName(TextStyle.FULL, Locale.getDefault()) }) { set { copy(weekStart = it) } }
        ChoiceRow("Open on", s.startTab, listOf("today" to "Today", "upcoming" to "Ahead", "inbox" to "Inbox", "goals" to "Goals")) { set { copy(startTab = it) } }
        ChoiceRow("Tasks in Focus", s.focusSize, (1..5).map { it to it.toString() }) { set { copy(focusSize = it) } }
        ToggleRow("Quotations", "A few short passages on Goals and the quarterly review.", s.quotes) { set { copy(quotes = it) } }

        GroupHeader("Reminders")
        ChoiceRow("Default reminder", s.defaultReminder, listOf<Pair<Int?, String>>(null to "None") + listOf(0, 10, 30, 60).map { it to describeBefore(it) }) { set { copy(defaultReminder = it) } }
        ToggleRow("Morning plan", "A quiet note to choose today's Focus. Not on days you already have.", s.morningPlan) { on ->
            if (on && Build.VERSION.SDK_INT >= 33) notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            set { copy(morningPlan = on) }
        }
        if (s.morningPlan) {
            val at = cc.toolcrate.telos.domain.time.WallTime.timeOf(s.morningPlanMinute)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { planTime = true }
                    .semantics(mergeDescendants = true) { contentDescription = "Morning plan time: ${cc.toolcrate.telos.ui.Format.time(s.morningPlanMinute)}" }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("At", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(cc.toolcrate.telos.ui.Format.time(s.morningPlanMinute), color = LocalPaper.current.muted)
            }
            if (planTime) cc.toolcrate.telos.ui.quickadd.TimeDialog(
                initial = at,
                onPick = { t -> t?.let { picked -> set { copy(morningPlanMinute = cc.toolcrate.telos.domain.time.WallTime.minuteOf(picked)) } }; planTime = false },
                onDismiss = { planTime = false },
                clearLabel = null,
            )
        }
        ToggleRow("Hide on the lock screen", "Show only “Telos · 1 reminder” until the phone is unlocked.", s.hideOnLockScreen) { set { copy(hideOnLockScreen = it) } }
        if (scheduler?.exactAllowed() == false && Build.VERSION.SDK_INT >= 31) {
            TextButton(onClick = { context.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) },
                modifier = Modifier.padding(start = 8.dp)) { Text("Allow exact alarms, so reminders are on time") }
        }

        GroupHeader("Privacy")
        val canLock = lock.deviceCanAuthenticate() || lock.hasPin()
        ToggleRow(
            "App lock",
            if (canLock) "Ask for your fingerprint, face, screen lock or Telos PIN." else "Set a PIN, or a screen lock on the phone, first.",
            s.appLock, enabled = canLock,
        ) { on -> vm.setWidgetLook(context) { copy(appLock = on) } }
        TextButton(onClick = { pinDialog = true }, modifier = Modifier.padding(start = 8.dp)) { Text(if (lock.hasPin()) "Change Telos PIN" else "Set a Telos PIN") }
        if (lock.hasPin()) TextButton(onClick = {
            lock.clearPin()
            // Without a PIN or a screen lock, the app lock has nothing to ask for: switch it off.
            if (!lock.canUnlock()) vm.setWidgetLook(context) { copy(appLock = false) }
        }, modifier = Modifier.padding(start = 8.dp)) { Text("Remove PIN") }
        if (s.appLock) ChoiceRow("Lock after", s.lockTimeoutSeconds, listOf(0 to "Immediately", 60 to "1 minute", 300 to "5 minutes")) { set { copy(lockTimeoutSeconds = it) } }
        if (s.appLock) ToggleRow("Hide widgets while locked", "Widgets say \"Locked\" and nothing else.", s.hideWidgets) { on -> vm.setWidgetLook(context) { copy(hideWidgets = on) } }
        ToggleRow(
            "Hide from recent apps and screenshots",
            if (s.appLock) "Always on while the app lock is on." else null,
            s.secureScreen || s.appLock, enabled = !s.appLock,
        ) { set { copy(secureScreen = it) } }
        ToggleRow("Cover titles in the app too", "Tasks and goals with a cover title show it everywhere, not just in widgets and notifications.", s.privateInApp) { set { copy(privateInApp = it) } }
        LinkRow("What leaves this device") { nav.go("privacy") }

        GroupHeader("Your data")
        LinkRow("Import, export and backup") { nav.go("data") }

        GroupHeader("About")
        LinkRow("Licences", sub = "Geist and Geist Mono, SIL Open Font License") { nav.go("licences") }
        Text("Telos is free. No accounts, no ads, no tracking.", color = LocalPaper.current.muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(20.dp))
    }

    if (pinDialog) {
        var a by remember { mutableStateOf("") }
        var b by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinDialog = false },
            title = { Text("Telos PIN") },
            text = {
                Column {
                    Text("4 to 12 digits.")
                    OutlinedTextField(a, { if (it.all(Char::isDigit) && it.length <= 12) a = it }, label = { Text("PIN") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    OutlinedTextField(b, { if (it.all(Char::isDigit) && it.length <= 12) b = it }, label = { Text("Again") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                }
            },
            confirmButton = {
                TextButton(enabled = a.length >= 4 && a == b, onClick = {
                    scope.launch { lock.setPin(a); vm.notify("PIN set") }
                    pinDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { pinDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun LicencesScreen(nav: Nav) {
    val context = LocalContext.current
    val texts = remember {
        listOf("geist-OFL.txt" to "Geist and Geist Mono").map { (f, n) ->
            n to runCatching { context.assets.open("licenses/$f").bufferedReader().readText() }.getOrDefault("")
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
        BackTitle("Licences", nav)
        texts.forEach { (name, text) ->
            GroupHeader(name)
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

/**
 * Accent: the five themes, each a small swatch beside its name (docs/family-look.md, "Accent themes").
 * Mono until you choose; the widgets follow it.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AccentRow(accent: Accent, onSelect: (Accent) -> Unit) {
    val paper = LocalPaper.current
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text("Accent", style = MaterialTheme.typography.titleMedium)
        Text("For what you press or have chosen. Text stays black and white.", style = MaterialTheme.typography.bodyMedium, color = paper.muted)
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Accent.entries.forEach { a ->
                val on = a == accent
                val shape = MaterialTheme.shapes.extraSmall
                Row(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .background(if (on) paper.accentSoft else paper.page)
                        .border(1.dp, paper.outline, shape)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(a) })
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).background(a.accent(paper.isDark), shape))
                    Spacer(Modifier.width(8.dp))
                    Text(a.label, style = MaterialTheme.typography.labelLarge, color = paper.ink)
                }
            }
        }
    }
}

/**
 * The family's one widget option (docs/family-look.md): how see-through the widgets' background
 * is, 0 to 100 percent in steps of 10, with a small preview over a stand-in for the wallpaper.
 */
@Composable
private fun WidgetTransparencyRow(percent: Int, onChange: (Int) -> Unit) {
    val paper = LocalPaper.current
    var value by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Widget transparency", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${value.roundToInt()} %", color = paper.muted)
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onChange(value.roundToInt()) },
            valueRange = 0f..100f,
            steps = 9,
            modifier = Modifier.semantics { contentDescription = "Widget transparency" },
        )
        val wallpaper = if (paper.isDark) Color(0xFF2A2A2A) else Color(0xFFB8B8B8)
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(MaterialTheme.shapes.large)
                .background(wallpaper).padding(14.dp),
        ) {
            Row(
                Modifier.fillMaxSize().clip(MaterialTheme.shapes.large)
                    .background(paper.page.copy(alpha = 1f - value / 100f)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Today", style = MaterialTheme.typography.titleMedium, color = paper.ink)
                    Text("Call the plumber", style = MaterialTheme.typography.bodySmall, color = paper.muted)
                }
                Box(Modifier.size(32.dp).clip(MaterialTheme.shapes.medium).background(paper.accent), contentAlignment = Alignment.Center) {
                    Text("+", color = paper.onAccent, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
