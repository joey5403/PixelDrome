# PixelDrome 1.3.0 — The Quality Release

**English** | [简体中文](#中文)

> Lossless without lies: the app now streams the untouched original, shows you
> what you're hearing, and keeps it on disk.

## What's new

- **Playback cache** — streamed tracks land in an LRU cache (512MB–4GB,
  configurable) as they play. Replays come from disk: no re-streaming, and
  playback survives the network dropping mid-album. Cache keys are track ids,
  so rotating Subsonic auth tokens never invalidate your cache.
- **Download-while-playing** — the whole track finishes caching in the
  background even if you skip around.
- **ORIGINAL stream quality** — the old "AUTO" was misleading: `maxBitRate=0`
  is original-quality passthrough. It's now called ORIGINAL (原音质) and
  requests gain `format=raw`, so no server-side transcode can slip in —
  lossless is a protocol guarantee, not a convention. The 96/128/192/320 caps
  remain as transcode ceilings (STREAM QUALITY).
- **Quality badge** — Now Playing shows `FLAC · 1411K` (codec · bitrate), a
  bordered pixel chip under the artist. Survives process death with the
  session restore.
- **Storage pane** — settings gains a STORAGE section: live cache usage,
  capacity tabs (512M/1G/2G/4G), and CLEAR CACHE.

## Also in this release

- The visualizer analyzer reads through the shared playback cache — a played
  track costs zero extra download (tech debt from M6, retired).
- Mini-bar play/pause icon is no longer inverted (regression asserted in e2e).

## Verification

- `./scripts/ci.sh --device` green: unit + lint + both builds + the bilingual
  device journey (38 steps × EN/简中).
- Demo-server manual pass on `demo.navidrome.org` (recorded in
  `docs/ROADMAP.md` §4).

## Upgrade notes

- No migration needed. The cache fills gradually; set your capacity in
  Settings → STORAGE. Offline downloads (M6) are unchanged and bypass the
  cache.

---

# 中文

> 无损不再靠约定：原音质直通、听得见的音质、留在本地的缓存。

## 新功能

- **播放缓存** —— 边播边存的 LRU 缓存（512MB–4GB 可配置），重播走本地、不再重传，
  断网也能把专辑听完。缓存键用曲目 id，服务器 token 轮换不影响缓存。
- **边播边下载** —— 就算切歌，整曲也会在后台补完缓存。
- **原音质（ORIGINAL）** —— 原 AUTO 档语义澄清：`maxBitRate=0` 就是原文件直通，
  现在请求带 `format=raw`，服务端转码再也"偷渡"不进来。96/128/192/320 仍是转码
  上限（STREAM QUALITY）。
- **音质徽标** —— Now Playing 显示 `FLAC · 1411K`（编码 · 码率）像素小徽标，
  进程死亡恢复后仍在。
- **存储设置页** —— 实时缓存用量、容量档位（512M/1G/2G/4G）、一键清空。

## 附带

- 频谱分析器改走共享播放缓存，播过的曲目零额外下载（M6 技术债退休）。
- 底部迷你播放条的播放/暂停图标不再放反（e2e 已加回归断言）。

## 验证

- `./scripts/ci.sh --device` 全绿：单测 + lint + 双构建 + 中英双语真机旅程
  （38 步 × 两遍）。
- `demo.navidrome.org` 真机手测（记录见 `docs/ROADMAP.zh-CN.md` §4）。

## 升级说明

- 无需迁移。缓存会逐步填满，容量在 设置 → 存储 调整。离线下载（M6）不变、
  绕过缓存。
