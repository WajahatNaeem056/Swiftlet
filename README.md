# Swiftlet

<img align="right" width="100" src="docs/icon.png" alt="Swiftlet icon">

An Android downloader for videos and photos from YouTube, Instagram, Facebook, TikTok, X and other social apps, as well as Telegram, Google Drive and direct file links. It has a built-in browser too.

<br clear="right">


---

## Features

**Browser**

- Tabs (reopen closed, select, open in background), history and bookmarks
- Choice of Google, DuckDuckGo or Bing
- Private window with its own cookies and cache, cleared on close
- Ad blocker (the adblock-rust engine) with switchable filter lists for ads and trackers, cookie notices and app promos, plus a pop-up blocker
- Translate page, with an optional always-translate setting
- Download button on video and post pages of social apps that opens the quality choice over the page, plus a list of the files found on other pages
- YouTube playlists: choose videos from a playlist or Mix, then download them as audio or 144p to 1080p video (not in the private window)
- Find in page, text size, save page, print, console and a JavaScript switch
- Homepage, site permissions, and export or import of bookmarks and history
- Desktop site, full screen video, file upload and delete browsing data

**Telegram**

- Downloads over 1, 4, 8 or 16 parallel connections (default 4)
- Pause and resume; only missing parts are fetched again
- Checks the file against Telegram’s SHA-256 chunk hashes and re-downloads bad parts
- Supports bot start links (the first file the bot sends is downloaded)
- Range download: every file, photo and video between two messages of a chat, with the text saved to `messages.txt` (needs **Grab all**)

**Social apps**

- YouTube: preview the video and pick your quality
- **Audio only** (M4A) where the video has sound that can be saved on its own
- Instagram, Facebook, TikTok, X, Threads and Reddit: videos and photos
- Snapchat: Spotlight videos
- Public posts only, no login needed
- With **Grab all**: up to 100 videos of a YouTube playlist, or 25 of a Mix (up to 720p), and every video of an Instagram post; otherwise one file per link

**Direct files and Google Drive**

- Any direct file link, with up to 16 connections, pause and resume (through aria2)
- Public Google Drive file links (not folders or private files)

**Proxy**

- Up to 3 MTProto proxies, used together, on their own settings page
- On/off switch and connection test
- Applies to Telegram only; other links are reached directly

**General**

- Keeps running with the screen off, with a progress notification (Live Updates on Android 16 and newer)
- Runs 1 to 4 downloads at once; the rest wait in a queue
- Accepts links shared from other apps, with an optional floating icon to pick the quality without leaving them
- All, Active and Finished tabs; delete or cancel downloads from the list
- History of the last 100 downloads; **Clear** removes failed downloads and their unfinished files, keeps paused downloads and finished files
- Light, dark or system theme

Files are saved to `Downloads/Swiftlet`.

## Requirements

- Android 12 or newer, arm64 device
- For Telegram links: a Telegram account and your own `api_id` and `api_hash` from [my.telegram.org](https://my.telegram.org) (API development tools)

## Using the app

Video links work right away: on the **Home** tab, paste the link and tap **Download**.

For Telegram links, sign in first:

1. Open **Settings**, enter `api_id`, `api_hash` and your phone number, then tap **Send code**.
2. Enter the login code (and your two-step verification password, if you have one).
3. On the **Home** tab, paste a message link and tap **Download**.

Supported Telegram links:

    https://t.me/channel/123
    https://t.me/c/1234567890/123
    https://t.me/channel/123?comment=456
    tg://resolve?domain=channel&post=123
    https://t.me/somebot?start=abc

For a range, turn on **Grab all** in Settings and paste the first message link; a sheet asks where to stop.

Invite links are not supported: join the chat in Telegram first, then use the message link.

Proxy links look like `https://t.me/proxy?server=...&port=...&secret=...`. Fake-TLS (`ee`) secrets are not supported.

## Command line (Termux or PC, not Windows)

Telegram links only, without proxy support.

    pip install telethon==1.46.0
    cd app/src/main/python
    python swiftlet.py get "https://t.me/channel/123" -c 4 -o ~/downloads
    python swiftlet.py bench "https://t.me/channel/123"
    python swiftlet.py logout

Options for `get`: `--sha256 HASH` to compare with a known hash, `--no-verify` to skip Telegram’s hash check. Installing `cryptg` makes decryption much faster.

## Building

**GitHub Actions:** every push builds a release APK (artifact `swiftlet-apk`). Add a repository secret `KEYSTORE_B64`, a base64-encoded keystore that uses the standard Android debug alias and passwords.

**Locally:** you need JDK 17, Gradle 9.6.0, Python 3.12 and the Android SDK.

    pip wheel --no-deps pyaes==1.6.1 -w app/wheels
    # place your keystore at app/debug.keystore
    # for direct and Drive links, place aria2c at app/src/main/jniLibs/arm64-v8a/libaria2c.so
    # for YouTube, place a QuickJS build at app/src/main/jniLibs/arm64-v8a/libqjs.so (see .github/workflows/build.yml)
    gradle assembleGithubRelease   # Play: gradle bundlePlayRelease

## Project layout

| File | Purpose |
|---|---|
| `python/swiftlet.py` | Download engine and CLI |
| `python/bridge.py` | Link between the UI and the engines |
| `python/web.py` | Video and photo downloads through yt-dlp |
| `python/threads.py` | Threads posts |
| `python/ranges.py` | Piece-by-piece downloads for video files |
| `python/tgrange.py` | Telegram range downloads |
| `python/direct.py` | Direct file and Drive downloads through aria2 |
| `Muxer.kt` | Joins separate video and audio |
| `MainActivity.kt` | Compose UI |
| `Browser.kt`, `BrowserExtras.kt`, `Web.kt` | Built-in browser |
| `PrivateActivity.kt` | Private window |
| `ShareActivity.kt`, `LinkActivity.kt` | Links from other apps |
| `BubbleService.kt`, `SheetActivity.kt` | Floating icon and its video card |
| `Translate.kt` | Page translation |
| `AdBlock.kt`, `rust/` | Ad blocker |
| `DownloadService.kt` | Foreground download service |
| `AesIge.java` | Hardware-backed AES for MTProto |

## Privacy and limits

- Translate page sends the page’s text to Google.
- Your session stays in the app’s private storage and is excluded from backups.
- From Telegram, only content your account can already access can be downloaded.
- Download only what you have the right to save.
- Chats that restrict saving content are refused.
- Telegram may rate-limit you; Swiftlet waits and then continues.

## Licence

Swiftlet is released under the [GPL-3.0](LICENSE). It includes or uses:
[uBlock Origin](https://github.com/gorhill/uBlock) (GPL-3.0),
[aria2](https://github.com/aria2/aria2) (GPL-2.0 or later),
[adblock-rust](https://github.com/brave/adblock-rust) and
[adblock-resources](https://github.com/brave/adblock-resources) (MPL-2.0),
[COUI-Kit](https://github.com/ItosEO/COUI-Kit) (MPL-2.0),
[yt-dlp](https://github.com/yt-dlp/yt-dlp) (Unlicense),
[Telethon](https://github.com/LonamiWebs/Telethon) and
[QuickJS](https://github.com/quickjs-ng/quickjs) (MIT).
