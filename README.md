# PixelDrome

> **Music, One Pixel at a Time.**

PixelDrome is a **Navidrome / Subsonic 客户端** for Android — a 16-bit retro pixel-art
music player that turns your self-hosted music server into a tiny arcade cabinet.

| | |
|---|---|
| **App Name** | PixelDrome |
| **Package** | `com.pixeldrome.player` |
| **Tagline** | Music, One Pixel at a Time. |
| **Visual DNA** | 16-bit · Retro · Pixel Art · Dark UI |
| **Backend** | Navidrome (Subsonic API `v1.16.1`, JSON) |

## Features (current scaffold)

- 🔌 Server login — connect to any Navidrome / Subsonic-compatible server
  (URL + username + password, salted-MD5 token auth, `ping` connection test)
- 💿 Album library — recent / newest / A–Z / frequent / random / starred views
- 🔎 Search — live `search3` with debounced query, results grouped
  ARTISTS / ALBUMS / TRACKS, play tracks straight from results
- 🎵 Album detail — track list, play all / play one
- ▶ Now playing — pixel progress bar, transport controls, sprite visualizer
- 📼 Background playback — Media3 `MediaSessionService` (notification + lockscreen)
- 📱 Pixel UI — CRT dark palette, 8px grid, hard borders, scanline overlay,
  real pixel fonts (Press Start 2P + VT323)

## Design language

- **Pixel-perfect grid** — every dimension is a multiple of 8px; icons drawn on a
  24×24 pixel grid, aliased edges on purpose.
- **Dark CRT palette** — deep ink background, arcade amber accent, CRT cyan/magenta
  for state colors.
- **Chunky typography** — pixel display font for headings, monospace body.
- **No gradients, no blur shadows** — flat fills, 2px borders, offset sprite shadows.

Full spec: [`docs/DESIGN.md`](docs/DESIGN.md)

## Project layout

```
PixelDrome/
├── docs/
│   └── DESIGN.md                     # visual identity system
└── android/                          # Kotlin + Jetpack Compose
    └── app/src/main/java/com/pixeldrome/player/
        ├── PixelDromeApp.kt          # Application + DI container
        ├── MainActivity.kt
        ├── data/
        │   ├── SettingsRepository.kt # DataStore: server credentials
        │   └── subsonic/             # Subsonic API layer
        │       ├── Models.kt         # JSON models (subsonic-response)
        │       ├── SubsonicAuth.kt   # salted-MD5 token auth
        │       ├── SubsonicClient.kt # Retrofit service + OkHttp auth interceptor
        │       └── SubsonicRepository.kt
        ├── playback/                 # Media3 player
        │   ├── PlaybackService.kt    # MediaSessionService (background playback)
        │   └── PlayerRepository.kt   # controller + playback state flow
        └── ui/
            ├── theme/                # Color / Type / Theme (pixel design system)
            ├── components/           # PixelButton, PixelProgress, ScanlineOverlay…
            └── screens/              # Setup / Library / Album / NowPlaying
```

## Building

Requirements: **JDK 17+**, Android SDK (compileSdk 35), Gradle 8.10+.

```bash
cd android
gradle wrapper --gradle-version 8.10.2   # one-time: generate the wrapper
./gradlew assembleDebug
```

> The Gradle wrapper binaries are not committed. Generate them once as shown above.

### Notes

- `android:usesCleartextTraffic="true"` is set so LAN Navidrome servers over plain
  `http://` work. Use `https://` whenever possible.
- Passwords are stored in Preferences DataStore for now — roadmap item is moving to
  `EncryptedSharedPreferences` / Keystore.

## Subsonic API usage

All requests go to `https://<server>/rest/<endpoint>?u=…&t=…&s=…&v=1.16.1&c=PixelDrome&f=json`
with salted-MD5 token auth (`t = md5(password + salt)`).

| Endpoint | Used for |
|---|---|
| `ping` | login / connection test |
| `getAlbumList2` | library views (recent, newest, alphabeticalByName, frequent, random, starred) |
| `getAlbum` | album detail + track list |
| `search3` | search (wired next) |
| `getCoverArt` | album artwork (Coil) |
| `stream` | playback URL (Media3) |
| `scrobble` | play counts (roadmap) |

## Roadmap

- [x] Brand & visual identity system
- [x] Subsonic API layer (token auth, ping, albumList2, getAlbum, search3)
- [x] Compose scaffold: theme, setup, library, album, now playing
- [x] Search (live, debounced, play from results)
- [x] Pixel fonts (Press Start 2P / VT323)
- [x] Media3 background playback skeleton
- [x] Test suite: JVM unit tests + device e2e (fake Navidrome w/ real token auth)
- [ ] Artists view (`getArtists` / `getArtist`)
- [ ] Playlists (`getPlaylists` / `createPlaylist`) & queue management
- [ ] Star / unstar, scrobble, play counts
- [ ] Pixel visualizer wired to real FFT
- [ ] Offline cache, bitrate selection, transcoding settings
- [ ] 8-bit chiptune UI sounds, CRT boot animation
- [ ] Pixel widget & Wear companion

---

*"Insert coin. Press play."*
