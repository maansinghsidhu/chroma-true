# ChromaTrue — Privacy Policy

**Last Updated:** 2026-12-02 · **Package IDs:** `com.chromatrue` (Google Play) · `io.appfactory.chromatruelab` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Optical Processing First
Live CameraX sampling, white-paper von Kries chromatic adaptation, Protan/Deutan/Tritan daltonization shaders, CIELAB ΔE2000 matching, offline Text-to-Speech naming, and DeepLab v3 surface segmentation run **100% on your device**. Camera frames and inspected photos never leave your phone.

## 2. Zero Ads & Zero Ad IDs
ChromaTrue contains **no advertising SDKs** and explicitly strips Advertising ID (`AD_ID`) and AdServices permissions in every build variant.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**, zero analytics, and zero Google Services. Saved swatches, project boards, multi-light comparisons, and JSON/SVG/CSS/ASE/PDF exports stay strictly on-device until you explicitly share an exported file.

## 4. Optional Cloud Backup & Diagnostics (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email & Password in the Google Play build, only your saved swatches and calibration preferences are backed up (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) to your isolated ChromaTrue cloud workspace (`chroma-true` Firestore database). The `play` flavor also bundles Firebase Crashlytics (crash/error diagnostics), Firebase Analytics (basic app stability/usage metrics with `AD_ID` and AdServices stripped), and Firebase Remote Config. You can sign out with one tap or permanently delete your cloud account and synced backups anytime from **Settings** or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#chroma-true). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#chroma-true).

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export your swatches as JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE, or printable PDF directly from **Boards** or **Settings**.
- Clear temporary export caches with one tap without touching saved swatches.
- Permanently delete your cloud account and synced backups directly inside the app.

## 6. Optical Accuracy Disclaimer
ChromaTrue is an optical color inspection and accessibility assistant — **not** a calibrated spectrophotometer or certified industrial/medical device. Ambient lighting, display gamma, and camera sensor white balance affect digital readings; verify critical paint or industrial matches with physical swatch standards.
