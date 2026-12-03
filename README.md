# ChromaTrue

![ChromaTrue Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="chroma-true screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="chroma-true screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="chroma-true screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="chroma-true screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Calibrated live-camera color-blindness helper, CIELAB paint/RAL matcher, and on-device surface palette studio — 100% offline with zero ads.**

[App Showcase & Storefront](https://maansinghsidhu.github.io/northfield-software-ltd/apps/chroma-true.html) · [GitHub Releases (Signed FOSS APK)](https://github.com/maansinghsidhu/chroma-true/releases) · [Privacy Policy](PRIVACY_POLICY.md)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

Package ID: `io.appfactory.chromatruelab` · Min SDK: 26 (Android 8.0) · Target SDK: 35 (Android 15) · Tech: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite

---

## Distribution Channels

> Built for zero-marketing organic distribution across open-source and Play channels.

- **GitHub Releases (Signed FOSS APK + SHA256)**: Download reproducible `foss` release builds directly from Releases.
- **F-Droid / IzzyOnDroid**: Uses the `foss` product flavor (`DistributionInfo.IS_FOSS = true`) with zero proprietary binaries and `dependenciesInfo` omitted.
- **Google Play**: Uses the `play` product flavor (`DistributionInfo.IS_FOSS = false`) with identical offline core functionality.

---

## Optical Design & Accessibility Identity

ChromaTrue is engineered as an **Optical Precision Instrument & High-Contrast Accessibility Studio**:

- **Unbiased Neutral Stage**: Uses a calibrated 18% middle-grey darkroom (`#1E1E20`) in dark mode and D65 daylight proofing paper (`#F7F7F5`) in light mode so UI chrome never causes simultaneous-contrast color bias. Material You tinting is off by default and strictly opt-in for buttons only.
- **Shape-Coded ΔE2000 Badges**: Never relies on hue alone — every match grade pairs color with a distinct glyph (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Accessibility-First Typography**: **Atkinson Hyperlegible** for UI clarity, **Space Grotesk** for studio headings, and tabular **JetBrains Mono** (`tnum`) so live HEX/RGB/LAB/OKLCH/CMYK metrics never jitter at 30fps.
- **Native Android Superpowers**:
  - **Quick Settings Tile (`Color-Blind Eye`)**: Launch live daltonization and spoken color naming from any screen.
  - **Jetpack Glance Home Widget**: Display up to 4 pinned project swatches, room-light calibration status, and 1-tap camera launch.
  - **Android Share Target (`ACTION_SEND`)**: Share any photo directly into the calibrated inspector & surface extractor.
  - **Static App Shortcuts**: Direct entry to *Live Color Loupe*, *Color-Blind HUD*, and *Resistor Quick-Check*.

---

## Free vs. Pro Tiers

ChromaTrue features a flexible two-tier design: **Free** and **Pro Studio**. You can preview and test all Pro Studio capabilities anytime using the in-app preview mode in Settings.

| Capability | Free Tier | Pro Studio Tier (100% On-Device) |
| :--- | :---: | :---: |
| Live CameraX optical loupe (`1px` / `9px` / `25px` / `64px`) | Yes | Yes |
| 1-Tap White-Paper Light Calibration (von Kries adaptation) | Yes | Yes |
| Live Protanopia / Deuteranopia / Tritanopia daltonization (AGSL / ColorMatrix) | Yes | Yes |
| Plain-English & offline Android TTS spoken color naming | Yes | Yes |
| CIELAB ΔE2000 matching (RAL Classic, CSS/Web, paint families) | Yes | Yes |
| Tabular HEX, RGB, HSL, OKLCH, CMYK & `L* a* b*` readouts | Yes | Yes |
| Resistor color band & twisted-pair wire quick-check reticle | Yes | Yes |
| Local Room swatches & project boards + offline photo fallback | Yes | Yes |
| On-device Semantic Surface Segmentation (`deeplab_v3.tflite` + glare/shadow filtering) | — | Yes |
| 5-Swatch CIELAB K-Means Dominant Palette & color harmonies | — | Yes |
| Multi-Light Comparison Cards (Daylight vs. Indoor Bulb ΔE shift) | — | Yes |
| Offline Export Studio (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Yes |

---

## Privacy Guarantee

| Guarantee | `foss` Flavor (F-Droid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Network Access** | **Zero `INTERNET` permission** — strictly air-gapped | Used only when user triggers optional Sign-In / Firebase diagnostics |
| **Offline Core Execution** | **100% offline** for all camera, shader, TTS, CIELAB, and TFLite AI features | **100% offline** for all camera, shader, TTS, CIELAB, and TFLite AI features |
| **Ads & Ad IDs** | **Zero ads, zero ad SDKs, zero analytics, zero telemetry** | **Zero ads** (`AD_ID` removed via manifest merger rule); optional Firebase Analytics/Crashlytics/Remote Config |
| **Account & Cloud Sync** | **Zero sign-up required** — strictly local Room/DataStore vault only | **Zero sign-up required** — optional Google Sign-In & Email/Password backup (isolated Firebase tenant + named `chroma-true` Firestore database) |
| **Camera Fallback** | Works on devices without camera permission via offline photo & sample inspection | Works on devices without camera permission via offline photo & sample inspection |

---

## Build From Source

Requires **JDK 17** and Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Build the open-source FOSS debug APK
./gradlew assembleFossDebug

# Run unit & Robolectric Compose UI tests for the FOSS flavor
./gradlew testFossDebugUnitTest
```

To build a release FOSS APK (and verify reproducible/clean FOSS packaging):

```bash
./gradlew assembleFossRelease
```

---

## Dual-Flavor Architecture (`foss` vs `play`)

ChromaTrue separates distribution-specific metadata cleanly using Gradle product flavors along the `distribution` dimension in `app/build.gradle.kts`:

- **`foss` (`app/src/foss/`)**: 100% open-source flavor built exclusively from Maven Central and Google Maven using Apache-2.0 LiteRT (`litert`), with zero Play Services, Firebase, trackers, or billing SDKs. Intended for F-Droid, IzzyOnDroid, and GitHub Releases.
- **`play` (`app/src/play/`)**: Google Play flavor isolating MediaPipe `tasks-vision`, Credential Manager Google OAuth, and Firebase (`Auth`, `Analytics`, `Crashlytics`, `Remote Config`) under `src/play/`. `app/src/play/google-services.json` is gitignored/CI-injected and the Google Services / Crashlytics Gradle plugins are never loaded on standalone FOSS tasks.
- **License & Bundled Assets**: Licensed under Apache License 2.0 (`LICENSE`). Bundled `app/src/main/assets/deeplab_v3.tflite` is the upstream Apache-2.0 TensorFlow DeepLab v3 MobileNetV2 segmentation model (`2,780,176` bytes, SHA-256 `ff36e24d40547fe9e645e2f4e8745d1876d6e38b332d39a82f0bf0f5d1d561b3`), and all 6 fonts in `app/src/main/res/font/` (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`) are bundled under the SIL Open Font License 1.1.
- **Reproducible Build Hygiene**: `dependenciesInfo { includeInApk = false; includeInBundle = false }` is configured in `app/build.gradle.kts`, and `BuildConfig.BILLING_ENABLED` defaults to `false` with runtime tier previewing via `LocalPreviewEntitlementRepository`.
