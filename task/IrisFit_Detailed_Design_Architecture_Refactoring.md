# [DES-ARCH-01] IrisFit Core Architecture & Localization Refactoring Detailed Design

---

## 1. 개요 및 배경 (Overview & Background)

IrisFit 상용화 및 고도화 단계에서 소스 코드 분석 결과, **`AppLocalization` 다국어 구조의 중복 정의로 인한 메모리 낭비 및 유닛 테스트(`AppLocalizationTest`) 실패 현상**과 **`src/main/java` 내 고립된 레거시 UI 소스 파편화**가 관측되었습니다. 본 설계서는 해당 아키텍처 결함을 정밀하게 해결하기 위한 4단계 추적 체계 기반 1단계 상세 설계서입니다.

---

## 2. 주요 개선 스펙 (Key Refactoring Specifications)

### [DES-ARCH-01-A] `AppLocalization` 단일 데이터 소스(Single Source of Truth) 통합
- **AS-IS**: `AppLocalization.kt` (1,946라인) 내부 `object AppLocalization`에 `stringsKo`, `stringsEn`, `stringsJa`, `stringsEs` 맵이 중복 작성되어 있고, `AppLocalizationKo.kt` 등 개별 파일에도 최상위 맵이 선언되어 불일치 및 테스트 실패 발생.
- **TO-BE**: `AppLocalization.kt` 내부의 거대 중복 맵 선언을 모두 제거하고, 언어별 정제 파일(`AppLocalizationKo.kt`, `AppLocalizationEn.kt`, `AppLocalizationJa.kt`, `AppLocalizationEs.kt`, `AppLocalizationZh.kt`, `AppLocalizationFr.kt`)의 최상위 맵을 직접 참조하도록 일원화.
- **추가 확장**: `zh` (중국어), `fr` (프랑스어) 언어 코드 반환 및 fallback 해소.

### [DES-ARCH-01-B] 레거시 고스트 UI 소스셋 격리 및 문서화
- `src/main/java/com/example/myapplication/ui/` 폴더에 남아있는 `WellnessHome.kt`, `AiCoachChatDialog.kt` 등 `sourceSets` 빌드 대상에서 제외된 레거시 소스를 개발 가이드에 명시하여 예외적 유지 방침 확정.

---

## 3. 검증 계획 (Verification Plan)

### Automated Tests
- `./gradlew testDebugUnitTest` 명령을 통해 `AppLocalizationTest`를 포함한 115개 유닛 테스트 100% 그린 패스(Failed 0건) 확인.

### Manual / Structural Audit
- `AppLocalization.kt` 라인 수 1,946라인 ➔ ~40라인으로 98% 경량화 및 메모리 풋프린트 절감 검증.
