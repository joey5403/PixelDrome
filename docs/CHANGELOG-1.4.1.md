# PixelDrome 1.4.1 — Notification Permission Fix

**English** | [简体中文](#中文)

> The media notification was declared but never earned.

## What's fixed

- **`POST_NOTIFICATIONS` was never requested at runtime.** The manifest
  declared it and nothing ever asked for it — harmless on Android 11 (the
  gate exists only on 13+), but on newer devices the Media3 media-session
  notification would silently never show: no lockscreen controls, no
  notification skip/pause, and the v1.1 "like from media notification" entry
  unreachable.
- The prompt now fires **exactly once, lazily** — when the first track enters
  the player. A persisted "prompt shown" flag means PixelDrome never asks
  twice. Denial is a first-class outcome: playback, the home-screen widget
  and the in-app controls all keep working (privacy default).

## Verification

- Unit tests + the bilingual device journey (39 steps × EN/简中) green. The
  new code path is gated to Android 13+; on the Android 11 test device it is
  a no-op — which is exactly why the bug stayed hidden until the install-time
  permission review surfaced it.

## Upgrade notes

- Drop-in. If you are on Android 13+ and want the media notification, grant
  the prompt at first playback (or later in system settings).

---

# 中文

> 媒体通知的权限一直"声明了，但从没人去要"。

## 修复内容

- **`POST_NOTIFICATIONS` 从未在运行时申请。** 清单里声明了、代码里没人申请——
  Android 11 上无此门槛所以无感，但 13+ 新设备上 Media3 的媒体通知会**静默消失**：
  锁屏控制、通知栏切歌/暂停没了，v1.1 的"从媒体通知红心"入口也点不到。
- 现在**只问一次、且问得懒**：首支曲目进播放器时才弹申请，"已询问"标记持久化，
  永不二次打扰。拒绝是合法结果：播放、桌面小组件、应用内控制全部照常（隐私默认）。

## 验证

- 单测 + 中英双语真机旅程（39 步 × 两遍）全绿。新代码被 API 33+ 门控，在 Android 11
  测试机上是 no-op——这正是该 bug 一直隐身、直到安装时权限审查才现形的原因。

## 升级说明

- 即装即用。Android 13+ 用户想要媒体通知，首次播放时点允许即可（之后也可去系统设置开）。
