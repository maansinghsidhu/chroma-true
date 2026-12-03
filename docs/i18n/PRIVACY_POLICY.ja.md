# クロマトゥルー — プライバシーポリシー

**最終更新日:** 2026-12-02 · **パッケージ ID:** `io.appfactory.chromatruelab`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オンデバイス光学処理ファースト
ライブ CameraX サンプリング、白紙による von Kries 色順応校正、P型/D型/T型色覚補正シェーダー、CIELAB ΔE2000 照合、オフライン音声読み上げ、および DeepLab v3 表面セグメンテーションは **100% お使いの端末上で実行** されます。カメラ映像や検査写真がスマートフォン外へ送信されることはありません。

## 2. 広告ゼロ・広告 ID ゼロ
クロマトゥルーには **広告 SDK が一切含まれておらず**、すべてのビルドバリアントで広告 ID（`AD_ID`）および AdServices 権限を明示的に除外しています。

## 3. オープンソース・オフラインモード（`foss` バリアント）
オープンソース版 `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releases で配布）は **`INTERNET` 権限ゼロ**、解析ツールゼロ、Google サービスゼロです。保存したスウォッチ、プロジェクトボード、多光源比較、JSON/SVG/CSS/ASE/PDF の書き出しファイルは、お客様が明示的に共有するまで端末内のみに保持されます。

## 4. 任意のクラウドバックアップ（`play` バリアント）
アカウントへのサインインは完全に任意です。Google Play 版で Google またはメール＆パスワードによるサインインを選択した場合、保存されたスウォッチと校正設定のみが独立した ChromaTrue クラウドワークスペース（Firestore データベース `chroma-true`）にバックアップされます。**設定** からいつでも 1 タップでサインアウト、またはクラウドアカウントと同期済みデータを完全削除できます。

## 5. ローカルストレージ管理とデータ可搬性
データは常にユーザーご自身の管理下にあります：
- **ボード** または **設定** から、スウォッチを JSON、SVG、CSS/Compose `Color.kt`、Adobe ASE、印刷用 PDF として直接書き出せます。
- 保存済みスウォッチに触れることなく、一時書き出しキャッシュを 1 タップで消去できます。
- クラウドアカウントと同期バックアップをアプリ内から恒久的に削除できます。

## 6. 光学精度に関する免責事項
クロマトゥルーは光学色検査およびアクセシビリティ支援アプリであり、校正済み分光測色計や認定済みの産業・医療機器では **ありません**。環境光、画面ガンマ、カメラのホワイトバランスによりデジタル計測値は変動します。重要な塗料や工業製品の照合は必ず実物の色見本でご確認ください。