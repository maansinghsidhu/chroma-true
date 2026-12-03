# CromaTrue

**Asistente calibrado con cámara en vivo para daltonismo, igualador de pintura/RAL por CIELAB y estudio de paletas de superficie en el dispositivo — 100 % sin conexión y sin anuncios.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ID de paquete: `io.appfactory.chromatruelab` · SDK mínimo: 26 (Android 8.0) · SDK objetivo: 35 (Android 15) · Tecnología: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL y TFLite · [Política de Privacidad](PRIVACY_POLICY.es.md)

---

## Canales de Distribución

> Diseñado para distribución orgánica sin marketing en canales de código abierto y Google Play.

- **GitHub Releases (APK FOSS firmado + SHA256)**: Descarga compilaciones reproducibles `foss` directamente desde Releases.
- **F-Droid / IzzyOnDroid**: Usa la variante `foss` (`DistributionInfo.IS_FOSS = true`) sin binarios propietarios y con `dependenciesInfo` omitido.
- **Google Play**: Usa la variante `play` (`DistributionInfo.IS_FOSS = false`) con idéntica funcionalidad central sin conexión.

---

## Diseño Óptico e Identidad de Accesibilidad

CromaTrue está diseñado como un **Instrumento de Precisión Óptica y Estudio de Accesibilidad de Alto Contraste** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Escenario Neutro Imparcial**: Usa un cuarto oscuro gris neutro al 18 % (`#1E1E20`) en modo oscuro y papel de prueba de luz diurna D65 (`#F7F7F5`) en modo claro para que la interfaz nunca cause sesgo por contraste simultáneo. El teñido Material You está desactivado por defecto y solo es opcional para botones.
- **Insignias ΔE2000 Codificadas por Forma**: Nunca depende solo del color — cada grado de coincidencia combina color con un glifo único (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Tipografía Prioritaria en Accesibilidad**: **Atkinson Hyperlegible** para máxima claridad, **Space Grotesk** para encabezados y **JetBrains Mono** tabular (`tnum`) para que los valores en vivo HEX/RGB/LAB/OKLCH/CMYK no tiemblen a 30 fps.
- **Superpoderes Nativos de Android**:
  - **Mosaico de Ajustes Rápidos (`Ojo Daltónico`)**: Inicia daltonización en vivo y nombrado de color por voz desde cualquier pantalla.
  - **Widget de Inicio Jetpack Glance**: Muestra hasta 4 muestras fijadas, estado de calibración de luz y apertura en 1 toque.
  - **Destino de Compartir de Android (`ACTION_SEND`)**: Comparte cualquier foto directamente al inspector calibrado y extractor de superficies.
  - **Accesos Directos Estáticos**: Acceso directo a *Lupa de Color en Vivo*, *HUD Daltónico* y *Revisión de Resistencias*.

---

## Planes Gratis vs. Pro

CromaTrue ofrece dos niveles transparentes: **Gratis** y **Pro Studio**. Puedes probar todas las funciones de Pro Studio en cualquier momento desde el modo de vista previa en Ajustes.

| Capacidad | Nivel Gratis | Nivel Pro Studio (100 % en el dispositivo) |
| :--- | :---: | :---: |
| Lupa óptica CameraX en vivo (`1px` / `9px` / `25px` / `64px`) | Sí | Sí |
| Calibración de luz con papel blanco en 1 toque (adaptación von Kries) | Sí | Sí |
| Daltonización en vivo Protanopía / Deuteranopía / Tritanopía (AGSL / ColorMatrix) | Sí | Sí |
| Nombrado hablado en lenguaje sencillo y Android TTS sin conexión | Sí | Sí |
| Coincidencia CIELAB ΔE2000 (RAL Classic, CSS/Web, familias de pintura) | Sí | Sí |
| Lecturas tabulares HEX, RGB, HSL, OKLCH, CMYK y `L* a* b*` | Sí | Sí |
| Retícula rápida para bandas de resistencias y cables de par trenzado | Sí | Sí |
| Muestras locales en Room, tableros de proyecto y fotos sin conexión | Sí | Sí |
| Segmentación semántica de superficies en el dispositivo (`deeplab_v3.tflite` + filtro de reflejos/sombras) | — | Sí |
| Paleta dominante CIELAB K-Means de 5 muestras y armonías cromáticas | — | Sí |
| Tarjetas de comparación multi-luz (Luz diurna vs. Bombilla interior ΔE) | — | Sí |
| Estudio de exportación offline (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Sí |

---

## Garantía de Privacidad

| Garantía | Variante `foss` (F-Droid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a Red** | **Cero permiso `INTERNET`** — estrictamente aislado | Solo cuando el usuario activa el inicio de sesión opcional o diagnósticos Firebase |
| **Ejecución Sin Conexión** | **100 % sin conexión** para cámara, shaders, TTS, CIELAB e IA TFLite | **100 % sin conexión** para cámara, shaders, TTS, CIELAB e IA TFLite |
| **Anuncios e IDs** | **Cero anuncios, cero SDK publicitarios, cero analíticas, cero telemetría** | **Cero anuncios** (`AD_ID` eliminado); Analytics/Crashlytics/Remote Config opcionales |
| **Cuenta y Nube** | **Cero registro obligatorio** — solo bóveda local Room/DataStore | **Cero registro obligatorio** — Google Sign-In y Correo/Contraseña opcionales (base Firestore `chroma-true`) |
| **Respaldo Sin Cámara** | Funciona en dispositivos sin permiso de cámara mediante fotos locales y muestras | Funciona en dispositivos sin permiso de cámara mediante fotos locales y muestras |

---

## Compilar Desde el Código Fuente

Requiere **JDK 17** y Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Compilar el APK debug FOSS de código abierto
./gradlew assembleFossDebug

# Ejecutar pruebas unitarias y Robolectric Compose UI de la variante FOSS
./gradlew testFossDebugUnitTest

# Compilar APK release FOSS reproducible
./gradlew assembleFossRelease
```

Licenciado bajo Apache License 2.0 ([`LICENSE`](../../LICENSE)). El modelo integrado `deeplab_v3.tflite` (Apache-2.0) y las 6 fuentes (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`, SIL OFL 1.1) se distribuyen localmente sin dependencias de red.