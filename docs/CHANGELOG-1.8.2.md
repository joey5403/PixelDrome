# PixelDrome 1.8.2 — Quality Badge Fix

**English** | [简体中文](#中文)

> The badge bragged about the file, not the song coming out of the speakers.

## What's fixed

- **Now Playing shows what is actually playing.** The quality badge used to
  print the catalog metadata — the *file's* codec and bitrate — so a DSF
  streamed as FLAC kept saying `DSF · 5645K`, and capped quality showed the
  source rate instead of the transcoded one. The badge now reports the stream
  the decoder receives: codec from the response, rate from the stream itself
  (Content-Length ÷ duration when the container doesn't say).
- Files whose stream can't be named (local tracks) keep their label — for
  them the file *is* the stream.

## Verification

- Unit tests + the bilingual device journey (48 steps × EN/简中) green. The
  journey now pins the truth semantics: the catalog says 1411K for the test
  stream and the badge shows the stream's real 128K.

## Upgrade notes

- Drop-in. Expect some badges to change numbers — they were lying before.

---

# 中文

> 徽标吹的是文件，音箱里放的是另一回事。

## 修复内容

- **Now Playing 显示的才是真正在播的东西。** 徽标过去打印的是目录元数据——
  *文件*的编码与码率——于是 DSF 以 FLAC 流播放时仍显示 `DSF · 5645K`，限码率档
  显示的也是源文件码率而非转码后的。现在徽标报告解码器实际收到的流：编码来自
  响应头，码率取自流本身（容器不给就算 Content-Length ÷ 时长）。
- 流无法命名的情况（本地文件）保留原标签——对它们而言文件即流。

## 验证

- 单测 + 中英双语真机旅程（48 步 × 两遍）全绿。旅程现已钉住真值语义：测试流的
  目录写着 1411K，徽标显示的是流真实的 128K。

## 升级说明

- 即装即用。部分徽标的数字会变——它们以前在撒谎。
