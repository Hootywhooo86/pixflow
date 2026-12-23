# Pixflow — Video, but chunkier.

The 128bit family's pixel-style YouTube player. Landing page + working mock live at https://hootywhooo86.github.io/pixflow/

## What it is

A YouTube player re-skinned in pixel style: chunky pixel play button, pixel progress bar, cartridge/arcade framing, playlists as levels and videos as tapes on a shelf. Watch streaks, finished videos, and cleared playlists pay XP into 128bitlife. The mock on the landing page actually plays (with sample tapes): an animated pixel scene, play/pause, a seekable pixel progress bar, next/prev through a fake queue, volume blocks, and a "Finish the queue" quest bar that fills as tapes complete.

## Relationship to 128bitlife and the family

Pixflow is the family's video quest source. Finished videos, watch streaks, and completed playlists emit events into the shared 128bit feed (`video.finished` / `playlist.cleared` / `streak.milestone`), so 128bitlife can turn watching into quests and badges — one more quest source in the family game, not a separate silo.

Where the lines sit:

- **Pixflow = video.** YouTube watching, queues, playlists, watch streaks.
- **128bitmusic = audio.** Listening stats, streaks, playlist quests for music.
- **pixelbrowser = general web browsing.** The chunky browser; Pixflow is the dedicated player inside that world, not a browser.

## Architecture

- One 128bit account + the shared family event feed, same as the rest of the family.
- Landing page is a static mock only; the real app build is Carlos's lane.

## Open product questions (Daniel's call)

- **YouTube API vs embed-only:** full API integration (search, subscriptions, queue sync) or a player skin over embeds? API quotas and terms decide a lot here.
- **Background play:** YouTube's rules restrict background audio for non-Premium; how does Pixflow handle lock-screen / PiP within the rules?
- **Queue sync:** does the Pixflow queue mirror YouTube's Watch Later, or live in the 128bit account?
- **Streak rules:** what counts toward a watch day — one finished video, minutes watched, a cleared playlist?
- **Ads:** Pixflow shows YouTube as YouTube serves it; no ad-blocking (terms + creator revenue).
- **Platform:** iOS/Android/both, native build or wrapped web app? TV app someday?

## Status

- Landing page + mock: live (coming-soon).
- Real app build: not started. Formspree ID still needed in the waitlist form (`YOUR_FORM_ID` placeholder with a local-confirm fallback).
- Not affiliated with YouTube or Google.
