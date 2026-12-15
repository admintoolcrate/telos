package cc.toolcrate.telos.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import cc.toolcrate.telos.ChangeHook
import cc.toolcrate.telos.MainActivity
import cc.toolcrate.telos.R
import cc.toolcrate.telos.capture.QuickAddActivity
import cc.toolcrate.telos.data.Repository
import cc.toolcrate.telos.data.TelosDatabase
import cc.toolcrate.telos.data.TimeSource
import cc.toolcrate.telos.domain.capture.WidgetRow
import cc.toolcrate.telos.domain.capture.WidgetRows
import cc.toolcrate.telos.domain.model.Snapshot
import cc.toolcrate.telos.domain.views.Index
import cc.toolcrate.telos.ui.Format
import cc.toolcrate.telos.ui.theme.Accent
import cc.toolcrate.telos.ui.theme.DarkPaper
import cc.toolcrate.telos.ui.theme.LightPaper
import cc.toolcrate.telos.ui.theme.ThemeMode
import cc.toolcrate.telos.data.Prefs
import cc.toolcrate.telos.data.Settings
import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider as FixedColour
import androidx.glance.unit.ColorProvider as GlanceColour
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntry {
    fun db(): TelosDatabase
    fun repo(): Repository
    fun time(): TimeSource
    fun prefs(): Prefs
}

private fun entry(context: Context) = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntry::class.java)

/** "Hide widgets while locked" counts only while the app lock is on. */
fun widgetsHidden(s: Settings): Boolean = s.appLock && s.hideWidgets

/**
 * The widgets' colours (docs/family-look.md): the app theme's page colour, as see-through as the
 * widget transparency slider in Settings says, ink text and the chosen accent for the add button.
 */
private class WidgetLook(theme: ThemeMode, accentTheme: Accent, transparencyPercent: Int, val hidden: Boolean = false) {
    private val follow: (Color, Color) -> GlanceColour = { day, night ->
        when (theme) {
            ThemeMode.System -> ColorProvider(day = day, night = night)
            ThemeMode.Light -> FixedColour(day)
            ThemeMode.Dark -> FixedColour(night)
        }
    }
    private val opacity = 1f - transparencyPercent.coerceIn(0, 100) / 100f
    val page = follow(LightPaper.page.copy(alpha = opacity), DarkPaper.page.copy(alpha = opacity))
    val ink = follow(LightPaper.ink, DarkPaper.ink)
    val muted = follow(LightPaper.muted, DarkPaper.muted)
    val accent = follow(accentTheme.accent(false), accentTheme.accent(true))
    val onAccent = follow(LightPaper.onAccent, DarkPaper.onAccent)

    companion object {
        suspend fun load(context: Context): WidgetLook {
            val s = runCatching { entry(context).prefs().current() }.getOrNull() ?: Settings()
            return WidgetLook(s.theme, s.accent, s.widgetTransparency, hidden = widgetsHidden(s))
        }
    }
}

/** Today's tasks (earlier ones first), with a tick to complete each. Private tasks show their cover title. */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val e = entry(context)
        val look = WidgetLook.load(context)
        if (look.hidden) {
            provideContent { LockedContent(context, look) }
            return
        }
        val db = e.db()
        val snapshot = Snapshot(
            projects = db.projects().all(), sections = db.sections().everything(), tasks = db.tasks().all(),
            labels = db.labels().all(), reminders = db.reminders().all(),
        )
        val today = e.time().today()
        val rows = WidgetRows.today(Index(snapshot), today, timeText = Format::time)
        provideContent { TodayContent(context, look, rows, Format.longDay(today, today)) }
    }
}

@androidx.compose.runtime.Composable
private fun TodayContent(context: Context, look: WidgetLook, rows: List<WidgetRow>, dateText: String) {
    val page = look.page; val ink = look.ink; val muted = look.muted
    Column(GlanceModifier.fillMaxSize().background(page).cornerRadius(14.dp).padding(12.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight().clickable(actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_ROUTE, "today")))) {
                Text("Today", style = TextStyle(color = ink, fontSize = 20.sp, fontWeight = FontWeight.Medium))
                Text(dateText, style = TextStyle(color = muted, fontSize = 12.sp))
            }
            AddButton(look, GlanceModifier.clickable(actionStartActivity(Intent(context, QuickAddActivity::class.java))))
        }
        Spacer(GlanceModifier.size(6.dp))
        if (rows.isEmpty()) {
            Text("Nothing scheduled for today.", style = TextStyle(color = muted, fontSize = 14.sp))
        } else {
            LazyColumn {
                items(rows, itemId = { it.id.hashCode().toLong() }) { row ->
                    Row(GlanceModifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            GlanceModifier.size(32.dp)
                                .clickable(actionRunCallback<CompleteTask>(actionParametersOf(TaskKey to row.id)))
                                .semantics { contentDescription = "Complete ${row.title}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            // A filled point for important work, a dash for the rest; tap to finish.
                            Text(if (row.important) "●" else "–", style = TextStyle(color = if (row.important) look.accent else ink, fontSize = if (row.important) 14.sp else 20.sp))
                        }
                        Spacer(GlanceModifier.width(4.dp))
                        Column(
                            GlanceModifier.defaultWeight().clickable(
                                actionStartActivity(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TASK, row.id).setAction("open-${row.id}"))
                            ),
                        ) {
                            Text(row.title, style = TextStyle(color = ink, fontSize = 15.sp), maxLines = 2)
                            val meta = listOfNotNull(if (row.focus) "Focus" else null, if (row.earlier) "Earlier" else null, row.meta)
                            if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = TextStyle(color = muted, fontSize = 12.sp))
                        }
                    }
                }
            }
        }
    }
}

/** "Hide widgets while locked": the app's name and "Locked", nothing else. Tapping opens the app. */
@androidx.compose.runtime.Composable
private fun LockedContent(context: Context, look: WidgetLook) {
    Column(
        GlanceModifier.fillMaxSize().background(look.page).cornerRadius(14.dp).padding(12.dp)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
    ) {
        Text("Telos", style = TextStyle(color = look.ink, fontSize = 20.sp, fontWeight = FontWeight.Medium))
        Text("Locked", style = TextStyle(color = look.muted, fontSize = 14.sp))
    }
}

/** A square button in the accent, 10 dp corners, with a plus in the page colour. */
@androidx.compose.runtime.Composable
private fun AddButton(look: WidgetLook, modifier: GlanceModifier) {
    Box(
        modifier.size(36.dp).background(look.accent).cornerRadius(10.dp).semantics { contentDescription = "Add task" },
        contentAlignment = Alignment.Center,
    ) {
        Text("+", style = TextStyle(color = look.onAccent, fontSize = 22.sp, fontWeight = FontWeight.Medium))
    }
}

private val TaskKey = ActionParameters.Key<String>("taskId")

class CompleteTask : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskKey] ?: return
        entry(context).repo().complete(id)
        TodayWidget().updateAll(context)
    }
}

/** One tap to add a task. */
class AddWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val look = WidgetLook.load(context)
        provideContent {
            Box(
                GlanceModifier.fillMaxSize().background(look.page).cornerRadius(14.dp)
                    .clickable(actionStartActivity(Intent(context, QuickAddActivity::class.java))),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AddButton(look, GlanceModifier)
                    Text("Add", style = TextStyle(color = look.ink, fontSize = 12.sp))
                }
            }
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

class AddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AddWidget()
}

/** Keeps the Today widget current whenever tasks change. */
@Module
@InstallIn(SingletonComponent::class)
object WidgetModule {
    @Provides
    @IntoSet
    fun refreshToday(@ApplicationContext context: Context): ChangeHook = ChangeHook { TodayWidget().updateAll(context) }
}

/** Redraws both widgets after their look has changed in Settings. */
suspend fun refreshWidgets(context: Context) {
    runCatching { TodayWidget().updateAll(context) }
    runCatching { AddWidget().updateAll(context) }
}

