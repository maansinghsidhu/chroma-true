# CromaTrue — Política de Privacidade

**Última atualização:** 2026-12-02 · **ID do pacote:** `io.appfactory.chromatruelab`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Processamento Óptico no Dispositivo em Primeiro Lugar
A amostragem ao vivo via CameraX, a adaptação cromática von Kries com papel branco, os shaders de daltonização Protan/Deutan/Tritan, a correspondência CIELAB ΔE2000, a leitura de cores por voz offline e a segmentação de superfícies DeepLab v3 rodam **100% no seu dispositivo**. Quadros de câmera e fotos inspecionadas nunca saem do seu celular.

## 2. Zero Anúncios e Zero IDs de Publicidade
O CromaTrue **não contém SDKs de publicidade** e remove explicitamente o ID de publicidade (`AD_ID`) e permissões de AdServices em todas as variantes.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A versão open-source `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**, zero analytics e zero Google Services. Amostras salvas, pranchas de projeto, comparações multi-luz e exportações JSON/SVG/CSS/ASE/PDF permanecem estritamente no aparelho até que você compartilhe um arquivo exportado.

## 4. Backup Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail e Senha na versão da Google Play, apenas suas amostras salvas e preferências de calibração são salvas em seu espaço isolado do ChromaTrue na nuvem (banco de dados Firestore `chroma-true`). Você pode sair com um toque ou excluir permanentemente sua conta e backups sincronizados a qualquer momento em **Ajustes**.

## 5. Controle de Armazenamento Local e Portabilidade
Você tem controle total sobre seus dados a todo momento:
- Exporte suas amostras como JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE ou PDF imprimível diretamente em **Pranchas** ou **Ajustes**.
- Limpe caches temporários de exportação com um toque sem afetar amostras salvas.
- Exclua permanentemente sua conta na nuvem e backups sincronizados dentro do próprio app.

## 6. Aviso de Precisão Óptica
O CromaTrue é um assistente óptico de inspeção de cores e acessibilidade — **não** um espectrofotômetro calibrado nem um dispositivo industrial ou médico certificado. Luz ambiente, gama da tela e balanço de branco do sensor influenciam leituras digitais; sempre confira combinações críticas de tinta ou indústria com cartelas físicas.