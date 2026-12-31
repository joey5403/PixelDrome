# PixelDrome e2e 测试

[English](README.md) | **简体中文**

三层测试，从快到全：

| 层级 | 测什么 | 工具 | 速度 |
|---|---|---|---|
| 1. 单元 | token 认证、JSON 解析、URL 构造、布局计算 | JUnit（JVM） | 秒级 |
| 2. App e2e | 真机完整用户旅程 | `connectedDebugAndroidTest`（Compose UI Test）或 `scripts/e2e/tap.sh` | 分钟级 |
| 3. 全链路 | 真实 Navidrome + 真音频 + 通知 | 手动 / adb 脚本 vs demo 服务器 | 慢，发布前 |

## 静音策略（硬性要求）

测试通过**双重机制**保证零声音：
1. `@Before` 把媒体音量钉死为 0（`@After` 恢复原值）
2. 强制 `UiSounds.enabled = false`（结束后恢复）

UI 音效刻意走 **MEDIA 音量通道**，仅靠机制 1 即可静音；可视化是**文件分析**
（音频解码预计算条形图），没有任何步骤需要出声。

## 可视化测试

像素可视化显示的是**播放文件自身**的频谱，由 `TrackAnalyzer` 每首歌计算一次
（MediaExtractor/MediaCodec 解码 → FFT → 16 段 × 10fps 条形图，落盘缓存）。
这是经典 Winamp 式做法：零权限、静音也跳动、拖进度/循环天然同步。

（历史注：早先用 `android.media.audiofx.Visualizer` 抓音频会话，需要
`RECORD_AUDIO` 权限且音量为 0 时频谱全零；且 Media3 的
`AudioProcessingPipeline` 会跳过纯透传处理器 —— 因此改为文件分析方案。）

## Mock 必须贴合真实协议（v1.0.1 教训）

播放列表 bug：假服务器把曲目编码成 `"song"`，而真实 Subsonic 协议用 `"entry"` ——
测试对着我们自己的错误假设全绿，真实服务器却解析为空。**新增端点前先 curl
真实 demo 服务器**，把真实 JSON 形状抄进 fixture。

## uiautomator dump 会撒谎（M14 教训）

dump 失败时（报 "could not get idle state"）**把旧文件留在设备上**，pull 下来
就是幽灵节点树 —— 一次“迷你条标题卡死”的谜案其实只是读了旧 dump（不设防要
多付一小时排查）。`tap.sh` 现在删除两端文件后重试拉新；任何新的 dump 工具都
必须这么做。

## 附加工具

- `scripts/e2e/tap.sh [--last] <文本>` —— uiautomator 定位节点 + 长按式点击
  （本设备丢弃约半数瞬时合成触摸，务必用长按）
- `scripts/e2e/login-demo.sh <url> <user> <pass>` —— **焦点校验式** UI 登录：
  逐字段确认 `focused` 属性后才打字，根治“字打进别的输入框”问题
- `scripts/e2e/measure-frames.sh [grid|foryou|queue|nowplaying]` —— M14 帧耗时
  测量：adb 驱动脚本化旅程 + `dumpsys gfxinfo` 取数（合成器自己的账，不插桩、
  不表演）；输出帧数 / 卡顿% / 慢 UI 线程数 / p50-p99，数字进 roadmap 的 M14
  结论块（同 M12 的 `am start -W` 方法论）
- `scripts/e2e/measure-energy.sh [paused|background|nowplaying|wallpaper|downloading]` ——
  M17 能耗测量（帧工具的瓦特孪生）：每场景 30s 采样 CPU% + 电量漂移，同为真机
  实测；裁决入 roadmap 的 M17 结论。注意它固化混淆变量教训：钉住单曲循环
  （内容/编码比代码更晃数字）、保持屏幕常亮；部分 ROM 的每-uid batterystats
  聚合会全零
- CJK 截图存 MediaStore 用唯一文件名（`verify_cjk_<时间戳>.png`）—— 同名堆积会
  触发部分 OEM 的 `createUniqueFile` 怪癖
