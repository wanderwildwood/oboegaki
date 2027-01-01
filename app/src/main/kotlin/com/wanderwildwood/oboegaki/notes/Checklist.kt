package com.wanderwildwood.oboegaki.notes

/**
 * A note read as lines, with the task lines picked out.
 *
 * A task is ordinary Markdown, `- [ ] milk` or `- [x] milk`, the form Obsidian, Nextcloud Notes
 * and GitHub all read, so a shopping list made here is a shopping list everywhere else too.
 * Nothing about a task is stored anywhere but in that line.
 */
sealed interface Line {
    val index: Int

    data class Task(override val index: Int, val indent: String, val done: Boolean, val text: String) : Line
    data class Text(override val index: Int, val text: String) : Line
}

private val TASK = Regex("""^(\s*)[-*+] \[( |x|X)\] ?(.*)$""")

fun lines(text: String): List<Line> =
    text.split('\n').mapIndexed { i, line ->
        val match = TASK.matchEntire(line)
        if (match != null) {
            val (indent, mark, rest) = match.destructured
            Line.Task(i, indent, mark != " ", rest)
        } else {
            Line.Text(i, line)
        }
    }

/** Whether the note has any tasks in it at all. */
fun hasTasks(text: String): Boolean = lines(text).any { it is Line.Task }

/**
 * Tick or untick the task on line [index], touching nothing else in the note. Only the one
 * character changes, so a tick merges cleanly with anything someone else did to other lines.
 */
fun toggle(text: String, index: Int): String {
    val all = text.split('\n').toMutableList()
    val line = all.getOrNull(index) ?: return text
    val match = TASK.matchEntire(line) ?: return text
    val open = line.indexOf('[', match.groups[1]!!.range.last + 1)
    val mark = if (line[open + 1] == ' ') 'x' else ' '
    all[index] = line.substring(0, open + 1) + mark + line.substring(open + 2)
    return all.joinToString("\n")
}

/**
 * A new task after the last one in the note, or at the end if there are none. The note keeps
 * its closing newline if it had one.
 */
fun addTask(text: String, task: String): String {
    val item = "- [ ] ${task.trim()}"
    if (text.isEmpty()) return "$item\n"
    val all = text.split('\n').toMutableList()
    val last = lines(text).lastOrNull { it is Line.Task }
    if (last != null) {
        all.add(last.index + 1, item)
        return all.joinToString("\n")
    }
    return if (text.endsWith("\n")) "$text$item\n" else "$text\n$item"
}

/** The note with line [index] taken out, as when an item is moved to Tasks. */
fun removeLine(text: String, index: Int): String {
    val all = text.split('\n').toMutableList()
    if (index !in all.indices) return text
    all.removeAt(index)
    return all.joinToString("\n")
}

/** [line] put back at [index], as when a deleted item is wanted after all: at the end if the note is shorter now. */
fun insertLine(text: String, index: Int, line: String): String {
    val all = text.split('\n').toMutableList()
    // The note's closing newline stays its last character.
    val end = if (all.last().isEmpty()) all.lastIndex else all.size
    all.add(index.coerceIn(0, end), line)
    return all.joinToString("\n")
}

/** The task on line [index] saying [words] instead. Its box, its indent and its reminder stay. */
fun withItemWords(text: String, index: Int, words: String): String {
    val all = text.split('\n').toMutableList()
    val line = all.getOrNull(index) ?: return text
    val match = TASK.matchEntire(line) ?: return text
    val at = itemReminder(match.groupValues[3])
    all[index] = line.substring(0, match.groups[3]!!.range.first).trimEnd() + " " + words.replace('\n', ' ').trim()
    val said = all.joinToString("\n")
    return if (at == null) said else withItemReminder(said, index, at)
}

/**
 * The task on line [index] moved past the one above it ([up]) or below it, each taking the items
 * indented under it along. Returns the new text and the task's new line, or null when there is
 * none to pass: a heading, a blank line or the item it is indented under ends the list.
 */
fun moveItem(text: String, index: Int, up: Boolean): Pair<String, Int>? {
    val parsed = lines(text)
    val item = parsed.getOrNull(index) as? Line.Task ?: return null
    fun depth(i: Int): Int? = (parsed.getOrNull(i) as? Line.Task)?.indent?.length
    val own = item.indent.length
    // The line after the last one indented under the item on line [from].
    fun end(from: Int): Int {
        var i = from + 1
        while ((depth(i) ?: -1) > own) i++
        return i
    }
    val first: Int
    val second: Int
    if (up) {
        var i = index - 1
        while ((depth(i) ?: -1) > own) i--
        if (depth(i) != own) return null
        first = i
        second = index
    } else {
        first = index
        second = end(index)
        if (depth(second) != own) return null
    }
    val stop = end(second)
    val all = text.split('\n')
    val moved = all.subList(0, first) + all.subList(second, stop) + all.subList(first, second) + all.subList(stop, all.size)
    return moved.joinToString("\n") to if (up) first else first + (stop - second)
}

/**
 * Turn the line the cursor is on into a task, or back into plain text. Returns the new text and
 * how far the cursor moved, so it stays on the same word.
 */
fun toggleTaskLine(text: String, cursor: Int): Pair<String, Int> {
    val start = text.lastIndexOf('\n', cursor - 1) + 1
    val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
    val line = text.substring(start, end)
    val match = TASK.matchEntire(line)
    return if (match != null) {
        val (indent, _, rest) = match.destructured
        val plain = indent + rest
        text.substring(0, start) + plain + text.substring(end) to (plain.length - line.length)
    } else {
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val bare = line.drop(indent.length).removePrefix("- ").removePrefix("* ")
        val task = "$indent- [ ] $bare"
        text.substring(0, start) + task + text.substring(end) to (task.length - line.length)
    }
}

/**
 * What Enter does in a checklist, as in Keep and Markor. [before] is the editor's text before
 * one keystroke and [after] with [cursor] the text after it. When that keystroke put a single
 * newline in the words of a task, the line it opened becomes the next unticked item, carrying
 * any words that were after the cursor, and the cursor goes to it. Enter on an item with no
 * words ends the list instead: the empty item goes and the cursor stays on that line, now plain
 * text. Returns the new text and cursor, or null when the keystroke was anything else and the
 * editor keeps it as it is. The items are ordinary `- [ ] ` lines, nothing else is written.
 */
fun continueList(before: String, after: String, cursor: Int): Pair<String, Int>? {
    if (after.length != before.length + 1) return null
    val at = cursor - 1
    if (at < 0 || at > before.length || after[at] != '\n') return null
    if (!after.regionMatches(0, before, 0, at) || !after.regionMatches(at + 1, before, at, before.length - at)) return null
    val start = before.lastIndexOf('\n', at - 1) + 1
    val end = before.indexOf('\n', at).let { if (it < 0) before.length else it }
    val line = before.substring(start, end)
    val match = TASK.matchEntire(line) ?: return null
    val words = match.groups[3]?.range?.first ?: line.length
    val split = at - start
    // Enter inside the indent or the box itself is an ordinary new line.
    if (split < words) return null
    if (line.substring(words).isBlank()) {
        return before.substring(0, start) + before.substring(end) to start
    }
    val indent = match.groupValues[1]
    val bullet = line[indent.length]
    val next = "$indent$bullet [ ] "
    val text = before.substring(0, at) + "\n" + next + line.substring(split).trimStart() + before.substring(end)
    return text to at + 1 + next.length
}

/** The files a note links the Obsidian way, `![[name.m4a]]`, by name, in order. */
fun embeds(text: String): List<String> =
    Regex("""!\[\[([^\]|]+)(?:\|[^\]]*)?]]""").findAll(text).map { it.groupValues[1].trim() }.toList()

/** [text] with a picture shown at its end, as a paragraph of its own: `![[name.jpg]]`. */
fun withPicture(text: String, name: String): String {
    val embed = "![[$name]]\n"
    val kept = text.trimEnd('\n')
    return if (kept.isEmpty()) embed else "$kept\n\n$embed"
}

/** Whether a line is only a link to a recording. */
fun recordingOn(line: String): String? =
    embeds(line.trim()).singleOrNull()?.takeIf { line.trim().startsWith("![[") && line.trim().endsWith("]]") && isSound(it) }

fun isSound(name: String): Boolean =
    listOf("m4a", "mp3", "wav", "ogg", "opus", "aac").any { name.lowercase().endsWith(".$it") }

/** Whether a line is only a link to a scanned PDF. */
fun scanOn(line: String): String? =
    embeds(line.trim()).singleOrNull()?.takeIf {
        line.trim().startsWith("![[") && line.trim().endsWith("]]") && it.lowercase().endsWith(".pdf")
    }

/** Whether a line is only a link to a picture. */
fun pictureOn(line: String): String? =
    embeds(line.trim()).singleOrNull()?.takeIf {
        line.trim().startsWith("![[") && line.trim().endsWith("]]") && isPicture(it)
    }

fun isPicture(name: String): Boolean =
    listOf("jpg", "jpeg", "png", "webp").any { name.lowercase().endsWith(".$it") }
