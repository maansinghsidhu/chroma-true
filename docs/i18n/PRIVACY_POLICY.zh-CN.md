# 真彩仪 — 隐私政策

**最后更新：** 2026-12-02 · **包名：** `io.appfactory.chromatruelab`

> **语言：** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端侧光学处理优先
实时 CameraX 取样、白纸 von Kries 色适应校准、红/绿/蓝色觉矫正着色器、CIELAB ΔE2000 匹配、离线 TTS 语音色名播报以及 DeepLab v3 表面分割均 **100% 在您的设备本地运行**。相机帧和检查的照片绝不会离开您的手机。

## 2. 零广告与零广告标识符
真彩仪 **不包含任何广告 SDK**，并在所有构建变体中显式移除广告 ID（`AD_ID`）与 AdServices 权限。

## 3. 开源离线模式（`foss` 变体）
开源 `foss` 构建（发布于 F-Droid、IzzyOnDroid 与 GitHub Releases）声明 **零 `INTERNET` 权限**、零统计分析、零 Google 服务。保存的色卡、项目画板、多光源对比以及 JSON/SVG/CSS/ASE/PDF 导出文件仅保存在本地设备中，除非您主动分享导出的文件。

## 4. 可选云端备份（`play` 变体）
账号登录完全可选。如果您在 Google Play 构建中选择使用 Google 或邮箱密码登录，只有您保存的色卡和校准偏好会备份到您专属隔离的 ChromaTrue 云端工作区（`chroma-true` Firestore 数据库）。您可以随时在 **设置** 中一键退出登录，或永久删除云端账号及已同步备份。

## 5. 本地存储控制与数据可携性
您始终对自己的数据拥有完全控制权：
- 直接从 **画板** 或 **设置** 将色卡导出为 JSON、SVG、CSS/Compose `Color.kt`、Adobe ASE 或可打印 PDF。
- 一键清理临时导出缓存，不影响已保存的色卡。
- 直接在应用内永久删除您的云端账号与同步备份。

## 6. 光学精度免责声明
真彩仪是一款光学色彩检查与无障碍辅助工具——**并非**经过校准的分光光度计或认证工业/医疗设备。环境光线、屏幕伽马值和相机传感器白平衡都会影响数字读数；对于关键油漆或工业比色，请务必以实物色卡为准。