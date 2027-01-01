package app.rosarywidget

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DayTest {
    private fun Day.checkAll() = sets.flatMap { s -> (0..4).map { s * 5 + it } }.filter { !isDone(it) }.fold(this) { d, b -> d.toggleDecade(b) }

    @Test fun everyCountCanBeFinished() {
        for (n in Rosary.COUNTS) {
            var d = Day(5).withCount(n)
            for (s in 0 until n / 5) d = d.toggleSet(s)
            assertEquals(0, d.missing)
            assertFalse(d.log().logged)
            d = d.checkAll()
            assertEquals(n, d.done)
            assertTrue(d.complete)
            assertTrue(d.log().logged)
            assertFalse(d.toggleDecade(d.sets[0] * 5).complete)
        }
    }

    @Test fun notCompleteUntilEnoughSets() {
        val d = Day(10).toggleSet(0).checkAll()
        assertEquals(1, d.missing)
        assertFalse(d.complete)
    }

    @Test fun newSetReplacesTheFirstChosen() {
        assertEquals(listOf(3), Day(5).toggleSet(0).toggleSet(3).sets)
        assertEquals(listOf(1, 2), Day(10).toggleSet(0).toggleSet(2).toggleSet(1).sets)
        assertEquals(emptyList<Int>(), Day(5).toggleSet(0).toggleSet(0).sets)
    }

    @Test fun raisingTheCountKeepsChecks() {
        val d = Day(5).toggleSet(2).checkAll().withCount(20)
        assertEquals(5, d.done)
        assertEquals(listOf(2), d.withCount(5).sets)
    }

    @Test fun loggedDayIsLocked() {
        val d = Day(5).toggleSet(0).checkAll().log()
        assertEquals(d, d.toggleDecade(0).toggleSet(1).withCount(20))
    }

    @Test fun weekdaySetIsSelectedAndCanBeReplaced() {
        // 2027-01-03 is a Sunday.
        val week = (0L..6).map { Rosary.setFor(LocalDate.of(2027, 1, 3).plusDays(it)) }
        assertEquals(listOf(3, 0, 2, 3, 1, 2, 0), week)
        val friday = LocalDate.of(2027, 1, 1)
        val d = Day(5).suggest(friday)
        assertEquals(listOf(2), d.sets)
        assertEquals(listOf(0), d.toggleSet(0).suggest(friday).sets)
        assertEquals(emptyList<Int>(), Day(10).suggest(friday).sets)
        assertEquals(listOf(2), Day(20).withCount(5).suggest(friday).sets)
    }

    @Test fun encodes() {
        for (d in listOf(Day(5), Day(15, listOf(3, 0, 2), 0xFFFFF, true))) assertEquals(d, Day.decode(d.encode()))
        assertNull(Day.decode(null)); assertNull(Day.decode("x"))
    }

    @Test fun streak() {
        val t = LocalDate.of(2027, 3, 1)
        val on = Day(5, logged = true)
        val m = mapOf(t.minusDays(1) to on, t.minusDays(2) to on, t.minusDays(4) to on)
        assertEquals(2, Store.streak(m, t))
        assertEquals(3, Store.streak(m + (t to on), t))
        assertEquals(0, Store.streak(m, t.plusDays(2)))
    }
}
