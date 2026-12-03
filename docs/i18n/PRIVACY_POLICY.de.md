# ChromaTrue — Datenschutzerklärung

**Stand:** 2026-12-02 · **Paket-ID:** `io.appfactory.chromatruelab`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Optische Verarbeitung direkt auf dem Gerät
Live-CameraX-Messung, Weißpapier-Adaption nach von Kries, Protan/Deutan/Tritan-Daltonisierungs-Shader, CIELAB-ΔE2000-Abgleich, Offline-Sprachausgabe und DeepLab-v3-Oberflächensegmentierung laufen **zu 100 % auf Ihrem Gerät**. Kamerabilder und geprüfte Fotos verlassen niemals Ihr Smartphone.

## 2. Keine Werbung und keine Werbe-IDs
ChromaTrue enthält **keine Werbe-SDKs** und entfernt in jeder Build-Variante explizit die Werbe-ID (`AD_ID`) sowie AdServices-Berechtigungen.

## 3. Open-Source-Offline-Modus (`foss`-Variante)
Der Open-Source-Build `foss` (über F-Droid, IzzyOnDroid und GitHub Releases) benötigt **keine `INTERNET`-Berechtigung**, enthält keine Analyse-Tools und keine Google Services. Gespeicherte Farbmuster, Projekt-Tafeln, Lichtvergleiche und JSON/SVG/CSS/ASE/PDF-Exporte bleiben strikt lokal, bis Sie eine exportierte Datei aktiv teilen.

## 4. Optionales Cloud-Backup (`play`-Variante)
Eine Anmeldung ist vollständig freiwillig. Wenn Sie sich in der Google-Play-Version per Google-Konto oder E-Mail & Passwort anmelden, werden ausschließlich Ihre gespeicherten Muster und Kalibriereinstellungen in Ihrem isolierten ChromaTrue-Cloud-Bereich (Firestore-Datenbank `chroma-true`) gesichert. Sie können sich jederzeit abmelden oder Ihr Cloud-Konto samt synchronisierter Backups in den **Einstellungen** endgültig löschen.

## 5. Lokale Speicherkontrolle & Datenportabilität
Sie behalten jederzeit volle Kontrolle über Ihre Daten:
- Exportieren Sie Muster als JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE oder druckbares PDF direkt über **Tafeln** oder **Einstellungen**.
- Leeren Sie temporäre Export-Caches mit einem Tipp, ohne gespeicherte Muster zu verändern.
- Löschen Sie Ihr Cloud-Konto samt Backups dauerhaft direkt in der App.

## 6. Hinweis zur optischen Messgenauigkeit
ChromaTrue ist ein optischer Farbprüf- und Barrierefreiheits-Assistent — **kein** kalibriertes Spektralfotometer und kein zertifiziertes Industrie- oder Medizinprodukt. Umgebungslicht, Display-Gamma und Sensor-Weißabgleich beeinflussen digitale Messwerte; prüfen Sie kritische Farb- oder Lackentscheidungen stets anhand physischer Farbmuster.