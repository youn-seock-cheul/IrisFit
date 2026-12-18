# IrisFit 애플리케이션 아키텍처 및 데이터 흐름 (Architecture & Data Flow)

본 문서는 앱의 전체 코드 구조와 외부 연동(Firebase, Health Connect, Billing) 데이터의 흐름을 단일 문서로 정의합니다. 과거에 파편화되었던 다수의 설계서를 하나로 통합한 현행 기준(SSOT)입니다.

---

## 1. 코드 아키텍처 (MVVM & 모듈화)

IrisFit은 철저한 단일 책임 원칙(SRP)과 낮은 결합도를 목표로 **MVVM 패턴**을 기반으로 컴포넌트를 분리했습니다.

### 1.1 주요 패키지 구조
*   **`com.example.myapplication.data`**: 로컬 데이터 관리
    *   센서 감지(가속도, 자이로 등)
    *   `SharedPreferences` 기반 설정 유지 (예: `RelayPreferences`)
    *   세션 타이머 (`AppSessionTimer`)
*   **`com.example.myapplication.session`**: 핵심 비즈니스 로직
    *   눈 건강 배터리 계산 엔진 (`EyeBatteryCalculator`)
    *   UI 상태를 책임지는 뷰모델 (`GuidedSessionViewModel`)
    *   자동 번역 및 듀얼 파이프라인 관리 (`AppLocalization`)
*   **`com.example.myapplication.service`**: 백그라운드 / 오버레이 서비스
    *   눈 운동 유도 등을 위한 Floating 오버레이 (`IrisBuddyOverlayService`)
    *   FCM 수신을 위한 Firebase Service (`IrisFitFirebaseMessagingService`)
*   **`com.example.myapplication.ui`**: Jetpack Compose 기반 독립 모듈화 UI
    *   카드형 모듈들: `CommunityCheerCard.kt`, `BatteryTrendCard.kt`, `GuidedSessionCard.kt` 등
*   **`com.example.myapplication.widget`**: 홈 화면 위젯
    *   배터리 및 통계 요약을 갱신하는 4x2 위젯 하나만 운용 (`IrisFitWidget1Provider`)

---

## 2. 데이터 흐름 (Data Flow)

IrisFit은 원칙적으로 데이터를 로컬(Device)에 보관하며, 선택적 소셜 기능을 사용할 때만 클라우드(Firebase)를 활용합니다.

### 2.1 인앱 데이터 흐름 (Local Data)
1.  **입력 (Sensors & UsageStats)**:
    *   OS가 제공하는 화면 사용 시간(`UsageStatsManager`)과 실시간 기기 자세(`SmartDevicePoseDetector`)를 읽어 들입니다.
2.  **처리 (EyeBatteryEngine)**:
    *   입력된 값을 바탕으로 선형 감소 및 자세 가중치를 연산하여 'Eye Battery' 점수 산출.
3.  **저장 (Storage)**:
    *   활동 기록 및 앱 설정은 암호화되지 않은 기기 내부 전용 공간(`AtomicFile`, `SharedPreferences`)에 직렬화되어 보관됩니다.

### 2.2 Health Connect 데이터 흐름
1.  **권한 획득**: 사용자가 설정 화면에서 Health Connect 인텐트를 호출하여 명시적으로 `READ_SLEEP`, `READ_STEPS` 권한을 허용해야 합니다.
2.  **데이터 조회**: `HealthConnectManager`가 로컬 디바이스의 Health Connect 스토리지에서 수면/걸음 데이터를 조회합니다.
3.  **지표 활용**: 조회된 데이터는 배터리 회복 로직이나 일일 통계 렌더링에만 사용되며 외부로 송신되지 않습니다.

### 2.3 Firebase 소셜 데이터 흐름 (Cheer 기능)
1.  **인증 (Auth)**: 앱 실행 시 Firebase Auth를 통해 '익명 프로필(Anonymous Account)' 생성.
2.  **기록 (Firestore)**: 유저가 다른 익명 유저에게 '응원하기'를 누르면 Firestore의 지정된 Document에 응원(Cheer) 이벤트 쓰기 수행.
3.  **수신 (FCM)**: 수신자 기기에 등록된 FCM 토큰을 통해 Cloud Functions 또는 백엔드(향후)에서 푸시 알림(FCM Message) 발송.
    *   *보안/권한:* Firebase 보안 규칙(Security Rules)을 적용해 인증된 유저만 자신의 문서에 접근/수정할 수 있도록 격리합니다.

### 2.4 Google Play 결제 (Billing) 흐름
1.  Google Play Billing Library를 통해 인앱 구독 상품 정보 로드.
2.  유저 결제 시도 시 Google Play 서버로 통신 및 암호화된 트랜잭션 진행.
3.  클라이언트는 영수증(Token) 상태를 확인하여 Pro 기능(예: 상세 통계)을 개방. 앱 서버 단에서의 민감한 금융 정보 저장은 없습니다.

---

## 3. 동적 리소스 처리 방식
*   **다국어 (AppLocalization)**: `values-ko`, `values-en` 등의 리소스 파일을 1차 캐시로 사용하되, 번역 텍스트가 없는 경우 AICore 또는 로컬 번역 엔진을 통해 포맷 문자를 치환하여 즉석에서 번역.
*   **다이나믹 아이콘**: `AndroidManifest.xml`에 정의된 10개의 `<activity-alias>` 컴포넌트를 `PackageManager`를 이용해 Enable/Disable 하여 사용자의 배터리 상태나 Pro 여부에 따라 런처 아이콘을 런타임에 동적으로 변경합니다.
