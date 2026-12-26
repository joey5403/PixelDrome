# PixelDrome 1.4.0 — The Fidelity Release

**English** | [简体中文](#中文)

> Albums the way they were mastered: no dead air between tracks, no volume
> jumps across them, and titles that finally respect the pixel grid.

## What's new

- **Gapless playback** — albums run together with no silence spliced between
  tracks. Live sets and DJ mixes keep their segues.
- **ReplayGain loudness normalisation** — OpenSubsonic `replayGain` metadata
  (track/album gain + peak) keeps a playlist at one honest volume instead of
  riding the fader per album. Settings gains an `RG` toggle cycling
  OFF → TRACK → ALBUM (default OFF; peak-aware so hot masters don't clip).
- **CJK pixel display fonts** — headers and the home-screen widget now render
  中文/日本語/한글 with the merged pixel display font (`pixel_display`), so CJK
  titles stop falling back to smooth system sans and breaking the aesthetic.

## Also in this release

- **Lyrics panel polish** — the scrolling lyrics share the cover's frame (full
  content width × 280dp): toggling cover ↔ lyrics no longer reflows the Now
  Playing screen. The "expand on toggle" shape was a misreading of the layout —
  the frame was already full width — and only bought a layout jump. Locked by a
  geometry regression assertion in the device journey.

## Verification

- `./gradlew :app:testDebugUnitTest connectedDebugAndroidTest` green: unit
  tests + the bilingual device journey (39 steps × EN/简中) on a real device,
  including the new no-reflow assertion on the cover/lyrics toggle.
- Release smoke on the signed release APK (R8 shrunk): boot → login → play.

## Upgrade notes

- No migration needed. ReplayGain is opt-in — flip `RG` in Settings if you
  want it. Everything else is drop-in.

---

# 中文

> 专辑回到母带的样子：曲间不留空白、音量不再跳变，标题终于配得上像素格。

## 新功能

- **无缝播放（gapless）** —— 曲目之间不再拼接静音，现场专辑、DJ mix 的衔接完整保留。
- **ReplayGain 响度归一** —— 读取 OpenSubsonic 的 `replayGain` 元数据（track/album
  增益 + 峰值），播放列表保持同一个诚实音量，不用每张专辑手动拧音量。设置页新增
  `RG` 开关，循环 OFF → TRACK → ALBUM（默认 OFF；带峰值保护，热母带不削波）。
- **CJK 标题像素字体** —— 标题与桌面小组件的 中文/日本語/한글 改用合并像素显示字库
  （`pixel_display`）渲染，不再回落到系统平滑字体破坏像素美学。

## 附带

- **歌词面板抛光** —— 滚动歌词与封面共框（全宽 × 280dp）：点封面切换歌词不再让
  Now Playing 整页跳版。"切换时展开"其实是对布局的误读（框本来就全宽），只买来了
  跳动。e2e 已加几何回归断言锁死。

## 验证

- `./gradlew :app:testDebugUnitTest connectedDebugAndroidTest` 全绿：单测 +
  中英双语真机旅程（39 步 × 两遍），含封面/歌词切换不跳版的新断言。
- 签名 release APK（R8 压缩）真机冒烟：启动 → 登录 → 播放。

## 升级说明

- 无需迁移。ReplayGain 默认关闭，想要就去设置里拨 `RG`。其余都是即装即用。
