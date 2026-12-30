# PixelDrome 1.11.0 — The Smooth Cabinet Release

**English** | [简体中文](#中文)

> The cabinet never stutters.

## What's new

- **Smooth where you touch it** — the library grid, the FOR YOU home and the
  queue scroll steadier: while music plays, the player no longer recomposes
  whole screens twice a second (janky frames converged to ~3–5% on the
  reference device, from 2.7–16.2% wandering).
- **The pixel visualizer got its groove back** — the 16 bars are designed to
  dance at 10fps and were starved to 2; they move at their designed pace now,
  and each frame costs half of what it did (draw ops batched, the scanline
  sheet cached).
- **Cheaper cover dithering** — bit-identical Bayer pixels, quantised through
  a lookup table: less CPU per cover while lists scroll.

## Verification

- Unit tests + the bilingual device journey (48 steps × EN/简中) green.
- Frame times measured on the reference device against a real library
  (`scripts/e2e/measure-frames.sh`, the compositor's own `gfxinfo`
  accounting): grid 3.2–4.7% · FOR YOU 4.3–5.7% · queue 4.7–4.9% janky
  frames; Now Playing p50 16–17ms, p99 36–53ms — half of its 10fps design
  budget. Numbers and method in `docs/ROADMAP.md` §3 (M14 Finding).

## Upgrade notes

- Drop-in. Same pixels — everything underneath is faster.

---

# 中文

> 柜机永不卡顿。

## 新功能

- **指尖所及皆顺滑** —— 曲库网格、FOR YOU 首页、队列滚动更稳：播放时不再每秒
  两次重组整屏（参考机卡顿帧收敛到 ~3–5%，此前 2.7–16.2% 乱跳）。
- **像素可视化条找回节奏** —— 16 段条形图按 10fps 设计，此前被 tick 饿到 2fps；
  现按设计起舞，且每帧成本减半（绘制操作批处理、扫描线层缓存）。
- **封面抖动更省** —— 比特级一致的 Bayer 像素改走查表量化，滚动时 CPU 更省。

## 验证

- 单测 + 中英双语真机旅程（48 步 × 两遍）全绿。
- 参考机对真实曲库实测帧耗时（`scripts/e2e/measure-frames.sh`，取合成器自有的
  `gfxinfo` 账目）：网格 3.2–4.7% · FOR YOU 4.3–5.7% · 队列 4.7–4.9% 卡顿帧；
  Now Playing p50 16–17ms、p99 36–53ms —— 10fps 设计预算的一半。数字与方法见
  `docs/ROADMAP.zh-CN.md` §3（M14 结论）。

## 升级说明

- 即装即用。像素依旧 —— 底下的一切都更快了。
