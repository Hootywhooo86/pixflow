# Pixflow — Video, but chunkier.

The 128bit family's pixel-style YouTube and YouTube Music app for Android. Square corners, hard edges, a pixel font and a chunky orange-and-purple palette on every screen.

**[Download the latest APK](https://github.com/Hootywhooo86/pixflow/releases/latest)** · [Landing page with a playable mock](https://hootywhooo86.github.io/pixflow/)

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

And the fun part:

- Quest log: streaks, XP, badges, and playlists as levels
- One 128bit account for your channels, playlists, likes, settings and history
- Finished videos and songs on your 128bit Tracker timeline
- Pixel widgets, a boot animation, tap sounds and buzz

## How it stays up to date

- **Every push** that touches the app builds the APKs and publishes a GitHub Release: the latest release from `main` (only if the unit tests pass), a prerelease from any other branch.
- **Every day** a [scheduled job](.github/workflows/sync-flow.yml) brings in fixes from the open-source project underneath, redoes the pixel look on new screens, builds and tests the result, and only then updates `main` and publishes new APKs.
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

## The 128bit family

- **Pixflow** is video: YouTube, queues, playlists, streaks and quests. It plays YouTube Music too.
- **128bitPlay** can open a title's trailer and soundtrack here.
- **128bit Tracker** shows what you finished watching.

## License and credit

Free software under the [GPL-3.0](License). Pixflow is a modified version of [Flow Android Client](https://github.com/Flow-Tube/Flow), © A-EDev and contributors. The font is Pixelify Sans, under the [SIL Open Font License](licenses/PixelifySans-OFL.txt).

Please report problems [here](https://github.com/Hootywhooo86/pixflow/issues). Pixflow is not affiliated with YouTube or Google.
