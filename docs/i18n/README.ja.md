# クロマトゥルー (ChromaTrue)

**校正済みライブカメラ色覚サポート、CIELAB 塗料/RAL 照合、オンデバイス表面パレットスタジオ — 完全オフライン＆広告ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

パッケージ ID: `io.appfactory.chromatruelab` · Min SDK: 26 (Android 8.0) · Target SDK: 35 (Android 15) · 技術: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite · [プライバシーポリシー](PRIVACY_POLICY.ja.md)

---

## 配布チャネル

> オープンソースおよび Google Play でのオーガニック配布向けに設計されています。

- **GitHub Releases（署名済み FOSS APK + SHA256）**: Releases から再現可能な `foss` ビルドを直接ダウンロードできます。
- **F-Droid / IzzyOnDroid**: プロプライエタリバイナリなし・`dependenciesInfo` 除外の `foss` フレーバー（`DistributionInfo.IS_FOSS = true`）を使用します。
- **Google Play**: 同一の完全オフラインコア機能を備えた `play` フレーバー（`DistributionInfo.IS_FOSS = false`）を使用します。

---

## 光学デザインとアクセシビリティ設計

クロマトゥルーは **光学精密機器 ＆ 高コントラスト・アクセシビリティスタジオ** として設計されています（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）:

- **偏りのない無彩色ステージ**: ダークモードでは校正された18%ミドルグレー暗室（`#1E1E20`）、ライトモードではD65昼光校正紙（`#F7F7F5`）を使用し、UIによる同時対比の色ずれを防止します。Material You の着色は初期状態でオフで、ボタンのみ任意有効化できます。
- **形状併用 ΔE2000 バッジ**: 色相のみに頼らず、一致等級ごとに明確な記号を組み合わせます（`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`）。
- **視認性優先のタイポグラフィ**: UI明瞭性の **Atkinson Hyperlegible**、見出しの **Space Grotesk**、そして30fpsでも数値がブレない等幅数字（`tnum`）の **JetBrains Mono** を採用。
- **Android ネイティブ機能**:
  - **クイック設定タイル（`色覚サポートアイ`）**: どの画面からでも色覚補正と音声読み上げを即起動。
  - **Jetpack Glance ホームウィジェット**: 最大4つのスウォッチ、校正状態、1タップ起動を表示。
  - **Android 共有ターゲット（`ACTION_SEND`）**: 画像を直接校正インスペクターへ共有。
  - **静的アプリアイコンショートカット**: *ライブ測色ルーペ*、*色覚HUD*、*抵抗器チェック* へ直接移動。

---

## Free vs. Pro Studio プラン

クロマトゥルーは **Free** と **Pro Studio** の2階層です。設定画面のプレビュー切替でいつでもすべての Pro 機能を試せます。

| 機能 | Free プラン | Pro Studio プラン（100% 端末内実行） |
| :--- | :---: | :---: |
| ライブ CameraX 光学ルーペ（`1px` / `9px` / `25px` / `64px`） | 対応 | 対応 |
| 白紙1タップ照明校正（von Kries 色順応） | 対応 | 対応 |
| ライブ P型 / D型 / T型 色覚補正（AGSL / ColorMatrix） | 対応 | 対応 |
| 分かりやすい色名表示＆オフライン Android TTS 読み上げ | 対応 | 対応 |
| CIELAB ΔE2000 照合（RAL Classic、CSS/Web、塗料系統） | 対応 | 対応 |
| 等幅 HEX・RGB・HSL・OKLCH・CMYK・`L* a* b*` 表示 | 対応 | 対応 |
| 4バンド抵抗器＆ツイストペア配線チェック用レチクル | 対応 | 対応 |
| ローカル Room スウォッチ・プロジェクトボード＆写真検査 | 対応 | 対応 |
| 端末内セマンティック表面分割（`deeplab_v3.tflite` + グレア/影除外） | — | 対応 |
| 5色 CIELAB K-Means 代表パレット＆配色ハーモニー提案 | — | 対応 |
| 多光源比較カード（昼光 vs. 室内電球 ΔE 色ずれ警告） | — | 対応 |
| オフライン書き出し（`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`） | — | 対応 |

---

## プライバシー保証

| 項目 | `foss` フレーバー（F-Droid / GitHub） | `play` フレーバー（Google Play） |
| :--- | :--- | :--- |
| **ネットワーク通信** | **`INTERNET` 権限ゼロ** — 完全エアギャップ設計 | 任意のサインインまたは任意診断時のみ使用 |
| **オフライン実行** | カメラ・シェーダー・TTS・CIELAB・TFLite AI すべて **100% オフライン** | カメラ・シェーダー・TTS・CIELAB・TFLite AI すべて **100% オフライン** |
| **広告・広告 ID** | **広告ゼロ・広告SDKゼロ・解析ゼロ・テレメトリゼロ** | **広告ゼロ**（`AD_ID` 削除済み）；任意の Firebase 診断 |
| **アカウント＆クラウド** | **登録不要** — ローカル Room/DataStore のみ | **登録不要** — 任意の Google / メールバックアップ（Firestore `chroma-true`） |
| **カメラ非依存** | カメラ権限なしでもローカル写真・サンプル検査が利用可能 | カメラ権限なしでもローカル写真・サンプル検査が利用可能 |

---

## ソースからのビルド

**JDK 17** および Android SDK Platform **35**（`compileSdk = 35`, `minSdk = 26`）が必要です。

```bash
# オープンソース FOSS デバッグ APK をビルド
./gradlew assembleFossDebug

# FOSS フレーバーの単体・Robolectric Compose UI テストを実行
./gradlew testFossDebugUnitTest

# 再現可能な FOSS リリース APK をビルド
./gradlew assembleFossRelease
```

Apache License 2.0（[`LICENSE`](../../LICENSE)）のもとで公開されています。同梱の `deeplab_v3.tflite`（Apache-2.0）および6つのフォントファイル（SIL OFL 1.1）はすべてローカルにバンドルされています。