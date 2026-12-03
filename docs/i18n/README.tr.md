# KromaTrue (ChromaTrue)

**Kalibreli canlı kamera renk körlüğü yardımcısı, CIELAB boya/RAL eşleştirici ve cihaz içi yüzey paleti stüdyosu — %100 çevrimdışı ve reklamsız.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

Paket Kimliği: `io.appfactory.chromatruelab` · Min SDK: 26 (Android 8.0) · Hedef SDK: 35 (Android 15) · Teknoloji: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL ve TFLite · [Gizlilik Politikası](PRIVACY_POLICY.tr.md)

---

## Dağıtım Kanalları

> Açık kaynak ve Google Play kanallarında pazarlamasız organik dağıtım için geliştirilmiştir.

- **GitHub Releases (İmzalı FOSS APK + SHA256)**: Yeniden üretilebilir `foss` derlemelerini doğrudan Releases üzerinden indirin.
- **F-Droid / IzzyOnDroid**: Özel ikili dosyalar içermeyen ve `dependenciesInfo` çıkarılmış `foss` varyantını (`DistributionInfo.IS_FOSS = true`) kullanır.
- **Google Play**: Birebir aynı çevrimdışı çekirdek özelliklere sahip `play` varyantını (`DistributionInfo.IS_FOSS = false`) kullanır.

---

## Optik Tasarım ve Erişilebilirlik Kimliği

KromaTrue, **Optik Hassasiyet Aracı ve Yüksek Kontrastlı Erişilebilirlik Stüdyosu** olarak tasarlanmıştır ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Tarafsız Nötr Sahne**: Arayüzün eşzamanlı kontrast yanlılığı yaratmaması için koyu modda kalibreli %18 orta gri karanlık oda (`#1E1E20`), açık modda D65 gün ışığı prova kâğıdı (`#F7F7F5`) kullanır. Material You renklendirmesi varsayılan olarak kapalıdır ve yalnızca düğmeler için isteğe bağlıdır.
- **Şekil Kodlu ΔE2000 Rozetleri**: Asla yalnızca renge güvenmez — her eşleşme düzeyi rengi ayırt edici bir glifle birleştirir (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Erişilebilirlik Öncelikli Tipografi**: Netlik için **Atkinson Hyperlegible**, başlıklar için **Space Grotesk** ve 30 fps'de değerlerin titreşmemesi için tablosal **JetBrains Mono** (`tnum`).
- **Yerel Android Süper Güçleri**:
  - **Hızlı Ayarlar Karesi (`Renk Körü Gözü`)**: Herhangi bir ekrandan canlı daltonizasyonu ve sesli renk okumayı başlatın.
  - **Jetpack Glance Ana Ekran Widget'ı**: Sabitlenmiş en fazla 4 proje örneğini, kalibrasyon durumunu ve tek dokunuşla başlatmayı gösterir.
  - **Android Paylaş Hedefi (`ACTION_SEND`)**: Herhangi bir fotoğrafı doğrudan kalibreli denetçiye gönderin.
  - **Statik Uygulama Kısayolları**: *Canlı Renk Büyüteci*, *Renk Körü HUD* ve *Direnç Kontrolü*ne doğrudan geçiş.

---

## Ücretsiz vs. Pro Stüdyo Planları

KromaTrue iki şeffaf katman sunar: **Ücretsiz** ve **Pro Stüdyo**. Ayarlar'daki önizleme anahtarını kullanarak tüm Pro Stüdyo özelliklerini dilediğiniz zaman deneyebilirsiniz.

| Özellik | Ücretsiz Katman | Pro Stüdyo Katmanı (%100 Cihaz İçi) |
| :--- | :---: | :---: |
| Canlı CameraX optik büyüteç (`1px` / `9px` / `25px` / `64px`) | Evet | Evet |
| Tek dokunuşla beyaz kâğıt kalibrasyonu (von Kries adaptasyonu) | Evet | Evet |
| Canlı Protanopi / Döteranopi / Tritanopi daltonizasyonu (AGSL / ColorMatrix) | Evet | Evet |
| Yalın renk adları & çevrimdışı Android TTS sesli okuma | Evet | Evet |
| CIELAB ΔE2000 eşleştirme (RAL Classic, CSS/Web, boya aileleri) | Evet | Evet |
| Tablosal HEX, RGB, HSL, OKLCH, CMYK ve `L* a* b*` değerleri | Evet | Evet |
| 4 bantlı direnç & bükümlü çift kablo hızlı kontrol nişangahı | Evet | Evet |
| Yerel Room örnekleri, proje panoları & çevrimdışı fotoğraf inceleme | Evet | Evet |
| Cihaz içi semantik yüzey ayrıştırma (`deeplab_v3.tflite` + parlama/gölge filtresi) | — | Evet |
| 5 örnekli CIELAB K-Means baskın palet & renk uyum önerileri | — | Evet |
| Çoklu ışık karşılaştırma kartları (Gün ışığı vs. İç mekân ampulü ΔE) | — | Evet |
| Çevrimdışı dışa aktarım stüdyosu (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Evet |

---

## Gizlilik Garantisi

| Garanti | `foss` Çeşidi (F-Droid / GitHub) | `play` Çeşidi (Google Play) |
| :--- | :--- | :--- |
| **Ağ Erişimi** | **Sıfır `INTERNET` izni** — tamamen çevrimdışı | Yalnızca kullanıcı isteğe bağlı giriş veya Firebase tanılaması seçtiğinde |
| **Çevrimdışı Çalışma** | Kamera, gölgelendiriciler, TTS, CIELAB ve TFLite AI **%100 çevrimdışı** | Kamera, gölgelendiriciler, TTS, CIELAB ve TFLite AI **%100 çevrimdışı** |
| **Reklam ve Kimlikler** | **Sıfır reklam, sıfır reklam SDK, sıfır analiz, sıfır telemetri** | **Sıfır reklam** (`AD_ID` kaldırıldı); isteğe bağlı Firebase |
| **Hesap ve Bulut** | **Kayıt gerekmez** — yalnızca yerel Room/DataStore kasası | **Kayıt gerekmez** — isteğe bağlı Google / E-posta yedeği (Firestore `chroma-true`) |
| **Kamerasız Kullanım** | Kamera izni olmadan yerel fotoğraflar ve örneklerle çalışır | Kamera izni olmadan yerel fotoğraflar ve örneklerle çalışır |

---

## Kaynaktan Derleme

**JDK 17** ve Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`) gerektirir.

```bash
# Açık kaynak FOSS hata ayıklama APK'sını derleyin
./gradlew assembleFossDebug

# FOSS çeşidi için birim ve Robolectric Compose UI testlerini çalıştırın
./gradlew testFossDebugUnitTest

# Yeniden üretilebilir FOSS sürüm APK'sını derleyin
./gradlew assembleFossRelease
```

Apache License 2.0 ([`LICENSE`](../../LICENSE)) ile lisanslanmıştır. Dahili `deeplab_v3.tflite` (Apache-2.0) modeli ve 6 yazı tipi (SIL OFL 1.1) ağ bağımlılığı olmadan yerel olarak paketlenmiştir.