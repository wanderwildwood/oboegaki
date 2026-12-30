<img src="screenshots/icon-512.png" width="96" alt="">

# Memo

Notes, lists, voice notes and scans, kept as plain Markdown files in a folder you choose. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 11 or later.

| | | | |
|---|---|---|---|
| ![Every note](screenshots/1-list.png) | ![A checklist](screenshots/2-checklist.png) | ![Tasks](screenshots/3-tasks.png) | ![Where notes are kept](screenshots/4-storage.png) |

## Features

- **Notes and lists:** open the same files in Obsidian or any editor.
- **Voice notes:** recorded, then written out on the phone itself.
- **Scans:** photograph a page and keep it as a PDF.
- **Your storage:** Nextcloud, any WebDAV server, or a folder on the phone.
- **Tasks and reminders:** Nextcloud tasks, and reminders that ring.
- **Desktop Sync:** edit in a browser on your computer.
- **Locked notes:** encrypted behind a PIN and never synced.
- **Lock screen:** what is due and pinned notes, with Glance.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- A forgotten PIN cannot be got around: locked notes cannot be opened without it.
- On a Kompakt, switch Memo on in DuraSpeed, or it can be stopped and its reminders with it.
- Desktop Sync and plain `http` servers are not encrypted on their own. Use a VPN or `https`.

## Install

Download [oboegaki.apk](https://github.com/wanderwildwood/oboegaki/releases/latest/download/oboegaki.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

No ads and no tracking. Notes stay on the phone or go to the place you choose. A speech model for another language is downloaded from Hugging Face when you pick one. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
sh models/fetch.sh        # downloads the speech model and checks it by hash
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

Written from scratch. Bundled, as listed in [the guide](docs/GUIDE.md#license): [whisper.cpp](https://github.com/ggml-org/whisper.cpp) and OpenAI's [Whisper](https://github.com/openai/whisper) model (MIT); [OkHttp](https://square.github.io/okhttp/) (Apache 2.0) with the [Public Suffix List](https://publicsuffix.org) (MPL 2.0); [NanoHTTPD](https://github.com/NanoHttpd/nanohttpd) (BSD 3-Clause); AndroidX, Compose, [MMD](https://github.com/mudita/MMD), Kotlin and coroutines (Apache 2.0); [Lato](https://www.latofonts.com) by tyPoland Lukasz Dziedzic (SIL OFL 1.1); [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
