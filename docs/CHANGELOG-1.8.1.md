# PixelDrome 1.8.1 — DSD Playback Fix

**English** | [简体中文](#中文)

> The cabinet choked on DSD cartridges.

## What's fixed

- **DSD tracks (DSF/DFF) from your server now play.** ORIGINAL quality asked
  the server for the untouched stream (`format=raw`), which handed raw DSD to
  a player with no DSD decoder — playback died with no message at all. DSD
  sources now ask the server for its **lossless FLAC transcode** instead
  (Navidrome's built-in ffmpeg transcoder, verified against a live server).
- **Offline downloads of those tracks are fixed too** — saving a DSD album
  stores the transcoded FLAC, so the copy plays with the server unreachable.
- Bitrate-capped quality modes are untouched: they already transcode
  server-side.

## Verification

- Unit tests + the bilingual device journey (48 steps × EN/简中) green, with
  new URL-construction cases covering the DSD family (dsf/dff, case
  variations) and the capped-quality paths.

## Upgrade notes

- Drop-in. DSD albums stream as FLAC (visibly lossless — the quality badge
  still shows the source format). Local DSD files on the phone remain
  unsupported for now.

---

# 中文

> 点唱机遇到 DSD 卡带就卡壳。

## 修复内容

- **服务器上的 DSD 曲目（DSF/DFF）现在能放了。** 原音质会向服务器要原样流
 （`format=raw`），等于把裸 DSD 递给没有 DSD 解码器的播放器——播放无声失败。
  DSD 系曲目现改为要服务器的**无损 FLAC 转码**（Navidrome 内置 ffmpeg 转码器，
  已对真实服务器实测）。
- **这些曲目的离线下载同样修复** —— 下载 DSD 专辑存的是转码后的 FLAC，断网也能放。
- 带码率上限的档位不动：它们本来就走服务器转码。

## 验证

- 单测 + 中英双语真机旅程（48 步 × 两遍）全绿，新增 URL 构造用例覆盖 DSD 系
 （dsf/dff、大小写）与限码率路径。

## 升级说明

- 即装即用。DSD 专辑以 FLAC 流播放（无损，音质徽标仍显示原始格式）。手机本地的
  DSD 文件暂不支持。
