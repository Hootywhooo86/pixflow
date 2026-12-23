# Pixflow — Video, but chunkier.

The 128bit family's pixel-style YouTube and YouTube Music app for Android. Square corners, hard edges, a pixel font and a chunky orange-and-purple palette on every screen.

**[Download the latest APK](https://github.com/Hootywhooo86/pixflow/releases/latest)** · [Landing page with a playable mock](https://hootywhooo86.github.io/pixflow/)

Pixflow is a pixel version of [Flow](https://github.com/Flow-Tube/Flow) by A-EDev and contributors. The player, the music side, the recommendations and nearly everything under the hood are their work.

## Install

1. On your phone (Android 8 or newer), open the [latest release](https://github.com/Hootywhooo86/pixflow/releases/latest).
2. Under Assets, tap `pixflow-arm64-v8a.apk`. That fits almost every phone from the last years. For an old 32-bit phone take `pixflow-armeabi-v7a.apk`; if you're not sure, `pixflow.apk` works on all of them.
3. Open the download and tap Install. Android may first ask you to allow installs from your browser.

New builds install over the old one and keep your settings. `checksums.txt` lists the SHA-256 of each APK.

## What it does

- YouTube videos, Shorts, channels, playlists and search, with no ads and no Google account
- YouTube Music, with its own player, queue and synced lyrics
- Background play, picture-in-picture and downloads
- SponsorBlock, DeArrow and Return YouTube Dislike
- Recommendations worked out on the phone; history, playlists and subscriptions stay there too
- Import from YouTube, NewPipe and LibreTube

**Planned, not in the app yet:** playlists as levels, watch streaks, and XP and quests for 128bitlife. The quest bar on the landing page is a mock.

## How it stays up to date

- **Every push** that touches the app builds the APKs and publishes a GitHub Release: the latest release from `main` (only if the unit tests pass), a prerelease from any other branch.
- **Every day** [Sync Flow](.github/workflows/sync-flow.yml) looks for a new stable Flow release. It merges it, redoes the pixel look on new screens, builds and tests the result, and only then updates `main` and publishes new APKs.
- **If that fails**, `main` stays as it was and an issue labelled `flow-sync` lists the files or the step that needs a person.

[PIXFLOW.md](PIXFLOW.md) explains how to fix such an issue, how the pixel layer works, and how to build locally.

## Signing key

Without any setup, builds are signed with the **public test key** in `.github/pixflow-test.keystore`. Updates work, but anyone could sign an APK with that key, so only install builds from this repository's releases.

To use your own key, make one and keep a backup (if you lose it, no build can update the installed app):

```sh
keytool -genkeypair -keystore pixflow.keystore -alias pixflow -keyalg RSA -keysize 4096 -validity 36500
base64 -w0 pixflow.keystore   # macOS: base64 -i pixflow.keystore
```

Then add these under Settings → Secrets and variables → Actions:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | the `base64` output |
| `STORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `pixflow` |
| `KEY_PASSWORD` | the key password (the same as the keystore password, unless you chose another) |

Android won't install an app over one signed with a different key. When you switch, export your data in the app, uninstall it, then install the new build.

## Relationship to 128bitlife and the family

Pixflow is planned as the family's video quest source. Finished videos, watch streaks and completed playlists will emit events into the shared 128bit feed (`video.finished` / `playlist.cleared` / `streak.milestone`), so 128bitlife can turn watching into quests and badges — one more quest source in the family game, not a separate silo.

Where the lines sit:

- **Pixflow = video.** YouTube watching, queues, playlists, watch streaks.
- **128bitmusic = audio.** Listening stats, streaks, playlist quests for music. (Pixflow also plays YouTube Music, because Flow does.)
- **pixelbrowser = general web browsing.** The chunky browser; Pixflow is the dedicated player inside that world, not a browser.

## Open product questions (Daniel's call)

- **128bit account:** Flow works without any account. Is the 128bit account optional, and where do you sign in?
- **Queue sync:** does the queue stay on the phone or live in the 128bit account?
- **Streak rules:** what counts toward a watch day — one finished video, minutes watched, a cleared playlist?
- **Other platforms:** iOS would be a separate app; Flow is Android only.

## Status

- Android app: first version, on top of Flow and following its stable releases.
- Landing page + mock: live. The email form still needs a Formspree ID (`YOUR_FORM_ID` in `index.html`); until then it saves nothing and says so.

## License and credit

[GPL-3.0](License), the same as Flow. Flow is © A-EDev and contributors; if you like Pixflow, [support them](https://github.com/Flow-Tube/Flow#support--donations). The font is Pixelify Sans, under the [SIL Open Font License](licenses/PixelifySans-OFL.txt).

Please report Pixflow problems [here](https://github.com/Hootywhooo86/pixflow/issues), not to Flow. Pixflow is not affiliated with YouTube, Google or Flow.
