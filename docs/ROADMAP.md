# PixelDrome — 产品功能规划与路线图

> **Music, One Pixel at a Time.**
> 一台装在口袋里的 16-bit 街机，碰巧能播放你自己的 Navidrome 音乐库。

本文档是唯一规划源（single source of truth）。开发节奏：**每个功能 = 代码 + 测试 + demo 服务器验证 + 像素设计规范检查**，完成才打勾。

---

## 1. 产品定位与边界

**定位**：Navidrome / Subsonic 自托管音乐库的 Android 客户端，像素复古美学是产品本身，不是皮肤。

**目标用户**：自建音乐库的玩家（Navidrome/Gonic 等），喜欢复古游戏美学，重视离线可控与隐私。

**三条产品原则**：
1. **像素规范不妥协** —— 新功能一律走 `docs/DESIGN.md`：8px 网格、硬边框、无渐变模糊、街机文案。
2. **先做完，再做多** —— 播放体验完整 > 功能数量；每个里程碑收敛出"日常可用"的闭环。
3. **隐私默认** —— 无遥测、无第三方 SDK；凭证本地加密存储。

**明确不做（Non-goals）**：
- ❌ 播客 / 网络电台（Subsonic 有 API 但不是目标场景，除非未来明确需要）
- ❌ 社交 / 账号注册（只连接用户自己的服务器）
- ❌ Chromecast / AirPlay、均衡器（后期可议）
- ❌ 非像素风格的"现代"主题

---

## 2. 功能全景图

状态：✅ 已完成 · 🔨 本期建设 · 📋 规划中 · ⛔ 不做

| 领域 | 功能 | 状态 | 里程碑 |
|---|---|---|---|
| **连接** | 服务器登录（token 认证 + ping 测试） | ✅ | M0 |
| | 凭证加密存储 / 登出 / 多服务器切换 | 📋 | M5 |
| **播放** | 专辑/曲目/搜索结果播放、后台服务、通知 | ✅ | M0 |
| | Now Playing 页（进度/计时/传输/可视化） | ✅ | M0 |
| | 迷你播放条 | ✅ | M0 |
| | 播放队列页（查看/排序/删除/清空） | 🔨 | M1 |
| | 随机 / 循环（单曲/列表/关） | 🔨 | M1 |
| | Scrobble 上报 + 播放次数 | 🔨 | M1 |
| | 睡眠定时器 | 📋 | M4 |
| | 播放进度恢复（会话内） | 🔨 | M1 |
| **曲库** | 专辑网格（6 种列表类型） | ✅ | M0 |
| | 专辑详情 + 曲目列表 | ✅ | M0 |
| | 艺术家页（索引 + 专辑列表） | 🔨 | M2 |
| | 流派 / 年份浏览 | 🔨 | M2 |
| | 文件夹浏览（getIndexes） | 📋 | M2* |
| | 收藏 star/unstar（曲/专辑/艺术家） | 🔨 | M1 |
| **搜索** | 实时搜索（防抖、三类分组） | ✅ | M0 |
| | 结果中直接播放 | ✅ | M0 |
| | 艺术家结果可点进艺术家页 | 📋 | M2 |
| **播放列表** | 列表 / 详情 / 播放 | 📋 | M3 |
| | 创建 / 重命名 / 删除 | 📋 | M3 |
| | 加入/移除曲目、拖拽排序 | 📋 | M3 |
| | "加入播放列表"入口（专辑/搜索/队列） | 📋 | M3 |
| **聆听体验** | 像素字体（Press Start 2P / VT323） | ✅ | M0 |
| | 多语言曲目信息（CJK 像素渲染，合并字体） | ✅ | 增补 |
| | 扫描线 / 精灵投影 / 像素控件 | ✅ | M0 |
| | 真实 FFT 像素可视化 | 📋 | M4 |
| | 封面 Bayer 抖动（像素化照片） | 📋 | M4 |
| | 歌词（getLyricsBySongId / getLyrics） | 📋 | M4 |
| | 8-bit UI 音效 + CRT 开机动画 | 📋 | M4 |
| **设置** | 设置页（服务器信息/音质/开关） | 📋 | M5 |
| | 码率/转码（maxBitRate、format） | 📋 | M5 |
| | 扫描线/音效开关 | 📋 | M5 |
| **离线** | 专辑/播放列表下载与缓存 | 📋 | M6 |
| | 离线标记与过滤 | 📋 | M6 |
| **平台** | 桌面小组件 | 📋 | M7 |
| | Android Auto | 📋 | M7 |
| | 平板自适应布局 | 📋 | M7 |
| | 多语言（EN / 简中） | 📋 | M7 |
| **质量** | JVM 单元测试（token 协议等） | ✅ | M0 |
| | 真机 e2e（假 Navidrome + 真 WAV） | ✅ | M0 |
| | adb 手测工具链（scripts/e2e） | ✅ | M0 |
| | CI（GitHub Actions） | 📋 | 质量轨道 |

---

## 3. 里程碑路线图

> 规模估算：**S** = 半天内 · **M** = 1–2 天 · **L** = 3–5 天（含测试与真机验证）

### ✅ M0 — 地基（已完成）
登录 → 音乐库 → 专辑 → 播放 → 搜索 → Now Playing 全链路；像素设计系统 + 真像素字体；
Media3 后台播放；三层测试体系（单元 / 真机 e2e / demo 服务器手测）。

### 🔨 M1 — 播放体验完整化（"日常主力机"标准）
**目标**：任何音乐 App 的播放部分必须无短板。这是 v0.1 的门槛。

| 功能 | 依赖 API | 规模 | 验收标准 |
|---|---|---|---|
| 播放队列页（UP NEXT） | 本地 MediaController | M | 查看/拖拽排序/移除/清空；像素行样式；从 Now Playing 进入 |
| 随机 / 循环 | MediaController | ✅ | 已完成：SHUF/RPT 像素开关 + RPT1 单曲循环，e2e 验证 |
| Scrobble 上报 | `scrobble` | ✅ | 已完成：曲目开始即上报（播放层挂钩），e2e 验证请求送达 |
| 收藏（曲/专辑） | `star` / `unstar` | M | 曲目行/专辑页心形图标；STARRED 视图即时刷新 |
| 播放进度恢复 | 本地 | S | 杀进程重进 → 会话重建到上次曲目与位置 |

### 🔨 M2 — 曲库补全（发现你的音乐）
**目标**：浏览维度与 Navidrome Web 对齐的 80%。

| 功能 | 依赖 API | 规模 | 验收标准 |
|---|---|---|---|
| 艺术家索引 + 艺术家页 | `getArtists` / `getArtist` | M | 字母索引条像素样式；艺术家页含专辑网格；搜索结果 ARTISTS 可点 |
| 流派浏览 | `getGenres` + `byGenre` | S | 流派像素 chips → 专辑网格 |
| 年份浏览 | `byYear` | S | 年代滑条/列表 → 专辑网格 |
| 文件夹浏览* | `getIndexes` `getMusicFolders` | M | *可选项：power user 需要再做 |

### 📋 M3 — 播放列表
**目标**：把"我的编排"带进街机。

| 功能 | 依赖 API | 规模 | 验收标准 |
|---|---|---|---|
| 播放列表页 + 详情 | `getPlaylists` / `getPlaylist` | M | 像素列表 + 曲目管理；PLAY ALL/单曲播放 |
| 创建/重命名/删除 | `createPlaylist` / `updatePlaylist` / `deletePlaylist` | M | 像素对话框；删除需二次确认（GAME OVER 风格） |
| 增删曲目 + 排序 | `updatePlaylist(songIds)` | M | 详情页编辑模式；从专辑/搜索/队列"加入播放列表"弹层 |

### 📋 M4 — 深度聆听（像素灵魂）
**目标**：那些让人"哇"的时刻，全部属于像素美学。

| 功能 | 依赖 API / 技术 | 规模 | 验收标准 |
|---|---|---|---|
| 真实 FFT 可视化 | ExoPlayer AudioProcessor | M | 16 级离散跳变（保留卡顿感）；替换现伪随机 |
| 封面 Bayer 4×4 抖动 | 图像处理（Coil transformation） | M | 照片类封面像素化；纯色/像素封面不受损 |
| 歌词 | `getLyricsBySongId`（OpenSubsonic）/ `getLyrics` | M | Now Playing 下滑查看；等宽排版；无歌词显示像素占位 |
| 8-bit UI 音效 | SoundPool + OGG 素材 | S | 切页/收藏/报错音效；设置可关；默认开 |
| CRT 开机动画 | Compose 动画 | S | 白线展开 ~400ms；设置可关 |
| 睡眠定时器 | 本地 | S | 15/30/60 分钟；到点渐弱暂停；像素沙漏图标 |

### 📋 M5 — 设置与账号（可控感）
| 功能 | 依赖 API | 规模 | 验收标准 |
|---|---|---|---|
| 设置页 | — | M | 服务器信息（版本/ping 延迟）、播放、外观、关于 |
| 码率/转码 | `stream?maxBitRate&format` | S | 低/中/高/无损档位；影响实际请求参数 |
| 凭证加密存储 + 登出 | Keystore / EncryptedSharedPreferences | M | 替换现 DataStore 明文；登出回登录页 |
| 多服务器配置 | — | M | 保存多套服务器一键切换 |

### 📋 M6 — 离线
| 功能 | 依赖技术 | 规模 | 验收标准 |
|---|---|---|---|
| 专辑/播放列表下载 | `download` + 本地索引 | L | 飞行模式可完整播放已下载内容 |
| 离线标记与过滤 | 本地 | M | 下载像素图标；"仅显示离线"开关 |

### 📋 M7 — 平台扩展
| 功能 | 规模 | 验收标准 |
|---|---|---|
| 桌面小组件（正在播放） | M | 像素风 widget，传输按钮可用 |
| Android Auto | M | 声控浏览/播放（Media3 car 库） |
| 平板自适应布局 | M | 专辑网格自适应列数；双栏详情 |
| 多语言 EN/简中 | S | UI 文案资源化；曲目信息多语言已支持（合并字体见 M4） |

---

## 4. 质量轨道（与功能并行，贯穿始终）

**测试策略**（已建成三层，按此执行）：
1. **单元测试**（JVM，秒级）：token 协议、JSON 解析、URL 构造 —— 每个新 API 模型必须带
2. **真机 e2e**（`connectedDebugAndroidTest`，分钟级）：假 Navidrome（MockWebServer，
   真 token 校验 + 真 WAV 流）跑完整用户旅程 —— 每个里程碑扩一段旅程
3. **demo 服务器手测**（`scripts/e2e/tap.sh` + 截图）：发布前对 `demo.navidrome.org` 全流程过一遍

**功能完成定义（DoD）**：
- [ ] 代码 + 像素设计规范检查（对照 `docs/DESIGN.md`）
- [ ] 对应层测试补全且全绿（`./gradlew test connectedDebugAndroidTest`）
- [ ] demo 服务器真机验证 + 截图
- [ ] README/ROADMAP 状态更新、提交信息写明动机

**CI（待建）**：GitHub Actions —— push 时跑 `test` + `lint` + `assembleDebug`；
connected 测试保持本地真机（不强求设备农场）。

---

## 5. 架构演进与技术债（随里程碑消化）

| 事项 | 触发时机 | 说明 |
|---|---|---|
| Scrobble 挂到播放服务 | M1 | 在 PlaybackService/Player.Listener 上报，而非 UI 层 |
| 凭证加密存储 | M5 | 替换 DataStore 明文密码（当前已标注 TODO） |
| 真 FFT 可视化 | M4 | ExoPlayer `AudioProcessor` → StateFlow，供 Compose 消费 |
| 封面管线 | M4 | Coil `Transformation` 挂 Bayer 抖动，注意缓存 key |
| 多语言资源化 | M7 | 文案已集中在 Compose 字符串，抽 strings.xml 即可；CJK 字形已由
合并像素字体 `pixel_body.ttf` 覆盖（VT323+Fusion Pixel，见 DESIGN.md） |
| DI 现状 | 暂缓 | 手写 AppContainer 足够；M5 后若配置复杂再考虑 Hilt |

**已知外部风险**：
- demo 服务器 `search3` 延迟 ~14s（曲库大）——超时与 loading 态已处理，不影响产品决策
- Subsonic 生态碎片化：以 **Navidrome + OpenSubsonic** 为第一优先，兼容传统 Subsonic
  （JSON 宽松解析已做）；OpenSubsonic 扩展字段按需渐进采用
- 合成触摸测试的设备怪癖（已在 `scripts/e2e/README.md` 记录）

---

## 6. 版本计划

| 版本 | 内容 | 定义 |
|---|---|---|
| **v0.1 α** | M1 + M2 | "日常主力机"：播放无短板 + 曲库浏览完整 |
| **v0.2** | M3 + M5 | 播放列表 + 设置/多服务器 —— 可长期自用 |
| **v0.3** | M4 | 深度聆听体验 —— 可展示的"像素灵魂"版本 |
| **v0.5 β** | M6 + CI + 性能（baseline profile） | 离线可用，进入公测 |
| **v1.0** | M7（widget/Auto/平板/多语言）+ 全量打磨 | 正式发布 |

**v1.0 门槛**：五条全流程（登录/浏览/搜索/播放列表/离线）在 demo 服务器真机全绿；
无 P0/P1 缺陷；像素设计规范全量走查通过。
