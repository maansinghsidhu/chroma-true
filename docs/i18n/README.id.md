# ChromaTrue

**Asisten kamera langsung terkalibrasi untuk buta warna, pencocok cat/RAL CIELAB, dan studio palet permukaan di perangkat — 100% offline tanpa iklan.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ID Paket: `io.appfactory.chromatruelab` · Min SDK: 26 (Android 8.0) · Target SDK: 35 (Android 15) · Teknologi: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite · [Kebijakan Privasi](PRIVACY_POLICY.id.md)

---

## Kanal Distribusi

> Dirancang untuk distribusi organik tanpa pemasaran di kanal sumber terbuka dan Google Play.

- **GitHub Releases (APK FOSS Bertanda Tangan + SHA256)**: Unduh build `foss` yang dapat direproduksi langsung dari Releases.
- **F-Droid / IzzyOnDroid**: Menggunakan flavor `foss` (`DistributionInfo.IS_FOSS = true`) tanpa biner berpemilik dan tanpa `dependenciesInfo`.
- **Google Play**: Menggunakan flavor `play` (`DistributionInfo.IS_FOSS = false`) dengan fungsi inti offline yang identik.

---

## Desain Optik & Identitas Aksesibilitas

ChromaTrue dirancang sebagai **Instrumen Presisi Optik & Studio Aksesibilitas Kontras Tinggi** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Panggung Netral Bebas Bias**: Menggunakan kamar gelap abu-abu netral 18% (`#1E1E20`) pada mode gelap dan kertas uji siang D65 (`#F7F7F5`) pada mode terang agar UI tidak menimbulkan bias kontras simultan. Pewarnaan Material You nonaktif secara default dan opsional hanya untuk tombol.
- **Lencana ΔE2000 Berkode Bentuk**: Tidak pernah hanya mengandalkan warna — setiap tingkat kecocokan memadukan warna dengan glif berbeda (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Tipografi Utama Aksesibilitas**: **Atkinson Hyperlegible** untuk kejelasan UI, **Space Grotesk** untuk judul, dan **JetBrains Mono** tabular (`tnum`) agar angka HEX/RGB/LAB/OKLCH/CMYK tidak bergetar pada 30 fps.
- **Keunggulan Native Android**:
  - **Ubin Pengaturan Cepat (`Mata Buta Warna`)**: Jalankan daltonisasi langsung dan penyebutan warna bersuara dari layar mana pun.
  - **Widget Beranda Jetpack Glance**: Tampilkan hingga 4 swatch tersemat, status kalibrasi cahaya, dan peluncuran 1 ketuk.
  - **Target Bagikan Android (`ACTION_SEND`)**: Bagikan foto apa pun langsung ke inspektor terkalibrasi dan ekstraktor permukaan.
  - **Pintasan Aplikasi Statis**: Akses langsung ke *Kaca Pembesar Warna Live*, *HUD Buta Warna*, dan *Cek Cepat Resistor*.

---

## Paket Gratis vs. Pro Studio

ChromaTrue menghadirkan dua tingkat yang jelas: **Gratis** dan **Pro Studio**. Anda dapat mencoba semua fitur Pro Studio kapan saja lewat pengalih pratinjau di Pengaturan.

| Kemampuan | Tingkat Gratis | Tingkat Pro Studio (100% di Perangkat) |
| :--- | :---: | :---: |
| Kaca pembesar optik CameraX langsung (`1px` / `9px` / `25px` / `64px`) | Ya | Ya |
| Kalibrasi cahaya kertas putih 1 ketuk (adaptasi von Kries) | Ya | Ya |
| Daltonisasi langsung Protanopia / Deuteranopia / Tritanopia (AGSL / ColorMatrix) | Ya | Ya |
| Penamaan bahasa sederhana & suara Android TTS offline | Ya | Ya |
| Pencocokan CIELAB ΔE2000 (RAL Classic, CSS/Web, keluarga cat) | Ya | Ya |
| Pembacaan tabular HEX, RGB, HSL, OKLCH, CMYK & `L* a* b*` | Ya | Ya |
| Retikel cek cepat pita warna resistor & kabel twisted-pair | Ya | Ya |
| Swatch Room lokal, papan proyek & pemeriksaan foto offline | Ya | Ya |
| Segmentasi permukaan semantik di perangkat (`deeplab_v3.tflite` + filter silau/bayangan) | — | Ya |
| Palet dominan CIELAB K-Means 5-swatch & harmoni warna | — | Ya |
| Kartu perbandingan multi-cahaya (Siang vs. Lampu Ruangan ΔE) | — | Ya |
| Studio ekspor offline (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Ya |

---

## Jaminan Privasi

| Jaminan | Flavor `foss` (F-Droid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Jaringan** | **Nol izin `INTERNET`** — terisolasi penuh | Hanya dipakai saat pengguna memilih login opsional atau diagnostik Firebase |
| **Eksekusi Offline** | **100% offline** untuk kamera, shader, TTS, CIELAB & AI TFLite | **100% offline** untuk kamera, shader, TTS, CIELAB & AI TFLite |
| **Iklan & ID Iklan** | **Nol iklan, nol SDK iklan, nol analitik, nol telemetri** | **Nol iklan** (`AD_ID` dihapus); Firebase opsional |
| **Akun & Cloud** | **Tanpa wajib daftar** — hanya brankas lokal Room/DataStore | **Tanpa wajib daftar** — Google Sign-In & Email opsional (Firestore `chroma-true`) |
| **Fallback Tanpa Kamera** | Berjalan tanpa izin kamera lewat foto galeri & sampel offline | Berjalan tanpa izin kamera lewat foto galeri & sampel offline |

---

## Bangun dari Sumber

Membutuhkan **JDK 17** dan Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Bangun APK debug FOSS sumber terbuka
./gradlew assembleFossDebug

# Jalankan uji unit & Robolectric Compose UI untuk flavor FOSS
./gradlew testFossDebugUnitTest

# Bangun APK rilis FOSS yang dapat direproduksi
./gradlew assembleFossRelease
```

Berlisensi Apache License 2.0 ([`LICENSE`](../../LICENSE)). Model bawaan `deeplab_v3.tflite` (Apache-2.0) dan seluruh 6 font (SIL OFL 1.1) dibundel secara lokal tanpa ketergantungan jaringan.