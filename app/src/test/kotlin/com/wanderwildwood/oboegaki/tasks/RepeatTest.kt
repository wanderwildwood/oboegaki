package com.wanderwildwood.oboegaki.tasks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class RepeatTest {

    private val now = Instant.parse("2026-12-03T15:00:00Z")
    private val due = Due.Day(LocalDate.of(2026, 12, 10))

    @Test
    fun aRepeatIsWrittenAsAPlainRule() {
        assertEquals("FREQ=DAILY;INTERVAL=35", Repeat(Every.DAYS, 35).rule)
        assertEquals("FREQ=YEARLY;INTERVAL=1", Repeat(Every.YEARS, 1).rule)
    }

    @Test
    fun everyPlainRuleReadsBackAsItself() {
        for (every in Every.entries) for (n in listOf(1, 2, 35, Repeat.MAX_INTERVAL)) {
            assertEquals(Repeat(every, n), Repeat.of(Repeat(every, n).rule))
        }
    }

    @Test
    fun aRuleFromElsewhereIsReadWhenItIsPlain() {
        assertEquals(Repeat(Every.WEEKS, 1), Repeat.of("FREQ=WEEKLY"))
        assertEquals(Repeat(Every.MONTHS, 3), Repeat.of("RRULE:freq=monthly;interval=3;WKST=MO"))
    }

    @Test
    fun aRuleThatSaysMoreIsNotShownAsPlain() {
        assertNull(Repeat.of("FREQ=WEEKLY;BYDAY=MO,TH"))
        assertNull(Repeat.of("FREQ=DAILY;COUNT=5"))
        assertNull(Repeat.of("FREQ=DAILY;UNTIL=20270101"))
        assertNull(Repeat.of("FREQ=HOURLY"))
        assertNull(Repeat.of("FREQ=DAILY;INTERVAL=0"))
        assertNull(Repeat.of("FREQ=DAILY;INTERVAL=x"))
        assertNull(Repeat.of(""))
        assertNull(Repeat.of(null))
    }

    @Test
    fun aNewTaskWithARepeatReadsBackAndMovesOn() {
        val rule = Repeat(Every.DAYS, 35).rule
        val text = newTask("t-1", Fields("Water the ferns", due = due, repeats = rule), now)
        assertEquals(rule, readTask(text)!!.fields.repeats)
        val next = nextOccurrence(text)!!
        assertEquals(LocalDate.of(2027, 1, 14), readTask(next)!!.fields.due!!.day())
        assertEquals(rule, readTask(next)!!.fields.repeats)
    }

    @Test
    fun settingAndTakingOffARepeatOnAnExistingTask() {
        val plain = Fields("Water the ferns", due = due)
        val text = newTask("t-2", plain, now)
        val weekly = plain.copy(repeats = Repeat(Every.WEEKS, 2).rule)
        val repeating = applyFields(text, plain, weekly, now)
        assertTrue(repeating.contains("RRULE:FREQ=WEEKLY;INTERVAL=2"))
        val stopped = applyFields(repeating, weekly, plain, now)
        assertFalse(stopped.contains("RRULE"))
        assertNull(readTask(stopped)!!.fields.repeats)
    }

    @Test
    fun aRuleSetElsewhereIsKeptWhenOtherFieldsChange() {
        val rule = "FREQ=WEEKLY;BYDAY=MO,TH"
        val text = newTask("t-3", Fields("Ada Whitlock's lessons", due = due, repeats = rule), now)
        val from = readTask(text)!!.fields
        val renamed = applyFields(text, from, from.copy(summary = "Ada Whitlock's piano lessons"), now)
        assertEquals(rule, readTask(renamed)!!.fields.repeats)
    }

    @Test
    fun theSideThatChangedTheRepeatWinsAMerge() {
        val base = Fields("Water the ferns", due = due)
        val local = base.copy(repeats = Repeat(Every.DAYS, 3).rule)
        assertEquals(local.repeats, mergeFields(base, local, base).repeats)
        assertEquals(local.repeats, mergeFields(base, base, local).repeats)
    }
}
