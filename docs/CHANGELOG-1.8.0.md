# PixelDrome 1.8.0 — The Media Cabinet Release

**English** | [简体中文](#中文)

> The cabinet plays only the shelves you pick.

## What's new

- **Media library folders** — a new LOCAL LIBRARY pane in settings lists every
  folder holding your device music with its track count, one pixel toggle per
  folder. Uncheck a folder and its tracks stay out of the LOCAL tab and mixed
  search; uncheck nothing and everything is in (the default). Same as always:
  MediaStore is the only source — no extra permissions, no file indexer, and
  likes / queue / resume keep playing from an unchecked folder.
- **Local lyrics** — local tracks now show synced lyrics from the file's own
  words: a `.lrc` sidecar next to the track (wins), or lyrics embedded in the
  file (ID3 USLT). Tap the cover in Now Playing, exactly like server tracks.
  Nothing is ever fetched — no lyric services, no scraping.
- **Louder consistency offline** — downloaded albums and playlists keep their
  ReplayGain loudness metadata, so loudness normalisation now works on offline
  copies too (it used to apply to streams only).

## Verification

- Unit tests + the bilingual device journey (48 steps × EN/简中) — the new
  steps assert the folder picker and its filter both ways, synced lyrics on a
  `local:` track, and normalisation playing straight from the offline manifest
  with every stream blocked.

## Upgrade notes

- Drop-in. Settings gains a LOCAL LIBRARY section (every folder included by
  default — tighten it if you like); local tracks without lyrics show NO
  LYRICS as before.

---

# 中文

> 点唱机只上你挑的货架。

## 新功能

- **媒体文件夹自选** —— 设置新增"本地媒体库"区：每个含音乐的文件夹带曲目数、
  一个像素开关。取消勾选的文件夹不进 LOCAL 页、不进混合搜索；不勾任何东西就是
  全收（默认）。任何文件夹都算数 —— 侧载音频（Download/ 等）也能进；系统音效
  文件夹（铃声/闹钟）永不入库。一如既往：MediaStore 是唯一数据源 —— 无新权限、
  无自建索引，且喜欢/队列/进度恢复对已排除文件夹照常播放。
- **本地歌词** —— 本地曲目显示文件自带的同步歌词：同名 `.lrc` 文件（优先），或
  文件内嵌的 ID3 USLT。Now Playing 点封面切换，与服务器曲目完全一致。永不联网
  —— 不抓词、不接第三方歌词服务。
- **离线也响度一致** —— 下载的专辑/播放列表保留 ReplayGain 响度元数据，离线
  副本同样生效（此前只作用于流播放）。

## 验证

- 单测 + 中英双语真机旅程（48 步 × 两遍）—— 新增步骤断言文件夹选择器双向过滤、
  本地曲目同步歌词、断流后直读离线清单的响度归一。

## 升级说明

- 即装即用。设置新增"本地媒体库"区（默认全收，可按需收紧）；无歌词的本地曲目
  照旧显示 NO LYRICS。
