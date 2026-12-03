# ChromaTrue — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-02 · **ID Paket:** `io.appfactory.chromatruelab`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Pemrosesan Optik di Perangkat Lebih Dulu
Pengambilan sampel CameraX langsung, adaptasi kromatik von Kries kertas putih, shader daltonisasi Protan/Deutan/Tritan, pencocokan CIELAB ΔE2000, penamaan suara Text-to-Speech offline, dan segmentasi permukaan DeepLab v3 berjalan **100% di perangkat Anda**. Bingkai kamera dan foto yang diperiksa tidak pernah meninggalkan ponsel Anda.

## 2. Nol Iklan & Nol ID Iklan
ChromaTrue **tidak mengandung SDK iklan** dan secara eksplisit menghapus ID Iklan (`AD_ID`) serta izin AdServices di setiap varian build.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) mendeklarasikan **nol izin `INTERNET`**, nol analitik, dan nol Google Services. Swatch tersimpan, papan proyek, perbandingan multi-cahaya, serta ekspor JSON/SVG/CSS/ASE/PDF tetap berada di perangkat hingga Anda secara sadar membagikan file ekspor.

## 4. Cadangan Cloud Opsional (Varian `play`)
Masuk akun bersifat sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email & Kata Sandi di build Google Play, hanya swatch tersimpan dan preferensi kalibrasi Anda yang dicadangkan ke ruang kerja cloud ChromaTrue terisolasi Anda (basis data Firestore `chroma-true`). Anda dapat keluar dalam satu ketukan atau menghapus permanen akun cloud dan cadangan tersinkronisasi kapan saja dari **Pengaturan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memiliki kendali penuh atas data Anda setiap saat:
- Ekspor swatch Anda sebagai JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE, atau PDF siap cetak langsung dari **Papan** atau **Pengaturan**.
- Hapus cache ekspor sementara dalam satu ketukan tanpa menyentuh swatch tersimpan.
- Hapus permanen akun cloud dan cadangan tersinkronisasi langsung di dalam aplikasi.

## 6. Penafian Akurasi Optik
ChromaTrue adalah asisten inspeksi warna optik dan aksesibilitas — **bukan** spektrofotometer terkalibrasi atau perangkat industri/medis bersertifikat. Pencahayaan sekitar, gamma layar, dan white balance sensor kamera memengaruhi pembacaan digital; selalu verifikasi kecocokan cat atau industri yang krusial dengan standar swatch fisik.