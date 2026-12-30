# PixelDrome 1.12.0 — The Jukebox Release

**English** | [简体中文](#中文)

> The queue is yours.

## What's new

- **PLAY NEXT / ADD TO QUEUE** — the everyday jukebox moves finally exist:
  every song row (album, library, liked, playlist, search, local, offline)
  carries the pixel 3-dot menu, and inserting never replaces the queue you're
  listening to. "Put this on next" inserts right after the current track;
  "add to queue" appends.
- **Swipe the mini bar** — left for the next track, right for the previous
  one. The buttons stay; the gesture is an invisible shortcut.
- The row menu speaks your language — the bilingual journey caught the menu
  resolving its labels in the device locale instead of the app's chosen one,
  fixed before it ever shipped.

## Verification

- Unit tests + the bilingual device journey green (49 steps × EN/简中 — step
  28 covers the inserts and the gestures: PLAY NEXT lands right after the
  current track, the swipe-left lands on exactly that insert, swipe-right
  steps back, ADD TO QUEUE appends).
- Device smoke on the reference device: upgrade install, playback, queue
  insert + gesture round-trip, settings.

## Upgrade notes

- Drop-in. The 3-dot menu is on every song row — tap it and the queue obeys.

---

# 中文

> 队列归你。

## 新功能

- **播下一首 / 加入队列** —— 日常点唱机动作终于有了：每条曲目行（专辑、曲库、
  喜欢、播放列表、搜索、本地、离线）都有像素三点菜单，插入**绝不替换**你正在听
  的队列。“这首插到下一首”落在当前曲之后；“加入队列”追加队尾。
- **滑动迷你条** —— 左滑下一首、右滑上一首。按键保留，手势是隐形捷径。
- 菜单说你的语言 —— 双语旅程逮住菜单按设备 locale 解析文案（而非应用选定语言），
  上线前已修。

## 验证

- 单测 + 中英双语设备旅程全绿（49 步 × 两遍 —— 步骤 28 覆盖插入与手势：播下一首
  落在当前曲之后、左滑恰好落在插入项、右滑退回、加入队列追加队尾）。
- 参考机真机冒烟：覆盖升级、播放、队列插入 + 手势往返、设置。

## 升级说明

- 即装即用。每条曲目行都有三点菜单 —— 点它，队列听话。
