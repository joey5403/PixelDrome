# PixelDrome — Product Plan & Roadmap

**English** | [简体中文](ROADMAP.zh-CN.md)

> **Music, One Pixel at a Time.**
> An arcade cabinet in your pocket that happens to play your own music — the Navidrome library, and the songs on the phone.

This document is the single source of truth for planning. Working rhythm:
**every feature = code + tests + pixel design review** —
only then is it checked off.

---

## 1. Positioning & boundaries

**What**: an Android client for self-hosted Navidrome / Subsonic music servers,
where the retro pixel aesthetic is the product itself, not a skin.

**Who**: people who run their own music server and love 16-bit game aesthetics,
offline control and privacy.

**Three product principles**:
1. **No compromise on the pixel spec** — new UI follows `docs/DESIGN.md`:
   8px grid, hard borders, no gradients/blur, arcade copy.
2. **Finish before expanding** — a complete playback experience beats more
   features; each milestone converges on "daily-driver" quality.
3. **Privacy by default** — no telemetry, no third-party SDKs; credentials
   stored encrypted.

**Explicit non-goals**:
- ❌ Podcasts / internet radio
- ❌ Social features / account sign-up (clients connect to *your* server)
- ❌ Chromecast / AirPlay, equalizer (revisit later)
- ❌ A "modern" non-pixel theme

---

## 2. Feature map

Status: ✅ done · 🔨 in progress · 📋 planned · ◐ partial · 💤 parked (unplanned) · ⛔ won't do

| Domain | Feature | Status | Milestone |
|---|---|---|---|
| **Connection** | Server login (token auth + ping) | ✅ | M0 |
| | Encrypted credentials / logout / multi-server switching | ✅ | M5 |
| **Playback** | Album/track/search playback, background service, notification | ✅ | M0 |
| | Now Playing (progress, timer, transport, visualizer) | ✅ | M0 |
| | Quality badge — reports the playing stream (codec · bitrate), not the file | ✅ | v1.3 · v1.8.2 |
| | Mini now-playing bar | ✅ | M0 |
| | Queue screen (jump/reorder/remove/clear) | ✅ | M1 |
| | Queue insert — play next / add to queue (never replaces the live queue) | ✅ | M15 |
| | Mini-bar transport gesture (swipe prev/next — invisible; buttons stay) | ✅ | M15 |
| | Shuffle / repeat (one/all/off) | ✅ | M1 |
| | Scrobble reporting | ✅ | M1 |
| | Sleep timer | ✅ | M4 |
| | Session restore (track + position) | ✅ | M1 |
| **Library** | Album grid (5 list types) | ✅ | M0 |
| | Random songs (`getRandomSongs`, re-roll) | ✅ | M9 |
| | FOR YOU home (recently played / random albums / random songs) | ✅ | M9 · v1.7 |
| | Album detail + track list | ✅ | M0 |
| | Artists (index + artist pages) | ✅ | M2 |
| | Genres / years browsing | ✅ | M2 |
| | Folder browsing (server folder tree) | ✅ | M16 |
| | ♥ track likes — pixel heart, tap to fill red | ✅ | v1.1 |
| | Local likes (`local:` persisted off-server) | ✅ | M8 |
| | Album favorites (star `*`) | ✅ | M1 |
| **Search** | Live search (debounced, 3 groups) | ✅ | M0 |
| | Play from results | ✅ | M0 |
| | Artist results open artist pages | ✅ | M2 |
| | Search history (remember, re-run, clear) | ✅ | v1.2 |
| | Mixed search (server + local, `LOCAL` badge) | ✅ | M8 |
| **Playlists** | List / detail / playback | ✅ | M3 |
| | Create / rename / delete | ✅ | M3 |
| | Add/remove tracks, drag reorder | ✅ | M3 (drag landed in v1.2) |
| | "Add to playlist" entry points | ✅ | M3 |
| **Listening** | Pixel fonts incl. CJK (merged typeface) | ✅ | M0 |
| | CJK pixel display fonts (headers + widget) | ✅ | v1.4 |
| | Multilingual track info | ✅ | bonus |
| | Scanlines / sprite shadows / pixel widgets | ✅ | M0 |
| | Real FFT pixel visualizer (file-based) | ✅ | M4 |
| | Bayer-dithered cover art | ✅ | M4 |
| | Lyrics: synced scrolling (tap cover to switch; full-width panel, no reflow) | ✅ | v1.1 · polish |
| | Local lyrics (embedded USLT / `.lrc` sidecar) | ✅ | M11 · v1.8 |
| | FLAC embedded lyrics (Vorbis `LYRICS`/`UNSYNCEDLYRICS`) | ✅ | v1.9 |
| | Live spectrum wallpaper (16-band pixel bars on the launcher) | ✅ | M13 · v1.10 |
| | ♥ LIKED songs screen (`getStarred2`, newest first, SHUF ALL) | ✅ | v1.1 · v1.10 |
| | ♥ like from widget & media notification | ✅ | v1.1 |
| | 8-bit UI sounds + CRT boot | ✅ | M4 |
| | Gapless playback / ReplayGain (OpenSubsonic `replayGain`) | ✅ | v1.4 |
| **Settings** | Settings screen (server/ping/appearance) | ✅ | M5 |
| | Stream quality — ORIGINAL/96/128/192/320 (`maxBitRate` + `format=raw`) | ✅ | M5 · v1.3 |
| | Scanline/sound/language toggles | ✅ | M5 |
| **Offline** | Album & playlist download + cache | ✅ | M6 |
| | Offline marks & filtering | ✅ | M6 |
| | ReplayGain gain metadata in the offline manifest | ✅ | v1.8 |
| **Cache** | Playback cache (LRU 512MB–4GB — replay from disk, no re-streaming) | ✅ | v1.3 |
| | Download-while-playing (track finishes caching in background) | ✅ | v1.3 |
| | Storage pane in settings (cache usage + CLEAR) | ✅ | v1.3 |
| | Configurable cache capacity (512MB–4GB) | ✅ | v1.3 |
| | Cache-complete mark (Now Playing `▣`) | ✅ | bonus |
| **Platform** | Home-screen widget | ✅ | M7 |
| | EN / 简中 i18n with switcher | ✅ | M7 |
| | Adaptive grids + wide-screen centering | ✅ | M7 |
| | Tablet two-pane album detail | ✅ | v1.2 |
| | Dynamic color from system theme (optional mode) | ✅ | v1.2 |
| | Four main destinations, player redesign and five pixel palettes | ✅ | M18 |
| | Android Auto | 💤 | unplanned — see §7 |
| **Local** | Device music playback (MediaStore mixed library, `local:` ids) | ✅ | M8 · v1.6 |
| | Media library roots — user-picked folders over MediaStore | ✅ | M10 · v1.8 |
| | Nested media roots (per-album folders, not just top level) | ✅ | M16 |
| | Energy audit — battery per listening scenario, measured claims | ✅ | M17 |
| **Quality** | JVM unit tests | ✅ | M0 |
| | Device e2e (fake Navidrome + real WAV) | ✅ | M0 |
| | adb tooling (`scripts/e2e`) | ✅ | M0 |
| | Local CI script (`scripts/ci.sh`) | ✅ | quality track — GitHub Actions explicitly out (local-only per decision) |
| | Baseline profile + startup measurement | ✅ | M12 · v1.9 |
| | Post-startup responsiveness (frame/jank measurement + justified fixes) | ✅ | M14 |

---

## 3. Milestones

> Sizing: **S** = ≤ half day · **M** = 1–2 days · **L** = 3–5 days (incl. tests & device verification)

### ✅ M0 — Foundation
Login → library → album → play → search → Now Playing; pixel design system +
real pixel fonts; Media3 background playback; unit + device e2e test suite (plus the
interactive demo tooling).

### ✅ M1 — Playback complete ("daily driver")
**Goal**: the playback half of a music app must have no weak spots — that was
the v0.1 bar.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Queue screen (UP NEXT) | local MediaController | ✅ | done: jump / move up-down / remove / clear; e2e verifies reorder + auto-advance |
| Shuffle / repeat | MediaController | ✅ | done: SHUF/RPT pixel toggles + RPT1 repeat-one; e2e verified |
| Scrobble reporting | `scrobble` | ✅ | done: reported at track start (playback-layer hook); e2e verifies the request arrives |
| Favorites (track/album) | `star` / `unstar` | ✅ | done: `*` glyph on tracks + STAR toggle on albums (optimistic update); e2e verified |
| Session restore | local | ✅ | done: track + position persisted, rebuilt after process death (paused); e2e verified |

### ✅ M2 — Library complete
**Goal**: browsing dimensions at 80% parity with Navidrome Web.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Artists index + artist pages | `getArtists` / `getArtist` | ✅ | done: letter-grouped index + album grid on artist pages + tappable search results; e2e verified |
| Genres browsing | `getGenres` + `byGenre` | ✅ | done: genre list (with counts) → album grid; e2e verified |
| Years browsing | `byYear` | ✅ | done: decade list (1950s–2020s) → album grid; e2e verified |
| Folder browsing | `getIndexes` `getMusicFolders` | S | → moved to M16 (the folder story) |

### ✅ M3 — Playlists
**Goal**: bring your own curation into the arcade.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Playlist screen + detail | `getPlaylists` / `getPlaylist` | ✅ | done: pixel list/detail + PLAY ALL/single; e2e verified |
| Create / rename / delete | `createPlaylist` / `updatePlaylist` / `deletePlaylist` | ✅ | done: pixel-dialog CRUD; e2e verified (delete-confirm polish followed later) |
| Add/remove tracks + order | `updatePlaylist(songIds)` | ✅ | done: track removal + album→playlist picker + queue SAVE; e2e verified (drag reorder landed in v1.2) |

### ✅ M4 — Deep listening
**Goal**: the moments that make people go "wow" all belong to the pixel
aesthetic.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Real FFT visualizer | file analysis (decode → FFT → bar cache) | ✅ | done: analyzes the playing file itself (zero permissions, silent-friendly); e2e verified |
| Cover Bayer 4×4 dithering | image processing (Coil transformation) | ✅ | done: photo covers pixelated, flat/pixel covers unharmed; e2e verified |
| Lyrics | `getLyricsBySongId` / `getLyrics` | ✅ | done: plain lyrics dialog first, upgraded in v1.1 to synced scrolling in the cover area |
| 8-bit UI sounds | SoundPool + WAV assets | ✅ | done: synthesized chip blip/coin/error/click; toggleable in settings; media-volume channel (tests mute it) |
| CRT boot animation | Compose animation | ✅ | done: white line expands, ~400 ms |
| Sleep timer | local | ✅ | done: Zz cycles OFF→15→30→60, pauses at zero; e2e verified |

### ✅ M5 — Settings & account
| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Settings screen | — | ✅ | done: server info + TEST PING latency + stream quality + logout + appearance/language toggles + storage pane (cache); e2e verified |
| Stream quality | `stream?maxBitRate&format` | ✅ | done: ORIGINAL/96/128/192/320 tiers; the 0 tier adds `format=raw` for lossless passthrough; unit + e2e verified |
| Encrypted credentials + logout | Keystore / EncryptedSharedPreferences | ✅ | done: AES-GCM (Keystore) ciphertext storage + logout; e2e asserts no plaintext |
| Multi-server profiles | — | ✅ | done: profiles created on login, USE one-tap switch / ✕ delete; e2e verified |

### ✅ M6 — Offline
| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Album/playlist download | local storage + manifest | ✅ | done: one-tap ↓ SAVE download; e2e proves local playback with all streams failing |
| Offline marks & filtering | local | ✅ | done: ↓ marks on tracks + OFFLINE library screen; e2e verified |

### ✅ M7 — Platform expansion
| Feature | Size | Acceptance |
|---|---|---|
| Home-screen widget (now playing) | ✅ | done: pixel styling (embedded pixel font) + transport buttons; e2e verifies player↔widget interplay |
| EN / 简中 i18n | ✅ | done: all copy extracted (strings.xml + values-zh-rCN) + Simplified Chinese translation + language switcher (AUTO/EN/中文); e2e verifies switching |
| Adaptive tablet layouts | ✅ | done: grid column count adapts (unit-tested) + wide-screen centering + v1.2 two-pane album detail (≥600dp); layout matrix verified |
| Android Auto | M | 💤 **unplanned** — see §7 |

**Remaining**: nothing — M7 closed with v1.2 (two-pane, drag reorder, search
history, dynamic color). Post-1.0 releases live in the version plan below;
parked items live in §7.

### ✅ M8 — Local music (mixed library)
**Goal**: the phone's own music joins the arcade. Local tracks map into the
`Child` model (`local:` ids) so likes/queue/lyrics/widget/notification/restore
all reuse the existing pipeline; browsing lives on its own `LOCAL` tab (server
album grid stays clean — no duplicate-track confusion), search merges both
sources.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| MediaStore scan → `Child` mapping (`local:<id>`) | MediaStore.Audio | ✅ | album/artist/track views; metadata falls back to UNKNOWN (queueItems fallback reused); `content://` straight into Media3 |
| `LOCAL` library tab (browse + play) | reuse above | ✅ | parallel to OFFLINE; PLAY ALL/single; e2e injects MediaStore test audio (same trick as the CJK screenshots) |
| Permission flow | `READ_MEDIA_AUDIO` (33+) / `READ_EXTERNAL_STORAGE` (≤32) | ✅ | lazy ask (on entering LOCAL, once ever); denial shows an in-page state + GRANT retry, never crashes (privacy default); e2e covers both states via a permission stub |
| Search merge (server + local, `LOCAL` badge) | SearchScreen | ✅ | one query, both sources, local rows badged, tap-to-play |
| Local likes | Favourites (`local:` guard) | ✅ | `local:` ids never star/unstar the server; persisted locally; LIKED screen mixes both |
| Whole-pipeline regression | existing plumbing | ✅ | queue/widget/notification/process-restore green for `local:` tracks; coexists with the offline `file://` path |

**Explicitly out of M8 scope**: local lyrics (embedded USLT / `.lrc`) — landed
in M11; local tracks inside the server album grid; podcasts/video.

**Known cost**: `READ_MEDIA_AUDIO` adds one install-time "sensitive permission"
note (same OEM classification as `POST_NOTIFICATIONS`) — mitigated by lazy
asking and an in-page retry on denial.

### ✅ M9 — FOR YOU home
**Goal**: when browsing the shelves gets old, the cabinet deals. A `FOR YOU`
library tab (recently played / random albums / random songs) plus the `RANDOM`
list switching from random albums to **random songs** (`getRandomSongs`, with a
RE-ROLL that deals again).

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| `FOR YOU` strips | `getAlbumList` recent/random + `getRandomSongs` | ✅ | three strips (album cards reused), tap-to-play; e2e asserts the section heads + playback |
| `RANDOM` → random songs + RE-ROLL | `getRandomSongs` | ✅ | song rows replace the album grid, RE-ROLL re-deals; e2e asserts |

**Boundary**: no personalised profiling/telemetry (privacy default) — the picks
come from server-side stats (recent) and true randomness only.

### ✅ M10 — Local library roots
**Goal**: the LOCAL tab holds *the user's* music. A media library whose folders
the user picks — MediaStore stays the single source (metadata, album art and
`local:` ids keep working untouched); "the library" is just a set of included
top-level folders, one toggle per folder, defaulting to everything.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Library folders picker (top-level MediaStore dirs + track counts) | MediaStore scan | S | settings gains a `LOCAL LIBRARY` pane listing every folder holding device music with its count |
| Folder include/exclude toggles | DataStore `local_roots` | S | unchecking a folder drops its tracks from LOCAL browse + mixed search; empty selection = all folders (default); at least one folder always stays on |
| Path filter over the `Child` rows | `topLevelRoot()` path math | S | JVM tests cover internal / SD / OTG / legacy path shapes; `resolve()` stays unfiltered — likes, queue and session restore keep playing from an unchecked folder |
| e2e journey step 26 | MediaStore injection in two folders | S | two injected folders offered with counts → uncheck `Podcasts` → its track vanishes from LOCAL, the `Music` track stays |

**Boundary** (the "based on MediaStore" decision): no SAF custom trees, no own
file index — folders MediaStore doesn't index stay invisible (same as v1.6);
folder granularity deeper than top-level is a revisit item.

**Query note** (found by the journey): the library reads the audio rows
*without* the `IS_MUSIC` flag — on Android 10+ that column is directory-derived
(1 only for `Music/`, 0 elsewhere) and write-locked after scan, so it would
silently lock the library to one folder and defeat the whole picker. System
sound dirs (`Alarms`/`Notifications`/`Ringtones`) are never in, in Kotlin.

**Remaining**: nothing — landed with v1.8.0.

### ✅ M11 — Local lyrics
**Goal**: local tracks sing along too. The v1.1 synced-lyrics pipeline (cover
area, position-driven) serves `local:` tracks from embedded USLT and `.lrc`
sidecars.

| Feature | Depends on | Size | Acceptance |
|---|---|---|---|
| Embedded USLT reader (MP3 ID3) | `content://` read | M | the lyrics panel fills from USLT; absent tags degrade to the no-lyrics state |
| `.lrc` sidecar (same base name, its own MediaStore row) | `Child.path` | S | timed lines scroll exactly like server lyrics; sidecar wins over USLT |
| Reuse the v1.1 sync pipeline | lyrics panel | S | tap-cover toggle + scroll highlight; the v1.4 no-reflow polish holds |
| e2e step | injected local track carrying lyrics | S | the journey asserts synced lyrics on a `local:` track |

**Boundary** (privacy default): no lyric download/scraping, no third-party
lyric services — only what the file itself carries.

**Risk note**: scoped storage makes raw sidecar paths unreadable — the `.lrc`
must be discovered as its own MediaStore row (matched by base-name *prefix* —
MediaStore appends mime-enforced extensions, `.lrc` → `.lrc.txt`), and the
journey's injection must plant it accordingly.

**Remaining**: nothing — landed with v1.8.0.

### ✅ M12 — Startup performance
**Goal**: the cabinet boots like a cartridge swap. Cold start gets a baseline
profile and a measured budget — the oldest open promise (the v0.5 β "CI +
performance" never delivered it).

| Feature | Depends on | Size | Result |
|---|---|---|---|
| Baseline profile generation | `androidx.baselineprofile` + benchmark module | M | ✅ 49,726-rule profile from the real journey (login → browse → play ×5, API 34 x86_64 emulator), packaged into release builds (`assets/dexopt/baseline.prof`, `speed-profile` verified at install) |
| Startup measurement harness | `am start -W` | S | ✅ A/B cold start on the reference device (OnePlus 6, n=20 each) — numbers below |
| Hot-path fixes the numbers reveal | measurement | S | ✅ none needed — the numbers reveal startup is framework-bound (Finding below); the bilingual journey stays green |

**Finding (measured, no theater)**: cold start on the reference device is
framework-bound — median **306 ms** without the profile vs **305 ms** with it
(mean 307.9 → 306.9, n=20; `am start -W` TotalTime, fresh install, forced-stop
before each run). The profile is applied but was not a startup lever here: the
~300 ms is process fork + first frame, not class loading. Its value lands in
post-startup responsiveness — frames/jank is the next honest metric if that
ever matters.

**Tooling decision** (closes the §7 revisit trigger): generate on an emulator,
measure on-device. Profile generation is device-independent; startup numbers
come from real hardware only — no benchmark theater.

**Boundary**: startup only — no playback/UI jank work, no optimization beyond
what the profile and the numbers justify.

### ✅ M13 — Spectrum wallpaper
**Goal**: the cabinet's soul reaches the launcher — the 16-band pixel spectrum
of what's playing, drawn as a live wallpaper in the app's own palette. The
charm item parked since the v1.3 brainstorm ("the lockscreen pixel vibe gets
asked for") gets its shot.

| Feature | Depends on | Size | Result |
|---|---|---|---|
| PixelWallpaperService | `WallpaperService` + `Spectrum` frames | S | ✅ engine draws the 16 bands (alternating amber/cyan, 8px grid, hard edges) straight from the playback spectrum; registered with `BIND_WALLPAPER` (verified on-device) |
| Battery-first rendering | engine visibility hooks | S | ✅ draws only while visible, animates only while playing (~10 fps, one layer), one static frame when idle; OLED-near-black ground — measured (M17): the visible wallpaper costs ≤0.6% CPU, indistinguishable from playback alone |
| Preview + apply | `res/xml/wallpaper` + flat-color thumbnail | S | ✅ appears in the system live-wallpaper picker (PIXELDROME SPECTRUM / 像素频谱) |

**Boundary**: the ambient/always-on half of the old parked item is OEM
territory (AOD wallpaper support varies) — the wallpaper covers the lockscreen
vibe wherever the OEM shows it. No in-app toggle: the system picker is the
switch.

**Remaining**: nothing — landed with v1.10.0.

---

### ✅ M14 — Post-startup responsiveness
**Goal**: the cabinet never stutters. M12 found startup framework-bound and
named frames/jank "the next honest metric if that ever matters" — it matters:
this milestone measures frame times on the reference device and fixes only
what the numbers condemn.

| Feature | Depends on | Size | Result |
|---|---|---|---|
| Frame-time measurement harness | `dumpsys gfxinfo` / JankStats over scripted journeys (grid fling, FOR YOU scroll, queue drag) | S | ✅ `scripts/e2e/measure-frames.sh` — four scripted adb journeys, the compositor's own `gfxinfo` accounting (`FRAMEDUMP=1` keeps the per-frame phase breakdown) |
| Scroll & recomposition hot paths (album grid, FOR YOU home, queue drag) | measurements | M | ✅ the waste was the 500ms tick recomposing whole screens: the queue mirror rebuilds only on timeline changes, every screen subscribes to narrow flows (`currentTrackId` / `viewState` / `progress`), the pixel dither is LUT-based. Composition measures 0.1–0.3ms/frame |
| Playback-path frames (Now Playing: visualizer + synced lyrics while decoding/FFT) | measurements | S | ✅ framestats condemned the RenderThread, not composition — and the visualizer ran at 2fps (Spectrum rode the 500ms tick; its designed 100ms frame never fired). Now 10fps with batched draw ops (visualizer → 3 paths, scanlines → one cached bitmap): p50 21–23ms → 16–17ms, p99 77–105ms → 36–53ms |
| Finding recorded (M12 style — numbers first, no theater) | all of the above | S | ✅ below |

**Boundary**: startup is done (M12) and stays done — post-startup
responsiveness only. No optimization the numbers don't justify, no feature
work; the pixel spec is untouched (hard edges stay hard).

**Finding (measured, no theater)**: the jank that mattered was in the 60Hz
interactions — erratic waste, not hard work. With the fixes the scroll
journeys converged (n=3 each, reference device, real demo library): **grid
3.2–4.7% · FOR YOU 4.3–5.7% · queue 4.7–4.9%** janky frames (was 2.7–16.2%
wandering), p95 ≤ 17ms. The playback path's real bug was cadence: the pixel
visualizer animates at a deliberate **10fps** (100ms frames) and the tick
starved it to 2 — judged against its own design budget the surface now passes
comfortably (p99 ≤ 53ms, half the budget); the 60Hz jank% lens is the wrong
instrument for a 10fps pixel animation. What remains per frame is
RenderThread-bound (8.5ms vs the grid's 4.0ms — display glyphs, lyrics rows,
the visualizer's blocks); cutting that draw-op/glyph load is the next lever
if the numbers ever demand it.

**Tooling lesson**: `uiautomator dump` serves the PREVIOUS dump when it fails
("could not get idle state") and ticking UI keeps it failing — a "stale mini
bar title" mystery was really a stale dump. Delete both ends before pulling,
retry, and navigate/verify with playback paused via media key (see
`scripts/e2e/README.md`).

**Status**: ✅ landed with v1.11.0 (2026-12-30).

---

### 📋 M15 — Queue-first interaction
**Goal**: the queue is yours mid-song. Tapping a song replaces the whole queue
today — "put this on next" and "add to the end" are the everyday jukebox moves
that don't exist yet. Skipping is a button-press away but not a thumb-swipe.

| Feature | Depends on | Size | Result |
|---|---|---|---|
| Play next / add to queue — insert into the live queue, never replace it | Media3 `addMediaItem` at index; M14's queue mirror | M | ✅ `PlayerRepository.playNext` / `addToQueue` — insert after the current track / append; with nothing loaded they just play. Every song row feeds them |
| Row entry points for both actions | `docs/DESIGN.md` pixel review — buttons-first, no new chrome | S | ✅ the spec's own "3-dot menu" (TrackRow): hand-plotted sprite + hard-edged pixel popup. The bilingual journey caught the popup resolving labels in the DEVICE locale (the forced language was ignored in Popup windows) — labels now resolve in the parent composition |
| Mini-bar transport gesture — swipe left/right for prev/next | gesture handling on `NowPlayingBar` | S | ✅ 96dp drag threshold, invisible by design; a tap still opens Now Playing |
| e2e coverage (insert + gesture), bilingual journey stays green | — | S | ✅ journey step 28: PLAY NEXT lands right after the current track, the swipe-left lands on exactly that insert, swipe-right steps back, ADD TO QUEUE appends |

**Boundary**: gestures are invisible affordances — the pixel spec is untouched
(no new visuals, buttons stay first-class). No lockscreen/edge gestures, no
crossfade. Media/hardware keys already dispatch (M14 drove the player through
them); volume-rocker remapping stays out until someone asks. Queue semantics:
"play next" inserts right after the current track, "add to queue" appends.

**Status**: ✅ landed with v1.12.0 (2026-12-30).

---

### 📋 M16 — The folder story
**Goal**: folders are how people shelve their music, and the cabinet can't see
a single one. The server's folder tree is invisible (browsing is tags-only),
and local media roots stop at the top level. This milestone gives folders
their place — an additional door into the library, not a new organising model.

| Feature | Depends on | Size | Result |
|---|---|---|---|
| Server folder browsing — `getMusicFolders` / `getIndexes` / `getMusicDirectory` drill-down as a library view; play/shuffle a folder, M15's queue moves on its rows | Subsonic folder endpoints; `docs/DESIGN.md` tree-UI review (artist-page drill-down pattern) | M | ✅ generic directory drill-down (▸ rows, artist-page pattern); PLAY ALL / SHUF ALL deal a folder's songs depth-first and dir rows carry the queue moves (recursive subtree). Probe finding: Navidrome's directory model IS its ID3 tree — `getIndexes` serves artists (no shortcuts) and `getMusicDirectory(artist)` serves albums; real filesystem folders only exist on classic Subsonic/Airsonic, which serve shortcuts. Lenient parsing takes both |
| Nested local media roots — the M10 picker grows a drill-down so per-album folders can be picked, not just top level | M10 folder picker | S | ✅ the picker drills (▸/▾, `exp_folder_*`): roots are subtrees at any depth and unchecking a nested folder splits its covering root into the branches that stay (unit-tested; files sitting DIRECTLY in a split folder fall out — libraries are folder-shaped) |
| e2e coverage (server drill-down + nested root), bilingual journey stays green | — | S | ✅ journey step 29: drill → the dir menu inserts the whole subtree → PLAY ALL deals depth-first; 29b picks a nested album folder and the LOCAL screen proves the prefix semantics (51 steps × EN/简中) |

**Boundary**: read-only — no rename/move/delete, no breadcrumb chrome (the
artist-page drill-down is the UI). Navidrome/OpenSubsonic folder semantics
first, legacy Subsonic tolerated (lenient parsing per policy). Tag-based
browsing stays primary.

**Status**: ✅ landed with v1.13.0 (2026-12-30).

---

### ✅ M17 — The honest battery
**Goal**: "Battery is the design" has been a claim since M13 — never a
measurement. The wallpaper promises battery-first rendering, the visualizer
redraws ten frames a second, download-while-playing fills the disk mid-song.
This milestone measures what real listening actually costs per hour and
fixes only what the numbers condemn.

| Feature | Depends on | Size | Result |
|---|---|---|---|
| Energy measurement harness — per-scenario cost on the reference device (background playback · Now Playing + visualizer · wallpaper visible · download-while-playing): CPU time / wakelocks / radio bytes + battery-% deltas, n-runs | `dumpsys batterystats` + the M14 harness methodology | S | ✅ `scripts/e2e/measure-energy.sh` — 30s-sampled CPU% per scenario + battery drift. Two platform lessons: this ROM's `batterystats` rollup returns all-zero after `--reset` (history works, aggregates don't) and the battery-% channel read stale (level frozen at 65 across 3h of screen-on tests) — CPU% carries the verdicts |
| The numbers' verdicts — fix what drains (M14's residual lever gets its test: 8.5ms RenderThread × 10Hz while watching Now Playing) | measurements | M | ✅ the lever pulled and paid: progress emits per second (the timer counts seconds, the seek bar snaps — 10Hz bought nothing visible) and the screen's static blocks cache as layers. Frame p50 16–17ms → 12–13ms, janky frames 53–66% → 12%, slow-UI frames halved (M14's harness). No further fixes condemned |
| Claims audit — M13's "battery-first wallpaper" and the visualizer's cost end up measured in the docs, or get softened | measurements | S | ✅ M13's claim survives with a number (visible wallpaper ≤0.6% CPU — indistinguishable from playback alone); the watching surface's honest cost is the controlled pair below |
| Finding recorded (M12/M14 style — numbers first, no theater) | all of the above | S | ✅ below |

**Boundary**: no new features, no battery folklore — every claim gets a
number or gets softened. Measurement noise is real (thermal, radios, battery
age): scenario deltas against an idle baseline, multiple runs, medians.
Nothing ships that the numbers don't justify.

**Finding (measured, no theater)**: the battery story is **the decoder, not
the pixels**. Thread-level attribution during playback puts `MediaCodec_loop`
+ `ExoPlayer` at the top — software-decoding the stream, codec-dependent
(cheap cached MP3 ≈ 18% of a core here, the FLAC-heavy demo runs 30–46%
plateaus that step at track changes). The controlled pair (repeat-one, cached
track — identical decode in both windows): **pocket listening 18.2% ·
watching Now Playing 29.1%** — the designed10fps visualizer + synced lyrics
cost **+11pp**; the wallpaper is free (**≤0.6%**, ≤ playback alone — M13's
"battery-first" claim survives measurement). M17's fixes took the watching
surface's frame cost down (p50 16–17ms → 12–13ms, janky frames 53–66% →
12%); the remaining cost is the design (10fps by design, lyrics by design).
The lesson that shaped the harness: content is a confound — scenario deltas
only mean something with the SAME track playing (the first matrix's
before/after swing was codec mix, not code).

**Status**: ✅ landed with v1.14.0 (2026-12-31).

---

### ✅ M18 · Pocket pixel player

**Goal for v1.15.0**. Put music, playback and the personal library within easy reach. Keep controls in the same place across five pixel palettes. See the [device comparisons and prototype](visual-1.15/index.html) and [visual specification in Chinese](visual-1.15/README.zh-CN.md).

| Work | Person-days | Acceptance |
|---|---|---|
| Components and themes | 2–3 | Four dark presets and one light, amber by default. Keep system colors on API 31+, preserve preferences and playback, and check system bar contrast |
| Home, Library, Search and My Music | 3–4 | All destinations remain reachable, tabs retain position, settings fit without horizontal scrolling, album song counts are correct, empty lists offer valid actions |
| Mini player, playback, lyrics and queue | 2–3 | Lyrics keep the cover frame stable, controls clear system insets, clearing the queue requires confirmation, widget and wallpaper follow the palette |
| Regression and measurement | 2 | Run the bilingual journey and layout matrix in §4 and compare M14/M17 scenarios with the same track |

**Scope**. Reuse playback and library behavior, pixel type, hard edges and the 16-band spectrum.

**Progress**. The first batch adds all five presets, preference compatibility, system bar contrast, wrapping settings options, cover and lyrics controls, and queue clearing confirmation. The second batch adds the four destinations, a recent album card, a separate album sort menu, and My Music. Search shows songs first and keeps local matches available if the server search fails.

The third batch adds a two-column player at landscape widths of at least 600dp. On the OnePlus 6 (Android 11), the review passed at sw384dp and sw480dp portrait and sw480dp landscape. At 1.3× font scale on sw384dp, the compact player keeps the bottom controls in view. The actual density values for this device were 450 and 360 dpi. The bilingual emulator journey and cover tests also passed after this change.

**Playback measurements**. The same OnePlus 6 played the same cached 97-second WAV fixture with lyrics and the spectrum visible. Three 12-second windows per build gave median p50 **14 → 14 ms**, p95 **17 → 16 ms**, and process CPU **31.5% → 30.8%** of one core. Jank ranged from **1.80–17.12%** in v1.14.0 and **0–16.36%** in M18. The ranges overlap, so the measurements do not establish a jank improvement. These were isolated debug builds and a single fixture.

**Release candidate verification**. The signed v1.15.0 APK (11500) upgraded v1.14.0 (11400) in place on an isolated Android 14 emulator. The existing login, system palette and offline downloads survived. Downloaded audio played with the test server stream blocked. The APK certificate matches v1.14.0, bundletool validated the AAB, and 76 unit tests, lint and the bilingual device journey passed.

**Release**. v1.15.0 was published on 2026-12-31. The public APK SHA-256 matches the locally verified signed APK.

---

## 4. Quality track (runs alongside features)

**Test pyramid** (built and in use):
1. **Unit (JVM, seconds)**: token auth, JSON parsing, URL building, layout math
2. **Device e2e (`connectedDebugAndroidTest`, minutes)**: fake Navidrome with
   real token validation + real WAV streaming — full user journey (currently
   51 steps — run in both EN and 简中)

> The manual demo pass was retired on 2026-12-25 (synthetic touches are flaky on
> real devices and the assertions carried little value). `scripts/e2e/` stays as
> **dev helper tooling** (driving a real device, poking real servers) but carries
> no verification duty — assertions live in the two layers above.

**Definition of Done**:
- [ ] code + pixel design review (`docs/DESIGN.md`)
- [ ] tests green (`./scripts/ci.sh --device` — unit + lint + bilingual device e2e)
- [ ] **layout verified at both sw384dp and sw480dp** (see below)
- [ ] docs updated, commit explains the *why*

**Layout adaptation matrix** (device-side, via developer options "Smallest width"):
- **sw384dp** (default phone) and **sw480dp** (large phone / small tablet) — every
  UI change must be visually verified at BOTH widths. Set with
  `adb shell wm density <D>` (density 450 → sw384, 360 → sw480 on the reference
  device; restore with `wm density 450`). The e2e journeys run at sw384.
- **Tablet polish (v1.2)**: verify at sw480dp **in landscape** as well — the
  two-pane detail layout is the main consumer of this cell.

**Key lesson (v1.0.1)**: fixtures must mirror *real* server JSON — curl the live
protocol before writing mocks, or tests validate your own wrong assumptions.

**Key lesson (v1.4.1)**: API-gated behaviour is invisible on older test devices —
check permission/platform differences per API band (11 has no notification gate,
13+ does) and don't trust a single device across OS generations.

**Key lesson (v1.8.0)**: platform columns lie — probe the platform on-device
before building on column semantics (`IS_MUSIC` is directory-derived and
write-locked on Android 10+, which silently locked the media-folder picker to
`Music/`); and treat MediaStore as a hostile filesystem: contributed files get
mime-enforced renames (`.lrc` → `.lrc.txt`), pending rows are invisible to
queries, and collections whitelist primary directories (audio rejects
`Download/`).

**Key lesson (v1.10.0)**: hand-maintained parallel numbers drift — the first
1.10.0 upload hand-computed `versionCode` as `10100` (below 1.8.1's `10801`) and
Android blocked the "downgrade". `versionCode` now derives from `versionName` in
the build file; two numbers that must agree need one of them to be derived.

**Demo pass archive** (process retired 2026-12-25 — kept for reference, no longer a gate):
- **v1.3.0 (2026-12-25)** — `demo.navidrome.org` (Navidrome 0.66.0, OpenSubsonic),
  real device: login → browse → album play → auto-advance → quality badge
  (`MP3 · 128K`) → mini-bar pause glyph while playing → settings (ORIGINAL
  selected · STORAGE pane `8/512MB` + capacity tabs) → cache verified on disk
  (10MB, still filling while listening). Protocol spot-check: `format=raw`
  returns the original `audio/mpeg`, caps trigger server transcode (`audio/ogg`).
  Verified at sw384dp **and** sw480dp. **PASS**.

---

## 5. Architecture notes & tech debt

| Item | Trigger | Note |
|---|---|---|
| ~~Silent `runCatching` swallowing errors~~ | ✅ done (v1.1 `apiRun`) | empty-playlist bug post-mortem |
| ~~Playlist drag reorder~~ | ✅ done (v1.2) | ▲▼ before, drag since v1.2 |
| ~~Two-pane tablet detail~~ | ✅ done (v1.2) | two panes at ≥ 600dp (840dp is the content-width cap) |
| Hand-rolled DI (AppContainer) | parked | enough for now; consider Hilt if config complexity grows |
| ~~CJK display fonts for headers~~ | ✅ done (v1.4) | display font merged like the body font (headers + widget) |
| ~~i18n resource extraction~~ | ✅ done (M7) | copy lives in `strings.xml` + `values-zh-rCN`; CJK glyphs ride the merged pixel font `pixel_body.ttf` (VT323+Fusion Pixel, see DESIGN.md) |
| ~~Playback cache shared with analyzer~~ | ✅ done (v1.3) | analyzer reads through the shared playback cache |
| ~~Offline copies lack gain metadata~~ | ✅ done (v1.8) | gains now stored in the offline manifest and applied when playing offline copies |

**Known bugs**:
- ~~🔧 **DSD (DSF/DFF) server tracks couldn't play** (≤ v1.8.0)~~ — ✅ fixed (v1.8.1):
  ORIGINAL quality requested `format=raw`, handing raw DSD to Media3 (which ships no
  DSD decoder) and dying with no error UI. DSD-family sources now request the server's
  lossless FLAC transcode (`format=flac`, verified against Navidrome) — including
  offline downloads of those tracks. Local DSD files stay out of scope.
- ~~🔧 **The quality badge showed the file, not the stream** (≤ v1.8.1)~~ — ✅ fixed (v1.8.2):
  Now Playing printed the catalog metadata (the *file's* codec and bitrate), so a DSF
  played as a FLAC transcode kept saying `DSF · 5645K` and capped streams showed the
  source rate. The badge now reports what the decoder actually receives — codec from
  the response Content-Type, rate from the stream Format or Content-Length ÷ duration —
  with the catalog label surviving when the stream can't be named (local files).
- ~~🔧 **Mini-bar play/pause icon inverted** (v1.2.0)~~ — ✅ fixed: the mini bar showed
  ▶ while playing and ❚❚ while paused (condition swapped in `PixelComponents.kt`);
  the widget (`PlayerWidget.kt`) was always correct. Regression asserted in e2e step 4.
- ~~🔧 **Now Playing heart read local overrides only** (widget & media notification too)~~
  — ✅ fixed: server-liked tracks with no local tap rendered empty (the fake fixture
  lacked `starred`, so tests validated the wrong assumption); `starred` now rides the
  queue metadata to every surface and all hearts use `isLiked(id, state.starred)`.
  Regression asserted in e2e.
- ~~🔧 **`POST_NOTIFICATIONS` declared but never requested** (bit Android 13+ devices)~~
  — ✅ fixed (v1.4.1): the media notification silently never showed on 13+ (the
  Android 11 test device has no such gate — it hid until the install-time permission
  review surfaced it); now a single lazy prompt at first playback (persisted flag,
  never nagging), denial keeps playback/widget/in-app controls working.
- ~~🔧 **LocaleWrapper broke the Activity chain** (bit 13+ users with a forced language)~~
  — ✅ fixed: swapping `LocalContext` for a bare `createConfigurationContext` lost the
  Activity in its base chain, so `rememberLauncherForActivityResult` found no owner and
  crashed (the v1.4.1 notification prompt was guaranteed to crash on 13+ with LANG≠AUTO —
  never triggered in the wild); now wrapped in a ContextWrapper over the original context.
  Surfaced by the M8 e2e work.

**Known external risks**:
- Chinese OEM installers flag `POST_NOTIFICATIONS` / `READ_MEDIA_AUDIO` as a "sensitive permission" —
  inherent to the notifications/media groups, no lighter substitute (the media
  notification and local music need them); accepted as-is
- demo server `search3` latency ~14s (large library) — timeout & loading states handled,
  no product impact
- Subsonic ecosystem fragmentation: **Navidrome + OpenSubsonic** first, legacy Subsonic
  tolerated (lenient JSON parsing in place); adopt OpenSubsonic extension fields lazily
- Device quirks with synthetic-touch testing (documented in `scripts/e2e/README.md`);
  e2e needs portrait — disable auto-rotate first, a landscape device flips into the
  two-pane layout and breaks the journeys' assertions

---

## 6. Version plan

See [`RELEASING.md`](RELEASING.md) for the versioning policy
(`MAJOR.MINOR.PATCH`, `versionCode = 10000*M + 100*m + p`).

| Version | Content | Status |
|---|---|---|
| **v0.1–v0.3** | M1–M4 milestones | ✅ landed (pre-1.0 iterations) |
| **v0.5 β** | M6 + CI + performance (baseline profile) | → superseded by v1.0.0 (baseline profile never delivered) |
| **v1.0.0** | widget · i18n · offline · settings | ✅ released 2026-12-24 |
| **v1.0.1** | playlist `entry` parsing fix | ✅ released 2026-12-24 |
| **v1.1.0** | ♥ likes everywhere · LIKED screen · synced lyrics in cover · bilingual e2e | ✅ released 2026-12-24 |
| **v1.2.0** | drag reorder · tablet two-pane · search history · dynamic color | ✅ released 2026-12-24 |
| **v1.3.0** | playback cache · download-while-play · ORIGINAL quality (`format=raw`) · quality badge · cache capacity + storage pane | ✅ released 2026-12-25 |
| **v1.4.0** | CJK header fonts · gapless/ReplayGain · lyrics panel polish (no reflow) | ✅ released 2026-12-26 |
| **v1.4.1** | fix: notification permission never requested (no media notification on 13+) | ✅ released 2026-12-26 |
| **v1.5.0** | cache-complete mark (`▣`) · fix: hearts ignored server `starred` | ✅ released 2026-12-26 |
| **v1.6.0** | local music playback (mixed library, M8) | ✅ released 2026-12-26 |
| **v1.7.0** | FOR YOU home · random list becomes random songs | ✅ released 2026-12-26 |
| **v1.8.0** | local library roots (M10) · local lyrics (M11) · offline gain metadata | ✅ released 2026-12-28 |
| **v1.8.1** | fix: DSD (DSF/DFF) server playback — FLAC transcode instead of raw | ✅ released 2026-12-28 |
| **v1.8.2** | fix: quality badge reports the playing stream (codec + bitrate), not the file | ✅ released 2026-12-28 |
| **v1.9.0** | startup performance (M12) — baseline profile + measured cold start · FLAC embedded lyrics | ✅ released 2026-12-29 |
| **v1.10.0** | spectrum wallpaper (M13) · LIKED SHUF ALL | ✅ released 2026-12-29 |
| **v1.11.0** | M14 — post-startup responsiveness (frames/jank) | ✅ released (2026-12-30) |
| **v1.12.0** | M15 — queue-first interaction (play next / add to queue · mini-bar swipe) | ✅ released (2026-12-30) |
| **v1.13.0** | M16 — the folder story (server folder browsing · nested local roots) | ✅ released (2026-12-30) |
| **v1.14.0** | M17 — the honest battery (energy audit · measured claims) | ✅ released (2026-12-31) |
| **v1.15.0** | M18 · Four main destinations, player redesign and five pixel palettes | ✅ released (2026-12-31) |

### v1.1 scope ("The Like Release") — all landed

| Item | Status |
|---|---|
| ♥ track likes: pixel heart sprite (`PixelRed`), tap to fill red — album star unchanged | ✅ |
| ♥ LIKED screen (`getStarred2`, newest like first, play all, unlike) | ✅ |
| Synced scrolling lyrics **inside the cover area** (tap cover to switch, position-driven) | ✅ |
| Error visibility (`apiRun` logs swallowed failures) | ✅ |
| Heart on widget / media notification | ✅ |
| ~~Playlist drag reorder · tablet two-pane · search history~~ | → moved to **v1.2** |

### v1.8.0 scope ("The Media Cabinet") — released 2026-12-28

The "finish the local story" release: what M8 deliberately deferred gets done.

| Item | Status |
|---|---|
| Media library roots (M10) — folder picker with counts · include/exclude toggles · `topLevelRoot()` path filter · e2e step 26 | ✅ |
| Local lyrics (M11) — embedded USLT + `.lrc` sidecar into the v1.1 sync pipeline | ✅ |
| Offline gain metadata — ReplayGain gains stored in the offline manifest (§5 polish) | ✅ |
| ~~SettingsRepository password TODO~~ (stale — Crypto already encrypts) | ✅ landed with M10 |

### v1.9.0 scope ("The Daily Driver") — released 2026-12-29

| Item | Status |
|---|---|
| Startup performance (M12) — baseline profile generated on an API 34 emulator (the decided §7 path), cold start measured on the reference device, numbers recorded (startup found framework-bound — see M12 Finding) | ✅ landed |
| FLAC embedded lyrics — Vorbis `LYRICS`/`UNSYNCEDLYRICS` into the M11 pipeline (sidecar → USLT priority order unchanged) | ✅ landed |

---

## 7. Unplanned (未规划)

Held deliberately — revisit with fresh eyes, don't schedule until there's a
clear reason. Nothing here blocks a release.

| Item | Size | Why it's parked | Revisit trigger |
|---|---|---|---|
| **Android Auto** | M | needs a car/DHU to verify; niche for a pixel-art client | users ask / a test car appears |
| **Cast support** (Chromecast / AirPlay) | M | contradicts local-first; pixel aesthetic doesn't travel to a TV — currently a stated non-goal | multi-listener moments at home / users ask |
| **Wear OS companion** (remote-control tile) | M | no daily wearable use right now | wearable returns to daily use |
