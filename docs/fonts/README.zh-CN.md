# 内置字体与协议

[English](README.md) | **简体中文**

PixelDrome 在 `android/app/src/main/res/font/` 中内置了三款像素字体，
均以 **SIL Open Font License 1.1** 授权（协议文本见本目录 `OFL-1.1.txt`）。
OFL 允许将字体嵌入/随应用分发，条件是协议文本随字体一同提供；字体本身不得单独倒卖。

| 字体 | 文件 | 版权 | 上游 |
|---|---|---|---|
| Press Start 2P | 合并进 `pixel_display.ttf` | © 2012 The Press Start 2P Project Authors (cody@zone38.net) | [google/fonts · ofl/pressstart2p](https://github.com/google/fonts/tree/main/ofl/pressstart2p) |
| VT323 | 合并进 `pixel_body.ttf` | © 2011 The VT323 Project Authors (peter.hull@oikoi.com) | [google/fonts · ofl/vt323](https://github.com/google/fonts/tree/main/ofl/vt323) |
| Fusion Pixel Font 12px（zh_hans） | 合并进 `pixel_display.ttf` + `pixel_body.ttf` | © TakWolf 等 —— 缝合 Ark Pixel Font、Cubic 11、Galmuri（均为 OFL） | [TakWolf/fusion-pixel-font](https://github.com/TakWolf/fusion-pixel-font) |

## `pixel_display.ttf` / `pixel_body.ttf` 是合并字体

两款内置字体都是 fontTools 合并产物（显示：Press Start 2P + Fusion Pixel；
正文：VT323 + Fusion Pixel）——
可复现流水线见 `scripts/build-fonts.sh`。两款 OFL 字体的合并衍生作品
**同样以 SIL OFL 1.1 分发**，上方全部上游版权声明保持完整。

## 应用代码

应用源代码采用 **MIT** 协议 —— 见仓库根目录 [`/LICENSE`](../LICENSE)。
