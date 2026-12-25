# Bundled fonts & licenses

**English** | [简体中文](README.zh-CN.md)

PixelDrome bundles three pixel typefaces in `android/app/src/main/res/font/`.
All of them are licensed under the **SIL Open Font License 1.1** (text in
`OFL-1.1.txt` in this directory), which permits bundling/embedding in apps
provided the license text travels with the fonts. The fonts themselves are
never sold standalone.

| Font | File | Copyright | Upstream |
|---|---|---|---|
| Press Start 2P | merged into `pixel_display.ttf` | © 2012 The Press Start 2P Project Authors (cody@zone38.net) | [google/fonts · ofl/pressstart2p](https://github.com/google/fonts/tree/main/ofl/pressstart2p) |
| VT323 | merged into `pixel_body.ttf` | © 2011 The VT323 Project Authors (peter.hull@oikoi.com) | [google/fonts · ofl/vt323](https://github.com/google/fonts/tree/main/ofl/vt323) |
| Fusion Pixel Font 12px (zh_hans) | merged into `pixel_display.ttf` + `pixel_body.ttf` | © TakWolf et al. — stitches Ark Pixel Font, Cubic 11, Galmuri (all OFL) | [TakWolf/fusion-pixel-font](https://github.com/TakWolf/fusion-pixel-font) |

## `pixel_display.ttf` / `pixel_body.ttf` are merges

Both bundled fonts are fontTools merges of a Latin base (Press Start 2P for
display, VT323 for body) + Fusion Pixel (CJK) — see `scripts/build-fonts.sh`
for the reproducible pipeline. Merged derivatives of OFL fonts are distributed **under the same SIL OFL 1.1**, keeping all
upstream copyright notices above intact.

## App code

Application source code is **MIT** — see `/LICENSE` at the repository root.
