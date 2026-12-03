# ChromaTrue — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-02 · **ID du paquet :** `io.appfactory.chromatruelab`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Traitement Optique Local Prioritaire
L'échantillonnage CameraX en direct, l'adaptation chromatique de von Kries sur papier blanc, les shaders de daltonisation Protan/Deutan/Tritan, la correspondance CIELAB ΔE2000, la synthèse vocale hors ligne et la segmentation DeepLab v3 s'exécutent **100 % sur votre appareil**. Les images caméra et photos inspectées ne quittent jamais votre téléphone.

## 2. Zéro Publicité et Zéro Identifiant Publicitaire
ChromaTrue **ne contient aucun SDK publicitaire** et supprime explicitement l'identifiant publicitaire (`AD_ID`) ainsi que les autorisations AdServices dans chaque variante.

## 3. Mode Hors Ligne Open Source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) déclare **zéro autorisation `INTERNET`**, zéro télémétrie et zéro Google Services. Les nuances enregistrées, tableaux de projet, comparaisons multi-lumière et exports JSON/SVG/CSS/ASE/PDF restent sur l'appareil jusqu'à un partage volontaire de votre part.

## 4. Sauvegarde Cloud Optionnelle (Variante `play`)
La connexion à un compte est strictement optionnelle. Si vous choisissez de vous connecter avec Google ou E-mail/Mot de passe sur la version Google Play, seules vos nuances enregistrées et préférences de calibration sont sauvegardées dans votre espace isolé ChromaTrue (base Firestore `chroma-true`). Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte et vos sauvegardes cloud depuis **Paramètres**.

## 5. Contrôle Local et Portabilité des Données
Vous gardez le contrôle total de vos données :
- Exportez vos nuances en JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE ou PDF imprimable depuis **Tableaux** ou **Paramètres**.
- Videz le cache temporaire d'export en un geste sans toucher à vos nuances enregistrées.
- Supprimez définitivement votre compte cloud et vos sauvegardes directement dans l'application.

## 6. Avertissement de Précision Optique
ChromaTrue est un assistant optique d'inspection et d'accessibilité des couleurs — **pas** un spectrophotomètre calibré ni un appareil industriel ou médical certifié. L'éclairage ambiant, le gamma de l'écran et la balance des blancs du capteur influent sur les mesures ; vérifiez les correspondances critiques sur des nuanciers physiques.