# CromaTrue

**Auxiliar de câmera calibrada ao vivo para daltonismo, comparador de tintas/RAL por CIELAB e estúdio de paletas de superfície no dispositivo — 100% offline e zero anúncios.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ID do pacote: `io.appfactory.chromatruelab` · SDK mínimo: 26 (Android 8.0) · SDK alvo: 35 (Android 15) · Tecnologia: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL e TFLite · [Política de Privacidade](PRIVACY_POLICY.pt-BR.md)

---

## Canais de Distribuição

> Projetado para distribuição orgânica sem marketing em canais open-source e Google Play.

- **GitHub Releases (APK FOSS assinado + SHA256)**: Baixe builds reproduzíveis `foss` diretamente em Releases.
- **F-Droid / IzzyOnDroid**: Usa o flavor `foss` (`DistributionInfo.IS_FOSS = true`) sem binários proprietários e com `dependenciesInfo` omitido.
- **Google Play**: Usa o flavor `play` (`DistributionInfo.IS_FOSS = false`) com funcionalidade central offline idêntica.

---

## Design Óptico e Identidade de Acessibilidade

O CromaTrue foi projetado como um **Instrumento Óptico de Precisão e Estúdio de Acessibilidade de Alto Contraste** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Palco Neutro Imparcial**: Usa cinza neutro 18% (`#1E1E20`) no modo escuro e papel de prova diurno D65 (`#F7F7F5`) no modo claro para que a interface nunca cause viés de contraste simultâneo. A coloração Material You vem desativada por padrão e é opcional apenas para botões.
- **Selos ΔE2000 Codificados por Forma**: Nunca depende apenas de cor — cada grau combina cor e glifo distinto (`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **Tipografia Focada em Acessibilidade**: **Atkinson Hyperlegible** para leitura clara, **Space Grotesk** para títulos e **JetBrains Mono** tabular (`tnum`) para que os valores HEX/RGB/LAB/OKLCH/CMYK nunca oscilem a 30 fps.
- **Superpoderes Nativos do Android**:
  - **Bloco de Configurações Rápidas (`Olho Daltônico`)**: Inicie daltonização ao vivo e leitura de cores por voz de qualquer tela.
  - **Widget Inicial Jetpack Glance**: Exiba até 4 amostras fixadas, status de calibração e abertura em 1 toque.
  - **Alvo de Compartilhamento Android (`ACTION_SEND`)**: Compartilhe qualquer foto direto para o inspetor calibrado e extrator de superfícies.
  - **Atalhos Estáticos**: Acesso direto a *Lupa de Cor ao Vivo*, *HUD Daltônico* e *Teste Rápido de Resistor*.

---

## Planos Grátis vs. Pro

O CromaTrue oferece dois níveis flexíveis: **Grátis** e **Pro Studio**. Você pode testar todos os recursos do Pro Studio a qualquer momento usando o modo de pré-visualização em Ajustes.

| Recurso | Plano Grátis | Plano Pro Studio (100% no dispositivo) |
| :--- | :---: | :---: |
| Lupa óptica CameraX ao vivo (`1px` / `9px` / `25px` / `64px`) | Sim | Sim |
| Calibração com papel branco em 1 toque (adaptação von Kries) | Sim | Sim |
| Daltonização ao vivo Protanopia / Deuteranopia / Tritanopia (AGSL / ColorMatrix) | Sim | Sim |
| Leitura de cores simples e voz Android TTS offline | Sim | Sim |
| Correspondência CIELAB ΔE2000 (RAL Classic, CSS/Web, famílias de tinta) | Sim | Sim |
| Leituras tabulares HEX, RGB, HSL, OKLCH, CMYK e `L* a* b*` | Sim | Sim |
| Retícula rápida para faixas de resistor e cabos de par trançado | Sim | Sim |
| Amostras locais no Room, pranchas e inspeção offline de fotos | Sim | Sim |
| Segmentação semântica de superfícies no aparelho (`deeplab_v3.tflite` + filtro de brilho/sombra) | — | Sim |
| Paleta dominante CIELAB K-Means de 5 amostras e harmonias de cores | — | Sim |
| Cartões de comparação multi-luz (Luz natural vs. Lâmpada interna ΔE) | — | Sim |
| Estúdio de exportação offline (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | Sim |

---

## Garantia de Privacidade

| Garantia | Flavor `foss` (F-Droid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Rede** | **Zero permissão `INTERNET`** — isolado por design | Usado apenas quando o usuário ativa login opcional ou diagnósticos Firebase |
| **Execução Offline** | **100% offline** para câmera, shaders, TTS, CIELAB e IA TFLite | **100% offline** para câmera, shaders, TTS, CIELAB e IA TFLite |
| **Anúncios e IDs** | **Zero anúncios, zero SDKs de anúncio, zero analytics, zero telemetria** | **Zero anúncios** (`AD_ID` removido); Firebase Analytics/Crashlytics/Remote Config opcionais |
| **Conta e Nuvem** | **Zero login obrigatório** — apenas cofre local Room/DataStore | **Zero login obrigatório** — Google Sign-In e E-mail/Senha opcionais (banco Firestore `chroma-true`) |
| **Fallback sem Câmera** | Funciona sem permissão de câmera com fotos da galeria e amostras | Funciona sem permissão de câmera com fotos da galeria e amostras |

---

## Compilar do Código-Fonte

Requer **JDK 17** e Android SDK Platform **35** (`compileSdk = 35`, `minSdk = 26`).

```bash
# Compilar o APK debug FOSS de código aberto
./gradlew assembleFossDebug

# Executar testes unitários e Robolectric Compose UI do flavor FOSS
./gradlew testFossDebugUnitTest

# Compilar APK release FOSS reproduzível
./gradlew assembleFossRelease
```

Licenciado sob Apache License 2.0 ([`LICENSE`](../../LICENSE)). O modelo embutido `deeplab_v3.tflite` (Apache-2.0) e as 6 fontes (`Atkinson Hyperlegible`, `Space Grotesk`, `JetBrains Mono`, SIL OFL 1.1) são incluídos localmente sem dependências de rede.