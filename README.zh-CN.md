# PixelDrome

> **Music, One Pixel at a Time.**

[English](README.md) | **简体中文**

[![Release](https://img.shields.io/github/v/release/joey5403/PixelDrome?color=ffcb6b)](https://github.com/joey5403/PixelDrome/releases)
[![License: MIT](https://img.shields.io/badge/code%20license-MIT-blue.svg)](LICENSE)
[![Fonts: SIL OFL](https://img.shields.io/badge/fonts-SIL%20OFL%201.1-green.svg)](docs/fonts/README.zh-CN.md)

PixelDrome 是一个 Android 平台的 **Navidrome / Subsonic 客户端** —— 一台 16-bit
复古像素风音乐播放器，把你的自建音乐服务器变成口袋里的街机柜。

| | |
|---|---|
| **应用名** | PixelDrome |
| **包名** | `com.pixeldrome.player` |
| **标语** | Music, One Pixel at a Time. |
| **视觉基因** | 16-bit · 复古 · 像素 · 暗色 UI |
| **后端** | Navidrome（Subsonic API `v1.16.1`，JSON） |

## 功能

- 🔌 **服务器** —— 多服务器档案一键切换；加盐 MD5 token 认证；凭证经
  Android Keystore 加密存储
- 📚 **曲库** —— 专辑网格（最近/最新/A–Z/热门/随机/收藏）、艺术家、流派、年份、
  文件夹（服务器树下钻）
- 🔎 **实时搜索** —— 防抖 `search3`，结果按 艺术家/专辑/曲目 分组，可直接播放
- ▶ **播放** —— 后台播放（Media3）、队列页（播下一首 / 加入队列，曲目行三点菜单）、
  随机/循环、收藏、scrobble、睡眠定时器、歌词；滑动迷你条切歌
- 📴 **离线** —— 专辑/播放列表一键下载；断网也能播（e2e 断流验证）
- 💽 **本地音乐** —— 手机里的音乐进街机（LOCAL 页，搜索双源合并带 LOCAL 徽标）；
  媒体文件夹由用户自选
- 🎨 **16-bit 像素美学** —— 含 CJK 的合并像素字库、真实频谱可视化（文件分析）、
  Bayer 抖动封面、CRT 开机、8-bit 音效、扫描线，以及频谱动态壁纸
  （16 段像素频谱上桌面）
- 🌍 **多语言** —— English / 简体中文，设置内切换
- 📱 **桌面小组件** + 平板自适应布局

## 安装

从 [Releases](https://github.com/joey5403/PixelDrome/releases) 下载
`app-release.apk` 侧载安装。

## 构建

要求：JDK 17+、Android SDK（compileSdk 35）、Gradle 8.10+。

```bash
cd android
gradle wrapper --gradle-version 8.10.2   # 首次：生成 wrapper
./gradlew assembleDebug
```

说明：
- 开启了 `usesCleartextTraffic`，局域网 `http://` 的 Navidrome 可直连 ——
  尽量使用 `https://`
- 发布签名配置在 `android/keystore.properties`（不入库），见
  [`docs/RELEASING.zh-CN.md`](docs/RELEASING.zh-CN.md)

## 测试

```bash
./gradlew :app:testDebugUnitTest          # JVM 单元测试
./gradlew connectedDebugAndroidTest       # 真机 e2e（51 步旅程）
```

e2e 套件跑在进程内的假 Navidrome 上（真实 token 校验、真实 WAV 流），
**全程静音保证** —— 见 [`scripts/e2e/README.zh-CN.md`](scripts/e2e/README.zh-CN.md)。

## 文档

| 文档 | 内容 |
|---|---|
| [`docs/DESIGN.zh-CN.md`](docs/DESIGN.zh-CN.md) | 像素设计系统（色板/字体/组件） |
| [`docs/ROADMAP.zh-CN.md`](docs/ROADMAP.zh-CN.md) | 产品规划与路线图 |
| [`docs/RELEASING.zh-CN.md`](docs/RELEASING.zh-CN.md) | 版本号规则与发布流程 |
| [`docs/fonts/README.zh-CN.md`](docs/fonts/README.zh-CN.md) | 内置字体与协议 |

## 开源协议

- **源代码**：[MIT](LICENSE) © 2026 joey5403
- **内置字体**（Press Start 2P、VT323、Fusion Pixel）：
  [SIL OFL 1.1](docs/fonts/OFL-1.1.txt) —— 署名见
  [docs/fonts/README.zh-CN.md](docs/fonts/README.zh-CN.md)

---

*「投币。开唱。」*
