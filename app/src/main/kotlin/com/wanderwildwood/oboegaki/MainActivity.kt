package com.wanderwildwood.oboegaki

import com.wanderwildwood.oboegaki.ui.DarkMode
import com.wanderwildwood.oboegaki.ui.DarkSelection
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.TextOverflow
import com.wanderwildwood.oboegaki.desktop.DesktopSync
import com.wanderwildwood.oboegaki.today.Entry
import com.wanderwildwood.oboegaki.sync.HomeAccount
import com.wanderwildwood.oboegaki.ui.TextSize
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mudita.mmd.ThemeMMD
import com.wanderwildwood.oboegaki.notes.Keeping
import com.wanderwildwood.oboegaki.notes.Move
import com.wanderwildwood.oboegaki.notes.Notes
import com.wanderwildwood.oboegaki.notes.Showing
import com.wanderwildwood.oboegaki.notes.SyncApps
import com.wanderwildwood.oboegaki.notes.sharedText
import com.wanderwildwood.oboegaki.ui.PicturesDialog
import com.wanderwildwood.oboegaki.ui.PicturesFailedDialog
import com.wanderwildwood.oboegaki.ui.houseTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wanderwildwood.oboegaki.ui.AboutDialog
import com.wanderwildwood.oboegaki.ui.ListScreen
import com.wanderwildwood.oboegaki.ui.NoteScreen
import com.wanderwildwood.oboegaki.ui.SettingsScreen
import com.wanderwildwood.oboegaki.ui.ShareScreen
import com.wanderwildwood.oboegaki.ui.RecordScreen
import com.wanderwildwood.oboegaki.ui.RecordStartScreen
import com.wanderwildwood.oboegaki.ui.ScanScreen
import com.wanderwildwood.oboegaki.ui.OutsideScreen
import com.wanderwildwood.oboegaki.hearing.RecordService
import com.wanderwildwood.oboegaki.hearing.Voice
import com.wanderwildwood.oboegaki.remind.NoteLink
import com.wanderwildwood.oboegaki.remind.Reminders
import com.wanderwildwood.oboegaki.remind.TASK
import com.wanderwildwood.oboegaki.tasks.Tasks
import com.wanderwildwood.oboegaki.ui.TaskScreen
import com.wanderwildwood.oboegaki.ui.TasksScreen
import com.wanderwildwood.oboegaki.ui.TrashScreen
import android.net.ConnectivityManager
import android.net.Network
import com.wanderwildwood.oboegaki.ui.SetupScreen
import com.wanderwildwood.oboegaki.ui.SignInScreen
import com.wanderwildwood.oboegaki.ui.ObsidianScreen
import com.wanderwildwood.oboegaki.ui.WebDavScreen
import com.wanderwildwood.oboegaki.ui.monochrome
import com.wanderwildwood.oboegaki.ui.ArmedScope
import com.wanderwildwood.oboegaki.ui.EInkDialog
import com.wanderwildwood.oboegaki.ui.LockedNoteScreen
import com.wanderwildwood.oboegaki.ui.PinDialog
import com.wanderwildwood.oboegaki.ui.SaidDialog
import com.wanderwildwood.oboegaki.ui.SetPinDialog
import com.wanderwildwood.oboegaki.ui.lockedId
import com.wanderwildwood.oboegaki.ui.lockedRow
import com.wanderwildwood.oboegaki.notes.LockOutcome
import com.wanderwildwood.oboegaki.notes.Locks
import com.wanderwildwood.oboegaki.notes.embeds
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding

/** Something to be written down the moment the app opens: from "New note", or shared in. */
data class Capture(
    val title: String,
    val text: String,
    /** Record at once: from the app's own Record shortcut only. */
    val record: Boolean = false,
    /** Record, asked for by another app: the Start screen, nothing heard until it is pressed. */
    val askRecord: Boolean = false,
    val open: Uri? = null,
    /** Pictures shared in, to become a note that shows them or a scan. */
    val pictures: List<Uri> = emptyList(),
    /** A note to open, from a reminder's notification; or "task:<uid>", a task's. */
    val note: String? = null,
    /** The Tasks page, from its shortcut. */
    val tasks: Boolean = false,
)

private sealed interface Screen {
    data object List : Screen
    data class Note(val path: String, val text: String, val fresh: Boolean, val title: String = "") : Screen
    data class Share(val path: String, val title: String) : Screen
    data object Settings : Screen
    data object SignIn : Screen
    data object WebDav : Screen
    data object Obsidian : Screen
    data object Recording : Screen
    /** A recording another app asked for, waiting for Start. */
    data object RecordStart : Screen
    /** [pictures]: shared in to be scanned, one page each, rather than photographed. */
    data class Scan(val pictures: kotlin.collections.List<Uri> = emptyList()) : Screen
    data class Outside(val uri: Uri) : Screen
    data object Tasks : Screen
    data object Trash : Screen
    /** One task; [name] null for a new one in [list]. */
    data class Task(val list: String, val name: String?, val fromList: Boolean = false) : Screen
    /** A locked note, opened with the PIN: [key] is held only while it is on the screen. */
    class Locked(val id: String, val content: com.wanderwildwood.oboegaki.notes.LockedContent, val key: ByteArray) : Screen
}

/** What the PIN is being asked for. */
private sealed interface LockAsk {
    data class Lock(val path: String) : LockAsk
    data class Open(val id: String) : LockAsk
    data class Unlock(val id: String) : LockAsk
}

/** The actions of the New note and Record shortcuts (res/xml/shortcuts.xml). */
private const val NEW_NOTE = "com.wanderwildwood.oboegaki.NEW_NOTE"
private const val RECORD = "com.wanderwildwood.oboegaki.RECORD"
private const val TASKS = "com.wanderwildwood.oboegaki.TASKS"

/** The Record shortcut's activity-alias (AndroidManifest.xml), which no other app can start. */
const val RECORD_SHORTCUT = "com.wanderwildwood.oboegaki.RecordShortcut"

/**
 * Whether a Record intent that reached [component] starts the microphone at once. Only through
 * the shortcut's alias: MainActivity is open to every app, so a Record sent there by name
 * waits for the reader's Start.
 */
fun recordsAtOnce(component: String?): Boolean = component == RECORD_SHORTCUT

class MainActivity : ComponentActivity() {

    companion object {
        /** A reminder's notification, pressed: open its note. */
        const val OPEN_NOTE = "com.wanderwildwood.oboegaki.OPEN_NOTE"
        const val EXTRA_PATH = "path"
    }

    private val capture: MutableState<Capture?> = mutableStateOf(null)
    private val turner = TurnWithPhone(this)

    /** Settings changed whether the screen turns with the phone. */
    fun turningChanged() = turner.set(Notes.preferences.turnWithPhone)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The volume buttons set the sound this app plays, also while nothing is playing.
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        Notes.init(this)
        // KompaktOS sets the text size for the whole phone; the size kept here waits for a phone that does not.
        if (!DarkMode.phoneDecides(this)) TextSize.load(Notes.preferences)
        turner.set(Notes.preferences.turnWithPhone)
        Notes.purgeSoon()
        Tasks.init(this)
        Voice.init(this)
        if (savedInstanceState == null) capture.value = captureFrom(intent)
        setContent {
            // Smaller, Standard or Larger: the text scale, for everything inside, dialogs too.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * TextSize.factor())) {
                ThemeMMD(colorScheme = monochrome, typography = houseTypography) { DarkSelection {
                    ArmedScope {
                        // A blinking cursor repaints its field twice a second for as long as it has
                        // focus, a refresh nobody asked for on an E Ink screen. Dialogs are inside this.
                        CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                            App(capture)
                        }
                    }
                } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureFrom(intent)?.let { capture.value = it }
    }

    /** Back on a network after none: whatever waited here goes up. */
    private val online = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Tasks.syncNow()
            Notes.syncNow()
        }
    }

    /** Stops listening for Home's change notices. */
    private var stopObservingHome: () -> Unit = {}

    override fun onStart() {
        super.onStart()
        // The phone's Nextcloud account, when it is Home's: followed on each change there.
        stopObservingHome = HomeAccount.observe(this) { Notes.checkHome() }
    }

    override fun onStop() {
        stopObservingHome()
        stopObservingHome = {}
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        turner.resume()
        Notes.refresh()
        Notes.checkHome()
        Notes.syncNow()
        Tasks.refresh()
        Tasks.syncNow()
        runCatching { getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(online) }
        if (Notes.preferences.keeping == Keeping.FOLDER) {
            if (Notes.preferences.wakeSyncthing) SyncApps.wakeSyncthing(this)
            Notes.watch()
        }
        // Anything left unheard because the app was closed partway is picked up on opening.
        Voice.catchUp(this)
        // A reminder the app could not ring, because it was stopped, rings now and says so.
        Reminders.syncSoon(this)
        // Desktop Sync left on comes back if the system had stopped it.
        DesktopSync.resumeIfWanted(this)
    }

    override fun onPause() {
        turner.pause()
        super.onPause()
        Notes.stopWatching()
        runCatching { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(online) }
    }

    /**
     * What the app was opened to take down, if anything: the New note or Record shortcut on
     * the icon, text shared from another app, or text selected in one and sent here.
     */
    private fun captureFrom(intent: Intent?): Capture? {
        intent ?: return null
        return when {
            // The same rule as a calendar's link: this screen is open to any app.
            intent.action == OPEN_NOTE -> NoteLink.safe(intent.getStringExtra(EXTRA_PATH), task = true)?.let { Capture("", "", note = it) }
            // A reminder's calendar event, opened in Memo from Datebook: its note, or the list if it is gone.
            intent.action == CalendarContract.ACTION_HANDLE_CUSTOM_EVENT -> NoteLink.path(intent)?.let { Capture("", "", note = it) }
            intent.action == NEW_NOTE -> Capture("", "")
            intent.action == RECORD ->
                if (recordsAtOnce(intent.component?.className)) Capture("", "", record = true) else Capture("", "", askRecord = true)
            intent.action == TASKS -> Capture("", "", tasks = true)
            // A file another app hands over, never a path into this app's own storage or providers.
            intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "content" &&
                intent.data?.authority?.startsWith(packageName) != true -> Capture("", "", open = intent.data)
            (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE) &&
                intent.type?.startsWith("image/") == true -> {
                val pictures = picturesIn(intent)
                if (pictures.isEmpty()) null else Capture("", "", pictures = pictures)
            }
            intent.action == Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
                // An article or a page shared with its name becomes a Markdown link to it.
                val shared = sharedText(intent.getStringExtra(Intent.EXTRA_SUBJECT), text)
                Capture(shared.title, shared.text)
            }
            intent.action == Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString() ?: return null
                Capture("", text)
            }
            else -> null
        }
    }

    /** The pictures a share carries: one, several, or only in its clip for some senders. */
    private fun picturesIn(intent: Intent): List<Uri> {
        val out = mutableListOf<Uri>()
        if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { out += it }
        } else {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { out += it }
        }
        if (out.isEmpty()) {
            val clip = intent.clipData
            if (clip != null) for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { out += it }
        }
        // As for a file to view: another app's content, never a file path or this app's own providers.
        return out.distinct().filter { it.scheme == "content" && it.authority?.startsWith(packageName) != true }
    }
}

@Composable
private fun App(capture: MutableState<Capture?>) {
    val context = LocalContext.current
    val notes by Notes.list.collectAsStateWithLifecycle()
    val sync by Notes.sync.collectAsStateWithLifecycle()
    val folderGone by Notes.folderGone.collectAsStateWithLifecycle()
    val shared by Notes.shared.collectAsStateWithLifecycle()
    val pinned by Notes.pins.collectAsStateWithLifecycle()
    val locked by Locks.list.collectAsStateWithLifecycle()
    val sharedWithMe by Notes.sharedWithMe.collectAsStateWithLifecycle()
    // A note held down in the list, and what the PIN is being asked for.
    var held by remember { mutableStateOf<com.wanderwildwood.oboegaki.notes.Note?>(null) }
    var lockAsk by remember { mutableStateOf<LockAsk?>(null) }
    var lockSaid by remember { mutableStateOf<String?>(null) }
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var showing by remember { mutableStateOf(Notes.preferences.showing) }
    var order by remember { mutableStateOf(Notes.preferences.order) }
    var aboutOpen by remember { mutableStateOf(false) }
    // Pictures shared in, waiting to be made a note or a scan.
    var pictures by remember { mutableStateOf<List<Uri>?>(null) }
    var picturesFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var keeping by remember { mutableStateOf(Notes.preferences.keeping) }
    val recordingSeconds by Voice.recording.collectAsStateWithLifecycle()
    val recordingPaused by Voice.paused.collectAsStateWithLifecycle()
    val made by Voice.made.collectAsStateWithLifecycle()
    val moving by Notes.moving.collectAsStateWithLifecycle()
    // Where the notes were, while the reader picks somewhere new for them.
    var move by remember { mutableStateOf<Move?>(null) }

    fun record() {
        RecordService.start(context)
        screen = Screen.Recording
    }
    // The microphone said no: say so, and when Android will not ask again, offer the app's own settings.
    var micDenied by remember { mutableStateOf<Boolean?>(null) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            record()
        } else {
            val activity = context as? android.app.Activity
            micDenied = activity == null || !activity.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
        }
    }
    fun recordAsking() {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            record()
        } else {
            askMic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // A note opens with what it says. One there but not readable just now is not opened: an
    // editor on nothing would save nothing over it.
    fun opened(path: String): Screen? {
        val text = Notes.read(path)
        if (text == null) android.widget.Toast.makeText(context, R.string.note_unreadable, android.widget.Toast.LENGTH_LONG).show()
        return text?.let { Screen.Note(path, it, fresh = false) }
    }

    // A recording just kept opens as its note.
    LaunchedEffect(made) {
        val path = made ?: return@LaunchedEffect
        Voice.opened()
        screen = opened(path) ?: Screen.List
    }

    val chooseFolder = rememberLauncherForActivityResult(FilesOpenTree()) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            Notes.preferences.folder = uri
            Notes.preferences.keeping = Keeping.FOLDER
            keeping = Keeping.FOLDER
            move?.let(Notes::finishMove) ?: Notes.refresh()
            screen = Screen.List
        }
        move = null
    }

    // A capture waits for somewhere to keep it, and then opens straight into a new note.
    // Dealt with after the screen is drawn, never during it: a permission asked for from a
    // cold start (Record, from the icon) must not be launched mid-composition.
    LaunchedEffect(capture.value, keeping) {
        val pending = capture.value
        if (pending?.note != null && pending.note.startsWith(TASK)) {
            capture.value = null
            val item = Tasks.store.find(pending.note.removePrefix(TASK))
            screen = if (item != null) Screen.Task(item.list, item.name) else Screen.Tasks
        } else if (pending?.tasks == true && keeping != Keeping.NOWHERE) {
            capture.value = null
            screen = Screen.Tasks
        } else if (pending?.note != null) {
            capture.value = null
            val text = Notes.read(pending.note)
            screen = if (text != null) Screen.Note(pending.note, text, fresh = false) else Screen.List
        } else if (pending?.open != null) {
            // A file to read needs nowhere to keep notes; keeping it does, and is offered only then.
            capture.value = null
            screen = Screen.Outside(pending.open)
        } else if (pending != null && pending.pictures.isNotEmpty() && keeping != Keeping.NOWHERE) {
            capture.value = null
            pictures = pending.pictures
        } else if (pending != null && pending.record && keeping != Keeping.NOWHERE) {
            capture.value = null
            recordAsking()
        } else if (pending != null && pending.askRecord && keeping != Keeping.NOWHERE) {
            capture.value = null
            screen = if (Voice.recording.value != null) Screen.Recording else Screen.RecordStart
        } else if (pending != null && keeping != Keeping.NOWHERE) {
            capture.value = null
            screen = Screen.Note(
                path = Notes.newPath(Notes.newFolder, pending.title),
                text = pending.text,
                fresh = true,
                title = pending.title,
            )
        }
    }

    if (keeping == Keeping.NOWHERE && screen != Screen.SignIn && screen != Screen.WebDav && screen !is Screen.Outside) {
        SetupScreen(
            onNextcloud = { screen = Screen.SignIn },
            onWebDav = { screen = Screen.WebDav },
            onFolder = { chooseFolder.launch(null) },
            onAbout = { aboutOpen = true },
        )
    } else {
        when (val now = screen) {
            Screen.List -> ListScreen(
                // The locked notes as rows of their own, "Locked note" and a date, nothing more.
                notes = notes + locked.map { lockedRow(it, stringResource(R.string.lock_row_title)) },
                shared = shared,
                pinned = pinned,
                canShare = keeping == Keeping.NEXTCLOUD,
                sync = sync,
                moving = moving,
                // Shares are Nextcloud's; anywhere else a view of them would be empty for good.
                showing = if (keeping != Keeping.NEXTCLOUD && showing == Showing.SHARED) Showing.ALL else showing,
                order = order,
                onView = { s, o ->
                    showing = s
                    order = o
                    Notes.preferences.showing = s
                    Notes.preferences.order = o
                },
                onOpen = { note ->
                    val id = lockedId(note.path)
                    if (id != null) lockAsk = LockAsk.Open(id) else opened(note.path)?.let { screen = it }
                },
                onHold = { held = it },
                // Made in the folder being shown, or where new notes go.
                onNew = { folder -> screen = Screen.Note(Notes.newPath(folder.ifEmpty { Notes.newFolder }), "", fresh = true) },
                onRecord = { recordAsking() },
                onScan = { screen = Screen.Scan() },
                onSettings = { screen = Screen.Settings },
                onTasks = { screen = Screen.Tasks },
                onOpenToday = { entry ->
                    when (entry) {
                        is Entry.OfTask -> { screen = Screen.Task(entry.item.list, entry.item.name, fromList = true) }
                        is Entry.OfNote -> { opened(entry.path)?.let { screen = it } }
                    }
                },
                onTrash = { screen = Screen.Trash },
                onPull = if (keeping.isServer) ({ Notes.syncAndWait(); Notes.sync.value }) else null,
                folderGone = keeping == Keeping.FOLDER && folderGone,
                onChooseFolder = { chooseFolder.launch(null) },
                onSendUp = { Notes.sendUpToEmptyFolder() },
                // The move to a folder on this phone, bringing the notes: the server is let go
                // only once they are there.
                onKeepHere = {
                    move = Notes.startMove(true)
                    chooseFolder.launch(null)
                },
            )
            Screen.Trash -> {
                BackHandler { screen = Screen.List }
                TrashScreen(onBack = { screen = Screen.List })
            }
            Screen.Tasks -> {
                BackHandler { screen = Screen.List }
                TasksScreen(
                    onOpen = { screen = Screen.Task(it.list, it.name) },
                    onNew = { screen = Screen.Task(it, null) },
                    onBack = { screen = Screen.List },
                )
            }
            is Screen.Task -> key(now.list, now.name) {
                TaskScreen(list = now.list, name = now.name, onClose = { screen = if (now.fromList) Screen.List else Screen.Tasks })
            }
            // Keyed by path so a second capture while one is open starts a new screen.
            is Screen.Note -> key(now.path) {
                NoteScreen(
                    path = now.path,
                    initialText = now.text,
                    fresh = now.fresh,
                    initialTitle = now.title,
                    onClose = { screen = Screen.List },
                    onShare = { path, title -> screen = Screen.Share(path, title) },
                )
            }
            is Screen.Locked -> key(now.id) {
                LockedNoteScreen(id = now.id, opened = now.content, key = now.key, onClose = { screen = Screen.List })
            }
            is Screen.Outside -> OutsideScreen(
                uri = now.uri,
                canKeep = keeping != Keeping.NOWHERE,
                onKeep = { name, text ->
                    val path = Notes.newPath(Notes.newFolder, name.substringBeforeLast('.').ifEmpty { name })
                    // A folder that will not take it just now leaves the file on the screen.
                    if (runCatching { Notes.shelf()?.write(path, text) }.isSuccess) {
                        Notes.afterEdit()
                        screen = Screen.Note(path, text, fresh = false)
                    } else {
                        android.widget.Toast.makeText(context, R.string.outside_not_kept, android.widget.Toast.LENGTH_LONG).show()
                    }
                },
                onClose = { screen = Screen.List },
            )
            is Screen.Scan -> ScanScreen(
                pictures = now.pictures,
                onDone = { pdf ->
                    // A scan that could not be kept stays on its screen, its pages there to try again.
                    val path = runCatching { Notes.saveScan(pdf) }.getOrNull()
                    if (path != null) screen = opened(path) ?: Screen.List
                    else android.widget.Toast.makeText(context, R.string.scan_not_saved, android.widget.Toast.LENGTH_LONG).show()
                    path != null
                },
                onCancel = { screen = Screen.List },
            )
            Screen.RecordStart -> RecordStartScreen(
                onStart = { recordAsking() },
                onBack = { screen = Screen.List },
            )
            Screen.Recording -> RecordScreen(
                seconds = recordingSeconds,
                paused = recordingPaused,
                onStop = {
                    RecordService.stop(context)
                    screen = Screen.List
                },
            )
            is Screen.Share -> ShareScreen(
                path = now.path,
                title = now.title,
                onBack = { screen = opened(now.path) ?: Screen.List },
            )
            Screen.Settings -> {
                BackHandler { screen = Screen.List }
                SettingsScreen(
                    sync = sync,
                    onMove = { to, bring ->
                        // The same kind of server again is a new sign-in to it, not a move.
                        if (to == Keeping.NEXTCLOUD && keeping == Keeping.NEXTCLOUD) {
                            screen = Screen.SignIn
                        } else if (to == Keeping.WEBDAV && keeping == Keeping.WEBDAV) {
                            screen = Screen.WebDav
                        } else {
                            move = Notes.startMove(bring)
                            when (to) {
                                Keeping.NEXTCLOUD -> screen = Screen.SignIn
                                Keeping.WEBDAV -> screen = Screen.WebDav
                                else -> chooseFolder.launch(null)
                            }
                        }
                    },
                    onSignIn = { screen = Screen.SignIn },
                    onWebDav = { screen = Screen.WebDav },
                    onObsidian = { screen = Screen.Obsidian },
                    onAbout = { aboutOpen = true },
                    onBack = {
                        keeping = Notes.preferences.keeping
                        screen = Screen.List
                    },
                )
            }
            Screen.Obsidian -> {
                BackHandler { screen = Screen.Settings }
                ObsidianScreen(onBack = { screen = Screen.Settings })
            }
            Screen.WebDav -> {
                fun back() {
                    move = null
                    screen = if (keeping == Keeping.NOWHERE) Screen.List else Screen.Settings
                }
                BackHandler { back() }
                WebDavScreen(
                    onSaved = { dav, folder ->
                        Notes.useWebDav(dav, folder)
                        keeping = Keeping.WEBDAV
                        move?.let(Notes::finishMove)
                        move = null
                        screen = Screen.List
                    },
                    onBack = { back() },
                )
            }
            Screen.SignIn -> {
                fun back() {
                    move = null
                    screen = if (keeping == Keeping.NOWHERE) Screen.List else Screen.Settings
                }
                BackHandler { back() }
                SignInScreen(
                    onSignedIn = {
                        keeping = Keeping.NEXTCLOUD
                        move?.let(Notes::finishMove)
                        move = null
                        screen = Screen.List
                    },
                    onBack = { back() },
                )
            }
        }
    }

    if (aboutOpen) AboutDialog(onDismiss = { aboutOpen = false })

    // Hold a note in the list: Lock; hold a locked one: Unlock.
    held?.let { note ->
        val id = lockedId(note.path)
        EInkDialog(onDismiss = { held = null }) {
            com.mudita.mmd.components.text.TextMMD(
                text = note.title,
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(androidx.compose.ui.Modifier.height(4.dp))
            com.mudita.mmd.components.text.TextMMD(
                text = stringResource(if (id != null) R.string.lock_unlock else R.string.lock_lock),
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                    held = null
                    when {
                        id != null -> lockAsk = LockAsk.Unlock(id)
                        embeds(note.text).isNotEmpty() -> lockSaid = context.getString(R.string.lock_refused_attachments)
                        note.path in sharedWithMe -> lockSaid = context.getString(R.string.lock_refused_shared)
                        else -> lockAsk = LockAsk.Lock(note.path)
                    }
                }.padding(vertical = 12.dp),
            )
            com.mudita.mmd.components.text.TextMMD(
                text = stringResource(if (id != null) R.string.lock_unlock_what else R.string.lock_lock_what),
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            )
        }
    }

    // Lock the note at [path] with the note key, and wipe the key; what to say, or null when done.
    suspend fun lockWith(path: String, key: ByteArray): String? = try {
        when (withContext(Dispatchers.IO) { runCatching { Notes.lock(path, key) }.getOrNull() }) {
            is LockOutcome.Locked -> null
            LockOutcome.HasAttachments -> context.getString(R.string.lock_refused_attachments)
            LockOutcome.NotThere -> context.getString(R.string.lock_gone)
            null -> context.getString(R.string.lock_failed)
        }
    } finally {
        key.fill(0)
    }

    when (val ask = lockAsk) {
        is LockAsk.Lock -> if (!Locks.hasPin()) {
            SetPinDialog(onSet = { key -> lockWith(ask.path, key) }, onDismiss = { lockAsk = null })
        } else {
            PinDialog(
                heading = stringResource(R.string.lock_lock_heading),
                action = stringResource(R.string.lock_lock),
                onRight = { key -> lockWith(ask.path, key) },
                onDismiss = { lockAsk = null },
            )
        }
        is LockAsk.Open -> PinDialog(
            heading = stringResource(R.string.lock_open_heading),
            action = stringResource(R.string.lock_open),
            onRight = { key ->
                val content = withContext(Dispatchers.IO) { runCatching { Locks.store.read(ask.id, key) }.getOrNull() }
                if (content == null) {
                    key.fill(0)
                    context.getString(R.string.lock_unreadable)
                } else {
                    screen = Screen.Locked(ask.id, content, key)
                    null
                }
            },
            onDismiss = { lockAsk = null },
        )
        is LockAsk.Unlock -> PinDialog(
            heading = stringResource(R.string.lock_unlock_heading),
            action = stringResource(R.string.lock_unlock),
            onRight = { key ->
                try {
                    val back = withContext(Dispatchers.IO) { runCatching { Notes.unlock(ask.id, key) }.getOrNull() }
                    if (back == null) context.getString(R.string.lock_unlock_failed) else null
                } finally {
                    key.fill(0)
                }
            },
            onDismiss = { lockAsk = null },
        )
        null -> Unit
    }
    lockSaid?.let { SaidDialog(it) { lockSaid = null } }

    pictures?.let { shared ->
        PicturesDialog(
            count = shared.size,
            onNote = {
                pictures = null
                scope.launch {
                    val path = withContext(Dispatchers.IO) { Notes.savePictures(shared) }
                    if (path != null) screen = Screen.Note(path, Notes.read(path).orEmpty(), fresh = false) else picturesFailed = true
                }
            },
            onScan = {
                pictures = null
                screen = Screen.Scan(shared)
            },
            onDismiss = { pictures = null },
        )
    }
    micDenied?.let { settingsToo ->
        com.wanderwildwood.oboegaki.ui.EInkDialog(onDismiss = { micDenied = null }) {
            com.mudita.mmd.components.text.TextMMD(
                text = stringResource(if (settingsToo) R.string.mic_denied_settings else R.string.mic_denied),
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
            )
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(16.dp))
            if (settingsToo) {
                com.mudita.mmd.components.buttons.ButtonMMD(
                    onClick = {
                        micDenied = null
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                            )
                        }
                    },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth().height(48.dp),
                ) { com.mudita.mmd.components.text.TextMMD(text = stringResource(R.string.mic_open_settings), style = androidx.compose.material3.MaterialTheme.typography.bodySmall) }
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(8.dp))
            }
            com.mudita.mmd.components.buttons.OutlinedButtonMMD(
                onClick = { micDenied = null },
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().height(48.dp),
            ) { com.mudita.mmd.components.text.TextMMD(text = stringResource(R.string.about_close), style = androidx.compose.material3.MaterialTheme.typography.bodySmall) }
        }
    }
    if (picturesFailed) PicturesFailedDialog(onDismiss = { picturesFailed = false })
}
