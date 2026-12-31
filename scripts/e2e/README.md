# PixelDrome e2e testing

**English** | [简体中文](README.zh-CN.md)

Three layers, from fast to thorough:

| Layer | What | Tooling | Speed |
|---|---|---|---|
| 1. Unit | token auth (md5 salt), JSON parsing, URL building | JUnit + MockWebServer (JVM) | seconds |
| 2. App e2e | real UI flows on a real device: login → library → album → play | `connectedDebugAndroidTest` (Compose UI Test) or `scripts/e2e/tap.sh` + adb | minutes |
| 3. Full-stack | real Navidrome server + real audio + notifications | manual / scripted adb vs a Navidrome instance | slow, pre-release |

## Verified manually against the public demo server (2026-12)

`https://demo.navidrome.org` (demo/demo) on a OnePlus A6000 (Android 11):

- [x] login via salted-MD5 token (`ping` test)
- [x] album library grid + cover art (`getAlbumList2`)
- [x] album detail + track list (`getAlbum`)
- [x] playback from `stream` (Media3, `state=3 PLAYING` in `dumpsys media_session`)
- [x] now-playing screen: progress, timer, transport, pixel visualizer
- [x] background playback session + mini now-playing bar

## Device quirks & recipes

1. **Instant `input tap` is unreliable** on some devices (dropped ~80% here).
   Use a held touch: `adb shell input swipe X Y X Y 500`.
2. **Don't use blind coordinates** — lists scroll. `scripts/e2e/tap.sh` locates
   nodes via `uiautomator dump` (Compose semantics are exposed to accessibility).
3. **The now-playing bar shares its title text with the track row** — use
   `tap.sh --last "Track Title"` to hit the bar, not the row.
4. **Assert playback via `adb shell dumpsys media_session`**
   (`state=3` = playing, `position` should advance).
5. **Screenshots lie if taken mid-transition** — sleep ≥2s and verify with
   `uiautomator dump` text before concluding a click "failed".
6. **`uiautomator dump` lies when it fails** — it errors with "could not get
   idle state" and leaves the PREVIOUS dump on the device; pulling that stale
   file serves ghost nodes (a "stale mini bar title" mystery that was really a
   stale dump — costs an hour if unguarded). `tap.sh` deletes both ends before
   dumping and retries; any new dumper must too.

## Bug found & fixed by e2e

`coverArtUrl()` minted a new auth salt per call → every UI recomposition fired
fresh image URLs → Coil refetched all covers every 500ms during playback →
main-thread starvation (input lag of minutes) and blank covers. Fixed by pinning
the salt/token pair per repository session (token auth doesn't need per-request
salts for URL building; the Retrofit interceptor still uses fresh ones for API calls).

## Silent by policy

Tests guarantee zero sound output by two independent mechanisms:
1. media volume pinned to 0 for the whole run (`@Before`, restored after)
2. `UiSounds.enabled = false` forced for the run (restored after)

The UI sounds route through the MEDIA stream on purpose so mechanism #1 alone
would already silence them, and the visualizer is **file-based** (bar map
precomputed by decoding the audio file), so no step needs audible output.

Capture files written by the journey use unique MediaStore names
(`verify_cjk_<millis>.png` in Download/) — repeated fixed names trip OEM
`createUniqueFile` quirks. Pull the newest after a run.

## Visualizer testing

The pixel visualizer shows the playing file's own spectrum, computed once per
track by `TrackAnalyzer` (MediaExtractor/MediaCodec decode → FFT → 16-band bar
frames at 10fps, cached to disk). This is the classic Winamp-style approach:

- zero permissions (the old `android.media.audiofx.Visualizer` route needed
  `RECORD_AUDIO` and went flat at volume 0)
- bars follow playback position, so seeks/loops stay in sync for free
- first play of a track downloads it once more for analysis (acceptable on LAN;
  a shared playback cache will remove this when offline support lands)

e2e asserts `Spectrum.bands` becomes non-zero after playback starts.

## Frame measurement (M14)

`scripts/e2e/measure-frames.sh [grid|foryou|queue|nowplaying]` measures
post-startup responsiveness on a real device: scripted journeys driven through
adb, frame times taken from `dumpsys gfxinfo` (the compositor's own accounting —
no instrumentation, no benchmark theater). Per run it reports total frames,
jank %, slow-UI-thread count and p50/p90/p95/p99.

- `grid` — album grid fling (NEWEST tab) · `foryou` — FOR YOU strips scroll
- `queue` — queue drag-reorder · `nowplaying` — visualizer + synced lyrics, 25s
- Prereq: logged in, library reachable (`RUNS=N` repeats each journey). The
  journeys start playback themselves (a FOR YOU song row) and open Now Playing
  via the mini bar's play/pause glyph (bottom-right anchor — no title matching).

The numbers feed the roadmap's M14 Finding the way `am start -W` fed M12's.

`scripts/e2e/measure-energy.sh [paused|background|nowplaying|wallpaper|downloading]`
is the watt twin (M17): per-scenario CPU sampled every 30s + battery drift,
with the same real-device honesty. Verdicts in the roadmap's M17 Finding.
Watch the confounds it documents: pin repeat-one (content/codec swings the
numbers more than code), keep the screen awake, and note that per-uid
batterystats aggregates can read all-zero on some ROMs.

## Mocks must mirror reality

The playlist bug of v1.0.0: the fake server encoded playlists with `"song"`
while the real Subsonic protocol uses `"entry"` — tests passed against our own
wrong assumption while real servers returned empty track lists. When adding an
endpoint, **curl the real demo server first** and copy the actual JSON shape
into the fixture.
