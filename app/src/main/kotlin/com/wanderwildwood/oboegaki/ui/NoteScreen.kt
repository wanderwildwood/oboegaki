package com.wanderwildwood.oboegaki.ui

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.checkbox.CheckboxMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import com.wanderwildwood.oboegaki.MainActivity
import com.wanderwildwood.oboegaki.R
import com.wanderwildwood.oboegaki.hearing.Voice
import com.wanderwildwood.oboegaki.notes.Keeping
import com.wanderwildwood.oboegaki.notes.Line
import com.wanderwildwood.oboegaki.notes.Notes
import com.wanderwildwood.oboegaki.notes.Reminder
import com.wanderwildwood.oboegaki.notes.addTask
import com.wanderwildwood.oboegaki.notes.continueList
import com.wanderwildwood.oboegaki.notes.embeds
import com.wanderwildwood.oboegaki.notes.folders
import com.wanderwildwood.oboegaki.notes.frontMatter
import com.wanderwildwood.oboegaki.notes.frontMatterHead
import com.wanderwildwood.oboegaki.notes.hasTasks
import com.wanderwildwood.oboegaki.notes.insertLine
import com.wanderwildwood.oboegaki.notes.isArchived
import com.wanderwildwood.oboegaki.notes.itemReminder
import com.wanderwildwood.oboegaki.notes.lines
import com.wanderwildwood.oboegaki.notes.moveItem
import com.wanderwildwood.oboegaki.notes.moveTarget
import com.wanderwildwood.oboegaki.notes.noteReminder
import com.wanderwildwood.oboegaki.notes.pictureOn
import com.wanderwildwood.oboegaki.notes.recordingOn
import com.wanderwildwood.oboegaki.notes.reminderText
import com.wanderwildwood.oboegaki.notes.removeLine
import com.wanderwildwood.oboegaki.notes.scanOn
import com.wanderwildwood.oboegaki.notes.toggle
import com.wanderwildwood.oboegaki.notes.toggleTaskLine
import com.wanderwildwood.oboegaki.notes.withItemReminder
import com.wanderwildwood.oboegaki.notes.withItemWords
import com.wanderwildwood.oboegaki.notes.withNoteReminder
import com.wanderwildwood.oboegaki.notes.withoutReminder
import com.wanderwildwood.oboegaki.remind.NoteLink
import com.wanderwildwood.oboegaki.remind.Reminders
import com.wanderwildwood.oboegaki.remind.itemAsTask
import com.wanderwildwood.oboegaki.remind.itemRingsHere
import com.wanderwildwood.oboegaki.tasks.Tasks
import kotlinx.coroutines.delay

/**
 * One note, read or written.
 *
 * A note with tasks in it opens as a list, where a tick is one tap and an item is added from the
 * foot, because that is what a shopping list is for in a shop: a keyboard covering half the
 * panel is in the way. Everything else opens to be written in. The pencil switches between them.
 *
 * It saves itself, a moment after the typing stops and again on the way out, so there is no
 * Save to forget. While it is open on Nextcloud it asks the server every half minute, so a list
 * two people are shopping from shows what the other just ticked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteScreen(
    path: String,
    initialText: String,
    fresh: Boolean,
    initialTitle: String = "",
    onClose: () -> Unit,
    onShare: (path: String, title: String) -> Unit = { _, _ -> },
) {
    var at by remember { mutableStateOf(path) }
    var loaded by remember { mutableStateOf(if (fresh) "" else initialText) }
    var body by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    var title by remember { mutableStateOf(if (fresh) initialTitle else at.substringAfterLast('/').substringBeforeLast('.')) }
    var writing by remember { mutableStateOf(fresh || !readable(initialText)) }
    var deleted by remember { mutableStateOf(false) }
    val changed by Notes.changed.collectAsStateWithLifecycle()
    val hearing by Voice.hearing.collectAsStateWithLifecycle()
    val pins by Notes.pins.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Back found the note could not be saved, and said so: a second Back leaves without it.
    var unsaved by remember { mutableStateOf(false) }

    // Whether what the editor holds is kept now. A folder that cannot be written just now (a
    // card taken out, a full phone) does not close the editor: what was typed stays, and is
    // tried again.
    fun trySave(): Boolean {
        if (deleted) return true
        val from = at
        val before = loaded
        val edited = body.text
        val saved = runCatching { Notes.save(at, loaded, body.text, title) }.getOrElse { return false }
        // What changed here, not what a merge brought in, says which reminders this phone set.
        Reminders.edited(context, from, saved.path, before, edited)
        at = saved.path
        loaded = saved.text
        unsaved = false
        if (saved.text != body.text) body = body.copy(text = saved.text, selection = TextRange(saved.text.length.coerceAtMost(body.selection.end)))
        return true
    }

    fun save() {
        if (!trySave()) android.widget.Toast.makeText(context, R.string.note_not_saved, android.widget.Toast.LENGTH_LONG).show()
    }

    // A moment after the typing stops.
    LaunchedEffect(body.text, title) {
        delay(1500)
        save()
    }

    // When a sync has brought something in, and nothing here is unsaved, show it.
    LaunchedEffect(changed) {
        if (body.text == loaded) {
            val now = Notes.read(at)
            if (now != null && now != loaded) {
                loaded = now
                body = body.copy(text = now, selection = TextRange(now.length.coerceAtMost(body.selection.end)))
            }
        }
    }

    // Every half minute while it is open, so a shared list keeps up.
    if (Notes.preferences.keeping.isServer) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(30_000)
                save()
                Notes.syncNow()
            }
        }
    }

    // On the way out by any door: back, home, the screen going off.
    val saveNow by rememberUpdatedState(::save)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                saveNow()
                Notes.afterEdit()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            saveNow()
            Notes.afterEdit()
        }
    }

    // What a share, a reminder or a move has to say, up until it is closed: a Toast's few
    // seconds can pass unread on this panel.
    var said by remember { mutableStateOf<String?>(null) }

    val close = {
        if (writing && !fresh && readable(body.text)) {
            writing = false
        } else if (trySave() || unsaved) {
            onClose()
        } else {
            // Not closed on what could not be kept: said so, and a second Back is the way out.
            unsaved = true
            said = context.getString(R.string.note_not_saved_back)
        }
    }
    BackHandler(onBack = close)

    val armed = rememberArmed()
    var menuOpen by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var noCalendar by remember { mutableStateOf(false) }
    // The note's own reminder being set (-1), or an item's, by its line.
    var reminding by remember { mutableStateOf<Int?>(null) }
    // The item held down, by its line: what to do with it.
    var holding by remember { mutableStateOf<Int?>(null) }
    // The item whose words are being changed, and the last one deleted, until something else is done.
    var rewording by remember { mutableStateOf<Line.Task?>(null) }
    var removed by remember { mutableStateOf<Removed?>(null) }
    val reminderVersion by Reminders.version.collectAsStateWithLifecycle()
    val hasCalendar = remember {
        context.packageManager.resolveActivity(Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI), 0) != null
    }
    // Send is offered only when some app other than this one takes text.
    val canSend = remember {
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_SEND).setType("text/plain"), 0)
            .any { it.activityInfo.packageName != context.packageName }
    }

    // The note as words, to a message, an email or wherever: its title, then what it says
    // without the front matter, which is for apps that keep notes, not for a reader.
    fun send() {
        save()
        val name = title.ifBlank { at.substringAfterLast('/').substringBeforeLast('.') }
        val words = body.text.removePrefix(frontMatterHead(body.text)).trim()
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, name)
            .putExtra(Intent.EXTRA_TEXT, if (words.isEmpty()) name else name + "\n\n" + words)
        // Memo takes shared text too; sending a note back into Memo would only copy it.
        val chooser = Intent.createChooser(intent, null)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            said = context.getString(R.string.no_app_for_that)
        }
    }

    // A calendar app's new event, with the note's title and words already in it. Which app,
    // and when, are the reader's to choose there.
    fun remind() {
        save()
        val name = title.ifBlank { at.substringAfterLast('/').substringBeforeLast('.') }
        // A plain timed event, the next hour for an hour, the shape every calendar takes: Mudita's
        // calendar choked on an event with a title and words but no times (Medicine, Wallet).
        val begin = (System.currentTimeMillis() / 3_600_000L + 1) * 3_600_000L
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, name)
            .putExtra(CalendarContract.Events.DESCRIPTION, reminderText(body.text))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 3_600_000L)
            .let { NoteLink.put(context, it, at) }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            noCalendar = true
        } catch (_: Exception) {
            // The calendar would not take it: keep the words instead, ready to paste.
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(name, name + "\n\n" + reminderText(body.text)))
            said = context.getString(R.string.calendar_would_not_take_it)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = {},
                navigationIcon = { BarButton(Icons.Back, stringResource(R.string.cd_back), close) },
                actions = {
                    if (armed.value) {
                        TextMMD(
                            text = stringResource(R.string.note_delete_confirm),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    // A folder that will not take it just now keeps the note open.
                                    // Nothing there to go is done only for a new note never kept;
                                    // a kept one not found is a folder gone, not a note.
                                    val gone = runCatching { Notes.delete(at) || (fresh && loaded.isEmpty()) }.getOrDefault(false)
                                    if (gone) {
                                        deleted = true
                                        onClose()
                                    } else {
                                        armed.value = false
                                        said = context.getString(R.string.note_not_done)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    } else {
                        if (writing) {
                            BarButton(Icons.Checklist, stringResource(R.string.cd_task_line)) {
                                val (text, moved) = toggleTaskLine(body.text, body.selection.end)
                                val cursor = (body.selection.end + moved).coerceIn(0, text.length)
                                body = TextFieldValue(text, TextRange(cursor))
                            }
                        } else {
                            BarButton(Icons.Edit, stringResource(R.string.cd_edit)) {
                                removed = null
                                writing = true
                            }
                        }
                        // Sharing is Nextcloud's, and needs something there to share.
                        if (Notes.preferences.keeping == Keeping.NEXTCLOUD && (body.text.isNotBlank() || title.isNotBlank())) {
                            BarButton(Icons.Share, stringResource(R.string.cd_share)) {
                                save()
                                onShare(at, title.ifBlank { at.substringAfterLast('/').substringBeforeLast('.') })
                            }
                        }
                        if (!isArchived(at) && (!fresh || body.text.isNotBlank())) {
                            val isPinned = at in pins
                            BarButton(
                                if (isPinned) Icons.Pinned else Icons.Pin,
                                stringResource(if (isPinned) R.string.cd_unpin else R.string.cd_pin),
                            ) {
                                save()
                                if (runCatching { Notes.togglePin(at) }.isFailure) said = context.getString(R.string.note_not_done)
                            }
                        }
                        BarButton(Icons.Delete, stringResource(R.string.cd_delete)) { armed.value = true }
                        // Remind me, Send and Archive, behind three dots: with Share, seven icons do
                        // not fit across the bar.
                        BarButton(Icons.More, stringResource(R.string.cd_more)) { menuOpen = true }
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 16.dp)) {
            if (writing) {
                // The front matter is the file's, not the writer's: the editor holds the words
                // under it, and the one line of it this app uses shows as the reminder's time.
                val head = remember(body.text) { frontMatterHead(body.text) }
                Writing(
                    title = title,
                    onTitle = { title = it },
                    body = body.without(head),
                    onBody = { body = it.with(head) },
                    focus = fresh,
                    continueLists = remember { Notes.preferences.listEnter },
                    reminder = remember(head) { noteReminder(body.text) },
                    onRemind = { reminding = -1 },
                )
            } else {
                // Undo sits under the page, so the list does not jump when an item goes.
                Box(Modifier.weight(1f)) { Reading(
                    title = title,
                    folder = at.substringBeforeLast('/', ""),
                    hearing = at in hearing,
                    text = body.text,
                    onToggle = { index ->
                        removed = null
                        body = body.copy(text = toggle(body.text, index))
                    },
                    onAdd = { item ->
                        removed = null
                        body = body.copy(text = addTask(body.text, item))
                    },
                    onRemind = { line -> reminding = line },
                    onHold = { line -> holding = line },
                ) }
                removed?.let { gone ->
                    UndoRow(gone.name) {
                        removed = null
                        body = body.copy(text = insertLine(body.text, gone.line, gone.raw))
                        save()
                        // One set on another phone goes back to ringing only there.
                        if (gone.elsewhere != null) Reminders.unclaim(context, at, gone.name, gone.elsewhere)
                    }
                }
            }
        }
    }

    if (menuOpen) {
        EInkDialog(onDismiss = { menuOpen = false }) {
            MenuRow(stringResource(R.string.note_remind)) {
                menuOpen = false
                reminding = -1
            }
            if (canSend && (body.text.isNotBlank() || title.isNotBlank())) {
                MenuRow(stringResource(R.string.note_send)) {
                    menuOpen = false
                    send()
                }
            }
            // Out of the way, not gone: archived, or brought back if it already is.
            if (!fresh || body.text.isNotBlank()) {
                val archived = isArchived(at)
                MenuRow(stringResource(if (archived) R.string.cd_unarchive else R.string.cd_archive)) {
                    menuOpen = false
                    // Put away only once what was typed is kept, and closed only once it went.
                    if (!trySave() || runCatching { (if (archived) Notes.unarchive(at) else Notes.archive(at)) ?: error("$at not moved") }.isFailure) {
                        said = context.getString(R.string.note_not_done)
                    } else {
                        deleted = true
                        onClose()
                    }
                }
                // To another folder; on Nextcloud, another category. An archived note goes back first.
                if (!archived) {
                    MenuRow(stringResource(R.string.note_move)) {
                        menuOpen = false
                        moving = true
                    }
                }
            }
        }
    }

    if (moving) {
        val here = at.substringBeforeLast('/', "")
        FolderDialog(
            heading = stringResource(R.string.note_move_heading),
            note = null,
            current = here,
            folders = remember { folders(Notes.list.value) },
            useLabel = stringResource(R.string.note_move_use),
        ) { chosen ->
            moving = false
            // The folder it is in already, or a name that cannot be one, is no move.
            val folder = chosen?.let { moveTarget(at, it).first }
            if (folder != null) {
                val moved = if (trySave()) runCatching { Notes.moveTo(at, folder) }.getOrNull() else null
                if (moved == null) {
                    said = context.getString(R.string.note_not_done)
                } else {
                    at = moved
                    val where = folder.ifEmpty { context.getString(R.string.settings_new_top) }
                    said = context.getString(R.string.note_moved, where)
                }
            }
        }
    }

    holding?.let { line ->
        val item = lines(body.text).getOrNull(line) as? Line.Task
        if (item == null) {
            holding = null
        } else {
            val toList = remember { Tasks.init(context); Tasks.defaultList() }
            EInkDialog(onDismiss = { holding = null }) {
                TextMMD(
                    text = withoutReminder(item.text),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                // Gone at one tap, as a list in a shop needs; Undo waits under the list.
                MenuRow(stringResource(R.string.cd_delete)) {
                    holding = null
                    val raw = body.text.split('\n')[line]
                    val elsewhere = itemReminder(item.text)?.takeIf { !itemRingsHere(context, at, item) }
                    body = body.copy(text = removeLine(body.text, line))
                    save()
                    removed = Removed(line, raw, withoutReminder(item.text), elsewhere)
                }
                MenuRow(stringResource(R.string.item_edit)) {
                    holding = null
                    rewording = item
                }
                MenuRow(stringResource(R.string.note_remind)) {
                    holding = null
                    reminding = line
                }
                // The item leaves the note and becomes a task: moved, not copied, so it is never
                // on both lists, and its reminder goes with it rather than ringing twice.
                MenuRow(stringResource(R.string.item_to_tasks, toList.name)) {
                    holding = null
                    removed = null
                    // It rings as a task where it rang as an item: on this phone if it was set here.
                    val ringsHere = itemRingsHere(context, at, item)
                    body = body.copy(text = removeLine(body.text, line))
                    save()
                    Tasks.add(toList.id, itemAsTask(item), ring = ringsHere)
                }
                // The dialog stays up while the item moves, so a few places are a few taps.
                val tasks = lines(body.text).filterIsInstance<Line.Task>()
                if (tasks.size > 1) {
                    val higher = remember(body.text, line) { moveItem(body.text, line, up = true) }
                    val lower = remember(body.text, line) { moveItem(body.text, line, up = false) }
                    fun put(to: Pair<String, Int>) {
                        removed = null
                        body = body.copy(text = to.first)
                        holding = to.second
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButtonMMD(onClick = { higher?.let(::put) }, enabled = higher != null, modifier = Modifier.weight(1f).height(48.dp)) {
                            TextMMD(text = stringResource(R.string.item_up), style = MaterialTheme.typography.bodySmall)
                        }
                        TextMMD(
                            text = stringResource(R.string.item_place, tasks.indexOfFirst { it.index == line } + 1, tasks.size),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButtonMMD(onClick = { lower?.let(::put) }, enabled = lower != null, modifier = Modifier.weight(1f).height(48.dp)) {
                            TextMMD(text = stringResource(R.string.item_down), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    rewording?.let { item ->
        WordsDialog(
            words = withoutReminder(item.text),
            onSet = { words ->
                rewording = null
                removed = null
                // A sync may have moved the item meanwhile, or taken it: then the words are added.
                val now = lines(body.text).filterIsInstance<Line.Task>()
                val found = now.firstOrNull { it.index == item.index && it.text == item.text } ?: now.firstOrNull { it.text == item.text }
                body = body.copy(text = if (found != null) withItemWords(body.text, found.index, words) else addTask(body.text, words))
                save()
            },
            onDismiss = { rewording = null },
        )
    }

    reminding?.let { line ->
        val text = body.text
        val name = title.ifBlank { at.substringAfterLast('/').substringBeforeLast('.') }
        val item = if (line >= 0) lines(text).getOrNull(line) as? Line.Task else null
        val current = if (item != null) itemReminder(item.text) else noteReminder(text)
        val here = remember(reminderVersion, current, at) {
            current != null && Reminders.isHere(context, at, Reminder(item?.let { withoutReminder(it.text) } ?: "", current))
        }
        fun put(value: String?) {
            body = body.copy(text = if (item != null) withItemReminder(body.text, line, value) else withNoteReminder(body.text, value))
            reminding = null
            save()
            if (value != null) Reminders.claim(context, at, item?.let { withoutReminder(it.text) } ?: "", value)
        }
        RemindDialog(
            heading = item?.let { withoutReminder(it.text) } ?: name,
            current = current,
            here = here,
            onSet = { put(it) },
            onRemove = if (current != null) ({ put(null) }) else null,
            onCalendar = if (item == null && hasCalendar) ({
                reminding = null
                remind()
            }) else null,
            onDismiss = { reminding = null },
        )
    }

    if (noCalendar) {
        EInkDialog(onDismiss = { noCalendar = false }) {
            TextMMD(text = stringResource(R.string.note_remind_none), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            OutlinedButtonMMD(
                onClick = { noCalendar = false },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { TextMMD(text = stringResource(R.string.about_close), style = MaterialTheme.typography.bodySmall) }
        }
    }
    said?.let { words ->
        EInkDialog(onDismiss = { said = null }) {
            TextMMD(text = words, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            OutlinedButtonMMD(
                onClick = { said = null },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { TextMMD(text = stringResource(R.string.about_close), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** A deleted item, kept for Undo: its line, [elsewhere] the reminder on it when another phone rings it. */
private class Removed(val line: Int, val raw: String, val name: String, val elsewhere: String?)

@Composable
private fun UndoRow(name: String, onUndo: () -> Unit) {
    Column {
        DottedRule(start = 0.dp)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextMMD(
                text = stringResource(R.string.item_deleted, name),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            OutlinedButtonMMD(onClick = onUndo, modifier = Modifier.height(48.dp)) {
                TextMMD(text = stringResource(R.string.item_undo), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** One item's words, changed without opening the whole note to be written in. */
@Composable
private fun WordsDialog(words: String, onSet: (String) -> Unit, onDismiss: () -> Unit) {
    var typed by remember { mutableStateOf(TextFieldValue(words, TextRange(words.length))) }
    val field = remember { FocusRequester() }
    val set = { if (typed.text.isNotBlank()) onSet(typed.text.trim()) }
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(text = stringResource(R.string.item_edit), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        // Asked from inside the dialog, a frame after it is drawn: the field is in its own window.
        val keyboardNow = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { field.requestFocus() }
            keyboardNow?.show()
        }
        Spacer(Modifier.height(8.dp))
        TextFieldMMD(
            value = typed,
            onValueChange = { typed = if ('\n' in it.text) it.copy(text = it.text.replace('\n', ' ')) else it },
            modifier = Modifier.fillMaxWidth().focusRequester(field),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { set() }),
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            OutlinedButtonMMD(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                TextMMD(text = stringResource(R.string.remind_cancel), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(12.dp))
            ButtonMMD(onClick = { set() }, enabled = typed.text.isNotBlank(), modifier = Modifier.weight(1f).height(48.dp)) {
                TextMMD(text = stringResource(R.string.item_save), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, onClick: () -> Unit) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
    )
}

@Composable
private fun Writing(
    title: String,
    onTitle: (String) -> Unit,
    body: TextFieldValue,
    onBody: (TextFieldValue) -> Unit,
    focus: Boolean,
    continueLists: Boolean,
    reminder: String?,
    onRemind: () -> Unit,
) {
    val focusBody = remember { FocusRequester() }
    // On its side the window is about 360 dp tall, and the title, the bar and the keyboard leave
    // the page a few lines: title and page then move together, and the page grows with its words.
    val short = rememberShortWindow()
    val form: @Composable () -> Unit = {
        TextFieldMMD(
            value = title,
            onValueChange = { onTitle(it.replace("\n", "")) },
            modifier = Modifier.fillMaxWidth().textActions(),
            textStyle = MaterialTheme.typography.titleLarge,
            placeholder = { TextMMD(text = stringResource(R.string.note_title_hint), style = MaterialTheme.typography.titleLarge) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusBody.requestFocus() }),
        )
        if (reminder != null) {
            ReminderLabel(reminder, onClick = onRemind, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 2.dp))
        }
        Spacer(Modifier.height(8.dp))
        TextField(
            value = body,
            onValueChange = { next ->
                // Enter in a checklist: the next item, or out of the list after an empty one.
                val listed = if (continueLists && next.selection.collapsed) continueList(body.text, next.text, next.selection.end) else null
                onBody(if (listed == null) next else TextFieldValue(listed.first, TextRange(listed.second)))
            },
            modifier = (if (short) Modifier.fillMaxWidth().defaultMinSize(minHeight = 240.dp) else Modifier.fillMaxSize()).focusRequester(focusBody).textActions(body, onBody),
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { TextMMD(text = stringResource(R.string.note_body_hint), style = MaterialTheme.typography.bodyLarge) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            // Not TextFieldMMD: its rule beneath belongs under a field, and this is the page.
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = MaterialTheme.colorScheme.surface,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.surface,
            ),
        )
    }
    if (short) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { form() }
    } else {
        form()
    }
    if (focus) {
        LaunchedEffect(Unit) { focusBody.requestFocus() }
    }
}

/** Lines longer than this are cut into rows of whole lines when they are taller than the page. */
private const val LONG_LINE = 300

/** One text line of a note: a heading folds on a tap. [shownText] is one run of it when the line was cut. */
@Composable
private fun TextLine(line: Line.Text, closed: Boolean, onFold: () -> Unit, shownText: String? = null, textModifier: Modifier = Modifier) {
    val heading = headingLevel(line.text) > 0
    TextMMD(
        text = shownText ?: if (heading) (if (closed) "+ " else "\u2212 ") + line.text.trimStart('#', ' ') else line.text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (heading) FontWeight.Bold else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (heading) Modifier.clickable(onClick = onFold) else Modifier)
            .padding(vertical = if (heading) 8.dp else 4.dp)
            .then(textModifier),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Reading(
    title: String,
    folder: String,
    hearing: Boolean,
    text: String,
    onToggle: (Int) -> Unit,
    onAdd: (String) -> Unit,
    onRemind: (Int) -> Unit,
    onHold: (Int) -> Unit,
) {
    var adding by remember { mutableStateOf("") }
    // A first heading that only says the title again is the file's business, not the reader's:
    // Obsidian and others write one, and here the title is already at the top.
    val parsed = remember(text, title) {
        // Front matter is for other apps; its one line for this one, a reminder, shows under the title.
        val hidden = frontMatter(text)
        val all = lines(text).filterNot { hidden != null && it.index in hidden }.dropLastWhile { it is Line.Text && it.text.isBlank() }
        val first = all.firstOrNull { !(it is Line.Text && it.text.isBlank()) }
        if (first is Line.Text && first.text.trimStart('#', ' ').trim().equals(title.trim(), ignoreCase = true) && first.text.startsWith("#")) {
            all - first
        } else {
            all
        }
    }

    val noteAt = remember(text) { noteReminder(text) }

    // Headings fold: a tap hides the lines under one, up to the next heading as big or bigger.
    // Nothing is written to the file, and the folds are forgotten when the note is closed.
    var folded by remember { mutableStateOf(emptySet<Int>()) }
    val shown = remember(parsed, folded) { withoutFolded(parsed, folded) }

    val fit = rememberWholeLineFit()
    val bodyStyle = MaterialTheme.typography.bodyLarge
    val headStyle = bodyStyle.copy(fontWeight = FontWeight.Bold)
    // Each item added at the foot pushes "Add an item" down a row, and after a few it was off the
    // screen with the cursor still in it: the next item was typed unseen. The page now follows,
    // as the list's own last-page turn does, so the row stays in view under the last items.
    val listState = rememberLazyListState()
    val wasList = remember { parsed.any { it is Line.Task } }
    var added by remember { mutableStateOf(0) }
    LaunchedEffect(added, parsed) {
        if (added == 0) return@LaunchedEffect
        withFrameNanos { }
        val info = listState.layoutInfo
        val row = info.visibleItemsInfo.firstOrNull { it.key == "add" }
        if (row == null || row.offset + row.size > info.viewportEndOffset) {
            // To the end first, where the row is sure to be laid out, then back until its foot
            // is the screen's foot.
            listState.scrollToItem((info.totalItemsCount - 1).coerceAtLeast(0))
            withFrameNanos { }
            val end = listState.layoutInfo
            val add = end.visibleItemsInfo.firstOrNull { it.key == "add" } ?: return@LaunchedEffect
            listState.scrollToItem(add.index)
            listState.scrollBy(-(end.viewportEndOffset - end.viewportStartOffset - add.size).toFloat())
        }
    }
    PagedColumn(modifier = Modifier.fillMaxSize().wholeLinePage(fit), state = listState, showCutRow = true) {
        item(key = "title") {
            TextMMD(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp, bottom = if (noteAt == null) 12.dp else 2.dp),
            )
            if (noteAt != null) {
                ReminderLabel(noteAt, onClick = { onRemind(-1) }, modifier = Modifier.padding(bottom = 12.dp, top = 2.dp))
            }
        }
        for (line in shown) {
            // A long paragraph line is cut into rows of whole lines, so a turn never opens on half a line.
            // Short lines (the many) stay one plain row: measuring every line of a long note is not free.
            if (line is Line.Text && line.text.length > LONG_LINE && scanOn(line.text) == null && pictureOn(line.text) == null && recordingOn(line.text) == null) {
                val heading = headingLevel(line.text) > 0
                val closed = line.index in folded
                val shownText = if (heading) (if (closed) "+ " else "\u2212 ") + line.text.trimStart('#', ' ') else line.text
                wholeLineItems(line.index, shownText, if (heading) headStyle else bodyStyle, fit, gap = if (heading) 16.dp else 8.dp) { run, _, textModifier ->
                    TextLine(line, closed, { folded = if (closed) folded - line.index else folded + line.index }, run, textModifier)
                }
                continue
            }
            item(key = line.index) {
                when (line) {
                    is Line.Task -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // A long press asks what to do with the item: a reminder, or to make it a task.
                            .semantics { role = Role.Checkbox; toggleableState = ToggleableState(line.done) }
                            .combinedClickable(onClick = { onToggle(line.index) }, onLongClick = { onHold(line.index) })
                            .padding(start = (line.indent.length * 8).dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // The box takes its own press as well as the row: MMD's checkbox hands its
                        // click handler a lambda even when given null, so a null here swallowed every
                        // tap on the box itself and only the words ticked anything.
                        CheckboxMMD(checked = line.done, onCheckedChange = { onToggle(line.index) }, modifier = Modifier.clearAndSetSemantics {})
                        Spacer(Modifier.width(8.dp))
                        val itemAt = itemReminder(line.text)
                        // The time it rings, while it still can: a ticked item's reminder is over. Under
                        // the words: beside them it left a long item a few letters' width.
                        Column(Modifier.weight(1f)) {
                            TextMMD(text = withoutReminder(line.text), style = MaterialTheme.typography.bodyLarge)
                            if (itemAt != null && !line.done) {
                                ReminderLabel(itemAt, onClick = { onRemind(line.index) }, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
                            }
                        }
                    }
                    is Line.Text -> if (scanOn(line.text) != null) {
                        val name = scanOn(line.text)!!
                        val path = if (folder.isEmpty()) name else "$folder/$name"
                        Pages(uri = Notes.shelf()?.uriOf(path), name = name)
                    } else if (pictureOn(line.text) != null) {
                        val name = pictureOn(line.text)!!
                        val path = if (folder.isEmpty()) name else "$folder/$name"
                        Picture(uri = Notes.shelf()?.uriOf(path), name = name)
                    } else if (recordingOn(line.text) != null) {
                        val name = recordingOn(line.text)!!
                        val path = if (folder.isEmpty()) name else "$folder/$name"
                        Player(uri = Notes.shelf()?.uriOf(path), hearing = hearing)
                    } else {
                        TextLine(line, line.index in folded, { folded = if (line.index in folded) folded - line.index else folded + line.index })
                    }
                }
            }
        }
        // A list grows from its foot; a note that is not a list is added to with the pencil.
        // One whose last item was just deleted is still a list.
        if (wasList || parsed.any { it is Line.Task }) item(key = "add") {
            TextFieldMMD(
                value = adding,
                onValueChange = { adding = it.replace("\n", "") },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
                placeholder = { TextMMD(text = stringResource(R.string.note_add_item)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (adding.isNotBlank()) {
                        onAdd(adding)
                        adding = ""
                        added++
                    }
                }),
            )
        }
        if (parsed.any { it is Line.Task }) item(key = "hint") {
            TextMMD(
                text = stringResource(R.string.note_items_hint),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 24.dp),
            )
        }
    }
}

/** How many # a heading line starts with (1 to 6), or 0 when the line is not a heading. */
internal fun headingLevel(text: String): Int {
    val t = text.trimStart()
    val n = t.takeWhile { it == '#' }.length
    return if (n in 1..6 && (t.length == n || t[n] == ' ')) n else 0
}

/** The lines left to show once the folded headings have hidden what lies under them. */
internal fun withoutFolded(all: List<Line>, folded: Set<Int>): List<Line> {
    if (folded.isEmpty()) return all
    val out = ArrayList<Line>(all.size)
    var hidingUnder = 0 // level of the folded heading now hiding lines, or 0
    for (line in all) {
        val level = if (line is Line.Text) headingLevel(line.text) else 0
        if (hidingUnder > 0) {
            if (level in 1..hidingUnder) hidingUnder = 0 else continue
        }
        out.add(line)
        if (level > 0 && line.index in folded) hidingUnder = level
    }
    return out
}

/** A note opens to be read rather than written when it holds tasks to tick or a recording to play. */
private fun readable(text: String): Boolean = hasTasks(text) || embeds(text).isNotEmpty()

/** What the editor shows: the text after [head], with the cursor and the keyboard's word moved to match. */
private fun TextFieldValue.without(head: String): TextFieldValue {
    if (head.isEmpty()) return this
    val n = head.length
    fun at(i: Int) = (i - n).coerceIn(0, text.length - n)
    return TextFieldValue(
        text.substring(n),
        TextRange(at(selection.start), at(selection.end)),
        composition?.let { TextRange(at(it.start), at(it.end)) },
    )
}

/** The editor's words back under [head], as the file has them. */
private fun TextFieldValue.with(head: String): TextFieldValue {
    if (head.isEmpty()) return this
    // Front matter closing at the very end of the file keeps its own line when words follow it.
    val top = if (head.endsWith("\n") || text.isEmpty()) head else head + "\n"
    val n = top.length
    return TextFieldValue(
        top + text,
        TextRange(selection.start + n, selection.end + n),
        composition?.let { TextRange(it.start + n, it.end + n) },
    )
}
