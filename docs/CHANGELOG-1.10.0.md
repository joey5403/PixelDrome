# PixelDrome 1.10.0 — The Pixel Charm Release

**English** | [简体中文](#中文)

> The cabinet's soul reaches the launcher.

## What's new

- **Spectrum wallpaper** — the 16-band pixel spectrum of what's playing, drawn
  as a live wallpaper on your launcher and lockscreen: amber/cyan bars on the
  8px grid, hard edges, OLED-near-black ground. Find it in the system
  live-wallpaper picker as **PIXELDROME SPECTRUM**. Battery is the design:
  it draws only while visible, animates only while music plays (~10 fps), and
  leaves one static frame when idle.
- **LIKED plays shuffled** — the likes list button is now **SHUF ALL**: it
  deals your liked songs into a fresh order and leaves shuffle on, so the
  queue keeps playing random. (Row taps still play that one song.)

## Verification

- Unit tests (incl. wallpaper geometry) + the bilingual device journey
  (48 steps × EN/简中) green; the wallpaper service's registration verified
  on the reference device (`BIND_WALLPAPER`).

## Upgrade notes

- Drop-in. To see the charm: **Settings → Wallpaper → Live wallpapers →
  PixelDrome Spectrum**, then play something.
- **Same-day re-release (2026-12-29)**: the first upload of 1.10.0 carried a
  hand-computed `versionCode 10100` — below 1.8.1's 10801 — so Android
  refused to upgrade from 1.8.x/1.9.x. The re-uploaded APK derives its
  versionCode (11000) from the version name and upgrades over any earlier
  release, including the first 1.10.0 upload.

---

# 中文

> 点唱机的灵魂上桌面了。

## 新功能

- **频谱壁纸** —— 正在播放的 16 段像素频谱做成动态壁纸：琥珀/青双色柱、
  8px 网格、硬边、OLED 近黑底。在系统**动态壁纸**列表里找 **像素频谱**。
  耗电即设计：仅可见时绘制、仅播放时动（约 10fps）、静止时留一帧。
- **喜欢列表随机全放** —— 喜欢页按钮改为 **SHUF ALL / 随机全部播放**：把喜欢的歌
  洗牌成新顺序并保持随机开着，队列一路随机下去。（单点曲目行仍按那首播。）

## 验证

- 单测（含壁纸几何）+ 中英双语真机旅程（48 步 × 两遍）全绿；壁纸服务注册在
  参考机验证（`BIND_WALLPAPER`）。

## 升级说明

- 即装即用。想看魅力：**设置 → 壁纸 → 动态壁纸 → 像素频谱**，然后放首歌。
- **当日重传（2026-12-29）**：1.10.0 首次上传的包 `versionCode` 手算成了
  `10100`——低于 1.8.1 的 10801——Android 因此拒绝从 1.8.x/1.9.x 升级。
  重传的 APK 由版本名自动推导 versionCode（11000），可从任意旧版覆盖升级，
  包括首次上传的 1.10.0。
