# PixelDrome 1.13.0 — The Shelves Release

**English** | [简体中文](#中文)

> Every shelf has its door.

## What's new

- **Folders** — the library gets its third door: a drill-down over the
  server's folder tree (the nav row's new FOLDERS button). Play or shuffle a
  whole folder depth-first, and every folder row carries the queue moves —
  "play next" inserts the entire subtree without touching what's playing.
  On Navidrome the tree is its artist → album structure; on classic
  Subsonic/Airsonic servers it's the real filesystem tree — one client, both.
- **Pick nested music folders** — the LOCAL library picker drills now: choose
  per-album folders, not just top level. Roots are subtrees at any depth, and
  unchecking a nested folder cleanly keeps the rest.

## Verification

- Unit tests + the bilingual device journey green (51 steps × EN/简中 — step
  29 covers the folder drill-down, the subtree insert, PLAY ALL and a nested
  album root landing on the LOCAL screen).
- Device smoke on the reference device: upgrade install, playback, folder
  drill + subtree queue insert, nested root toggle, settings.

## Upgrade notes

- Drop-in. Look for **FOLDERS** in the library's button row.

---

# 中文

> 每一层货架都有门。

## 新功能

- **文件夹** —— 曲库开了第三扇门：服务器文件夹树的下钻视图（导航条新增「文件夹」
  按钮）。播放/随机整个文件夹（深度优先），每条目录行都带队列动作 ——「播下一首」
  插入整棵子树，绝不惊动正在播放的队列。Navidrome 上这棵树是它的 艺术家→专辑
  结构；经典 Subsonic/Airsonic 上是真正的文件系统目录 —— 一个客户端，两边都认。
- **挑嵌套的音乐文件夹** —— 本地媒体库选择器可以下钻了：按专辑目录勾选，不止顶层。
  根目录是任意深度的子树，取消勾选嵌套目录也能干干净净保住其余部分。

## 验证

- 单测 + 中英双语设备旅程全绿（51 步 × 两遍 —— 步骤 29 覆盖文件夹下钻、子树插入、
  PLAY ALL，以及嵌套专辑根目录落到 LOCAL 页的验证）。
- 参考机真机冒烟：覆盖升级、播放、文件夹下钻 + 子树队列插入、嵌套根目录切换、设置。

## 升级说明

- 即装即用。在曲库按钮行里找「**文件夹**」。
