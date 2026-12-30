# Privacy

Last updated 29 December 2026.

Memo collects nothing about you and has no analytics, ads or tracking of any kind.

- **Notes, lists, recordings and scans** stay on the phone, or go to the place you chose for
  them: a folder on the phone, your own Nextcloud, or a WebDAV server you named. Nowhere else.
- **Tasks**, with the notes on a Nextcloud, are read from and written to that same Nextcloud
  over CalDAV, with the same app password. Without one, they stay on the phone.
- **Voice notes** are heard on the phone itself. For a language other than English, the speech
  model is downloaded once from Hugging Face when you choose it; nothing you record is sent.
- **The Nextcloud app password** and a WebDAV password are kept in the app's private storage,
  and backups are turned off, so they leave the phone only for the server they belong to.
- **Home** (`com.wanderwildwood.iori`): when it is installed, Memo asks it whether its dark mode
  switch is on, a yes or no. If Home is signed in to a Nextcloud and you choose "Use the phone's
  Nextcloud account", Memo also asks it for that account, after checking that the app answering
  really is Home, by its signing certificate. It keeps only that choice; the password stays Home's, is asked for when it is needed, and is let go when Home signs out.
- **Deleted notes** are kept for 7 days in a hidden folder next to your notes, wherever you keep
  them, then removed.
- **Reminders** are set on the phone's own alarm clock and ring only on the phone.
- **Locked notes** stay on the phone, encrypted with a key made from your PIN and the phone's
  keystore. They are never synced to Nextcloud or WebDAV, never served to Desktop Sync, never
  handed to Glance, and a copy on a server from before the lock is deleted there by the next sync.
  The PIN is kept nowhere; without it they cannot be opened, by anyone.
- **Today and pinned notes on the lock screen** (what is due today, and each pinned note's title
  and first open items) are handed to Glance, only when it is on the phone and the setting is on.
  If you choose Glance for KompaktOS's sleep screen, they stay on the screen while the phone
  sleeps, with more of the open items when there is room. They go no further.
- **Desktop Sync** is off until you switch it on in Settings, and only runs while it is on. While
  it runs, the phone itself serves your notes and tasks, in full, to a browser that has the link
  or the six-digit code. Nothing goes through any server of ours or anyone's: the browser talks
  to the phone directly. By default only a computer on your VPN (Tailscale or another) can reach
  it; turn *VPN only* off and any computer on the same home network with the link can; addresses on the
  internet or mobile data are always refused. It uses plain
  `http`, so on a network without a VPN the notes travel unencrypted. Each computer that pairs gets its own key, listed in Settings, where it can be removed (or all of
  them); a key not used for 30 days is dropped, and the phone keeps only a hash of it. Nothing you wrote is written to a log. Switch it off or tap Stop
  on its notification and it stops. Until then it stays on, and comes back by itself after a
  restart of the phone or an app update.
- **Dream Log** (the sibling app 夢帳, signed with the same key) may write a note into Memo through a capture provider, without a confirmation screen; Memo checks the caller's signing certificate first, and no other app can.
- **The microphone** is used only while you are recording.
- **Terms:** free software under the GNU General Public License v3 only, with no warranty.

<!-- shared-about privacy section -->
## Who we are

Memo is made by wander wildwood, an independent developer: one person, not a company. wander wildwood is the data controller for anything the app itself handles, and that is very little. What you put in Memo stays on your phone, or in the place you chose for it: your own Nextcloud or a WebDAV server you named. The only other request Memo makes is the speech model download from Hugging Face described above, a request for the model file that carries nothing you wrote or recorded. Nothing is sent to the developer, so the developer holds no data about you.

## How to contact us

Write to email@wanderthe.dev about your data, this policy or anything else. The same address is in the app, under About.

## Your rights

If you are in the EU, the EEA or the UK, the GDPR gives you the right to:

- see the personal data held about you (access)
- have it corrected (rectification) or deleted (erasure)
- limit how it is used (restriction)
- object to its use (objection)
- get a copy to take elsewhere (portability)
- withdraw your consent at any time, where something rests on it
- complain to a data protection supervisory authority, for example the one where you live

Similar laws elsewhere, such as the CCPA in California, give you the right to know, delete and correct, and to opt out of the sale or sharing of your data. Nothing from Memo is sold or shared.

Since Memo keeps what it stores on your phone, or on a server you chose, you can exercise most of these rights yourself: delete a note and empty the trash in the app, remove a paired browser in Settings, clear the app's data in Android's settings, or uninstall the app, which deletes all of it. For anything you cannot do yourself, write to the address above.

Memo connects to Hugging Face only to download a speech model, and only if you choose one. Hugging Face is separate from this app and from its developer, and what it receives is covered by its own privacy policy (https://huggingface.co/privacy); ask it about what it holds.
If you point Memo at a server of your own, what that server keeps is yours to manage.
<!-- /shared-about privacy section -->

<!-- shared-about legal section -->
## Legal basis (EU / EEA and UK)

The app gives the developer no personal data, so the developer needs no legal basis for it under the GDPR. What the app does on this phone, it does for you and for your own use. When it contacts a service or a server, it does so to provide a feature you use (Article 6(1)(b) GDPR).

## How long data is kept

What the app keeps on this phone stays until you delete it, clear the app's data in Android's settings or uninstall the app. Anything saved, shared or synced outside the app stays there until it is removed there. How long a service or a server keeps a request is set by whoever runs it.

## Dark mode

When Home, the author's launcher, is on the phone, the app follows its dark mode switch. It asks Home only whether dark mode is on, and the answer stays on the phone.
<!-- /shared-about legal section -->
