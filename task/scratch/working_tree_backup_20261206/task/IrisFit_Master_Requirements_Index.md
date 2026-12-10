# [Living Master Index] IrisFit 탭 ➔ 카드별 요구사항 및 지속적 누적 관리 대장

- **문서 ID**: `REQ-MASTER-LIVING-02`
- **구조 체계**: **탭(Tab) ➔ 카드(Card) ➔ 세부 요구사항(Requirements)** 3계층 아키텍처
- **목적**: 유저가 새로운 요구사항이나 수정사항을 말씀하실 때마다 해당 탭 및 카드 하위에 실시간 누적 및 기록되어, 토큰 소모를 최소화하고 완벽한 추적성을 보장하는 살아있는(Living) 마스터 대장.

---

## 📌 [운영 규칙 (Operational Rules)]
1. **3계층 구조 준수**: 모든 기능은 **[탭 ➔ 카드 ➔ 세부 요구사항]** 계층 구조 아래에 배치됩니다.
2. **지속적 누적 로그 (Continuous Log)**: 문서 하단의 `[변경 이력 및 신규 요구사항 누적 로그]` 테이블에 날짜별로 기록됩니다.
3. **4단계 추적 연동**: 모든 항목은 상세 설계서(`DES-...`) 및 QA 검증 결과와 1:1로 링킹됩니다.

---

## 🗂️ 1. 탭 & 카드별 요구사항 현황 (Tab & Card Hierarchy)

### 🏠 [TAB-01] 홈 탭 (`HomeTab.kt`)

#### 💳 [CARD-01.1] 눈 건강 배터리 & 시간순 시뮬레이터 카드
- **관련 모듈**: `EyeBatteryEngine.kt`, `GuidedSessionViewModel.kt`, `ScreenTimeManager.kt`
- **세부 요구사항 목록**:
  - [x] UsageStats 기반 실시간 화면 사용 시간 추정 및 가중치 적용 (비디오/게임 1.25배)
  - [x] 15분당 -1.0% 기본 소모율 및 시간순(Time-series) 슬롯별 시뮬레이션
  - [x] 0% 방어(Debt) 및 100% 초과 저축(Surplus) 방지 상하한선 캡
  - [x] 4단계 배터리 메타포 상태 라벨 적용 (`완충` / `보통` / `부족` / `방전`, 4개 국어 지원)
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_PoseDelta_Battery.md`](IrisFit_Detailed_Design_PoseDelta_Battery.md) (`DES-BATTERY-POSE-01`)

#### 💳 [CARD-01.2] 배터리 타임라인 카드
- **관련 모듈**: `RestHistoryCard.kt`
- **세부 요구사항 목록**:
  - [x] 00:00~24:00 30분 단위 배터리 상태 추이 48개 슬롯 바 렌더링
  - [x] 시간 흐름에 따른 소모(초록➔노랑➔주황➔빨강) 및 눈 휴식/훈련에 따른 회복 반등(빨강➔초록) 양방향 동적 변동 반영
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_PoseDelta_Battery.md`](IrisFit_Detailed_Design_PoseDelta_Battery.md) (`DES-BATTERY-POSE-01`)

#### 💳 [CARD-01.3] 기기 자세 감지 배지 및 보정 카드
- **관련 모듈**: `SmartDevicePoseDetector.kt`, `PoseClassifier.kt`, `EyeBatteryEngine.kt`
- **세부 요구사항 목록**:
  - [x] 센서 기반 4가지 기기 자세 감지 (`FACE_DOWN`, `FLAT_ON_DESK`, `HAND_HELD_ACTIVE`, `LYING_DOWN_VIEWING`)
  - [x] 자세별 분당 가중치(PoseDelta) 적용 (엎어둠 +0.25%, 책상위 +0.15%, 핸드헬드 -0.25%, 누워서 -0.50%)
  - [x] 동영상(YouTube)/게임 실행 중 책상 위 놓임(FLAT_ON_DESK) 시 허위 회복 보너스 차단 예외 처리
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_PoseDelta_Battery.md`](IrisFit_Detailed_Design_PoseDelta_Battery.md) (`DES-BATTERY-POSE-01`)

#### 💳 [CARD-01.4] 헬스 커넥트 프로(Pro) 요약 카드 (100% 자동 측정: 수면·걸음·등산·심박수)
- **관련 모듈**: `HealthConnectManager.kt`, `HealthBatterySummaryFormatter.kt`
- **세부 요구사항 목록**:
  - [x] 수면, 걸음 수, 등산 기록 연동 및 평균 심박수(`READ_HEART_RATE`) 100% 자동 측정 연동 (수동 입력 수분 섭취 제외로 UX 결함 원천 차단)
  - [x] Pro 게이트웨이 보안 적용 (무료 유저는 생체 정보 수집 원천 차단 및 비파괴 원칙 준수)
  - [x] 홈 카드 요약 칩에 `지난밤 수면 · 오늘 걸음 · 심박 XX bpm` 100% 자동 생체 지표 상시 노출
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Health_Connect_Pro_Expansion.md`](IrisFit_Detailed_Design_Health_Connect_Pro_Expansion.md) (`DES-HEALTH-PRO-02`)

#### 💳 [CARD-01.5] 눈 피로도 알림 및 홈 팝업 다이얼로그
- **관련 모듈**: `GlobalCheerManager.kt`, `GuidedSessionViewModel.kt`, `HomeTab.kt`
- **세부 요구사항 목록**:
  - [x] 주의 ➔ 경고 전이 시 다정한 톤의 푸시 알림 및 [휴식하러 가기] 액션
  - [x] 경고 ➔ 위험 전이 시 긴급 푸시 경보 및 [원근 조절/시선 추적] 훈련 연동
  - [x] 앱 실행 시 홈 팝업 다이얼로그 (경고/위험 상태 진입 시 세션당 1회 노출, 둥근 다크 서피스 카드 스타일)
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Fatigue_Alert_Scenarios.md`](IrisFit_Detailed_Design_Fatigue_Alert_Scenarios.md) (`DES-ALERT-01`)

---

### 👁️ [TAB-02] 눈동자 훈련 탭 (`GymTab.kt`)

#### 💳 [CARD-02.1] 원근 조절 훈련 카드 (Focus Shift Gym)
- **관련 모듈**: `GymTab.kt`
- **세부 요구사항 목록**:
  - [x] 시선 추적 훈련과동일하게 2x2 그리드 배열로 4가지 세부 모드 노출
  - [x] 4가지 모드 및 벡터 아이콘 연동: 맥동 줌(`ic_ms_all_inclusive`), 빠른 점멸(`ic_ms_bolt`), 피동 리플(`ic_ms_radio_button_unchecked`), 교차 타겟(`ic_ms_target`)
  - [x] 4개 국어(KO, EN, JA, ES) 다국어 명칭 지원
- **상세 설계서 링크**: [`Walkthrough.md`](../Walkthrough.md) 및 개발 이력 참조

#### 💳 [CARD-02.2] 시선 추적 훈련 카드 (Smooth Pursuit Gym)
- **관련 모듈**: `GymTab.kt`, `SmoothPursuitGameScreen.kt`
- **세부 요구사항 목록**:
  - [x] 3D 위성 궤도 모델링 기반 4가지 모드(무한대, 8자, 원형, S자) 2x2 노출
  - [x] 지그재그 키값 대신 `S자` 정품 다국어 번역 키 정상 바인딩
- **상세 설계서 링크**: [`Walkthrough.md`](../Walkthrough.md) 개발 이력 참조

#### 💳 [CARD-02.3] 카메라 거리 측정 자가 검사 카드 (Camera Distance Exam)
- **관련 모듈**: `CameraEyeExamDialog.kt`, `CameraXLiveView.kt`
- **세부 요구사항 목록**:
  - [x] 전면 카메라 40cm 거리 정밀 측정 Calibration (ML Kit FaceDetection 연동)
  - [x] 10단계 반응형 랜드로트 C(Landolt C) 시표 검사 (지수 0.0 ~ 2.0)
  - [x] 검사 완료 시 앱 종료(Crash) 방지 (`IndexOutOfBoundsException` 해결)
  - [x] STAGE 2 최종 결과 리포트 [프리미엄 카드 디자인] 적용 (트로피 배지, +10% 충전 안내)
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Camera_Exam_Result.md`](IrisFit_Detailed_Design_Camera_Exam_Result.md) (`DES-CAMERA-EXAM-01`)

---

### 👑 [TAB-03] Pro 라운지 탭 (`ProLoungeTab.kt`)

#### 💳 [CARD-03.1] 오늘의 눈송이 응원 카드 (Daily Snow Cheer)
- **관련 모듈**: `GlobalCheerCard.kt`, `GlobalCheerManager.kt`, `ic_ms_snowflake.xml`
- **세부 요구사항 목록**:
  - [x] 카드 명칭 및 서브타이틀 일괄 변경: "글로벌 눈 응원 릴레이" ➔ **"오늘의 눈송이 응원" (Daily Snow Cheer)** (4개 국어 현지화 적용)
  - [x] 핵심 범위 축소(Scope Down): 글로벌 매칭/전광판/체인 추적 제거 ➔ 연락처 기반 가입 지인 매칭 & OS 메신저 딥링크 공유 바이럴에 집중
  - [x] 상단 배지 노출 조건 명확화 (`⏳ 대기 중` > `❄️ 보낼 수 있음` > `🎁 오늘 N개 보냄`)
  - [x] 로컬 자정(00:00) 기준 중복 발송 목록 초기화 & 기발송 지인 태그 Dimmed/체크(`[✔️]`) UI 처리
  - [x] 수신자 2슬롯 제어 및 슬롯 초과 시 서버 대기열(Queue) 보관으로 스팸 및 푸시 폭탄 방어
  - [x] 60초 쿨타임 중에도 `[📤 메신저로 친구에게 응원 보내기]` 외부 공유 버튼 상시 활성화 유지 (바이럴 극대화)
  - [x] 수신 & 답장 팝업 모달: `[❤️ 보내주신 따뜻한 응원 정말 고마워요!]` Primary 감사 답장 버튼 1탭 전송 및 슬롯 자동 비우기
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Global_Cheer_Redesign.md`](IrisFit_Detailed_Design_Global_Cheer_Redesign.md) (`DES-CHEER-REDESIGN-01`)

#### 💳 [CARD-03.2] Pro 멤버십 및 1:4 공유 구독 카드
- **관련 모듈**: `ProLoungeTab.kt`, `FamilySubscriptionDialog.kt`
- **세부 요구사항 목록**:
  - [x] 기본 기능(눈 건강 배터리, 화면 사용 통계, 눈 휴식, 글로벌 응원) 평생 무료 안내
  - [x] Pro 전용 기능(원근 조절, 시선 추적, 헬스 연동, 색톤) 안내 및 공유 구독 유도
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Shared_Subscription.md`](task/IrisFit_Detailed_Design_Shared_Subscription.md) (`DES-SUB-01`)

---

### ⚙️ [TAB-04] 설정 탭 (`SettingsTab.kt`)

#### 💳 [CARD-04.1] 건강 데이터 연동 및 배터리 최적화 예외 카드
- **관련 모듈**: `SettingsTab.kt`, `AndroidManifest.xml`
- **세부 요구사항 목록**:
  - [x] 안드로이드 14 헬스 권한(`READ_HYDRATION`, `READ_HEART_RATE`) 매니페스트 선언으로 연동 거부 버그 수정
  - [x] 배터리 최적화 예외(`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) 권한 연동
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Health_Connect_Pro_Expansion.md`](IrisFit_Detailed_Design_Health_Connect_Pro_Expansion.md) (`DES-HEALTH-PRO-02`)

#### 💳 [CARD-04.2] 다국어 및 디스플레이 지원 카드
- **관련 모듈**: `SettingsTab.kt`, `AppLocalization.kt`, `HomeTab.kt` 등
- **세부 요구사항 목록**:
  - [x] 한국어, 영어, 일본어, 스페인어 4개 국어 시스템 언어 자동 추종 지원
  - [x] 갤럭시 Z 폴드 내화면 등 대화면 기기 대비 루트 컨테이너 `Modifier.widthIn(max = 640.dp)` 센터 정렬 최적화
#### 💳 [CARD-04.3] 히든 관리자 모드 (Admin Mode - QA & 스토어 심사관 전용)
- **관련 모듈**: `AdminControlTowerDialog.kt`, `AdminManager.kt`, `SettingsTab.kt`
- **세부 요구사항 목록**:
  - [x] 히든 진입 트리거: 설정 탭 앱 버전 정보 5회 연타 ➔ 🔒 관리자 암호 입력 다이얼로그 팝업
  - [x] 보안 강화: Remote Config 원격 암호(`admin_master_password`, 기본: `IrisFit@2026!`) & 5회 오입력 시 10분 차단 락
  - [x] 관리자 컨트롤 타워 4대 기능: 이 기기 영구 Pro 승격, 배터리 15% 강제 시뮬레이션, 수신 슬롯 초기화, 10초 쿨타임 리셋
  - [x] 휘발성 원복 정책: 배터리 강제 시뮬레이션 등 QA 데이터는 앱 재부팅 시 실제 기기 수치로 100% 자동 원복
  - [x] Google Play Console [앱 액세스] 심사 제출 가이드 작성
- **상세 설계서 링크**: [`task/IrisFit_Detailed_Design_Admin_Mode.md`](IrisFit_Detailed_Design_Admin_Mode.md) (`DES-ADMIN-MODE-01`)

---

## 📈 2. 변경 이력 및 신규 요구사항 누적 로그 (Continuous Accumulation Log)

| 번호 | 날짜 | 탭 ➔ 카드 모듈 | 요구사항 요약 | 반영된 설계서 ID | 상태 |
| :---: | :---: | :--- | :--- | :---: | :---: |
| **#1** | 2026-11-22 | [TAB-02] ➔ [CARD-02.3] 카메라 자가 검사 | 10단계 시표 검사, 결과 프리미엄 카드 UI, 크래시 수정 | `DES-CAMERA-EXAM-01` | 완료 (QA PASS) |
| **#2** | 2026-11-22 | [TAB-01] ➔ [CARD-01.1] 눈 건강 배터리 | 시간순 시뮬레이터, 0%/100% 방어, 2글자 라벨(완충/보통/부족/방전) | `DES-BATTERY-POSE-01` | 완료 (QA PASS) |
| **#3** | 2026-11-22 | [TAB-01] ➔ [CARD-01.3] 기기 자세 감지 | PoseDelta 보정치 적용 및 유튜브/게임 실행 시 책상 위 회복 차단 | `DES-BATTERY-POSE-01` | 완료 (QA PASS) |
| **#4** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 글로벌 응원 릴레이 | 미개봉 편지봉투 흔들림, 읽음/미개봉 카운트 분기, A/B 모드 분리 | Walkthrough 참조 | 완료 (QA PASS) |
| **#5** | 2026-11-22 | [TAB-01] ➔ [CARD-01.5] 피로도 알림 및 팝업 | 상태 전이 푸시 알림 및 홈 팝업 다이얼로그 (친근한 코칭 톤) | `DES-ALERT-01` | 완료 (QA PASS) |
| **#6** | 2026-11-22 | [TAB-01] ➔ [CARD-01.4] 헬스 커넥트 프로 확장 | 수분 및 심박수 연동, Pro 게이트, 요약 상시 노출 | `DES-HEALTH-PRO-02` | 완료 (QA PASS) |
| **#7** | 2026-11-22 | [TAB-04] ➔ [CARD-04.2] 대화면 UI 최적화 | 폴더블 내화면/태블릿 대비 최대 너비 640dp 센터 정렬 | `REQ-MASTER-LIVING-02` | 완료 (QA PASS) |
| **#8** | 2026-11-22 | 전체 탭 ➔ 마스터 대장 개편 | **[탭 ➔ 카드 ➔ 세부 요구사항] 3계층 아키텍처로 정돈** | `REQ-MASTER-LIVING-02` | 완료 (QA PASS) |
| **#9** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 글로벌 응원 릴레이 | **PRD 전면 재설계 (2슬롯 수신함, A/B/C 모드, LIVE 전광판, 릴레이 확산 통계, 눈송이 벡터 아이콘 ic_ms_snowflake 매핑)** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#10** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 글로벌 응원 릴레이 | **[글로벌 랜덤 친구 추천] 클릭 시 기존 태그 교체 처리로 UI 오버플로우 방지** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#11** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 응원 릴레이 MVP | **MVP 경량화 전면 개편 (연락처 지인 매칭, 메신저 딥링크 공유 연동, 발송 시 쿨타임/차감 어뷰징 방지)** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#12** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 응원 릴레이 MVP | **카카오톡 전용 버튼 ➔ OS Native Share Sheet [📤 메신저로 친구에게 응원 보내기] 글로벌 확장 연동** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#13** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **카드 명칭 및 서브타이틀 전면 개편 ("오늘의 눈송이 응원" / "Daily Snow Cheer", 4개 국어 현지화 적용)** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#14** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **BM 분기 (무료 3회 vs Pro 무제한) & 동일 대상 당일 중복 발송 차단 로직 적용** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#15** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **5대 디테일 보완 (상단 배지 조건, 로컬 자정 초기화, 수신 대기열, 외부 메신저 쿨타임 무관 상시 활성화, 기발송 친구 Dimmed+Check UI) 설계서 보완** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#16** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **정식 응원 수신 파이프라인 (대기열 최대 10개/TTL 7일/FIFO, 딥링크 일회성 토큰, 핑퐁 방지 1회성 리액션, Debounce 방어) 3차 개정 완료** | `DES-CHEER-RECEIVE-01` | 완료 (QA PASS) |
| **#17** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **주소록 권한(READ_CONTACTS) 매니페스트 선언 버그 수정, 쿨다운 10초 단축, UI 텍스트 정돈 반영** | `DES-CHEER-REDESIGN-01` | 완료 (QA PASS) |
| **#18** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **상용 정식 스펙 설계 수립 (DB Schema users/cheer_messages, REST API, 배터리 20% 이하 감지, KO 카카오톡 SDK vs 글로벌 Native Share 분기)** | `DES-CHEER-PRODUCTION-01` | 완료 (QA PASS) |
| **#19** | 2026-11-22 | [TAB-03] ➔ [CARD-03.1] 오늘의 눈송이 응원 | **CPO 최종 지침 수용: Firebase 서버리스(Firestore+FCM) 아키텍처, Firestore Security Rules, In-App Disclosure 사전 고지 팝업 반영** | `DES-CHEER-PRODUCTION-01` | 완료 (QA PASS) |
| **#20** | 2026-11-22 | [TAB-04] ➔ [CARD-04.3] 히든 관리자 모드 | **3대 보안 지침 수용 (Remote Config 동적 암호, 5회 10분 락, Play Console 제출가이드, 휘발성 시뮬레이션 원복) 개발 및 배포 완료** | `DES-ADMIN-MODE-01` | 완료 (QA PASS) |
| **#21** | 2026-11-22 | [TAB-01] ➔ [CARD-01.4] 헬스 커넥트 프로 확장 | **수동 입력 수분 섭취량 제외 ➔ 100% 자동 측정 4대 생체 데이터(수면/걸음/등산/심박수)로 고도화** | `DES-HEALTH-PRO-02` | 완료 (QA PASS) |
| **#22** | 2026-11-22 | 전체 탭 ➔ 다국어 전수 감사 | **6개 스크린샷 내 하드코딩 한국어 잔재 및 오매핑 키 전수 추출 ➔ 6개 국어 동적 키 완전 전환 설계 수립** | `DES-I18N-AUDIT-01` | 완료 (QA PASS) |
| **#23** | 2026-11-22 | [TAB-03] ➔ [CARD-03.2] 유저 디렉토리 | **CPO 추가 지침 반영: [사람 찾기] 3요소 행 배치([🔋 45%] 알약 뱃지+닉네임+선택), 배터리 경량 동기화 API, 눈 배터리 공유 프라이버시 ON/OFF 설계 수립** | `DES-USER-DIRECTORY-01` | 완료 (QA PASS) |
| **#24** | 2026-11-22 | [TAB-03] ➔ [CARD-03.2] 유저 디렉토리 | **CPO UX 지침 수용: 타이핑 없는 딥링크 공유, 최근 응원 지인 원탭 등록, #태그 없는 닉네임 부분 일치 검색 설계 수립** | `DES-USER-DIRECTORY-01` | 완료 (QA PASS) |
| **#25** | 2026-11-22 | [TAB-05] ➔ [CARD-05.1] 눈송이 응원 탭 바이럴 고도화 | **CPO 핵심 지침 수용: 3D 눈사람 5단계 빌더 및 쌍방 보상(+15%), 친밀한 1탭 반응/즉석 답장, 바이럴 공유 개발 및 다국어 검증 완료** | `DES-CHEER-VIRAL-01` | 완료 (QA PASS) |
| **#26** | 2026-11-29 | [TAB-04] ➔ [CARD-04.4] 구독 만료 수명주기 | **CPO 최종 2대 체크포인트 반영: 정확한 60일(D-60) 밀리초 산식 고정, Google Play Console 14일 Grace Period & QA 샌드박스 시나리오 동기화 설계 수립** | `DES-SUB-EXPIRATION-01` | 완료 (QA PASS) |
| **#27** | 2026-11-30 | [TAB-05] ➔ [CARD-05.1] 눈사람 아트토이 컬렉션 | **기획 PM 피드백 3종 수용: 6개 국어 전수 매핑, 5/5 수신 눈송이 대기열 보호, PCM 합성 3D 오디오 엔진 반영** | `DES-CHEER-ARTTOY-01` | 완료 (QA PASS) |
| **#28** | 2026-12-01 | 앱 전체 ➔ UI 아키텍처 및 성능 최적화 | **수석 아키텍트 주도 Compose 파일 분할 및 렌더링 성능 리팩토링 (1단계: MainScreen 분할 시작, 기존 기능 100% 보존)** | `REFACTOR-UI-01` | 진행 중 (UI Code Freeze) |
| **#29** | 2026-11-30 | AI 코치 ➔ 아이리(Iri) 메신저 바텀 시트 리뉴얼 | **기획 PM 디렉션 수용: 중앙 Dialog ➔ ModalBottomSheet 개편, 아키텍처 모듈화(3개 컴포넌트 분할), 이모지 제거 및 벡터 아이콘 표준화, 6개 국어 동기화** | `DES-AI-COACH-02` | 개발 완료 (QA PASS) |
| **#30** | 2026-12-04 | AI 코치 ‘루미(Lumi/아이리)’ 아바타 고도화 및 3단계 멤버십 정책 통합 | **[DES-IRISFIT-MASTER-04] CPO 최종 승인 통합 지시서 수용: 4중 레이어 눈망울 아바타(6대 상태 머신), 음성 기상 매니저, 4대 멤버십 상태 배지(MembershipStatusBadge), 관리자 모킹 패널 구현** | `DES-IRISFIT-MASTER-04` | 최종 승인 (개발 지시 하달) |
