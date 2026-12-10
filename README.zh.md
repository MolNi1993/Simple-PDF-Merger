<p align="center"><img src="docs/icon.png" width="128" alt="PDF Merger"></p>

<h1 align="center">Simple PDF Merger</h1>

<p align="center"><b>在 Android 上合并 PDF 文件——自动排序、生成书签、完全离线</b><br>选择文件夹或文件 · 根据文件名生成书签 · 后台处理 · 11 种界面语言</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10+">
  <img src="https://img.shields.io/badge/Version-5.0-brightgreen" alt="Version 5.0">
  <img src="https://img.shields.io/badge/Offline-100%25-087F83" alt="Offline">
</p>

<p align="center"><a href="README.md">English</a> · <a href="README.de.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <a href="README.ru.md">Русский</a> · <b>中文</b> · <a href="README.hi.md">हिन्दी</a></p>

---

Simple PDF Merger 可在 Android 手机上将多个 PDF 文件合并为一个 PDF。文件按文件名的字母顺序排列，每个文件都可以在新文档中获得一个以原文件名命名的书签。所有处理都在设备上完成：应用没有网络权限，也不会上传任何内容。

应用在手机上显示的名称为 **PDF Merger**。

<p align="center">
  <img src="docs/screenshots/zh/1-language.png" width="190" alt="首次启动时选择语言">
  <img src="docs/screenshots/zh/2-main.png" width="190" alt="主界面">
  <img src="docs/screenshots/zh/3-progress.png" width="190" alt="进度">
  <img src="docs/screenshots/zh/4-settings.png" width="190" alt="设置">
</p>
<p align="center"><sub>首次启动时选择语言 · 主界面 · 进度 · 设置</sub></p>

## 功能

- **文件夹或文件**：选择一个文件夹（含子文件夹）或单个 PDF。再次选择的文件会添加到列表中，重复的文件会被跳过。
- 按文件名的**字母顺序**排列。
- **根据文件名生成书签**（默认开启）：保留字母和数字，删除特殊字符。关闭后，结果文件不含任何书签。
- 可自选**输出文件夹**，下次仍然有效；否则文件保存在 Downloads 中。
- 以百分比显示**进度**，并显示已用时间和预计剩余时间，通知中也可看到。
- 作为前台服务在**后台处理**。Android 15 将此类服务限制为每天约 6 小时；达到限制时，应用会正常停止并给出提示。
- **重置、取消和退出**按钮。
- **11 种界面语言**：英语、德语、普通话（简体中文）、印地语、西班牙语、法语、阿拉伯语、孟加拉语、葡萄牙语、俄语和乌尔都语。阿拉伯语和乌尔都语从右向左显示。
- 会自动关闭的**调试日志**（见下文）。

## 下载与安装

1. 打开[最新版本](../../releases/latest)并下载 `PDF-Merger-v5.0.apk`。
2. 如有需要，可用同一版本中的 `SHA256SUMS.txt` 校验文件。
3. 在手机上打开 APK，并在 Android 询问时允许从此来源安装。
4. 首次启动时选择语言。之后可在 **设置** 中更改。

需要 Android 10 或更高版本。

## 使用方法

1. 点按 **选择文件夹** 或 **选择 PDF**。
2. 如有需要，设置输出文件夹并开启或关闭书签。
3. 点按 **立即合并 PDF**。处理期间可以离开应用，进度会继续显示在通知中。
4. 完成后点按 **打开最近生成的 PDF**。文件名为 `merged_<日期>_<时间>.pdf`。

## 调试日志

- 安装后的前 24 小时内开启，之后仅在每次启动应用后的设定时段内开启（默认 1 分钟，最长可设为始终）。
- 可在 ⋮ 菜单或设置中立即开启，开启后会一直保持，直到手动关闭。
- 在日志开启时开始的合并任务会一直记录到结束。
- 每次启动和每次合并各生成一个 UTF-8 文本文件，可在应用中查看、导出或分享。超过 30 天的文件会自动删除，最多保留 100 个。
- 日志使用英语编写，这样无论界面语言如何，错误报告的格式都相同。

## 隐私

- 无网络权限、无广告、无跟踪、无需账号。
- PDF 通过 Android 自带的文件选择器打开，仅在设备上处理。
- 日志包含文件名、步骤、时间、设备型号和错误，但绝不包含 PDF 内容；除非您主动分享，否则日志只保存在设备上。

## 从源代码构建

要求：JDK 17 或更高版本、Android SDK Platform 35 和 Build Tools 35.0.0。项目使用 Gradle 8.7（wrapper）、Android Gradle Plugin 8.6.1 和 PDFBox-Android 2.0.27.0。

```sh
./gradlew assembleRelease
```

此命令会在 `app/build/outputs/apk/release/` 中生成未签名的 APK。如需签名，请用 `-PsigningDir=/文件夹路径` 指定一个包含 `github-signing.properties`（`storeFile`、`storePassword`、`keyAlias`、`keyPassword`）和密钥库的文件夹。本仓库不包含任何密钥。

## 翻译

所有界面文字都在 `tools/strings_data.py` 中。修改后运行 `python3 tools/gen_strings.py app/src/main/res`，即可重新生成所有 `values*/strings.xml` 并检查占位符是否一致。

## 许可证

Apache License 2.0——参见 [LICENSE](LICENSE) 和 [NOTICE](NOTICE)。本应用使用 PDFBox-Android（Apache License 2.0）。

---

<sub>本页面和应用的翻译借助 AI 完成，欢迎指正。</sub>
