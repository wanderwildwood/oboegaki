# 覚書 oboegaki — Memo

Notes, lists, voice notes and scanned paper, kept as plain Markdown files in a folder you
choose: on your own Nextcloud, or anywhere on the phone. Built for the
[Mudita Kompakt](https://mudita.com/products/kompakt/) and its E Ink screen, and it will install
on any device with Android 11 or later, Supernote's tablets among them.

*Oboegaki* is 覚書, a memorandum: a thing written down so that it is not forgotten.

Not a fork. Written from scratch in Kotlin and Jetpack Compose, using Mudita's own
[MMD](https://github.com/mudita/MMD) design system, with speech recognition by
[whisper.cpp](https://github.com/ggml-org/whisper.cpp) running on the phone itself.

| | |
|---|---|
| ![Every note, newest first](../screenshots/1-list.png) | ![A list, ticked in one tap](../screenshots/2-checklist.png) |
| ![Tasks: what is still to do, from every note](../screenshots/3-tasks.png) | ![Where notes are kept: Nextcloud, a WebDAV server, or a folder on the phone](../screenshots/4-storage.png) |

## Where this is up to

On a Kompakt: notes and lists syncing through Nextcloud
between two phones, a list shared between them and ticked on one while added to on the other,
a voice note heard and written down, a page photographed and handed to the scanner.

## What it does

- **Deleted notes are kept for 7 days** in a hidden folder (`.trash`) next to your notes, then
  removed. *Trash* is in the view menu: *Restore* puts a note back in its folder, *Delete forever*
  and *Empty trash* remove at once, each on a second tap.

- **Notes** are Markdown files. A note's title is its file name, and folders are folders, so
  the same notes open as they are in Obsidian or any editor on a computer.
- **Lists** are ordinary `- [ ] milk` lines. A note with tasks in it opens as a list: a tick is
  one tap, and an item is added from the foot without opening the keyboard over the list.
  Hold an item to delete it (*Undo* waits under the list), change its words, move it up or down,
  set a reminder, or make it a task.
- **Voice notes.** The microphone starts recording at once and keeps going with the screen
  off. Stopping makes a note with the recording beside it, linked the way Obsidian links
  (`![[Voice 2026-10-03 0742.m4a]]`), and plays it in place. Then the phone listens to it and
  writes the words under the link; on a Kompakt that takes about as long as the recording.
  It hears English, or one of a dozen other languages chosen in the settings (Czech, Danish,
  Dutch, Finnish, French, German, Italian, Norwegian, Polish, Portuguese, Spanish, Swedish),
  and it mishears: the recording stays, and is the real one.
- **Scans.** A photograph of a page, from a camera app or one already taken. The page's
  corners are guessed and dragged where the guess is wrong, and it can be turned a quarter at
  a time. Each page is straightened and kept in black and white, in grays, or in color, and the
  pages become one PDF beside a note that shows them. There is no live preview, which on E Ink
  would be a smear, and no reading of the words on the page.
- **One list of everything**, the last note touched at the top, its folder named on the row.
  The line above it narrows the list to lists, voice notes, scans, shared notes, a folder, or
  the archive, and orders by newest, oldest or title. The magnifier searches titles and text.
- **Folders** are listed under *Folders* in the view line, and inside one the list starts with
  the way back up and a row for each folder within it. *New notes go in*, in the settings, names
  the folder new notes, voice notes, scans and pictures are made in, so Memo can be pointed at a
  whole Obsidian vault and still keep what the phone makes in one place of it.
- **Pinned** notes stay at the top. **Archived** notes move to an `Archive` folder, out of every
  view but their own, and a search still finds them.
- **Locked** notes stay on the phone behind a PIN: hold a note in the list and press *Lock*.
  See [Locked notes](#locked-notes).
- **From anywhere**: text shared from another app, or selected and sent with *Note*, becomes a
  note; an article or page shared with its name becomes a note called that, holding a Markdown
  link to it. New note and Record are shortcuts on the icon; a Markdown or text file opened
  from Files is shown, and kept as a note if you want it.
  *Note* in the selected-text menu can be switched off in Settings.
- **Pictures** shared from a gallery, a camera app or Files become a note that shows them, in
  grays at the width of the screen, with the pictures beside it (`![[Picture 2026-10-05
  1412.jpg]]`); or they are scanned, each one a page of the same PDF.
- **Reminders** ring on the phone, as an alarm clock does: *Remind me…* in a note's menu, or a
  long press on one item of a list. With the screen off the reminder fills the screen over the
  lock screen, with **Done** and **Snooze** on it and on its notification. Done ticks the item,
  or takes a note's reminder off; ticking an item by hand ends its reminder too. The time is
  written into the note, so it travels with it and reads plainly anywhere: at the end of an
  item, `- [ ] milk ⏰ 2026-10-08 17:00`, the way the Obsidian Reminder plugin writes one, and
  for a whole note a line in its front matter, `reminder: 2026-10-08 17:00`. A reminder rings
  only on the phone it was set on: on a list shared between two phones, each rings for its own,
  and one set somewhere else shows its time and can be made to ring here too. If the phone was
  off, or Memo was stopped, when one was due, it rings as soon as it can and says it is late.
  A note's reminder can still go to a calendar app instead, from the same place; in Datebook the
  event has an *Open in Memo* row that brings the note back.
- **Tasks** that are real tasks: on a Nextcloud, the same ones its Tasks app, Thunderbird or any
  CalDAV app shows, on a page of their own (the tick-in-a-circle at the top of the list). See
  [Tasks](#tasks).
- **Today**, at the top of the list, gathers the tasks, list items and notes due today or overdue.
  Under it, *Coming up* opens to what is due after today, grouped by day.
- **On the lock screen**, through [Glance](https://github.com/wanderwildwood/hitome), what is due
  today, then the pinned notes, each with its first open items under its title, so a pinned
  note can hold standing reminders that need no date. As KompaktOS's sleep screen, Glance lists as
  many more of the items as there is room for.

## Desktop Sync

A small web server runs *inside the app on the phone* and serves its own page to a browser on
your computer, like Google Keep in a tab: no cloud, no relay, nothing installed on the computer.
Design and protocol: [docs/DESKTOP-SYNC.md](DESKTOP-SYNC.md).

- **Notes** as cards: titles, text, checklists with tick boxes (a tick on the computer ticks on
  the phone, and the other way), pictures the note shows, its folder, its reminder. Search, a
  *Pinned* section, *Reminders*, *Archive*, and a list of your folders.
- Make, edit, pin, archive, bring back and delete notes; make a list; add items from the card.
  *Delete* moves a note to the *Trash* in the sidebar, where it can be restored or deleted for good.
- **Tasks**: the app's own Tasks, the ones synced with a Nextcloud, with add, tick, edit (due,
  priority, whether it rings on the phone) and delete.
- Live in both directions over a WebSocket, with polling as a fallback. Light and dark.
- If a note is changed on both at once, the edit that arrives last wins, and the other text is
  kept at the end of the note under *Edited elsewhere*. Edits to different lines are joined.
- Only what the app has is shown: there are no colors and no labels. *Delete* moves a note to
  the trash, as on the phone; *Delete forever* and *Empty trash* ask first.

**Setup.** Settings, *Desktop Sync*, switch on. *Show link* gives the address, a six-digit code
(works once; a new one appears by itself when it runs out). Open the address on the computer, type the code;
the browser remembers. Each computer gets its own key and is listed under *Paired computers* in the same settings, where it can be removed (or all of them); a computer not used for 30 days is removed by itself, and at most eight are kept. If you used Desktop Sync before this change, each computer pairs again once. Off by default. Once you switch it on it stays on until you switch it off: after a reboot, an app update or Android stopping Memo it comes back by itself. If it ever cannot start, it goes off and Settings says why, once.
Switch it off with the same row or *Stop* on the notification.

**Access.** *VPN only* is on by default: a request that does not come through a VPN (Tailscale,
or another VPN that gives the phone an address of its own) gets an empty 404 before its token is
even read. It is checked on every request, so the server starts whether or not the VPN is up.
Turned off, any device on the same Wi-Fi with the link can reach it. Every request also needs
the browser's own key; removing a computer (or *Remove all*) stops it at once. It speaks plain
`http`, which the VPN encrypts; on a network with no VPN the notes cross it in the clear.
Responses are never cached, carry a strict content policy, and never allow another website to
call the server. Writes are size-limited and go through the same code the screens use, so the
reminders, the lock screen, the pins and the Nextcloud sync follow an edit from the computer as
they follow one on the phone. The server is NanoHTTPD.

## Where the notes are kept

**On a Nextcloud.** You sign in on the server's own page, which gives this phone a password of
its own that you can take back from the server's security settings. Where Home is signed in to
a Nextcloud, **Use the phone's Nextcloud account** takes that account instead, with no password
to type. The notes are kept on the
phone as well, so they open with no signal, and are synced when the server can be reached:
when the app opens, after an edit, every half minute while a note is open, and when the list
is pulled down from its top (Tasks too), which says "Syncing…" and then "Up to date".

When the same note has been changed in two places, the changes are put together line by line.
Two people adding to a list at once both keep their additions. Where the same line was changed
two different ways there is no right answer, and both versions are kept, the other one as
`name (this phone).md`. Nothing is dropped to make a sync come out tidy.

**On any WebDAV server**: an address, a username, a password, and a folder on the server
(`Notes` unless you name another). It is synced exactly as a Nextcloud is, kept on the phone as
well and put together line by line, and works with servers that send no ETags or full
addresses in place of paths. The address is checked before anything is saved: a wrong
password, an address that is not WebDAV, or a certificate the phone does not trust each say
so. Where the service offers app passwords, use one.

**In a folder on the phone**, chosen through the system's picker. Nothing is synced by this
app; if another app syncs that folder, the notes go wherever it takes them. They are plain `.md`
files, so plugging the phone into a computer and copying the folder works with no sync at all.

**Changing your mind.** *Notes kept in*, at the top of the settings, offers the same three
places again. With *Bring these notes along* on, the notes, and the recordings, scans and
pictures beside them, are copied to the new place; the old place keeps every one. A note
already there under the same name with different words is not written over: the one coming in
is kept beside it as `name (other copy).md`.

### With Obsidian

A vault is a folder of Markdown files, so Memo can keep its notes in one. Obsidian itself is
free; what is needed is something to keep the phone's folder and the computer's the same.
*Using with Obsidian*, in the settings, says the same in short. Memo can be given the whole
vault: set *New notes go in* to a folder of it, such as `Kompakt`, to keep what the phone makes
together.

- **Obsidian Sync.** Install Obsidian on the phone and open the synced vault once. Obsidian
  keeps it in its own storage, where no other app can reach it, so in *Manage vaults* move the
  vault to a folder such as `Documents`, then choose that folder (or a folder inside it) in Memo.
- **[Syncthing](https://syncthing.net/)**, free, from the phone to the computer with no server
  in between. On Android it is the Syncthing-Fork app. Sync a folder on the phone to one on the
  computer, choose the phone's in Memo, and open the computer's as a vault. Both have to be on
  for the changes to cross. Obsidian rewrites `.obsidian/workspace.json` all the time, so add the
  ignore pattern `.obsidian/workspace*` in Syncthing on both, or it makes conflict copies.
  If notes from the computer arrive only once Syncthing-Fork is opened, switch on
  *Settings › Behavior › Service Control by Broadcast* in Syncthing-Fork, and Memo wakes it
  each time it opens (*Wake Syncthing-Fork when Memo opens*, on by default). On a Kompakt,
  also switch Syncthing-Fork on in DuraSpeed's list: Memo's settings have a button for it.
  The same button is there whenever reminders are set, since DuraSpeed stopping Memo stops
  its reminders; switch Memo on in the list too.
- **Nextcloud.** Keep the notes on Nextcloud, and let the Nextcloud desktop app keep the folder
  on the computer, to open as a vault.
- **A WebDAV service**, with no server of your own. [Koofr](https://koofr.eu/) has a free
  10 GB plan: keep the notes on *A WebDAV server* at `https://app.koofr.net/dav/Koofr` with an
  app password made in Koofr's settings, and let Koofr's desktop app keep the folder on the
  computer, to open as a vault.
- **DAVx⁵**, if it is already on the phone for contacts and calendars. Its *WebDAV mounts* put
  a WebDAV folder in the system's picker, so *In a folder on the phone* can choose it. The files
  are read from the server as they are opened, so with no signal they do not open, and two
  people's changes are not put together; *A WebDAV server* in Memo keeps a copy on the phone and
  merges.
- **A cable.** Notes in a folder on the phone can be copied to the vault over USB whenever you
  like.

## Locked notes

Hold a note in the list and press *Lock*. The first time, Memo says what a lock means and asks
for a PIN of 4 to 8 digits, twice; every later lock asks for the same PIN. A locked note shows in
the list of all notes as *Locked note* and the day it last changed, nothing more: not its title, its folder or
its words. Pressing it asks for the PIN; it then opens to be read and written in as any note, and
closes again, back to the list, as soon as it is left: Back, Home, or the screen going off. Hold
it and press *Unlock*, or *Unlock* in its menu, and it is an ordinary note again, where it was
(beside it as "name 2" if a note of that name has been made since), synced like any other.

**It never leaves the phone.** A locked note is taken out of the notes folder, so nothing that
reads the folder sees it: not the sync to Nextcloud or a WebDAV server, not Syncthing or whatever
else carries a folder on the phone, not Desktop Sync, not Glance's lock screen (its pin goes; the
list of pins is a file that syncs), not search, not Send or Nextcloud sharing, not the reminders.
Backups and phone-to-phone transfer are off for the whole app. The screen of an open locked note
is kept out of screenshots and the picture of the app in Recents.

**A locked note that was on a server before** is deleted there by the next sync, as a note
deleted on the phone is. Two things to know about that:

- If the note was changed on another device after this phone last synced, the sync does not
  delete a version this phone never saw: that version comes back to the phone as an ordinary
  note (the locked one stays locked). Lock that one too, or delete it.
- Deleted there is deleted as the server deletes. Nextcloud keeps deleted files in its own
  *Deleted files* for a while, and older versions in *Versions*; empty them on the server if the
  note should not be there at all. A folder carried by Syncthing may keep old versions the same
  way, if versioning is on. Another phone or computer that had the note keeps its copy until it
  next syncs.

A note shared with you is someone else's and cannot be locked here. A note you shared stops
being shared when the server's copy is deleted. A note that holds recordings, scans or pictures
cannot be locked, because their files beside it would stay readable; copy its words into a new
note and lock that one. A locked note's reminders do not ring while it is locked; unlocked, the
ones still to come ring on this phone again.

**How it is kept.** Each locked note is encrypted with AES-256-GCM by a random key that only
locked notes use. That key is kept encrypted with a key made from the PIN (PBKDF2-HMAC-SHA256,
210,000 rounds, a random salt), and that once more with a key in Android's keystore that never
leaves the phone, so the files copied off it cannot be tried against every PIN elsewhere. The
PIN itself is kept nowhere. After 5 wrong PINs in a row the next waits 30 seconds, and each
wrong one after that doubles the wait, up to 15 minutes. All of it is in the app's own storage, which no other app can read.

**A forgotten PIN cannot be got around**, by you, by Memo or by anyone: locked notes cannot be
opened without it. Settings has *Change the PIN for locked notes* (with the PIN now) and, for a
PIN forgotten, *Forgot the PIN: delete every locked note*, which deletes them and the PIN for good
so a new one can be set. Clearing the app's data or uninstalling it deletes them too.

## Sharing

On Nextcloud, and only there, a note can be shared with anyone else on the same server, to read or to change.
It is the server's own sharing, so both people's phones sync the one file. A note shared with
you is moved into your notes folder and marked as shared.

## Tasks

With the notes on a Nextcloud, the Tasks page shows that Nextcloud's task lists, one section
each: every calendar of yours that holds tasks, and the ones others have shared with you. They
sync both ways over CalDAV with the sign-in Memo already has, so a task ticked on the phone is
ticked in Nextcloud's Tasks app and in Thunderbird, and one added there turns up here. Nothing
else is needed on the phone, DAVx5 included.

- A task has a title, a due day or day and time, a priority, notes, and its list. A tick is one
  tap; a task opens to be changed; Delete asks twice. Hold a task
  to make it due today, tomorrow or another day, or to delete it, without opening it. Under a list's opened *Done* tasks,
  *Delete the done tasks* deletes them all at once, also asking twice. *New list* makes another list on the
  Nextcloud, and *New tasks go in*, in the settings, says which one new tasks go to. *Delete this
  list*, at the end of one of your own Nextcloud lists, deletes the list and its tasks, also asking
  twice; the Nextcloud keeps a deleted list in its trash bin for a while. A list shared with you
  read only, and the one kept on this phone, have no such row.
- Anything else in a task that another app put there (subtasks, categories, alarms, colors)
  is kept exactly as it was when Memo writes the task back.
- Changes made with no signal wait on the phone and go when there is one. Each list says when it
  last synced. If the same task was changed on the phone and somewhere else meanwhile, each
  field changed on only one side keeps that change; where both changed the same field, the
  server's stands and the phone's is written into the task's notes, so neither is lost.
- **Reminders.** A task due at a time rings on the phone as a note's reminder does, on the phone
  it was set on: a time set here rings here, which the task's page shows and can turn off. A
  task made somewhere else rings here once you turn it on. Alarms other apps put in a task are
  kept, for those apps, but Memo rings only by its own rule, so it never rings one task twice.
- **Move to Tasks.** A long press on an item of a list offers *Move to Tasks*. The item leaves the
  note and becomes a task, its ⏰ time becoming the task's due time, and its reminder moves with
  it: it rings as the task, not as the item as well.
- **Repeating tasks** made in another app are shown with *Repeats*. Ticking one that repeats every
  so many days, weeks, months or years moves it on to its next time, as Tasks.org does; one with
  any other rule (a count, "the second Tuesday") is finished by the tick, which its page says.
- **Without a Nextcloud**, tasks are kept in one list on the phone. Once Memo is on a Nextcloud,
  that list offers to move them there.

Tasks are Nextcloud's only: a plain WebDAV server or a folder keeps notes, not tasks.

## For other apps

Other apps can write notes in through a content provider, `com.wanderwildwood.oboegaki.capture`.
Everything is a `ContentResolver.call(uri, method, arg, extras)` that returns a Bundle with
`ok`, and when `ok` is false a `reason`:

| method | arg | extras | does |
|---|---|---|---|
| `ready` | | | `ok` if there is somewhere to keep notes, else `not_set_up` |
| `put` | a path such as `Dreams/2026-10-05 0712.md` | `text` | makes that note, or replaces its text; folders are made as needed, and it syncs like any edit |
| `remove` | the same kind of path | | deletes that note and nothing else; `ok` if it was already gone |

A path is relative to the notes folder, ends in `.md`, and has no `..`, no leading `/` and no
hidden names; anything else is `bad_path`. A failure is `failed`, with a `message`.

Only apps on a list in `capture/CaptureProvider.kt` get an answer, each known by its package name
and the SHA-256 of the certificate it is signed with; any other caller is `refused`. Dream Log
(`com.wanderwildwood.yumecho`) is the first. An app on the list should also name
`com.wanderwildwood.oboegaki` in its manifest's `<queries>`, so Android lets it see this one.

## Permissions

- `INTERNET`, to reach a Nextcloud (notes, and tasks over CalDAV) or a WebDAV server. Kept in a folder, nothing leaves the phone. Plain `http` is
  allowed, for a server at home or on Tailscale; over `http` on an ordinary network the notes
  and the app password can be read by anyone else on it, so give a server that has `https`
  as `https`.
- `FOREGROUND_SERVICE` is also what keeps Desktop Sync's server alive, with a notification and a
  Stop button, only while its switch is on. It uses the `INTERNET` permission to listen, not to
  call out.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, so that turning Desktop Sync on can show Android's own
  dialog asking to leave Memo out of battery optimization. Without it the phone's battery
  manager can restrict Memo and end Desktop Sync a minute after you leave the app. You can say no.
- `ACCESS_NETWORK_STATE`, to notice the phone is back on a network, so what was changed
  without one goes up then.
- `RECORD_AUDIO`, asked the first time the microphone is pressed and not before.
  `FOREGROUND_SERVICE` and `WAKE_LOCK`, so a recording carries on with the screen off, and so do
  turning it into words and downloading another language's speech model; Android shows a
  notification while they do.
- No camera permission: a camera app takes the photograph.
- `SCHEDULE_EXACT_ALARM`, so a reminder rings on the minute; `RECEIVE_BOOT_COMPLETED`, to set
  reminders again after a restart; `USE_FULL_SCREEN_INTENT`, for the reminder over the lock
  screen; `POST_NOTIFICATIONS`, which Android 13 and later ask for.

The words are worked out on the phone. Recordings go nowhere but where the notes go.

## Size

About 65 MB, nearly all of it the speech model, `ggml-base.en-q5_1` (57 MB, English only), the
same one [Dream Log](https://github.com/wanderwildwood/yumecho) uses.

Choosing another language for voice notes downloads Whisper's multilingual model,
`ggml-base-q5_1` (60 MB), once, from Hugging Face, into the app's own storage. It is used only
if its SHA-256 matches the one in the app. Choosing English again deletes it.

## Getting it, and keeping it

Download <https://github.com/wanderwildwood/oboegaki/releases/latest/download/oboegaki.apk> and
sideload it. That address always points at the newest release, and every release publishes a
`.sha256` beside the APK if you would rather check than trust.

For updates without doing this by hand, add this repository to
[Obtainium](https://github.com/ImranR98/Obtainium):

    https://github.com/wanderwildwood/oboegaki

**The application id is settled**: updates install over what you have, keeping your notes and
settings.

Questions, ideas, or just saying hello: the wander the dev Discord, <https://discord.gg/UMW8yJg7dQ>

## Building

```
sh models/fetch.sh        # downloads the speech model and checks it by hash
./gradlew assembleRelease
```

A release is signed by a keystore in `signing/`, which is not in this repository. Without it
the release APK builds **unsigned** and will not install anywhere; there is no fallback key by
design.

## License

GNU General Public License v3.0 only. Copyright wander wildwood.

The same list, with the full license texts, is in the app under About > Licenses.

Bundled, under their own licenses:

- [whisper.cpp](https://github.com/ggml-org/whisper.cpp) v1.9.4, MIT, in
  `app/src/main/cpp/whisper.cpp`, trimmed to the parts an Android CPU build compiles
- OpenAI's [Whisper](https://github.com/openai/whisper) model, MIT, as converted by the
  whisper.cpp project
- [OkHttp](https://square.github.io/okhttp/), Apache 2.0, with the
  [Public Suffix List](https://publicsuffix.org) inside it, Mozilla Public License 2.0
- [NanoHTTPD](https://github.com/NanoHttpd/nanohttpd) 2.3.1 and its WebSocket part, for Desktop
  Sync, BSD 3-Clause
- AndroidX and Jetpack Compose, [MMD](https://github.com/mudita/MMD), Kotlin and kotlinx.coroutines, Apache 2.0
- The [Lato](https://www.latofonts.com) typeface (inside MMD), SIL Open Font License 1.1, copyright 2010-2014 tyPoland Lukasz Dziedzic
- Icons from [Material Symbols](https://fonts.google.com/icons), Apache 2.0
