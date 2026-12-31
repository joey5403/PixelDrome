# PixelDrome — 视觉识别系统

[English](DESIGN.md) | **简体中文**

**标语：** Music, One Pixel at a Time.
**关键词：** 16-bit · 复古 · 像素 · 暗色 UI
**后端：** Navidrome (Subsonic API) —— 服务器登录、专辑曲库、流媒体播放。

---

整个产品看起来像一台在暗房里运行 CRT 的 16-bit 游戏机。
规则刻意严格：**约束本身就是美学**。

## 1. 色板

暗色优先。所有颜色都是平涂 —— **无渐变、无模糊阴影、无半透明**
（CRT 扫描线叠加除外，≤ 3% 透明度）。

### 核心（暗色 UI）

| Token | Hex | 用途 |
|---|---|---|
| `PixelBg` | `#0D0E14` | 应用背景（近黑墨色） |
| `PixelSurface` | `#171923` | 卡片、列表行 |
| `PixelSurfaceAlt` | `#222636` | 按压态、分隔线、凹槽 |
| `PixelOutline` | `#34384B` | 2px 硬边框 |
| `PixelText` | `#F5F3FC` | 主文本 |
| `PixelTextDim` | `#B1B4CA` | 次级文本、元数据 |

### 强调色（街机）

| Token | Hex | 用途 |
|---|---|---|
| `PixelAmber` | `#FFB454` | 主强调 —— 进度、当前 tab、"投币"光晕 |
| `PixelCyan` | `#5CE1E6` | 次强调 —— 链接、频谱峰值、选中态 |
| `PixelMagenta` | `#FF81A0` | 警告、破坏性操作 |
| `PixelRed` | `#FF6074` | **喜欢 ♥** —— "love" 状态专用 |
| `PixelLime` | `#B4F461` | 成功、正在播放指示 |
| `PixelAmberDark` | `#804918` | 琥珀阴影块（精灵式偏移投影） |

规则：每个屏幕区域只用一种强调色。琥珀为默认；青/品红/绿是**状态色**，不做装饰。

设置提供琥珀街机、深海电台、莓果夜游、掌机绿和日光纸白。琥珀街机默认启用，Android 12 及以上也可使用系统取色。切换主题时，系统栏图标跟随背景明暗。完整色值见[主题设计稿](visual-1.15/index.html)。


## 2. 字体

像素字体，所有字号对齐 8px 网格。

| 角色 | 字体 | 字号 / 行高 | 说明 |
|---|---|---|---|
| 标题 | Press Start 2P | 16 / 24 | 全大写，字距 0 |
| 分节标题及控件 | pixel_body | 14 / 20 | 全大写，琥珀色 |
| 正文 | pixel_body（VT323 + Fusion Pixel 合并） | 24 / 30 | 曲名、描述 |
| 元信息 | pixel_body | 18 / 24 | 艺术家 · 专辑 · 时长，次级色 |
| 数字/计时器 | Press Start 2P | 24 / 32 | 正在播放计时 |

字体文件位于 `android/app/src/main/res/font/`，可用 `scripts/build-fonts.sh` 重建：

- `pixel_display.ttf` —— Press Start 2P（SIL OFL）
- `pixel_body.ttf` —— **合并字体**：VT323（拉丁）+ Fusion Pixel 12px zh_hans（CJK）。
  之所以合并而非用 Compose `FontFamily` 回退链：Compose 把多个 `Font()` 当作同族
  字重变体而非字形回退 —— CJK 会漏到系统黑体、破坏像素感。单一合并字形后，
  拉丁保持终端感、中日文渲染 12px 像素字。其他语种变体（ja/ko/zh_hant）可用同样
  方式合入。

Press Start 2P 字形很宽 —— 标题字号要小，否则换行。正文字号落在 12px 像素网格上
（24sp = 2×，18sp = 1.5×）。

## 3. 布局与形状

- **网格单位 8px**。内边距 8 / 16 / 24 / 32。绝不使用 12、18、30…
- **边框 2px 实线** `PixelOutline`。圆角 **0** —— 一切都是矩形。
- **精灵阴影**：关键元素（按钮、正在播放卡片）背后放一块实心
  `PixelAmberDark`（或 `PixelSurfaceAlt`）偏移 4px/4px。无模糊。
- **扫描线叠加**：2px 横线、`#000` 3% 透明度，覆盖应用内容（系统栏除外）。
- **图标**：24×24 网格自绘像素精灵 —— 播放/暂停/切歌/随机/循环/心形/列表/均衡器/三点菜单/下钻 ▸▾。
  用块状矢量路径，绝不用 Material 圆角图标。

## 4. 组件

### PixelButton（像素按钮）
`PixelAmber` 填充、2px `PixelOutline` 边框、偏移 4px 的 `PixelAmberDark` 影子块。
标签：pixel_body 14sp，深墨色（`#211405`）压在琥珀上。按下时位移 4px/4px 并
吞掉影子（街机按键手感）。

### TrackRow（曲目行）
高 64px。左：48×48 像素封面凹槽 + 2px 边框。中：曲名（`PixelText`）/
艺术家·专辑（`PixelTextDim`）。右：时长 + 心形 + 三点菜单（队列动作：播下一首 / 加入队列）。播放中：`PixelSurfaceAlt` 底 +
`PixelLime` ▶ + 4px 琥珀左边缘。

### PixelProgress（像素进度条）
16px 高凹槽（`PixelSurfaceAlt`），内部以 8px 段填充 `PixelAmber` 块，2px 外框。
播放头是 4px `PixelCyan` 竖条 —— 在段之间**硬跳**，绝不平滑滑动。

### LikeButton / PixelHeart（红心）
8×6 手绘像素心形精灵（绝不用字体字形）。空心 = 未喜欢（`PixelTextDim`），
实心 = 喜欢（`PixelRed`）。点按即时切换（乐观更新）。专辑收藏保持 `*` 星标不变。

### NowPlayingCard（正在播放卡）
最高 296dp 的正方形封面（照片类封面做 Bayer 4×4 有序抖动 —— 标志性效果）。
下方：曲名/艺术家、计时器、传输按钮行、像素可视化。
**点击封面**即可把封面区切换为滚动歌词（同步行随播放头高亮滚动），再点切回封面。

### PixelVisualizer（像素可视化）
频谱条由 4×4 px 方块堆叠，`PixelCyan` 主体 + `PixelAmber` 峰顶块。
频谱来自**播放文件本身**（逐曲预计算，经典播放器行为）：与音量无关、零权限。
电平量化为离散档（最多 16 档）—— 卡顿感是故意的。

### 底部导航和播放器
底栏提供推荐、曲库、搜索和我的。播放时，迷你条在底栏上方显示进度，可直达队列。播放页可点封面或歌词按钮切词，横屏可用宽度达到 600dp 时采用双栏，大字号时收紧间距。


## 5. 动效与声音

- **帧预算**：动画以 12–15fps 步进（75–100ms 一跳），精灵动画质感。
  缓动用线性或 steps()，绝不用 `FastOutSlowIn`。
- **转场**：硬切或 2 帧闪烁；CRT"开机"是唯一较长的动画（白线纵向展开，约 400ms）。
- **UI 音效**：8-bit 合成芯片音（blip 播放 / coin 收藏 / error 报错 / click 切页），
  经 SoundPool 播放，**走 MEDIA 音量通道**（测试静音策略可覆盖）；设置可关。
  素材由脚本合成，见 `res/raw/sfx_*.wav`。

## 6. 文案语气

街机柜式简短。标题与空态全大写（英文）/中文对应街机腔：

- 空曲库：`NO TRACKS FOUND — INSERT MUSIC`
- 加载：`LOADING ROM...`
- 播放中：`▶ NOW PLAYING`
- 错误：`GAME OVER` / `PRESS START TO RETRY`
- 中文示例：`队列为空 —— 去放点音乐`、`游戏结束 —— …`

绝不使用 emoji。字形要么是像素精灵，要么是 ASCII 风字符（▶ ✕ ◀ ● ↓）。
多语言文案见 `res/values/strings.xml` / `values-zh-rCN/`，街机语气两边都要保住。
