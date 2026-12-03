# CromaTrue

**Assistente fotocamera calibrato in tempo reale per il daltonismo, abbinatore di vernici/RAL CIELAB e studio palette su dispositivo — 100% offline e senza pubblicità.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ID pacchetto: `io.appfactory.chromatruelab` · SDK minimo: 26 (Android 8.0) · SDK target: 35 (Android 15) · Tech: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL e TFLite · [Informativa sulla Privacy](PRIVACY_POLICY.it.md)

---

## Canali di Distribuzione

> Progettato per la distribuzione organica senza marketing su canali open source e Google Play.

- **GitHub Releases (APK FOSS firmato + SHA256)**: Scarica build riproducibili `foss` direttamente da Releases.
- **F-Droid / IzzyOnDroid**: Usa il flavor `foss` (`DistributionInfo.IS_FOSS = true`) senza binari proprietari e con `dependenciesInfo` omesso.
- **Google Play**: Usa il flavor `play` (`DistributionInfo.IS_FOSS = false`) con identico nucleo offline.

---

## Design Ottico e Identità di Accessibilità

CromaTrue è progettato come **Strumento Ottico di Precisione e Studio di Accessibilità ad Alto Contrasto** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Sfondo Neutro Imparziale**: Usa una camera oscura grigio medio 18% (`#1E1E20`) in tema scuro e carta di prova D65 (`#F7F7F5`) in tema chiaro così l'interfaccia non altera la percezione cromatica. La tinta Material You è disattivata per impostazione predefinita e opzionale solo per i pulsanti.
- **Badge ΔE2000 Codificati per Forma**: Non si affida mai solo al colore — ogni livello abbina tinta e glifo distinto (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Tipografia per la Massima Leggibilità**: **Atkinson Hyperlegible** per i controlli, **Space Grotesk** per i titoli e **JetBrains Mono** tabellare (`tnum`) affinché i valori HEX/RGB/LAB/OKLCH/CMYK non tremino a 30 fps.
- **Superpoteri Nativi Android**:
  - **Riquadro Impostazioni Rapide (`Occhio Daltonico`)**: Avvia daltonizzazione live e lettura vocale dei colori da qualsiasi schermata.
  - **Widget Home Jetpack Glance**: Mostra fino a 4 campioni fissati, stato calibrazione e avvio in 1 tocco.
  - **Destinazione Condivisione Android (`ACTION_SEND`)**: Condividi qualsiasi foto direttamente nell'ispettore calibrato.
  - **Scorciatoie App Statiche**: Accesso diretto a *Lente Colore Live*, *HUD Daltonismo* e *Verifica Resistori*.

---

## Piani Gratis vs. Pro Studio

CromaTrue offre due livelli chiari: **Gratis** e **Pro Studio**. Puoi provare tutte le funzioni Pro Studio in qualsiasi momento dalla modalità anteprima nelle Impostazioni.

| Funzionalità | Livello Gratis | Livello Pro Studio (100% sul dispositivo) |
| :--- | :---: | :---: |
| Lente ottica CameraX live (`1px` / `9px` / `25px` / `64px`) | Sì | Sì |
| Calibrazione carta bianca in 1 tocco (adattamento von Kries) | Sì | Sì |
| Daltonizzazione live Protanopia / Deuteranopia / Tritanopia (AGSL / ColorMatrix) | Sì | Sì |
| Nomi chiari e sintesi vocale Android TTS offline | Sì | Sì |
| Abbinamento CIELAB ΔE2000 (RAL Classic, CSS/Web, famiglie vernici) | Sì | Sì |
| Valori tabellari HEX, RGB, HSL, OKLCH, CMYK e `L* a* b*` | Sì | Sì |
| Mirino rapido per resistori a 4 bande e doppini intrecciati | Sì | Sì |
| Campioni locali Room, bacheche e fallback foto offline | Sì | Sì |
| Segmentazione semantica superfici locale (`deeplab_v3.tflite` + filtro riflessi/ombre) | — | Sì |
| Palette dominante CIELAB K-Means a 5 campioni e armonie cromatiche | — | Sì |
| Schede confronto multi-luce (Luce diurna vs. Lampadina interna ΔE) | — | Sì |
| Studio di esportazione offline (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Sì |

---

## Garanzia di Privacy

| Garanzia | Flavor `foss` (F-Droid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso alla Rete** | **Zero permesso `INTERNET`** — isolato per progettazione | Solo se l'utente attiva accesso opzionale o diagnostica Firebase |
| **Esecuzione Offline** | **100% offline** per fotocamera, shader, TTS, CIELAB e IA TFLite | **100% offline** per fotocamera, shader, TTS, CIELAB e IA TFLite |
| **Pubblicità e ID** | **Zero pub, zero SDK pub, zero analitiche, zero telemetria** | **Zero pub** (`AD_ID` rimosso); Firebase Analytics/Crashlytics/Remote Config opzionali |
| **Account e Cloud** | **Nessuna registrazione richiesta** — solo archivio locale Room/DataStore | **Nessuna registrazione richiesta** — Google Sign-In ed Email opzionali (Firestore `chroma-true`) |
| **Uso Senza Fotocamera** | Funziona senza permesso fotocamera con foto locali e campioni | Funziona senza permesso fotocamera con foto locali e campioni |

---

## Compilare dai Sorgenti

Richiede **JDK 17** e Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Compila l'APK debug FOSS open source
./gradlew assembleFossDebug

# Esegui i test unitari e Robolectric Compose UI per il flavor FOSS
./gradlew testFossDebugUnitTest

# Compila l'APK release FOSS riproducibile
./gradlew assembleFossRelease
```

Rilasciato sotto licenza Apache License 2.0 ([`LICENSE`](../../LICENSE)). Il modello integrato `deeplab_v3.tflite` (Apache-2.0) e tutti i 6 font (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`, SIL OFL 1.1) sono inclusi localmente senza dipendenze di rete.