package com.wanderwildwood.oboegaki.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistTest {

    private val list = "# Groceries\n- [ ] milk\n  - [x] oat\n* [ ] bread\nnot a task\n"

    @Test
    fun readsTasksAndText() {
        val parsed = lines(list)
        assertEquals(Line.Text(0, "# Groceries"), parsed[0])
        assertEquals(Line.Task(1, "", false, "milk"), parsed[1])
        assertEquals(Line.Task(2, "  ", true, "oat"), parsed[2])
        assertEquals(Line.Task(3, "", false, "bread"), parsed[3])
        assertEquals(Line.Text(4, "not a task"), parsed[4])
        assertTrue(hasTasks(list))
        assertFalse(hasTasks("just words\n- a bullet"))
    }

    @Test
    fun tickingChangesOnlyTheMark() {
        assertEquals("# Groceries\n- [x] milk\n  - [x] oat\n* [ ] bread\nnot a task\n", toggle(list, 1))
        assertEquals("# Groceries\n- [ ] milk\n  - [ ] oat\n* [ ] bread\nnot a task\n", toggle(list, 2))
        assertEquals(list, toggle(list, 4))
        assertEquals(list, toggle(list, 99))
    }

    @Test
    fun aTaskWithBracketsInItsTextTicksTheRightOne() {
        assertEquals("- [x] buy [the] thing", toggle("- [ ] buy [the] thing", 0))
    }

    @Test
    fun aNewTaskGoesAfterTheLastTask() {
        assertEquals(
            "# Groceries\n- [ ] milk\n  - [x] oat\n* [ ] bread\n- [ ] eggs\nnot a task\n",
            addTask(list, "eggs"),
        )
        assertEquals("- [ ] eggs\n", addTask("", "eggs"))
        assertEquals("Shop\n- [ ] eggs\n", addTask("Shop\n", " eggs "))
        assertEquals("Shop\n- [ ] eggs", addTask("Shop", "eggs"))
    }

    @Test
    fun aLineBecomesATaskAndBack() {
        val (made, moved) = toggleTaskLine("Shop\nmilk\nbread", 7)
        assertEquals("Shop\n- [ ] milk\nbread", made)
        assertEquals(6, moved)
        val (back, movedBack) = toggleTaskLine(made, 12)
        assertEquals("Shop\nmilk\nbread", back)
        assertEquals(-6, movedBack)
        assertEquals("- [ ] milk" to 4, toggleTaskLine("- milk", 3))
    }

    @Test
    fun anEmptyLineAtTheCursorBecomesAnEmptyTask() {
        assertEquals("Shop\n- [ ] " to 6, toggleTaskLine("Shop\n", 5))
        assertEquals("- [ ] " to 6, toggleTaskLine("", 0))
    }

    @Test
    fun previewsDropMarkdownMarks() {
        assertEquals("Robin Wall Kimmerer", plain("> *Robin Wall Kimmerer*"))
        assertEquals("BRAIDING SWEETGRASS", plain("> > BRAIDING SWEETGRASS"))
        assertEquals("a bold word", plain("- a **bold** word"))
        assertEquals("snake_case_name stays", plain("snake_case_name stays"))
        assertEquals("Moss Gardens", plain("[Moss Gardens](https://example.org/moss)"))
        assertEquals("see Tide Tables today", plain("see [Tide Tables](https://example.org/t) today"))
        assertEquals("![[a.png]]", plain("![[a.png]]"))
        assertEquals("milk · bread", preview("# Shop\n- [ ] milk\n- [x] bread\n"))
        assertEquals("ask not", preview("![[Voice 0200.m4a]]\n\nask not\n"))
    }

    @Test
    fun embedsAndRecordings() {
        assertEquals(listOf("Voice 0200.m4a", "scan.pdf"), embeds("![[Voice 0200.m4a]]\ntext ![[scan.pdf|a page]]"))
        assertEquals("Voice 0200.m4a", recordingOn("  ![[Voice 0200.m4a]] "))
        assertEquals(null, recordingOn("![[scan.pdf]]"))
        assertEquals(null, recordingOn("see ![[Voice 0200.m4a]] here"))
    }

    @Test
    fun aPictureGoesAtTheEndAsItsOwnParagraph() {
        assertEquals("![[Garden.jpg]]\n", withPicture("", "Garden.jpg"))
        assertEquals("# Garden\n- [ ] kiln\n\n![[Garden.jpg]]\n", withPicture("# Garden\n- [ ] kiln\n", "Garden.jpg"))
        assertEquals("words\n\n![[a 2.png]]\n", withPicture("words\n\n\n", "a 2.png"))
        assertEquals(listOf("Garden.jpg"), embeds(withPicture("words", "Garden.jpg")))
        assertEquals("Garden.jpg", pictureOn(withPicture("words", "Garden.jpg").lines().last { it.isNotBlank() }))
    }

    @Test
    fun aDeletedItemGoesBackWhereItWas() {
        val gone = removeLine(list, 2)
        assertEquals(list, insertLine(gone, 2, "  - [x] oat"))
        // The list got shorter meanwhile: at its end, before the closing newline.
        assertEquals("- [ ] a\n- [ ] b\n", insertLine("- [ ] a\n", 9, "- [ ] b"))
        assertEquals("- [ ] a\n- [ ] b", insertLine("- [ ] a", 9, "- [ ] b"))
        assertEquals("- [ ] b\n", insertLine("", 0, "- [ ] b").trimEnd('\n') + "\n")
    }

    @Test
    fun newWordsKeepTheBoxTheIndentAndTheReminder() {
        assertEquals("# Groceries\n- [ ] milk\n  - [x] rye\n* [ ] bread\nnot a task\n", withItemWords(list, 2, " rye "))
        assertEquals("- [ ] tea ⏰ 2026-10-08 17:00", withItemWords("- [ ] milk ⏰ 2026-10-08 17:00", 0, "tea"))
        assertEquals("- [ ] tea", withItemWords("- [ ]", 0, "tea"))
        assertEquals(list, withItemWords(list, 4, "x"))
    }

    @Test
    fun anItemMovesWithWhatIsUnderIt() {
        val t = "- [ ] a\n  - [ ] a1\n- [ ] b\n- [ ] c\n"
        assertEquals("- [ ] b\n- [ ] a\n  - [ ] a1\n- [ ] c\n" to 1, moveItem(t, 0, up = false))
        assertEquals("- [ ] b\n- [ ] a\n  - [ ] a1\n- [ ] c\n" to 0, moveItem(t, 2, up = true))
        assertEquals("- [ ] a\n  - [ ] a1\n- [ ] c\n- [ ] b\n" to 3, moveItem(t, 2, up = false))
        // The ends, an only child, and a heading between are where it stops.
        assertEquals(null, moveItem(t, 0, up = true))
        assertEquals(null, moveItem(t, 3, up = false))
        assertEquals(null, moveItem(t, 1, up = true))
        assertEquals(null, moveItem(t, 1, up = false))
        assertEquals(null, moveItem("- [ ] a\n# x\n- [ ] b", 2, up = true))
    }
}
