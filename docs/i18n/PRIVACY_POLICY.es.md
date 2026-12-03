# CromaTrue — Política de Privacidad

**Última actualización:** 2026-12-02 · **ID de paquete:** `io.appfactory.chromatruelab`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Procesamiento Óptico en el Dispositivo Primero
El muestreo en vivo de CameraX, la adaptación cromática de von Kries sobre papel blanco, los shaders de daltonización Protán/Deután/Tritán, la coincidencia CIELAB ΔE2000, el nombrado de colores por síntesis de voz sin conexión y la segmentación de superficies DeepLab v3 se ejecutan **100 % en tu dispositivo**. Los fotogramas de cámara y las fotos inspeccionadas nunca salen de tu teléfono.

## 2. Cero Anuncios y Cero IDs de Publicidad
CromaTrue **no contiene SDK publicitarios** y elimina explícitamente el ID de publicidad (`AD_ID`) y los permisos de AdServices en todas las variantes de compilación.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**, cero analíticas y cero Google Services. Las muestras guardadas, tableros de proyecto, comparaciones multi-luz y exportaciones JSON/SVG/CSS/ASE/PDF permanecen estrictamente en el dispositivo hasta que compartas explícitamente un archivo exportado.

## 4. Respaldo Opcional en la Nube (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo y Contraseña en la compilación de Google Play, solo tus muestras guardadas y preferencias de calibración se respaldan en tu espacio de trabajo aislado de ChromaTrue en la nube (base de datos Firestore `chroma-true`). Puedes cerrar sesión con un toque o eliminar permanentemente tu cuenta en la nube y copias sincronizadas en cualquier momento desde **Ajustes**.

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Tienes control total sobre tus datos en todo momento:
- Exporta tus muestras como JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE o PDF imprimible directamente desde **Tableros** o **Ajustes**.
- Borra la caché temporal de exportación con un toque sin tocar tus muestras guardadas.
- Elimina permanentemente tu cuenta en la nube y copias sincronizadas directamente dentro de la app.

## 6. Aviso de Precisión Óptica
CromaTrue es un asistente óptico de inspección de color y accesibilidad — **no** es un espectrofotómetro calibrado ni un dispositivo industrial o médico certificado. La iluminación ambiental, la gamma de la pantalla y el balance de blancos del sensor afectan las lecturas digitales; verifica siempre las igualaciones críticas de pintura o industria con cartas físicas de referencia.