package cc.toolcrate.telos.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import cc.toolcrate.telos.domain.model.Project
import cc.toolcrate.telos.domain.model.TaskDraft
import cc.toolcrate.telos.domain.recurrence.Freq
import cc.toolcrate.telos.domain.recurrence.Recurrence
import cc.toolcrate.telos.domain.recurrence.RecurrenceCodec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: TelosDatabase
    private lateinit var time: FakeTime
    private lateinit var repo: Repository

    @Before
    fun setUp() = runTest {
        db = inMemoryDb()
        time = FakeTime()
        repo = testRepository(db, time)
        repo.ensureInbox()
    }

    @After
    fun tearDown() = db.close()

    private fun day(s: String) = LocalDate.parse(s).toEpochDay()

    @Test
    fun `inbox exists once`() = runTest {
        repo.ensureInbox()
        val projects = repo.snapshot.first().projects
        assertEquals(1, projects.count { it.isInbox })
        assertEquals(Project.INBOX_ID, projects.single().id)
    }

    @Test
    fun `add task with labels creates them once`() = runTest {
        val a = repo.addTask(TaskDraft("Call dentist", labels = listOf("phone", "Health")))
        repo.addTask(TaskDraft("Call mum", labels = listOf("Phone")))
        val snap = repo.snapshot.first()
        assertEquals(setOf("phone", "Health"), snap.labels.map { it.name }.toSet())
        assertEquals(3, snap.taskLabels.size)
        assertTrue(snap.tasks.first { it.id == a.id }.orderKey < snap.tasks.first { it.id != a.id }.orderKey)
    }

    @Test
    fun `complete and undo a one-off task with subtasks`() = runTest {
        val parent = repo.addTask(TaskDraft("Pack"))
        val child = repo.addTask(TaskDraft("Socks", parentId = parent.id))
        val undo = repo.complete(parent.id)!!
        assertNotNull(repo.task(parent.id)!!.completedAt)
        assertNotNull(repo.task(child.id)!!.completedAt)
        assertEquals(1, repo.snapshot.first().completions.size)

        time.advanceMinutes(1)
        repo.undo(undo)
        assertNull(repo.task(parent.id)!!.completedAt)
        assertNull(repo.task(child.id)!!.completedAt)
        assertEquals(0, repo.snapshot.first().completions.size)
        // The tombstoned completion is still there for merging.
        assertEquals(1, db.completions().everything().size)
    }

    @Test
    fun `completing a recurring task moves it and reopens its subtasks`() = runTest {
        val rule = RecurrenceCodec.encode(Recurrence(Freq.WEEKLY, anchor = LocalDate.parse("2026-11-19")))
        val task = repo.addTask(TaskDraft("Review week", dueDate = day("2026-11-19"), dueMinute = 17 * 60, recurrence = rule))
        val step = repo.addTask(TaskDraft("Inbox zero", parentId = task.id))
        repo.complete(step.id)
        repo.complete(task.id)
        val after = repo.task(task.id)!!
        assertNull(after.completedAt)
        assertEquals(day("2026-11-26"), after.dueDate)
        assertEquals(17 * 60, after.dueMinute)
        assertNull(repo.task(step.id)!!.completedAt)
    }

    @Test
    fun `trash, restore and purge`() = runTest {
        val parent = repo.addTask(TaskDraft("Old plan"))
        val child = repo.addTask(TaskDraft("Step", parentId = parent.id))
        repo.trash(listOf(parent.id))
        assertNotNull(repo.task(child.id)!!.trashedAt)
        repo.restore(listOf(parent.id))
        assertNull(repo.task(child.id)!!.trashedAt)

        repo.trash(listOf(parent.id))
        time.advanceDays(29)
        assertEquals(0, repo.purgeExpiredTrash())
        time.advanceDays(2)
        assertEquals(2, repo.purgeExpiredTrash())
        val tomb = repo.task(parent.id)!!
        assertNotNull(tomb.deletedAt)
        assertEquals("", tomb.title)
        assertTrue(repo.snapshot.first().tasks.isEmpty())
    }

    @Test
    fun `restoring a subtask alone lifts it to the top level`() = runTest {
        val parent = repo.addTask(TaskDraft("Parent"))
        val child = repo.addTask(TaskDraft("Child", parentId = parent.id))
        repo.trash(listOf(parent.id))
        repo.restore(listOf(child.id))
        assertNull(repo.task(child.id)!!.parentId)
        assertNull(repo.task(child.id)!!.trashedAt)
    }

    @Test
    fun `every write bumps updatedAt`() = runTest {
        val t = repo.addTask(TaskDraft("Write"))
        time.advanceMinutes(5)
        repo.updateTask(t.copy(title = "Write more"))
        assertEquals(time.now(), repo.task(t.id)!!.updatedAt)
    }

    @Test
    fun `labels removed leave tombstones`() = runTest {
        val t = repo.addTask(TaskDraft("Tag me", labels = listOf("a", "b")))
        val a = repo.labelNamed("a")
        repo.setLabels(t.id, setOf(a.id))
        assertEquals(1, db.labels().linksFor(t.id).size)
        assertEquals(2, db.labels().everyLink().size)
    }

    @Test
    fun `moving a task carries its subtasks and refuses cycles`() = runTest {
        val p = repo.addProject("Health")
        val parent = repo.addTask(TaskDraft("Run"))
        val child = repo.addTask(TaskDraft("Shoes", parentId = parent.id))
        repo.move(parent.id, p.id, null, null, null, null)
        assertEquals(p.id, repo.task(child.id)!!.projectId)
        val failed = runCatching { repo.move(parent.id, p.id, null, child.id, null, null) }
        assertTrue(failed.isFailure)
    }

    @Test
    fun `full-text search finds titles and notes`() = runTest {
        repo.addTask(TaskDraft("Renew passport", notes = "Photos at the chemist"))
        repo.addTask(TaskDraft("Buy milk"))
        assertEquals(listOf("Renew passport"), db.tasks().search("chem*").map { it.title })
        assertEquals(listOf("Renew passport"), db.tasks().search("passport").map { it.title })
    }

    @Test
    fun `search treats every word as a word, operators and apostrophes included`() = runTest {
        repo.addTask(TaskDraft("Pick paint: white or grey"))
        repo.addTask(TaskDraft("Do not disturb sign"))
        repo.addTask(TaskDraft("Don't forget the keys"))
        repo.addTask(TaskDraft("Shops near the station"))
        assertEquals(listOf("Pick paint: white or grey"), repo.search("white OR grey").map { it.title })
        assertEquals(listOf("Do not disturb sign"), repo.search("NOT disturb").map { it.title })
        assertEquals(listOf("Shops near the station"), repo.search("NEAR station").map { it.title })
        assertEquals(listOf("Don't forget the keys"), repo.search("don't forget").map { it.title })
        assertEquals(listOf("Pick paint: white or grey"), repo.search("paint:").map { it.title })
        assertTrue(repo.search("\" * - ( )").isEmpty())
    }

    @Test
    fun `a task restored from a trashed project comes back to the Inbox`() = runTest {
        val p = repo.addProject("Move house")
        val sec = repo.addSection(p.id, "Boxes")
        val t = repo.addTask(TaskDraft("Label boxes", projectId = p.id, sectionId = sec.id))
        repo.trashProject(p.id)
        repo.restore(listOf(t.id))
        val back = repo.task(t.id)!!
        assertNull(back.trashedAt)
        assertEquals(Project.INBOX_ID, back.projectId)
        assertNull(back.sectionId)
    }

    @Test
    fun `trashed projects and goals are removed for good after 30 days`() = runTest {
        val goals = GoalRepository(db, DeviceIdentity(androidx.test.core.app.ApplicationProvider.getApplicationContext(), time))
        val g = goals.add("Learn Greek", why = "To read Homer")
        val kept = repo.addTask(TaskDraft("Buy a grammar", goalId = g.id))
        val p = repo.addProject("Old job")
        repo.addSection(p.id, "Handover")
        val t = repo.addTask(TaskDraft("Write notes", projectId = p.id))
        repo.trashProject(p.id)
        goals.trash(g.id)

        time.advanceDays(29)
        repo.purgeExpiredTrash()
        assertNotNull(db.projects().get(p.id)!!.trashedAt)
        assertNull(db.goals().get(g.id)!!.deletedAt)

        time.advanceDays(2)
        repo.purgeExpiredTrash()
        val project = db.projects().get(p.id)!!
        assertNotNull(project.deletedAt)
        assertEquals("", project.name)
        assertTrue(db.sections().everything().filter { it.projectId == p.id }.all { it.deletedAt != null && it.name.isEmpty() })
        assertNotNull(db.tasks().get(t.id)!!.deletedAt)
        val goal = db.goals().get(g.id)!!
        assertNotNull(goal.deletedAt)
        assertEquals("", goal.title)
        assertEquals("", goal.why)
        // Tasks that served the goal stay, unlinked.
        assertNull(repo.task(kept.id)!!.goalId)
        assertNull(repo.task(kept.id)!!.deletedAt)
        val snap = repo.snapshot.first()
        assertTrue(snap.projects.none { it.id == p.id })
        assertTrue(snap.goals.none { it.id == g.id })
    }
}
