# CromaTrue — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-02 · **ID pacchetto:** `io.appfactory.chromatruelab`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Elaborazione Ottica Sul Dispositivo Prima di Tutto
Il campionamento live CameraX, l'adattamento cromatico di von Kries su carta bianca, gli shader di daltonizzazione Protan/Deutan/Tritan, l'abbinamento CIELAB ΔE2000, la sintesi vocale offline e la segmentazione delle superfici DeepLab v3 girano **al 100% sul tuo dispositivo**. I fotogrammi della fotocamera e le foto analizzate non lasciano mai il telefono.

## 2. Zero Pubblicità e Zero ID Pubblicitari
CromaTrue **non contiene SDK pubblicitari** e rimuove esplicitamente l'ID pubblicitario (`AD_ID`) e i permessi AdServices in ogni variante di build.

## 3. Modalità Offline Open Source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permesso `INTERNET`**, zero analisi e zero Google Services. I campioni salvati, le bacheche di progetto, i confronti multi-luce e le esportazioni JSON/SVG/CSS/ASE/PDF restano sul dispositivo finché non condividi esplicitamente un file esportato.

## 4. Backup Cloud Opzionale (Variante `play`)
L'accesso all'account è strettamente facoltativo. Se scegli di accedere con Google o Email e Password nella versione Google Play, vengono salvati solo i tuoi campioni e le preferenze di calibrazione nel tuo spazio isolato ChromaTrue (database Firestore `chroma-true`). Puoi uscire con un tocco o eliminare definitivamente il tuo account cloud e i backup sincronizzati in qualsiasi momento da **Impostazioni**.

## 5. Controllo Locale e Portabilità dei Dati
Hai sempre il pieno controllo dei tuoi dati:
- Esporta i campioni in JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE o PDF stampabile direttamente da **Bacheche** o **Impostazioni**.
- Svuota la cache temporanea delle esportazioni con un tocco senza toccare i campioni salvati.
- Elimina definitivamente l'account cloud e i backup sincronizzati direttamente dall'app.

## 6. Avviso sulla Precisione Ottica
CromaTrue è un assistente ottico per l'ispezione del colore e l'accessibilità — **non** è uno spettrofotometro calibrato né un dispositivo industriale o medico certificato. L'illuminazione ambientale, il gamma dello schermo e il bilanciamento del bianco del sensore influenzano le letture digitali; verifica sempre gli abbinamenti critici con mazzette fisiche reali.