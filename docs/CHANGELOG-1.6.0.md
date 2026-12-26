# PixelDrome 1.6.0 — The Homecoming Release

**English** | [简体中文](#中文)

> The phone's own music joins the arcade — one mixed library, one pixel at a
> time.

## What's new

- **Local music playback (mixed library)** — device tracks (MediaStore) appear
  on their own `LOCAL` tab beside OFFLINE: browse by tracks / albums /
  artists, PLAY ALL, and play with zero network involved (`content://`
  straight into Media3). Local tracks map into the same `Child` model as the
  server (`local:` ids), so queue, widget, media notification and session
  restore all just work — and the server album grid stays clean, no duplicate
  confusion.
- **Mixed search** — one query, both worlds: server results and device tracks
  merge in Search, with a `LOCAL` badge on the device rows.
- **Local likes** — heart a device track and it stays liked forever: local
  likes are persisted on-device (they never star anything on your server) and
  mix into the LIKED screen alongside server likes.
- **Permission, honestly** — LOCAL asks for media access (`READ_MEDIA_AUDIO`)
  only when you enter it, only once ever; denying shows a friendly in-page
  retry instead of a crash (privacy default).

## Fixed

- **Crash on Android 13+ with a forced language** (shipped since v1.4.1):
  switching LANG away from AUTO replaced `LocalContext` with a context that
  lost the Activity chain, so the notification-permission prompt (and anything
  else using activity result launchers) crashed on composition. Found while
  building LOCAL; the language wrapper now keeps the Activity reachable.

## Verification

- Unit tests + the bilingual device journey (44 steps × EN/简中) green —
  step 24–24e cover the permission gate (both states), local playback, mixed
  likes and mixed search, using a MediaStore-injected test track.

## Upgrade notes

- New install-time permission: `READ_MEDIA_AUDIO` (Android 13+) /
  `READ_EXTERNAL_STORAGE` (below) — needed to read your device music. Your
  OEM installer may call it a "sensitive permission"; it is only read access
  to media, asked lazily and revocable any time.
- If you use LANG=EN/中文 on Android 13+, you may have been living with a
  startup crash when a track first loaded — this release ends that.

---

# 中文

> 手机里的音乐也回到街机 —— 一个混合曲库，一次一个像素。

## 新功能

- **本地音乐播放（混合曲库）** —— 设备曲目（MediaStore）在 `LOCAL` 独立页与 OFFLINE
  并列：曲目/专辑/艺术家三视图浏览、全部播放、零网络播放（`content://` 直入 Media3）。
  本地曲目映射进与服务器相同的 `Child` 模型（`local:` id）——队列、小组件、媒体通知、
  会话恢复全部直接复用；服务器专辑网格保持干净，不混同曲。
- **混合搜索** —— 一词两源：服务器结果与设备曲目在搜索页合并，本地行带 `LOCAL` 徽标。
- **本地喜欢** —— 给设备曲目红心，永远红着：本地喜欢持久化在设备上（**绝不向服务器
  star**），与服务器喜欢混合显示在 LIKED 页。
- **诚实的权限** —— LOCAL 页只在你进入时问一次媒体权限（`READ_MEDIA_AUDIO`），拒绝
  则展示友好的页内重试入口而非崩溃（隐私默认）。

## 修复

- **Android 13+ 强制语言用户启动崩溃**（v1.4.1 起存在）：LANG 切离 AUTO 后
  `LocalContext` 被替换成丢失 Activity 链的 context，通知权限申请（及一切使用
  activity result launcher 的代码）在组合时必崩。构建 LOCAL 时暴露；语言包装器现
  保持 Activity 可达。

## 验证

- 单测 + 中英双语真机旅程（44 步 × 两遍）全绿 —— 步骤 24–24e 覆盖权限门双态、
  本地播放、混合喜欢、混合搜索（MediaStore 注入测试曲目）。

## 升级说明

- 新增安装期权限：`READ_MEDIA_AUDIO`（Android 13+）/ `READ_EXTERNAL_STORAGE`
  （以下）——读取设备音乐所需。国产安装器可能标"敏感权限"；它只是媒体读取权，
  懒申请、随时可撤销。
- 若你在 Android 13+ 上用 LANG=EN/中文，此前可能在首支曲目加载时遭遇启动崩溃——
  本版终结该问题。
