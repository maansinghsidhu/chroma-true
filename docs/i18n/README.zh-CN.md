# 真彩仪 (ChromaTrue)

**经过校准的实时相机色觉辅助、CIELAB 油漆/RAL 匹配与端侧表面调色板工作室 — 100% 离线，零广告。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

包名：`io.appfactory.chromatruelab` · 最低 SDK：26 (Android 8.0) · 目标 SDK：35 (Android 15) · 技术栈：Kotlin、Jetpack Compose、Material 3、CameraX、Room、Glance、AGSL 与 TFLite · [隐私政策](PRIVACY_POLICY.zh-CN.md)

---

## 分发渠道

> 专为开源渠道与 Google Play 的零推广自然增长而打造。

- **GitHub Releases（签名 FOSS APK + SHA256）**：可直接从 Releases 下载可复现的 `foss` 构建版本。
- **F-Droid / IzzyOnDroid**：采用 `foss` 产品风味（`DistributionInfo.IS_FOSS = true`），不含任何闭源二进制库，且移除 `dependenciesInfo`。
- **Google Play**：采用 `play` 产品风味（`DistributionInfo.IS_FOSS = false`），核心离线能力完全一致。

---

## 光学设计与无障碍识别

真彩仪定位为 **高精度光学仪器与高对比度无障碍工作室**（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）：

- **无偏中性舞台**：深色模式使用经过校准的 18% 中灰暗房（`#1E1E20`），浅色模式使用 D65 日光校样纸（`#F7F7F5`），确保界面边框不会引起同时对比色偏。Material You 取色默认关闭，仅可按需用于按钮。
- **形状编码 ΔE2000 徽章**：绝不单纯依赖颜色——每个匹配等级均结合颜色与独立几何符号（`● EXACT`、`◆ CLOSE`、`▲ SHIFT`、`✖ DISTANT`）。
- **无障碍优先字体**：界面正文采用 **Atkinson Hyperlegible**，标题采用 **Space Grotesk**，数值采用等宽数字（`tnum`）**JetBrains Mono**，确保 30fps 实时取色时 HEX/RGB/LAB/OKLCH/CMYK 数字稳如磐石。
- **Android 原生超级能力**：
  - **快捷设置磁贴（`色觉辅助眼`）**：从任意界面一键拉起实时色觉矫正与语音播报。
  - **Jetpack Glance 桌面小组件**：置顶最多 4 个项目色卡，展示校准状态并支持一键进入取色。
  - **Android 分享目标（`ACTION_SEND`）**：将相册或浏览器中的图片直接分享给校准检测器。
  - **静态应用快捷方式**：直达 *实时取色镜*、*色觉 HUD* 与 *电阻速查*。

---

## 免费版 vs. Pro 工作室版

真彩仪提供清晰透明的两档方案：**免费版** 与 **Pro 工作室版**。你随时可以在“设置”中开启预览模式体验全部 Pro 功能。

| 功能能力 | 免费版 | Pro 工作室版（100% 端侧本地运行） |
| :--- | :---: | :---: |
| 实时 CameraX 光学放大镜（`1px` / `9px` / `25px` / `64px`） | 支持 | 支持 |
| 白纸一键光源校准（von Kries 色适应） | 支持 | 支持 |
| 实时红色盲 / 绿色盲 / 蓝色盲矫正滤镜（AGSL / ColorMatrix） | 支持 | 支持 |
| 通俗色名与离线 Android TTS 语音播报 | 支持 | 支持 |
| CIELAB ΔE2000 匹配（RAL Classic、CSS/Web、油漆色系） | 支持 | 支持 |
| 等宽 HEX、RGB、HSL、OKLCH、CMYK 与 `L* a* b*` 读数 | 支持 | 支持 |
| 4 环电阻与双绞线色标速查标线 | 支持 | 支持 |
| 本地 Room 色卡库、项目画板与离线照片回退检查 | 支持 | 支持 |
| 端侧语义表面分割（`deeplab_v3.tflite` + 高光/阴影过滤） | — | 支持 |
| 5 色 CIELAB K-Means 主色调提取与配色和谐建议 | — | 支持 |
| 多光源对比卡（日光 vs. 室内灯泡 ΔE 色差变化预警） | — | 支持 |
| 离线导出工作室（`.svg`、CSS、Compose `Color.kt`、`.ase`、`.pdf`） | — | 支持 |

---

## 隐私保障

| 保障维度 | `foss` 风味（F-Droid / GitHub） | `play` 风味（Google Play） |
| :--- | :--- | :--- |
| **网络访问** | **零 `INTERNET` 权限** — 纯本地离线隔离 | 仅在用户主动触发可选登录或诊断时联网 |
| **离线运行** | 相机、着色器、TTS、CIELAB 与 TFLite AI **100% 离线** | 相机、着色器、TTS、CIELAB 与 TFLite AI **100% 离线** |
| **广告与标识符** | **零广告、零广告 SDK、零分析、零遥测** | **零广告**（已移除 `AD_ID`）；可选 Firebase 诊断 |
| **账号与云端** | **无需登录** — 仅本地 Room/DataStore 存储 | **无需登录** — 可选 Google / 邮箱云端备份（Firestore `chroma-true`） |
| **无相机回退** | 无相机权限时可通过相册图片与内置色样正常检查 | 无相机权限时可通过相册图片与内置色样正常检查 |

---

## 从源码构建

需要 **JDK 17** 与 Android SDK Platform **35**（`compileSdk = 35`，`minSdk = 26`）。

```bash
# 构建开源 FOSS 调试版 APK
./gradlew assembleFossDebug

# 运行 FOSS 风味的单元测试与 Robolectric Compose UI 测试
./gradlew testFossDebugUnitTest

# 构建可复现的 FOSS 发布版 APK
./gradlew assembleFossRelease
```

本项目基于 Apache License 2.0（[`LICENSE`](../../LICENSE)）开源。内置的 `deeplab_v3.tflite`（Apache-2.0）与 6 个字体文件（SIL OFL 1.1）均本地打包，无任何网络依赖。