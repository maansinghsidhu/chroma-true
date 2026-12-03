# 크로마트루 (ChromaTrue)

**교정된 실시간 카메라 색각 보조, CIELAB 페인트/RAL 매칭 및 온디바이스 표면 팔레트 스튜디오 — 100% 오프라인, 광고 제로.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

패키지 ID: `io.appfactory.chromatruelab` · 최소 SDK: 26 (Android 8.0) · 대상 SDK: 35 (Android 15) · 기술 스택: Kotlin, Jetpack Compose, Material 3, CameraX, Room, Glance, AGSL & TFLite · [개인정보 처리방침](PRIVACY_POLICY.ko.md)

---

## 배포 채널

> 오픈 소스 및 Google Play에서의 마케팅 없는 오가닉 배포를 위해 설계되었습니다.

- **GitHub Releases (서명된 FOSS APK + SHA256)**: Releases에서 재현 가능한 `foss` 빌드를 직접 다운로드할 수 있습니다.
- **F-Droid / IzzyOnDroid**: 독점 바이너리가 없고 `dependenciesInfo`가 제외된 `foss` 플레이버(`DistributionInfo.IS_FOSS = true`)를 사용합니다.
- **Google Play**: 동일한 100% 오프라인 핵심 기능을 제공하는 `play` 플레이버(`DistributionInfo.IS_FOSS = false`)를 사용합니다.

---

## 광학 디자인 및 접근성 정체성

크로마트루는 **광학 정밀 계측기 및 고대비 접근성 스튜디오**로 설계되었습니다([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **편향 없는 무채색 무대**: 다크 모드에서는 교정된 18% 미들 그레이 암실(`#1E1E20`), 라이트 모드에서는 D65 주광 교정지(`#F7F7F5`)를 사용하여 UI로 인한 동시 대비 색상 왜곡을 방지합니다. Material You 색조 적용은 기본적으로 꺼져 있으며 버튼에 한해 선택적으로 활성화할 수 있습니다.
- **도형 병기 ΔE2000 배지**: 색상만으로 구분하지 않고 모든 일치 등급에 고유한 도형 기호를 결합합니다(`● EXACT`, `◆ CLOSE`, `▲ SHIFT`, `✖ DISTANT`).
- **가독성 우선 타이포그래피**: UI 가독성을 위한 **Atkinson Hyperlegible**, 제목용 **Space Grotesk**, 그리고 30fps에서도 수치가 흔들리지 않는 고정폭 숫자(`tnum`) **JetBrains Mono**를 사용합니다.
- **네이티브 Android 슈퍼파워**:
  - **빠른 설정 타일(`색각 도우미 눈`)**: 어느 화면에서나 실시간 색약 보정과 음성 색상 안내를 실행합니다.
  - **Jetpack Glance 홈 위젯**: 고정된 프로젝트 스와치 최대 4개, 조명 교정 상태, 1탭 실행을 제공합니다.
  - **Android 공유 타겟(`ACTION_SEND`)**: 모든 사진을 교정된 검사기 및 표면 추출기로 직접 공유합니다.
  - **정적 앱 바로가기**: *라이브 색상 루페*, *색각 HUD*, *저항 빠른 확인*으로 즉시 이동합니다.

---

## Free vs. Pro Studio 플랜

크로마트루는 **Free**와 **Pro Studio** 두 가지 투명한 티어를 제공합니다. 설정의 미리보기 모드를 통해 언제든지 모든 Pro 기능을 테스트해 볼 수 있습니다.

| 기능 | Free 티어 | Pro Studio 티어 (100% 온디바이스) |
| :--- | :---: | :---: |
| 실시간 CameraX 광학 루페 (`1px` / `9px` / `25px` / `64px`) | 지원 | 지원 |
| 흰 종이 1탭 조명 교정 (von Kries 색순응) | 지원 | 지원 |
| 실시간 제1/제2/제3색약 보정 (AGSL / ColorMatrix) | 지원 | 지원 |
| 쉬운 색상 이름 & 오프라인 Android TTS 음성 안내 | 지원 | 지원 |
| CIELAB ΔE2000 매칭 (RAL Classic, CSS/Web, 페인트 계열) | 지원 | 지원 |
| 고정폭 HEX, RGB, HSL, OKLCH, CMYK 및 `L* a* b*` 수치 | 지원 | 지원 |
| 4밴드 저항 색띠 및 꼬임쌍 배선 확인 레티클 | 지원 | 지원 |
| 로컬 Room 스와치, 프로젝트 보드 및 오프라인 사진 검사 | 지원 | 지원 |
| 온디바이스 시맨틱 표면 분할 (`deeplab_v3.tflite` + 눈부심/그림자 필터링) | — | 지원 |
| 5색 CIELAB K-Means 대표 팔레트 및 색상 조화 제안 | — | 지원 |
| 다중 조명 비교 카드 (주광 vs. 실내 전구 ΔE 이동 경고) | — | 지원 |
| 오프라인 내보내기 스튜디오 (`.svg`, CSS, Compose `Color.kt`, `.ase`, `.pdf`) | — | 지원 |

---

## 개인정보 보호 보장

| 보장 항목 | `foss` 플레이버 (F-Droid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **네트워크 접근** | **`INTERNET` 권한 제로** — 완전한 오프라인 격리 | 사용자가 선택적 로그인 또는 Firebase 진단을 실행할 때만 사용 |
| **오프라인 실행** | 카메라, 셰이더, TTS, CIELAB, TFLite AI 모두 **100% 오프라인** | 카메라, 셰이더, TTS, CIELAB, TFLite AI 모두 **100% 오프라인** |
| **광고 및 광고 ID** | **광고 제로, 광고 SDK 제로, 분석 제로, 원격 측정 제로** | **광고 제로**(`AD_ID` 제거됨); 선택적 Firebase 진단 |
| **계정 및 클라우드** | **가입 불필요** — 로컬 Room/DataStore 저장소 전용 | **가입 불필요** — 선택적 Google / 이메일 백업 (Firestore `chroma-true`) |
| **카메라 미지원 대비** | 카메라 권한 없이도 오프라인 사진 및 샘플 검사 지원 | 카메라 권한 없이도 오프라인 사진 및 샘플 검사 지원 |

---

## 소스에서 빌드하기

**JDK 17** 및 Android SDK Platform **35**(`compileSdk = 35`, `minSdk = 26`)가 필요합니다.

```bash
# 오픈 소스 FOSS 디버그 APK 빌드
./gradlew assembleFossDebug

# FOSS 플레이버 단위 및 Robolectric Compose UI 테스트 실행
./gradlew testFossDebugUnitTest

# 재현 가능한 FOSS 릴리스 APK 빌드
./gradlew assembleFossRelease
```

Apache License 2.0([`LICENSE`](../../LICENSE))에 따라 배포됩니다. 내장된 `deeplab_v3.tflite`(Apache-2.0) 모델과 6종 글꼴(SIL OFL 1.1)은 네트워크 의존성 없이 로컬에 포함됩니다.