# KromaTrue — Gizlilik Politikası

**Son Güncelleme:** 2026-12-02 · **Paket Kimliği:** `io.appfactory.chromatruelab`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Cihaz İçi Optik İşleme
Canlı CameraX örnekleme, beyaz kâğıt von Kries kromatik adaptasyonu, Protan/Deutan/Tritan daltonizasyon gölgelendiricileri, CIELAB ΔE2000 eşleştirme, çevrimdışı Metin-Konuşma renk adlandırma ve DeepLab v3 yüzey ayrıştırma **%100 cihazınızda çalışır**. Kamera kareleri ve incelenen fotoğraflar asla telefonunuzdan dışarı çıkmaz.

## 2. Sıfır Reklam ve Sıfır Reklam Kimliği
KromaTrue **hiçbir reklam SDK'sı içermez** ve her derleme çeşidinde Reklam Kimliğini (`AD_ID`) ve AdServices izinlerini açıkça kaldırır.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Çeşidi)
Açık kaynak `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) **sıfır `INTERNET` izni**, sıfır analiz ve sıfır Google Services bildirir. Kaydedilen örnekler, proje panoları, çoklu ışık karşılaştırmaları ve JSON/SVG/CSS/ASE/PDF dışa aktarımları, siz dışa aktarılmış bir dosyayı açıkça paylaşana kadar yalnızca cihazda kalır.

## 4. İsteğe Bağlı Bulut Yedekleme (`play` Çeşidi)
Hesap girişi tamamen isteğe bağlıdır. Google Play derlemesinde Google veya E-posta & Şifre ile giriş yapmayı seçerseniz, yalnızca kayıtlı örnekleriniz ve kalibrasyon tercihleriniz yalıtılmış ChromaTrue bulut çalışma alanınıza (`chroma-true` Firestore veritabanı) yedeklenir. **Ayarlar** içinden tek dokunuşla çıkış yapabilir veya bulut hesabınızı ve eşitlenen yedeklerinizi dilediğiniz zaman kalıcı olarak silebilirsiniz.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Verileriniz üzerinde her zaman tam kontrole sahipsiniz:
- Örneklerinizi doğrudan **Panolar** veya **Ayarlar** üzerinden JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE veya yazdırılabilir PDF olarak dışa aktarın.
- Kayıtlı örneklere dokunmadan geçici dışa aktarım önbelleğini tek dokunuşla temizleyin.
- Bulut hesabınızı ve eşitlenen yedeklerinizi doğrudan uygulama içinden kalıcı olarak silin.

## 6. Optik Doğruluk Feragatnamesi
KromaTrue bir optik renk inceleme ve erişilebilirlik yardımcısıdır — kalibre edilmiş bir spektrofotometre veya sertifikalı endüstriyel/tıbbi cihaz **değildir**. Ortam ışığı, ekran gaması ve kamera sensörü beyaz dengesi dijital okumaları etkiler; kritik boya veya endüstriyel eşleşmeleri mutlaka fiziksel kartela standartlarıyla doğrulayın.