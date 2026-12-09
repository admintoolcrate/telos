package cc.toolcrate.telos.domain.reminders

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PlanNudgeTest {
    private val london = ZoneId.of("Europe/London")
    private val eight = 8 * 60

    private fun at(local: String, zone: ZoneId = london): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()
    private fun day(s: String) = LocalDate.parse(s)

    @Test
    fun `before the time it waits for today's time`() {
        val d = PlanNudge.decide(at("2026-11-19T06:00"), london, eight, day("2026-11-18"), focusChosen = false)
        assertFalse(d.showNow)
        assertEquals(at("2026-11-19T08:00"), d.nextCheck)
    }

    @Test
    fun `at the time it shows, then waits for tomorrow`() {
        val d = PlanNudge.decide(at("2026-11-19T08:00"), london, eight, day("2026-11-18"), focusChosen = false)
        assertTrue(d.showNow)
        assertEquals(at("2026-11-20T08:00"), d.nextCheck)
    }

    @Test
    fun `never twice on one day`() {
        val d = PlanNudge.decide(at("2026-11-19T08:01"), london, eight, day("2026-11-19"), focusChosen = false)
        assertFalse(d.showNow)
        assertEquals(at("2026-11-20T08:00"), d.nextCheck)
    }

    @Test
    fun `not when Focus is already chosen`() {
        val d = PlanNudge.decide(at("2026-11-19T08:00"), london, eight, null, focusChosen = true)
        assertFalse(d.showNow)
        assertEquals(at("2026-11-20T08:00"), d.nextCheck)
    }

    @Test
    fun `a little late after the phone was off, but not at noon`() {
        assertTrue(PlanNudge.decide(at("2026-11-19T10:59"), london, eight, null, false).showNow)
        val late = PlanNudge.decide(at("2026-11-19T11:01"), london, eight, null, false)
        assertFalse(late.showNow)
        assertEquals(at("2026-11-20T08:00"), late.nextCheck)
    }

    @Test
    fun `spring forward - a time in the gap moves forward by the gap`() {
        // 29 March 2026, UK clocks jump 01:00 → 02:00. 01:30 doesn't exist; it rings at 02:30 BST.
        val d = PlanNudge.decide(at("2026-03-28T22:00"), london, 90, null, false)
        assertEquals(at("2026-03-29T02:30"), d.nextCheck)
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), d.nextCheck)
    }

    @Test
    fun `fall back - a time in the overlap rings once, at the earlier one`() {
        // 25 October 2026, 01:30 happens twice in the UK.
        val first = Instant.parse("2026-10-25T00:30:00Z") // 01:30 BST
        val second = Instant.parse("2026-10-25T01:30:00Z") // 01:30 GMT
        val d = PlanNudge.decide(at("2026-10-24T22:00"), london, 90, null, false)
        assertEquals(first, d.nextCheck)
        assertTrue(PlanNudge.decide(first, london, 90, null, false).showNow)
        assertFalse(PlanNudge.decide(second, london, 90, day("2026-10-25"), false).showNow)
    }

    @Test
    fun `08 00 stays 08 00 after flying west`() {
        val ny = ZoneId.of("America/New_York")
        // Shown in London this morning; now in New York the same evening.
        val d = PlanNudge.decide(at("2026-11-19T20:00", ny), ny, eight, day("2026-11-19"), false)
        assertEquals(at("2026-11-20T08:00", ny), d.nextCheck)
    }

    @Test
    fun `flying east past midnight counts the new local day`() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        // Shown in London on the 19th; landing in Tokyo at 08:30 on the 20th, local time.
        val d = PlanNudge.decide(at("2026-11-20T08:30", tokyo), tokyo, eight, day("2026-11-19"), false)
        assertTrue(d.showNow)
    }

    @Test
    fun `month and year ends roll over`() {
        assertEquals(at("2027-01-01T08:00"), PlanNudge.decide(at("2026-12-31T09:00"), london, eight, day("2026-12-31"), false).nextCheck)
        assertEquals(at("2028-02-29T08:00"), PlanNudge.decide(at("2028-02-28T09:00"), london, eight, day("2028-02-28"), false).nextCheck)
    }

    @Test
    fun `midnight and the last minute of the day`() {
        assertEquals(at("2026-11-20T00:00"), PlanNudge.decide(at("2026-11-19T12:00"), london, 0, day("2026-11-19"), false).nextCheck)
        assertEquals(at("2026-11-19T23:59"), PlanNudge.decide(at("2026-11-19T12:00"), london, 1439, null, false).nextCheck)
    }
}
