# PixelDrome e2e testing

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

## Bug found & fixed by e2e

`coverArtUrl()` minted a new auth salt per call → every UI recomposition fired
fresh image URLs → Coil refetched all covers every 500ms during playback →
main-thread starvation (input lag of minutes) and blank covers. Fixed by pinning
the salt/token pair per repository session (token auth doesn't need per-request
salts for URL building; the Retrofit interceptor still uses fresh ones for API calls).

## Visualizer testing

The FFT visualizer uses `android.media.audiofx.Visualizer` on the playback
audio session. Two gotchas found the hard way:

1. It needs the `RECORD_AUDIO` runtime permission (tests grant it via
   `GrantPermissionRule`); the app requests it on first player-screen entry.
2. It captures the **post-volume** mix — if the device media volume is 0 the
   FFT is all zeros. Raise it before e2e:
   `adb shell cmd media_session volume --stream 3 --set 12`

Also note Media3's `AudioProcessingPipeline` skips queueInput for passthrough
processors (tried `BaseAudioProcessor` first — it gets configured but never
fed), which is why the Visualizer approach is used instead.
