# PixelDrome 1.9.0 — The Daily Driver Release

**English** | [简体中文](#中文)

> The cabinet boots like a cartridge swap — and FLAC liner notes sing.

## What's new

- **FLAC liner notes** — FLAC files now show their embedded lyrics
  (`LYRICS` / `UNSYNCEDLYRICS`, including the base64 variant), with the same
  synced-scroll panel server tracks have had since v1.1. Sidecar `.lrc` still
  wins; MP3 embedded lyrics (USLT) unchanged. The file's own words only —
  never fetched.
- **Baseline profile** — release builds now ship a baseline profile collected
  from a real journey (cold start → login → browse → play) on an Android 14
  emulator: the OS pre-compiles the code daily use actually touches. Verified
  applied at install (`speed-profile`).

## What's measured (no theater)

- Cold start on the reference device (OnePlus 6, n=20 A/B): median **306 ms →
  305 ms**. Honest conclusion: startup there is framework-bound (process +
  first frame), not class loading — the profile is applied and pays off
  post-startup (responsiveness), but it is not a startup lever on this
  device. Numbers recorded in the roadmap.

## Verification

- Unit tests (incl. FLAC Vorbis-comment parsing) + the bilingual device
  journey (48 steps × EN/简中) green; the profile pipeline verified
  end-to-end (collect → package → `speed-profile` at install).

## Upgrade notes

- Drop-in. FLAC albums gain lyrics when the files carry them; nothing else
  changes visually.

---

# 中文

> 点唱机像换卡带一样启动——FLAC 的内页歌词也会唱了。

## 新功能

- **FLAC 内页歌词** —— FLAC 文件显示内嵌歌词（`LYRICS` / `UNSYNCEDLYRICS`，
  含 base64 变体），滚动面板与 v1.1 服务器歌词同款。`.lrc` 同名词文件仍最优先；
  MP3 内嵌（USLT）不变。只用文件自带的词——永不联网。
- **Baseline profile** —— release 包内置基线配置文件，由 Android 14 模拟器上的
  真实旅程（冷启动 → 登录 → 浏览 → 播放）收集：系统预先编译日常真正走到的代码。
  安装即验证生效（`speed-profile`）。

## 实测数据（不做表演）

- 参考机（OnePlus 6）冷启动 A/B（各 n=20）：中位数 **306 ms → 305 ms**。诚实结论：
  该机的启动被框架开销（进程 + 首帧）主导，不是类加载——profile 已生效、价值在
  启动后的响应，但它不是这台机的启动杠杆。数据已入路线图存档。

## 验证

- 单测（含 FLAC Vorbis 注释解析）+ 中英双语真机旅程（48 步 × 两遍）全绿；
  profile 生成链路逐环验证（收集 → 打包 → 安装 `speed-profile`）。

## 升级说明

- 即装即用。带歌词的 FLAC 专辑会显示歌词；其余无视觉变化。
