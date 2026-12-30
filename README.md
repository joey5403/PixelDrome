# PixelDrome

> **Music, One Pixel at a Time.**

**English** | [简体中文](README.zh-CN.md)

[![Release](https://img.shields.io/github/v/release/joey5403/PixelDrome?color=ffcb6b)](https://github.com/joey5403/PixelDrome/releases)
[![License: MIT](https://img.shields.io/badge/code%20license-MIT-blue.svg)](LICENSE)
[![Fonts: SIL OFL](https://img.shields.io/badge/fonts-SIL%20OFL%201.1-green.svg)](docs/fonts/README.md)

PixelDrome is a **Navidrome / Subsonic client** for Android — a 16-bit retro
pixel-art music player that turns your self-hosted music server into a tiny
arcade cabinet.

| | |
|---|---|
| **App name** | PixelDrome |
| **Package** | `com.pixeldrome.player` |
| **Tagline** | Music, One Pixel at a Time. |
| **Visual DNA** | 16-bit · Retro · Pixel Art · Dark UI |
| **Backend** | Navidrome (Subsonic API `v1.16.1`, JSON) |

## Features

- 🔌 **Servers** — multi-server profiles with one-tap switching; salted-MD5
  token auth; credentials encrypted with the Android Keystore
- 📚 **Library** — album grid (recent/newest/A–Z/hot/random/starred), artists,
  genres, years, folders (server tree drill-down)
- 🔎 **Live search** — debounced `search3`, results grouped
  ARTISTS / ALBUMS / TRACKS, play straight from results
- ▶ **Playback** — background playback (Media3), queue screen with play next /
  add to queue (row's 3-dot menu), shuffle/repeat, favorites, scrobble,
  sleep timer, lyrics; swipe the mini bar to skip
- 📴 **Offline** — one-tap album/playlist download; plays with the server
  unreachable (e2e-proven)
- 💽 **Local music** — the phone's own library joins the arcade (LOCAL tab,
  mixed search with LOCAL badges); pick which media folders are in the library
- 🎨 **16-bit pixel aesthetic** — merged pixel typeface incl. CJK, real FFT
  visualizer computed from the audio file, Bayer-dithered covers, CRT boot,
  8-bit UI sounds, scanlines, and a live spectrum wallpaper (16-band pixel
  bars on the launcher)
- 🌍 **Languages** — English / 简体中文, switchable in settings
- 📱 **Home-screen widget** + adaptive tablet layouts

## Install

Grab `app-release.apk` from [Releases](https://github.com/joey5403/PixelDrome/releases)
and sideload it.

## Building

Requirements: JDK 17+, Android SDK (compileSdk 35), Gradle 8.10+.

```bash
cd android
gradle wrapper --gradle-version 8.10.2   # one-time: generate the wrapper
./gradlew assembleDebug
```

Notes:
- `usesCleartextTraffic` is enabled so LAN Navidrome servers over plain `http://`
  work — prefer `https://` when possible
- Release signing lives in `android/keystore.properties` (gitignored), see
  [`docs/RELEASING.md`](docs/RELEASING.md)

## Testing

```bash
./gradlew :app:testDebugUnitTest          # JVM unit tests
./gradlew connectedDebugAndroidTest       # device e2e (51-step journey)
```

The e2e suite runs against an in-process fake Navidrome (real token validation,
real WAV streaming) and is **guaranteed silent** — see
[`scripts/e2e/README.md`](scripts/e2e/README.md).

## Documentation

| Doc | What |
|---|---|
| [`docs/DESIGN.md`](docs/DESIGN.md) | Pixel design system (palette, type, components) |
| [`docs/ROADMAP.md`](docs/ROADMAP.md) | Product plan & roadmap |
| [`docs/RELEASING.md`](docs/RELEASING.md) | Versioning policy & release checklist |
| [`docs/fonts/README.md`](docs/fonts/README.md) | Bundled fonts & licenses |

## License

- **Source code**: [MIT](LICENSE) © 2026 joey5403
- **Bundled fonts** (Press Start 2P, VT323, Fusion Pixel):
  [SIL Open Font License 1.1](docs/fonts/OFL-1.1.txt) — attributions in
  [docs/fonts/README.md](docs/fonts/README.md)

---

*"Insert coin. Press play."*
