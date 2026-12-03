package com.wanderwildwood.oboegaki.desktop

import com.wanderwildwood.oboegaki.notes.ARCHIVE_FOLDER
import com.wanderwildwood.oboegaki.notes.Line
import com.wanderwildwood.oboegaki.notes.Note
import com.wanderwildwood.oboegaki.notes.Trashed
import com.wanderwildwood.oboegaki.notes.trashedUntil
import com.wanderwildwood.oboegaki.notes.embeds
import com.wanderwildwood.oboegaki.notes.frontMatterHead
import com.wanderwildwood.oboegaki.notes.isArchived
import com.wanderwildwood.oboegaki.notes.isPicture
import com.wanderwildwood.oboegaki.notes.isSound
import com.wanderwildwood.oboegaki.notes.itemReminder
import com.wanderwildwood.oboegaki.notes.lines
import com.wanderwildwood.oboegaki.notes.noteReminder
import com.wanderwildwood.oboegaki.notes.withoutReminder
import com.wanderwildwood.oboegaki.tasks.Due
import com.wanderwildwood.oboegaki.tasks.Fields
import com.wanderwildwood.oboegaki.tasks.Item
import com.wanderwildwood.oboegaki.tasks.TaskList
import com.wanderwildwood.oboegaki.tasks.day
import com.wanderwildwood.oboegaki.tasks.local
import com.wanderwildwood.oboegaki.tasks.nextOccurrence
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/*
 * How the app's notes and tasks look to the page, and back. See the table in docs/DESKTOP-SYNC.md.
 * The page never sees a path it could not have got from the app, and never builds one.
 */

/** The note's words without its front matter: what the phone's editor shows. */
fun bodyOf(text: String): String = text.removePrefix(frontMatterHead(text))

/** [text] with its front matter kept from [whole] and its words replaced. */
fun withBody(whole: String, body: String): String = frontMatterHead(whole) + body

fun noteJson(note: Note, pinned: Boolean, shared: Boolean = false, sharedWithMe: Boolean = false): JSONObject {
    val text = note.text
    val items = JSONArray()
    for (line in lines(text)) {
        if (line !is Line.Task) continue
        items.put(
            JSONObject()
                .put("line", line.index)
                .put("done", line.done)
                .put("text", withoutReminder(line.text))
                .put("reminder", itemReminder(line.text) ?: JSONObject.NULL),
        )
    }
    val embedded = embeds(text)
    return JSONObject()
        .put("id", note.path)
        .put("title", note.title)
        .put("body", bodyOf(text))
        .put("v", versionOf(text))
        .put("modified", note.modified)
        .put("pinned", pinned)
        .put("shared", shared)
        .put("sharedWithMe", sharedWithMe)
        .put("archived", isArchived(note.path))
        .put("folder", if (isArchived(note.path)) note.folder.removePrefix(ARCHIVE_FOLDER).trimStart('/') else note.folder)
        .put("reminder", noteReminder(text) ?: JSONObject.NULL)
        .put("items", items)
        .put("pictures", JSONArray(embedded.filter(::isPicture).filter(::isSafePictureName)))
        .put("recordings", JSONArray(embedded.filter(::isSound)))
        .put("scans", JSONArray(embedded.filter { it.lowercase().endsWith(".pdf") }))
}

/** A note in the trash as the page sees it: its id is its folder in the trash, never a path. */
fun trashJson(t: Trashed): JSONObject =
    JSONObject()
        .put("id", t.slot)
        .put("title", t.title)
        .put("folder", if (isArchived(t.from)) t.folder.removePrefix(ARCHIVE_FOLDER).trimStart('/') else t.folder)
        .put("archived", isArchived(t.from))
        .put("deleted", t.at)
        .put("until", trashedUntil(t.at))

/** A due as the page's inputs write it: "2026-10-08" for a day, "2026-10-08T17:00" for a time on the phone's clock. */
fun dueText(due: Due?): String? = when (due) {
    null -> null
    is Due.Day -> due.date.toString()
    is Due.At -> due.local()?.let { it.withSecond(0).withNano(0).toString().take(16) }
}

/** The inverse of [dueText]; "" or null is no due date; anything else is refused. */
fun parseDueInput(text: String?, zone: ZoneId = ZoneId.systemDefault()): Due? {
    if (text.isNullOrEmpty()) return null
    return try {
        if (text.length == 10) Due.Day(LocalDate.parse(text))
        else if (text.length == 16 && text[10] == 'T') Due.At(LocalDateTime.parse(text), zone)
        else throw Refusal(400, "due must be like 2026-10-08 or 2026-10-08T17:00")
    } catch (e: java.time.format.DateTimeParseException) {
        throw Refusal(400, "due is not a real date")
    }
}

fun taskJson(item: Item, rings: Boolean): JSONObject {
    val f = item.task.fields
    return JSONObject()
        .put("list", item.list)
        .put("name", item.name)
        .put("summary", f.summary)
        .put("description", f.description)
        .put("due", dueText(f.due) ?: JSONObject.NULL)
        .put("priority", f.priority)
        .put("done", f.done)
        .put("repeats", item.task.repeats != null)
        .put("repeatWords", repeatWords(item.task.repeats) ?: JSONObject.NULL)
        // As the phone's task screen says it: a tick moves it on, or (a rule Memo can't follow) finishes it.
        .put("movesOn", item.task.repeats != null && runCatching { nextOccurrence(item.text) }.getOrNull() != null)
        .put("rings", rings)
}

fun taskListJson(list: TaskList, items: List<Item>, rings: (Item) -> Boolean): JSONObject =
    JSONObject()
        .put("id", list.id)
        .put("name", list.name)
        .put("readOnly", list.readOnly)
        .put("onPhone", list.onPhone)
        .put("items", JSONArray(items.map { taskJson(it, rings(it)) }))

/** Fields from a JSON object the page sent; only what is there, checked. */
fun fieldsFrom(o: JSONObject, base: Fields? = null, titleNeeded: Boolean = true): Fields {
    fun str(key: String, max: Int, fallback: String) =
        if (o.has(key)) requireText(o.optString(key, ""), key, max) else fallback
    val summary = str("summary", Limits.TASK_SUMMARY, base?.summary ?: "").replace('\n', ' ').trim()
    if (titleNeeded && summary.isEmpty()) throw Refusal(400, "a task needs a title")
    val priority = if (o.has("priority")) o.optInt("priority", -1) else (base?.priority ?: 0)
    if (priority !in 0..9) throw Refusal(400, "priority is 0 to 9")
    return Fields(
        summary = summary,
        description = str("description", Limits.TASK_DESCRIPTION, base?.description ?: ""),
        due = if (o.has("due")) parseDueInput(if (o.isNull("due")) null else o.optString("due")) else base?.due,
        priority = priority,
        done = if (o.has("done")) o.optBoolean("done") else (base?.done ?: false),
        // The page does not set a repeat; whatever the task has is kept.
        repeats = base?.repeats,
    )
}

private val DAY_WORDS = mapOf(
    "MO" to "Monday", "TU" to "Tuesday", "WE" to "Wednesday", "TH" to "Thursday",
    "FR" to "Friday", "SA" to "Saturday", "SU" to "Sunday",
)

/**
 * A task's RRULE in words for the page ("Every 2 weeks on Monday, Thursday, until 2026-12-31"),
 * or null if there is none or it says something these words don't cover; the page then says
 * only that it repeats.
 */
fun repeatWords(rule: String?): String? {
    if (rule.isNullOrBlank()) return null
    val parts = rule.removePrefix("RRULE:").split(';').mapNotNull { p ->
        p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0].trim().uppercase() to it[1].trim() }
    }.toMap()
    if (!parts.keys.all { it in setOf("FREQ", "INTERVAL", "UNTIL", "COUNT", "BYDAY", "WKST") }) return null
    val every = parts["INTERVAL"]?.let { it.toIntOrNull()?.takeIf { n -> n in 1..999 } ?: return null } ?: 1
    val unit = when (parts["FREQ"]?.uppercase()) {
        "DAILY" -> "day"
        "WEEKLY" -> "week"
        "MONTHLY" -> "month"
        "YEARLY" -> "year"
        else -> return null
    }
    val out = StringBuilder(if (every == 1) "Every $unit" else "Every $every ${unit}s")
    parts["BYDAY"]?.let { days ->
        if (unit != "week") return null
        val named = days.split(',').map { DAY_WORDS[it.trim().uppercase()] ?: return null }
        out.append(" on ").append(named.joinToString(", "))
    }
    parts["UNTIL"]?.let { until ->
        val d = until.take(8)
        if (d.length != 8 || !d.all(Char::isDigit)) return null
        out.append(", until ").append(d.substring(0, 4)).append('-').append(d.substring(4, 6)).append('-').append(d.substring(6, 8))
    }
    parts["COUNT"]?.let { count ->
        val n = count.toIntOrNull()?.takeIf { it > 0 } ?: return null
        out.append(if (n == 1) ", once" else ", $n times")
    }
    return out.toString()
}
