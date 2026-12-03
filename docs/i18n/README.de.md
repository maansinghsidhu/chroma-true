# ChromaTrue

**Kalibrierte Live-Kamera-Sehhilfe bei Farbsehschwäche, CIELAB-Lack-/RAL-Farbabgleich und lokales Oberflächen-Palettenstudio — 100 % offline und werbefrei.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

Paket-ID: `io.appfactory.chromatruelab` · Min-SDK: 26 (Android 8.0) · Target-SDK: 35 (Android 15) · Tech: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite · [Datenschutzerklärung](PRIVACY_POLICY.de.md)

---

## Vertriebskanäle

> Entwickelt für organische Distribution ohne Marketing auf Open-Source-Kanälen und bei Google Play.

- **GitHub Releases (Signierte FOSS-APK + SHA256)**: Reproduzierbare `foss`-Builds direkt aus den Releases laden.
- **F-Droid / IzzyOnDroid**: Nutzt den `foss`-Flavor (`DistributionInfo.IS_FOSS = true`) ohne proprietäre Binaries und ohne `dependenciesInfo`.
- **Google Play**: Nutzt den `play`-Flavor (`DistributionInfo.IS_FOSS = false`) mit identischem Offline-Funktionsumfang.

---

## Optisches Design & Barrierefreiheits-Identität

ChromaTrue ist als **Optisches Präzisionsinstrument & Kontrastreiches Barrierefreiheits-Studio** konzipiert ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Unbestechliche neutrale Bühne**: Nutzt kalibriertes 18-%-Mittelgrau (`#1E1E20`) im dunklen Modus und D65-Tageslicht-Prüfpapier (`#F7F7F5`) im hellen Modus, um Simultan-Kontrastfehler der UI zu vermeiden. Material-You-Einfärbung ist standardmäßig deaktiviert und optional nur für Schaltflächen aktivierbar.
- **Formcodierte ΔE2000-Abzeichen**: Verlässt sich nie allein auf Farbtöne — jede Trefferstufe kombiniert Farbe mit einem eindeutigen Symbol (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Typografie für beste Lesbarkeit**: **Atkinson Hyperlegible** für klare Bedienelemente, **Space Grotesk** für Studio-Überschriften und tabellarisches **JetBrains Mono** (`tnum`), damit HEX/RGB/LAB/OKLCH/CMYK-Werte bei 30 fps nicht springen.
- **Native Android-Funktionen**:
  - **Schnelleinstellungen-Kachel (`Farbenblind-Auge`)**: Startet Live-Daltonisierung und Sprachansage von jedem Bildschirm aus.
  - **Jetpack-Glance-Homescreen-Widget**: Zeigt bis zu 4 angeheftete Farbmuster, Kalibrierstatus und 1-Tipp-Start.
  - **Android-Teilen-Ziel (`ACTION_SEND`)**: Teilt jedes Foto direkt an den kalibrierten Inspektor & Oberflächen-Extraktor.
  - **Statische App-Verknüpfungen**: Direktsprung zu *Live-Farblupe*, *Farbenblind-HUD* und *Widerstands-Prüfung*.

---

## Gratis vs. Pro Studio

ChromaTrue bietet zwei klare Stufen: **Gratis** und **Pro Studio**. Alle Pro-Studio-Funktionen lassen sich jederzeit über den Vorschau-Umschalter in den Einstellungen testen.

| Funktion | Gratis-Stufe | Pro-Studio-Stufe (100 % lokal) |
| :--- | :---: | :---: |
| Live-CameraX-Optiklupe (`1px` / `9px` / `25px` / `64px`) | Ja | Ja |
| 1-Tipp-Weißpapier-Lichtkalibrierung (von-Kries-Adaption) | Ja | Ja |
| Live-Daltonisierung für Protanopie / Deuteranopie / Tritanopie (AGSL / ColorMatrix) | Ja | Ja |
| Verständliche Farbnamen & Offline-Android-TTS-Sprachausgabe | Ja | Ja |
| CIELAB-ΔE2000-Abgleich (RAL Classic, CSS/Web, Lackfamilien) | Ja | Ja |
| Tabellarische HEX-, RGB-, HSL-, OKLCH-, CMYK- & `L* a* b*`-Werte | Ja | Ja |
| Fadenkreuz für 4-Ring-Widerstände & verdrillte Adernpaare | Ja | Ja |
| Lokale Room-Muster, Projekt-Tafeln & Offline-Foto-Fallback | Ja | Ja |
| Lokale semantische Oberflächen-Segmentierung (`deeplab_v3.tflite` + Glanz-/Schattenfilter) | — | Ja |
| 5-Muster-CIELAB-K-Means-Palette & Farbharmonien | — | Ja |
| Mehrfachlicht-Vergleichskarten (Tageslicht vs. Innenlampe ΔE) | — | Ja |
| Offline-Export-Studio (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Ja |

---

## Datenschutzgarantie

| Garantie | `foss`-Flavor (F-Droid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **Netzwerkzugriff** | **Keine `INTERNET`-Berechtigung** — strikt offline | Nur bei freiwilligem Login oder optionaler Firebase-Diagnose |
| **Offline-Ausführung** | **100 % offline** für Kamera, Shader, TTS, CIELAB & TFLite-KI | **100 % offline** für Kamera, Shader, TTS, CIELAB & TFLite-KI |
| **Werbung & IDs** | **Keine Werbung, keine Werbe-SDKs, keine Analyse, keine Telemetrie** | **Keine Werbung** (`AD_ID` entfernt); optionale Firebase-Module |
| **Konto & Cloud** | **Kein Login nötig** — nur lokaler Room/DataStore-Tresor | **Kein Login nötig** — optionales Google- / E-Mail-Backup (Firestore `chroma-true`) |
| **Ohne Kamera nutzbar** | Funktioniert ohne Kamerazugriff per Offline-Foto & Probeninspektion | Funktioniert ohne Kamerazugriff per Offline-Foto & Probeninspektion |

---

## Aus dem Quellcode kompilieren

Erfordert **JDK 17** und Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Open-Source-FOSS-Debug-APK bauen
./gradlew assembleFossDebug

# Unit- & Robolectric-Compose-UI-Tests für den FOSS-Flavor ausführen
./gradlew testFossDebugUnitTest

# Reproduzierbare FOSS-Release-APK bauen
./gradlew assembleFossRelease
```

Lizenziert unter Apache License 2.0 ([`LICENSE`](../../LICENSE)). Das integrierte Modell `deeplab_v3.tflite` (Apache-2.0) und alle 6 Schriftarten (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`, SIL OFL 1.1) sind lokal gebündelt.