# PixelDrome 1.7.0 — The Card Shark Release

**English** | [简体中文](#中文)

> When browsing the shelves gets old, the cabinet deals.

## What's new

- **FOR YOU home** — a new first tab in the library deals three strips:
  **RECENTLY PLAYED** (albums you spun lately), **RANDOM ALBUMS** (the
  cabinet's picks) and **RANDOM SONGS** (straight from the crate). Album
  cards tap into the album; songs tap straight into playback. RE-ROLL deals
  again whenever the hand feels stale.
- **The RANDOM list now deals random songs** — the old random-albums grid is
  now a song list (`getRandomSongs`) with a one-tap RE-ROLL. Random albums
  live on as a FOR YOU strip, so nothing was lost — both itches get scratched.
- No profiling, no telemetry: the picks come from your server's own stats
  (recently played) and true randomness. Privacy default, as always.

## Verification

- Unit tests + the bilingual device journey (46 steps × EN/简中) green —
  the new steps assert the FOR YOU section heads, tap-to-play from a strip,
  the random song list and the RE-ROLL.

## Upgrade notes

- Drop-in. The library's first tab is now FOR YOU; the RANDOM tab looks
  different (songs instead of albums). Everything else is unchanged.

---

# 中文

> 翻库翻累了，街机来发牌。

## 新功能

- **首页推荐 FOR YOU** —— 曲库新增首个列表页，一屏三条推荐带：**最近播放**（最近
  转过的专辑）、**随机专辑**（街机发的牌）、**随机曲目**（直接从唱片箱里抽）。
  专辑卡点进专辑，曲目点按直放。手气不顺就按 RE-ROLL 换一批。
- **随机列表改为随机曲目** —— 原随机专辑网格现为曲目列表（`getRandomSongs`）+
  一键换一批。随机专辑没丢——成为 FOR YOU 的一条带，两种痒处都挠到。
- 无人格化画像、无遥测：推荐只来自你自己服务器的统计（最近播放）与真随机。
  隐私默认，一如既往。

## 验证

- 单测 + 中英双语真机旅程（46 步 × 两遍）全绿 —— 新增步骤断言 FOR YOU 三段头、
  条带直放、随机曲目列表与换一批。

## 升级说明

- 即装即用。曲库第一个列表页变为 FOR YOU；随机 tab 变为曲目列表（原为专辑）。
  其余不变。
