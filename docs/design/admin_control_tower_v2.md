# [상세 설계서] 관리자 모드 컨트롤 타워 v2.0 (Admin Control Tower v2)

- **문서 ID**: `DES-ADMIN-CONTROL-TOWER-02`
- **관련 파일**: `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt`, `GlobalCheerManager.kt`
- **설계 목적**: 관리자 화면 내 중복 버튼 및 중복 스위처 완전 통합, 임시 응원 주입 테스트 기능 명세, Gemini Nano AI 페르소나 기본 지침 사전 표출 및 실시간 수정, 대화 보관기간 설정 모던 다크 UI 구축
- **상태**: `[x]` 현행 스펙 반영, 중복 요소 제거 및 통합 완료, 백엔드 연동 및 실기기(Galaxy S24) 구동 검증 완료

---

## 1. 개요 (Overview)
관리자 모드 컨트롤 타워(Admin Control Tower v2)는 개발자 및 QA 팀이 앱의 핵심 기능(QA 멤버십, 센서 시뮬레이션, 응원 쿨타임/일일제한 리셋, 가상 임시 응원 주입, Gemini Nano AI 페르소나 프롬프트, 대화 보관기간)을 단 하나의 세련된 팝업 다이얼로그에서 제어할 수 있도록 통합한 관리자 전용 제어 센터입니다.

---

## 2. 화면 구조 및 중복 제거 내역 (Consolidated Screen Layout)

### 2.1 중복 요소 정리 내역 (De-duplication Refactoring)
1. **수신 눈송이 큐 초기화 버튼 중복 제거**:
   - 기존 `AdminControlTowerDialog.kt`와 `AdminDebugPanel.kt`에 각각 중복 표출되던 `[수신 눈송이 큐 초기화]` 버튼을 하나로 통합하여 다이얼로그 내 첫 번째 카세트 하단에 **단 1회만 배치**했습니다.
2. **Pro 승격/해제 버튼 중복 제거**:
   - 상단의 단발성 `[이 기기 Pro 승격 / Free 전환]` 버튼을 삭제하고, 하단의 **`AdminDebugPanel` (무료 / Pro Trial / 유료 Pro 스위처)**로 멤버십 통합 제어를 단일화했습니다.

```
┌────────────────────────────────────────────────────────┐
│ 🛡️  IrisFit 관리자 컨트롤 타워 (Admin v2)              │
├────────────────────────────────────────────────────────┤
│ ┌────────────────────────────────────────────────────┐ │  <-- [카세트 1] 센서, 쿨타임, 큐 리셋 & 가상 수신
│ │ 🔋  배터리 15% 위험 상태 강제 적용/원복            │ │
│ │ ⏱️   응원 10초 쿨타임 즉시 리셋                       │ │
│ │ 🔄  일일 응원 보내기/답장 횟수 초기화              │ │
│ │ 🗑️   수신 눈송이 큐 초기화 (대기 중: 0개)            │ │
│ │ 🧪  임시 응원 수신 테스트 허용                     │ │
│ │     [ 📥 가상 임시 응원 1건 즉시 수신하기 ]         │ │
│ └────────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────┐ │  <-- [카세트 2] AI 프롬프트 & 보관기간
│ │ 🤖  Gemini Nano AI 페르소나 지침 설정               │ │
│ │  ┌──────────────────────────────────────────────┐  │ │
│ │  │ You are Lumi, the on-device eye-rest...   │  │ │  <-- 기존 기본 지침 사전 로드/표출
│ │  └──────────────────────────────────────────────┘  │ │
│ │   [ 기본값 복원 ]             [ 지침 저장 ]        │ │
│ │                                                    │ │
│ │ 💬  루미 대화내용 보관기간 설정                     │ │
│ │   [ 3일 ]  [ 7일★ ]  [ 14일 ]  [ 30일 ]  [ 영구 ]   │ │
│ └────────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────┐ │  <-- [카세트 3] 멤버십 티어 통합 스위처
│ │ ⭐️  관리자 QA 멤버십 스위처 (AdminDebugPanel)        │ │      (Pro 상단 중복 버튼 통합 제거완료)
│ │  ○ 옵션 1: 무료 버전 (Free)                        │ │
│ │  ○ 옵션 2: 90일 체험 (Pro Trial + D-day 슬라이더)   │ │
│ │  ○ 옵션 3: 유료 Pro (Host / Member + 동반자 슬라이더) │ │
│ └────────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────┘
```

---

## 3. 상세 비즈니스 로직 및 기능 명세

### 3.1 센서 & 응원 제한 제어 카세트
- **배터리 15% 위험 강제 적용 (`forceDangerBattery`)**: 휘발성으로 배터리 15% 위험 알림 및 센서 수치 시뮬레이션.
- **응원 10초 쿨타임 즉시 리셋 (`resetCheerCooldown`)**: 10초 쿨다운 타이머를 즉시 0초로 초기화.
- **일일 응원 보내기/답장 횟수 초기화 (`resetDailyCheerLimit`)**: 오늘 보낸 횟수, 성장 카운트, 답장 카운트를 0개로 원자적 리셋.
- **수신 눈송이 큐 초기화 (`clearPendingQueueAndInbox`)**: 대기 중인 수신 큐 및 중복 처리 이력을 단 1회의 확인 다이얼로그를 거쳐 초기화.
- **임시 응원 수신 테스트 허용 (`isMockCheerAllowed`) & 가상 임시 응원 주입 (`injectMockReceivedCheer`)**:
  - 스위치를 켜면 테스트용 가상 응원 수신 버튼이 활성화됨.
  - 클릭 시 `GlobalCheerManager.injectMockReceivedCheer()`가 작동하여, 네트워크 없이도 가상의 테스트 응원 메시지 1건을 수신함으로 즉시 유입시켜 UI 및 수신함 테스트를 보장함.

### 3.2 Gemini Nano AI 프롬프트 사전 표출 & 대화 보관기간 카세트
- **기존 기본 AI 페르소나 지침 (Default System Prompt)**:
  ```
  You are Lumi, the on-device eye-rest wellness companion inside IrisFit.
  Strict rules:
  - Never diagnose disease, prescribe medication, or claim medical treatment.
  - Keep responses concise (2-3 sentences), warm, and actionable.
  - Start your answer with one action tag: [ACTION:HAPPY_POP], [ACTION:CHEER], [ACTION:SPARKLE], or [ACTION:ANALYZE_GLASSES].
  ```
- **지침 실시간 저장 및 복원**:
  - 텍스트 입력창에 기존 기본 지침이 미리 채워져 노출되며, 자유롭게 수정한 후 `[지침 저장]` 클릭 시 `PreferencesManager.customGeminiSystemPrompt`에 저장되어 백엔드 AI 응답에 실시간 적용됨.
  - `[기본값 복원]` 버튼 클릭 시 사전 정의된 기본 지침으로 원복.
- **대화 보관기간 칩 (`chatRetentionDays`)**: `3일 / 7일 / 14일 / 30일 / 영구` 칩 선택 ➔ 만료된 채팅 메시지 자동 파기.

### 3.3 단일화된 멤버십 스위처 (`AdminDebugPanel`)
- `Free`, `Pro Trial (1~90일 D-day 조절)`, `Pro Host / Member (동반자 1~3명 조절)` 상태를 1-Tap으로 무제한 자유 전환.

---

## 4. 데이터 및 인프라 연동

*   **관련 클래스**: `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt`, `GlobalCheerManager.kt`, `GeminiNanoCoachManager.kt`
*   **보안 제약사항**: `BuildConfig.DEBUG` 조건 검사를 거치므로 릴리스(Release) 빌드에서는 관리자 코드가 컴파일 오프 처리되어 일반 유저의 오남용을 완벽 차단합니다.
