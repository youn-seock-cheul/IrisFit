# 🏗️ IrisFit Architecture & Refactoring Completed Document (2026)

이 문서는 **IrisFit 프로젝트 운영 거버넌스 및 표준 관리 가이드(Step 2 개발 문서화 지침)**에 따라, 2026년 대규모 UI 아키텍처 리팩토링 및 킬러 피처(Pro Lounge, 3D 클레이 아트토이 반려견, 다국어 통합) 구현이 완료된 후 작성된 **공식 개발 인계 문서**입니다. 향후 프로젝트 유지보수 및 신규 기능 확장에 참여하는 모든 안드로이드 개발자는 본 문서의 아키텍처 원칙과 표준 규약을 엄격히 숙지하고 준수해야 합니다.

---

## 1. 아키텍처 원칙 및 모듈화 구조 (Architecture Principles)

### 1.1 Single Responsibility & Component Breakdown (단일 책임 및 모듈 분할)
기존의 비대했던 모놀리식 UI 파일들을 철저히 250~300라인 이하의 단일 책임 컴포넌트로 분리하여 가독성과 유지보수성을 극대화했습니다. 탭별로 다음과 같이 파일이 명확히 분리되었습니다.

*   `MainScreen.kt`: 하단 Navigation Bar 관리 및 탭 라우팅 중심 역할.
*   `WellnessHome.kt` (홈 탭): 눈 건강 배터리 게이지, 타임라인 히스토리, 24시간 피로도 분석 대시보드 컴포넌트(`BatteryTrendCard`, `RestHistoryCard` 등) 통합.
*   `GymTab.kt` (눈동자 훈련 탭): 원근 조절(Focus) 및 시선 추적(Smooth Pursuit) 훈련 진입점. (중복된 자가 진단 카드는 제거됨)
*   `SharedGymComponents.kt`: 훈련 모드 2x2 그리드 선택 카드와 공통 아이콘 및 뱃지 UI 컴포넌트 재사용 관리.
*   `CheerTab.kt` (눈송이 응원 탭): 수신함과 송신함 분리, 10초 쿨타임 및 라이브 릴레이 티커 적용된 실시간 응원 시스템.
*   `ProLoungeTab.kt` (Pro 라운지 탭): VIP 멤버십 허브. 상단 멤버십 패스 카드 및 하단 4대 킬러 툴킷(2x2 그리드) 통합 컨트롤 센터 역할.
*   `SettingsTab.kt` (설정 탭): 다국어, 색톤 변경, 헬스 커넥트 연동, 알림 제어 등 앱 설정 통합.

### 1.2 Recomposition 성능 최적화 (Performance)
고빈도 상태 업데이트로 인한 UI 버벅임(Jank)을 방지하기 위해 다음 원칙을 준수합니다.
*   **지연 읽기(Deferred Reading)**: `Canvas` 내의 실시간 애니메이션(`IrisBuddyPuppyCanvas` 등)에 사용되는 변수는 람다 블록 안에서만 읽혀 상위 레이아웃의 리컴포지션을 방지합니다.
*   `derivedStateOf`: 잦은 스크롤 오프셋 변경 등을 관찰할 때 불필요한 렌더링을 막기 위해 파생 상태를 적극 사용합니다.

---

## 2. 킬러 피처 기술 명세 (Killer Features)

### 2.1 [DES-PRO-LOUNGE-01] Pro 라운지 VIP 허브
*   **스마트 VIP 패스 카드**: 구독 상태(`subscriptionState.planType`)에 따라 라이트/다크 모드별 에메랄드 틴트 그라데이션 및 골드 텍스트가 동적으로 반응하는 고급 카드 UI.
*   **VIP 툴킷 모듈화**: 타 탭에 흩어져 있던 기능(안과 자가 검사, 동반자 가족 시스템)과 신규 기능(AI 버디 제어, 24시간 딥 리포트)을 Pro 라운지 한 곳으로 일원화하여 제어 권한 통합.

### 2.2 [DES-AI-BUDDY-01] 3D 클레이 아트토이 반려견 (Iris Buddy)
*   **텍스트 이모티콘 100% 제거**: 텍스트 기호가 아닌 `Canvas`의 베지어 곡선(`Path`)과 `Brush.radialGradient`를 활용한 순수 3D 클레이 입체 조형 렌더링 방식 도입. (입체 광원 및 크림/피치 톤 블러쉬 적용)
*   **자율 행동 엔진 (BehaviorState)**:
    *   `Animatable`과 `FastOutSlowInEasing` 보간을 적용한 화면 전역 부드러운 곡선 유영(Bezier Curve).
    *   배터리 상태에 따른 5대 감정/행동(호기심, 장난, 다가감, 숙면, 경청) 실시간 전환.
    *   `BoxWithConstraints`를 활용하여 디바이스 해상도에 맞춘 동적 안전 구역 계산 및 수동 드래그 기능 결합 (하이브리드 제어).
*   **스무스 등장 연출 (`EntryPhase`)**: 3.5초 딜레이 ➔ 4방향 가장자리 랜덤 출현 ➔ '빼꼼(1.2초) ➔ 안착(2.5초)'의 안무(Choreography) 로직 구현.
*   **음성 제어 (`IrisVoiceManager`)**: Android `TextToSpeech` 기반 6개 국어 지원, 말투 연동(pitch/rate 조정), 무음 모드 매너 정책 준수 기능 탑재.

### 2.3 스마트 로컬 AI 페르소나 엔진 (Fallback)
*   `GeminiNanoCoachManager`를 통해 기기 내 AI 지원 여부(`checkAvailability`)를 자동 판별.
*   미지원 기기(예: S23)일 경우 에러를 띄우지 않고, 현재 배터리, 타임라인, 말투 설정, 국가 언어를 조합해 즉시 응답을 생성하는 **하드코딩 폴백(Fallback) 엔진**으로 지연 없이 작동하도록 이원화 설계.

---

## 3. UX/UI 디자인 시스템 및 다국어(i18n) 표준 관리 (Standardization)

### 3.1 UX/UI 디자인 시스템 엄격 준수 (Design System Enforcement)
*   **하드코딩 금지**: 레이아웃 내 임의의 색상 헥사 코드나 `dp` 여백 사용을 절대 금지하며, 사전에 정의된 `IrisComponents.kt` (`IrisCard`, `IrisCardHeader` 등) 및 `MaterialTheme.colorScheme` 테마 토큰만을 활용합니다.
*   **순수 벡터 아이콘 의무화**: CPO 지침에 따라 텍스트 이모지 사용을 원천 차단하고 `Icons.Rounded` 또는 `Icons.AutoMirrored.Rounded` 등의 Material 3 단색 벡터 아이콘으로 완전히 교체하여 어떤 기기에서도 깨지지 않는 실루엣을 보장합니다.

### 3.2 다국어(i18n) 무결성 보장 원칙 (No Fragmentation)
*   **중앙 집중화**: 새롭게 추가되는 모든 유저 대면 텍스트 리소스는 반드시 `AppLocalization.kt` (또는 관련 분할 파일 `AppLocalizationKo`, `En`, `Ja`, `Es`, `Zh`, `Fr`) 내에 통합 관리되어야 합니다.
*   **6개 국어 동기화**: 단일 언어라도 누락되거나 이모지가 섞여 들어가 다국어가 파편화되는 현상을 방지합니다.
*   **QA 빌드 록(Build Lock)**: 코드를 병합하기 전 반드시 `:app:testDebugUnitTest` (총 115+ 개 항목)를 실행하여 모든 언어 맵의 키 100% 일치 및 포맷(Arguments) 일치 여부가 통과되어야만 배포가 가능합니다. (코드 내 하드코딩된 문자열 발견 시 PR 즉시 Reject)

---

이 문서는 개발팀의 코드 컨벤션과 아키텍처 방향성을 담은 살아있는(Living) 규약 문서입니다. 앞으로의 스프린트 개발 착수 시 본 문서의 원칙을 최우선으로 검토하고, 변경 사항 발생 시 문서를 최신 상태로 갱신해 주시기 바랍니다.