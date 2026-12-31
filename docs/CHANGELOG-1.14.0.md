# PixelDrome 1.14.0 — The Measured Release

**English** | [简体中文](#中文)

> Every claim gets a number.

## What's new

- **Now Playing got smoother and lighter** — same pixels, less work: the
  timer and seek bar update per second (they only ever showed seconds), and
  the screen's still parts are cached while the visualizer dances at its
  designed 10fps. Janky frames dropped from 53–66% to **12%**, frame cost
  16–17ms → **12–13ms** (measured on the reference device).
- **"Battery is the design" is measured now** — the energy audit put real
  numbers under every claim: the spectrum wallpaper costs **≤0.6% CPU**
  (indistinguishable from playback alone), pocket listening costs ~18% of a
  core in software decode, and watching the visualizer + lyrics adds ~11
  points on top. Numbers and method in `docs/ROADMAP.md` §3 (M17 Finding).

## Verification

- Unit tests + the bilingual device journey green (51 steps × EN/简中).
- Frame times via `scripts/e2e/measure-frames.sh` and per-scenario energy via
  `scripts/e2e/measure-energy.sh` — both real-device, both recorded in the
  roadmap's M17 Finding.

## Upgrade notes

- Drop-in. The pixels didn't change — the bill did.

---

# 中文

> 每句话都有数字。

## 新功能

- **Now Playing 更顺更省** —— 像素没变，活少了：计时器与进度条改为按秒刷新
  （它们本来就只显示到秒），屏幕的静止区块缓存成图层，可视化条照旧按设计的
  10fps 起舞。卡顿帧从 53–66% 降到 **12%**，单帧代价 16–17ms → **12–13ms**
  （参考机实测）。
- **「耗电即设计」如今是实测的** —— 能耗审计给每句断言垫上了数字：频谱壁纸
  只花 **≤0.6% CPU**（与单播放无差别），口袋听的代价是软件解码约每核 18%，
  盯看可视化 + 歌词再加约 11 个点。数字与方法见 `docs/ROADMAP.zh-CN.md` §3
  （M17 结论）。

## 验证

- 单测 + 中英双语设备旅程全绿（51 步 × 两遍）。
- 帧耗时用 `scripts/e2e/measure-frames.sh`、分场景能耗用
  `scripts/e2e/measure-energy.sh` —— 均为真机实测，数字入档 roadmap 的 M17 结论。

## 升级说明

- 即装即用。像素没变 —— 账单变了。
