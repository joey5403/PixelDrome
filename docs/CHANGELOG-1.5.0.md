# PixelDrome 1.5.0 — The Honest Heart Release

**English** | [简体中文](#中文)

> A heart that tells the truth, and a mark that says "this one is safe on disk."

## What's new

- **Cache-complete mark** — a `▣` chip next to the heart in Now Playing lights
  up the moment the playing track is fully stored in the playback cache
  (download-while-play). No more guessing whether a replay will hit the
  network: filled block = fully local.
- **Fixed: hearts told lies.** The like badge (Now Playing, home-screen
  widget, media notification) read only local taps — a track starred on your
  server but never re-tapped in the app rendered empty. Server `starred`
  truth now rides the queue metadata to every surface; local taps still win
  instantly (optimistic), as they should.

## Also in this release

- The e2e fixture now carries real `starred` JSON — the v1.0.1 lesson
  ("fixtures must mirror real server JSON") had been re-violated, which is
  exactly why the wrong heart stayed green. The like round-trip moved to a
  second track so the first one stays a pure server-liked regression case.

## Verification

- Unit tests + the bilingual device journey (39 steps × EN/简中) green,
  including the new assertions: a server-liked track renders a filled heart
  in Now Playing with zero local toggles, and the cache mark shows once the
  track finishes caching.

## Upgrade notes

- Drop-in. Hearts may suddenly show filled for tracks you starred on the
  server long ago — that's the fix, not a sync bug.

---

# 中文

> 红心开始说真话，方块告诉你"这首已经稳稳在本地"。

## 新功能

- **缓存完成标识** —— Now Playing 红心旁的 `▣` 小徽标：曲目完整落入播放缓存
  （边播边下载）的那一刻点亮。重播会不会走网络不再靠猜——实心方块 = 全本地。
- **修复：红心会撒谎。** 喜欢徽标（Now Playing、桌面小组件、媒体通知）只读本地
  操作——服务器上早红心过的曲目在 App 里显示空心。服务器 `starred` 真值现在随
  队列元数据流到每个界面；本地点击依旧即时生效（乐观更新）。

## 附带

- e2e fixture 补上了真实 `starred` 字段——v1.0.1 教训（"fixture 必须对齐真实
  服务器 JSON"）被再次违反，错误的红心因此一直全绿。喜欢往返测试移到另一首曲目，
  让第一首保持"纯服务器红心"的真回归语义。

## 验证

- 单测 + 中英双语真机旅程（39 步 × 两遍）全绿，含两条新断言：零本地操作的服务端
  红心曲目在 Now Playing 必须渲染实心红心；曲目缓存完成后缓存标识必须点亮。

## 升级说明

- 即装即用。升级后你可能会发现一些老曲目突然变成实心红心——那是修复生效，不是同步错误。
