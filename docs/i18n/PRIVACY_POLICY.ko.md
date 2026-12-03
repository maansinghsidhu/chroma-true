# 크로마트루 — 개인정보 처리방침

**최종 업데이트:** 2026-12-02 · **패키지 ID:** `io.appfactory.chromatruelab`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 온디바이스 광학 처리 우선
라이브 CameraX 샘플링, 흰 종이 von Kries 색순응 교정, 적/녹/청 색약 보정 셰이더, CIELAB ΔE2000 매칭, 오프라인 TTS 색상 안내 및 DeepLab v3 표면 분할은 **100% 사용자 기기 내에서 실행**됩니다. 카메라 프레임과 검사 사진은 절대 휴대폰 밖으로 전송되지 않습니다.

## 2. 광고 제로 및 광고 ID 제로
크로마트루는 **광고 SDK를 포함하지 않으며** 모든 빌드 변형에서 광고 ID(`AD_ID`)와 AdServices 권한을 명시적으로 제거합니다.

## 3. 오픈 소스 오프라인 모드(`foss` 변형)
오픈 소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases 배포)는 **`INTERNET` 권한 제로**, 분석 도구 제로, Google 서비스 제로를 선언합니다. 저장된 스와치, 프로젝트 보드, 다중 조명 비교 및 JSON/SVG/CSS/ASE/PDF 내보내기 파일은 사용자가 직접 공유하기 전까지 기기 내부에만 머뭅니다.

## 4. 선택적 클라우드 백업(`play` 변형)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일 및 비밀번호로 로그인하면 저장된 스와치와 교정 설정만 격리된 ChromaTrue 클라우드 작업 공간(Firestore 데이터베이스 `chroma-true`)에 백업됩니다. **설정**에서 언제든지 한 번의 탭으로 로그아웃하거나 클라우드 계정과 동기화된 백업을 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
데이터에 대한 모든 제어권은 항상 사용자에게 있습니다:
- **보드** 또는 **설정**에서 스와치를 JSON, SVG, CSS/Compose `Color.kt`, Adobe ASE 또는 인쇄용 PDF로 직접 내보내세요.
- 저장된 스와치를 건드리지 않고 한 번의 탭으로 임시 내보내기 캐시를 지울 수 있습니다.
- 앱 내부에서 클라우드 계정과 동기화된 백업을 영구적으로 삭제할 수 있습니다.

## 6. 광학 정확도 면책 조항
크로마트루는 광학 색상 검사 및 접근성 보조 도구이며, 교정된 분광측색계나 인증된 산업·의료 기기가 **아닙니다**. 주변 조명, 디스플레이 감마 및 카메라 센서 화이트 밸런스가 디지털 측정값에 영향을 주므로 중요한 페인트나 산업용 색상 매칭은 반드시 실물 색상표로 확인하세요.