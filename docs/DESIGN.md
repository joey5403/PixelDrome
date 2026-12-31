# PixelDrome — Visual Identity System

**English** | [简体中文](DESIGN.zh-CN.md)

**Tagline:** Music, One Pixel at a Time.
**Keywords:** 16-bit · Retro · Pixel Art · Dark UI
**Backend:** Navidrome (Subsonic API) — server login, album library, streaming.

The whole product looks like a 16-bit game running on a CRT in a dark room.
Rules are strict on purpose: constraints *are* the aesthetic.

---

## 1. Color palette

Dark-first. Colors are flat fills only — **no gradients, no blur shadows, no translucency**
(except the CRT scanline overlay at ≤ 3% opacity).

### Core (Dark UI)

| Token | Hex | Use |
|---|---|---|
| `PixelBg` | `#0D0E14` | app background (near-black ink) |
| `PixelSurface` | `#171923` | cards, list rows |
| `PixelSurfaceAlt` | `#222636` | pressed states, dividers, wells |
| `PixelOutline` | `#34384B` | 2px hard borders |
| `PixelText` | `#F5F3FC` | primary text |
| `PixelTextDim` | `#B1B4CA` | secondary text, metadata |

### Accent (arcade)

| Token | Hex | Use |
|---|---|---|
| `PixelAmber` | `#FFB454` | primary accent — progress, active tab, "coin" glow |
| `PixelCyan` | `#5CE1E6` | secondary — links, visualizer peak, selected state |
| `PixelMagenta` | `#FF81A0` | alerts, destructive actions |
| `PixelRed` | `#FF6074` | **liked ♥** — the "love" state |
| `PixelLime` | `#B4F461` | success, playing indicator |
| `PixelAmberDark` | `#804918` | amber shadow block (offset sprite shadow) |

Rule: one accent per screen region. Amber is the default; cyan/magenta/lime are
*state* colors, never decoration.

Settings offers Amber Arcade, Deep Sea Radio, Berry Night, Handheld Green and Daylight Paper. Amber Arcade is the default. Android 12 and later also offer System Colors. System bar icons follow the background brightness. See the [theme preview](visual-1.15/index.html) for the full palettes.


## 2. Typography

Pixel fonts, all sizes on the 8px grid, no font smoothing intent (aliased feel).

| Role | Font | Size / line-height | Notes |
|---|---|---|---|
| Display / title | Press Start 2P | 16 / 24 | ALL-CAPS, tracking 0 |
| Section headers and controls | pixel_body | 14 / 20 | ALL-CAPS, amber |
| Body | pixel_body (VT323 + Fusion Pixel merged) | 24 / 30 | track names, descriptions |
| Meta / caption | pixel_body | 18 / 24 | artist · album · duration, dim |
| Numeric / timer | Press Start 2P | 24 / 32 | now-playing elapsed time |

Font files are bundled in `android/app/src/main/res/font/` and rebuilt with
`scripts/build-fonts.sh`:

- `pixel_display.ttf` — Press Start 2P (SIL OFL)
- `pixel_body.ttf` — **merged typeface**: VT323 (Latin) + Fusion Pixel 12px
  zh_hans (CJK, SIL OFL). Merged instead of a Compose `FontFamily` fallback
  chain because Compose treats multiple `Font()` entries as weight variants,
  not glyph fallbacks — CJK would leak to the system sans and break the pixel
  look. With one merged face, Latin keeps the CRT-terminal look and CJK/Japanese
  render in 12px pixel glyphs. Non-simplified-CJK variants (ja/ko/zh_hant) can
  be merged in the same way when needed.

Press Start 2P glyphs are very wide — keep display sizes small or titles will
wrap. Body sizes sit on the 12px pixel grid (24sp = 2×, 18sp = 1.5×).

## 3. Layout & shape

- **Grid unit: 8px.** Padding 8 / 16 / 24 / 32. Never use 12, 18, 30…
- **Borders: 2px solid** `PixelOutline`. Corner radius **0** — everything is a rectangle.
- **Sprite shadow:** a solid `PixelAmberDark` (or `PixelSurfaceAlt`) block offset by 4px/4px
  behind key elements (buttons, now-playing card). No blur.
- **Scanline overlay:** 2px horizontal lines, `#000` at 3% opacity, drawn over app content inside the system bars.
- **Icons:** custom pixel sprites on a 24×24 grid — play ▶, pause ⏸, skip ⏮⏭, shuffle, repeat,
  heart, playlist, equalizer, the 3-dot menu, the drill ▸▾. Drawn as blocky vector paths, never Material rounded icons.

## 4. Components

### PixelButton
`PixelAmber` fill, 2px `PixelOutline` border, offset 4px `PixelAmberDark` shadow block.
Label: pixel_body 14sp, dark ink (`#211405`) on amber. Pressed → translate 4px/4px and
drop the shadow (arcade button press).

### TrackRow
64px tall (8 grid rows). Left: 48×48 pixel album-art well with 2px border. Middle:
track name (`PixelText`) over artist · album (`PixelTextDim`). Right: duration, the heart,
and the 3-dot menu (queue moves: play next / add to queue). Playing row: `PixelSurfaceAlt` fill + `PixelLime` ▶ glyph + amber left edge (4px).

### PixelProgress
16px tall well (`PixelSurfaceAlt`) filled with `PixelAmber` blocks in 8px segments,
2px outline. The playhead is a 4px `PixelCyan` column — it "snaps" between segments
with a hard jump, never a smooth slide.

### LikeButton / PixelHeart
A hand-plotted 8×6 pixel heart sprite (never a font glyph). Outline = not liked
(`PixelTextDim`), filled = liked (`PixelRed`). Tap toggles instantly (optimistic).
Albums keep their `*` star.

### NowPlayingCard
Square album art up to 296dp with pixel dithering (ordered Bayer 4×4) when artwork is smooth
photo — this is a signature effect. Below: title/artist, the timer, transport row,
and the pixel visualizer.

### PixelVisualizer
FFT bars drawn as stacked 4×4 px blocks, `PixelCyan` body with `PixelAmber` peak block.
Levels snap to discrete steps (16 steps max) — the stutter is the point. The
spectrum is the playing FILE's own (precomputed per track, classic style): it
animates regardless of volume and needs no audio-capture permission.

### Bottom navigation and player
The bottom bar opens For You, Library, Search and My Music. During playback the mini player sits above it, shows progress and opens the queue. On the player, the cover and lyrics button both switch views. Landscape widths of at least 600dp use two columns. Large type uses a compact layout.


## 5. Motion & sound

- **Frame budget:** animations update on a 12–15 fps cadence (75–100 ms steps) to feel
  sprite-animated. Easing: linear or steps(), never `FastOutSlowIn`.
- **Transitions:** hard cuts or 2-frame flickers; the CRT "power on" boot animation is the
  one long animation (a white line expanding vertically, ~400 ms).
- **UI sounds (later):** 8-bit blips on tab change, coin sound on favorite, low "thud" on
  errors. All chiptune, all optional (settings toggle).

## 6. Voice & copy

Arcade-cabinet terse. ALL-CAPS for headers and empty states:

- Empty library: `NO TRACKS FOUND — INSERT MUSIC`
- Loading: `LOADING ROM...`
- Playing: `▶ NOW PLAYING`
- Errors: `GAME OVER` / `PRESS START TO RETRY`

No emoji anywhere. Glyphs are pixel sprites or ASCII-ish characters (▶ ✕ ◀ ●).
