# ChromaTrue

**Assistant de caméra calibré en direct pour le daltonisme, comparateur peinture/RAL par CIELAB et studio de palettes de surface sur l'appareil — 100 % hors ligne et sans publicité.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ID du paquet : `io.appfactory.chromatruelab` · SDK min : 26 (Android 8.0) · SDK cible : 35 (Android 15) · Stack : Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite · [Politique de Confidentialité](PRIVACY_POLICY.fr.md)

---

## Canaux de Distribution

> Conçu pour une distribution organique sans marketing sur les canaux open source et Google Play.

- **GitHub Releases (APK FOSS signé + SHA256)** : Téléchargez des builds reproductibles `foss` directement depuis Releases.
- **F-Droid / IzzyOnDroid** : Utilise la variante `foss` (`DistributionInfo.IS_FOSS = true`) sans binaires propriétaires et avec `dependenciesInfo` omis.
- **Google Play** : Utilise la variante `play` (`DistributionInfo.IS_FOSS = false`) avec le même cœur fonctionnel hors ligne.

---

## Design Optique & Identité d'Accessibilité

ChromaTrue est conçu comme un **Instrument Optique de Précision & Studio d'Accessibilité à Haut Contraste** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) :

- **Scène Neutre Impartiale** : Utilise un gris moyen neutre 18 % (`#1E1E20`) en mode sombre et du papier d'épreuve lumière du jour D65 (`#F7F7F5`) en mode clair afin d'éviter tout biais de contraste simultané. La teinte Material You est désactivée par défaut et reste optionnelle pour les boutons uniquement.
- **Badges ΔE2000 Codés par Forme** : Ne repose jamais sur la couleur seule — chaque niveau associe couleur et glyphe distinct (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Typographie Axée Accessibilité** : **Atkinson Hyperlegible** pour la lisibilité, **Space Grotesk** pour les titres et **JetBrains Mono** tabulaire (`tnum`) afin que les valeurs HEX/RGB/LAB/OKLCH/CMYK ne vibrent jamais à 30 ips.
- **Atouts Natifs Android** :
  - **Tuile Paramètres Rapides (`Œil Daltonien`)** : Lancez la daltonisation en direct et l'annonce vocale depuis n'importe quel écran.
  - **Widget d'Accueil Jetpack Glance** : Affichez jusqu'à 4 nuances épinglées, l'état de calibration et le lancement en 1 geste.
  - **Cible de Partage Android (`ACTION_SEND`)** : Envoyez toute photo vers l'inspecteur calibré et l'extracteur de surface.
  - **Raccourcis d'Application Statiques** : Accès direct à *Loupe Couleur*, *HUD Daltonisme* et *Test Résistances*.

---

## Offres Gratuit vs. Pro Studio

ChromaTrue propose deux niveaux clairs : **Gratuit** et **Pro Studio**. Vous pouvez tester toutes les capacités Pro Studio à tout moment via l'aperçu dans Paramètres.

| Capacité | Niveau Gratuit | Niveau Pro Studio (100 % sur l'appareil) |
| :--- | :---: | :---: |
| Loupe optique CameraX en direct (`1px` / `9px` / `25px` / `64px`) | Oui | Oui |
| Calibration papier blanc en 1 geste (adaptation von Kries) | Oui | Oui |
| Daltonisation temps réel Protanopie / Deutéranopie / Tritanopie (AGSL / ColorMatrix) | Oui | Oui |
| Nommage clair & synthèse vocale Android TTS hors ligne | Oui | Oui |
| Correspondance CIELAB ΔE2000 (RAL Classic, CSS/Web, nuanciers peinture) | Oui | Oui |
| Valeurs tabulaires HEX, RGB, HSL, OKLCH, CMYK & `L* a* b*` | Oui | Oui |
| Réticule rapide résistances 4 bandes et paires torsadées | Oui | Oui |
| Nuanciers locaux Room, tableaux de projet et mode photo hors ligne | Oui | Oui |
| Segmentation sémantique de surface locale (`deeplab_v3.tflite` + filtrage reflets/ombres) | — | Oui |
| Palette dominante CIELAB K-Means à 5 tons et harmonies chromatiques | — | Oui |
| Cartes de comparaison multi-lumière (Jour vs. Ampoule intérieure ΔE) | — | Oui |
| Studio d'export hors ligne (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Oui |

---

## Garantie de Confidentialité

| Garantie | Variante `foss` (F-Droid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Réseau** | **Zéro permission `INTERNET`** — strictement hors ligne | Uniquement lorsque l'utilisateur déclenche la connexion optionnelle ou les diagnostics Firebase |
| **Exécution Hors Ligne** | **100 % hors ligne** pour caméra, shaders, TTS, CIELAB et IA TFLite | **100 % hors ligne** pour caméra, shaders, TTS, CIELAB et IA TFLite |
| **Publicités & IDs** | **Zéro pub, zéro SDK pub, zéro analytique, zéro télémétrie** | **Zéro pub** (`AD_ID` supprimé) ; Firebase Analytics/Crashlytics/Remote Config optionnels |
| **Compte & Cloud** | **Aucune inscription requise** — coffre local Room/DataStore uniquement | **Aucune inscription requise** — Google Sign-In et E-mail optionnels (base Firestore `chroma-true`) |
| **Mode Sans Caméra** | Fonctionne sans autorisation caméra via photos et échantillons hors ligne | Fonctionne sans autorisation caméra via photos et échantillons hors ligne |

---

## Compiler Depuis les Sources

Nécessite **JDK 17** et Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Compiler l'APK debug FOSS open source
./gradlew assembleFossDebug

# Lancer les tests unitaires et Robolectric Compose UI pour FOSS
./gradlew testFossDebugUnitTest

# Compiler l'APK release FOSS reproductible
./gradlew assembleFossRelease
```

Sous licence Apache License 2.0 ([`LICENSE`](../../LICENSE)). Le modèle embarqué `deeplab_v3.tflite` (Apache-2.0) et les 6 polices (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`, SIL OFL 1.1) sont inclus localement sans aucune dépendance réseau.