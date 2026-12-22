# [상세 설계서] 관리자 모드 컨트롤 타워 v2.0 (Admin Control Tower v2)

- **문서 ID**: `DES-ADMIN-CONTROL-TOWER-02`
- **관련 파일**: `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt`, `SettingsTab.kt` (`BuildConfig.DEBUG` 5탭 진입)
- **통합 대체된 구 문서**: `admin_mode_reset.md`, `ai_coach_lumi_and_admin_v2.md`
- **상태**: `[~]` 3카세트 UI 및 디버그 가드 구현 완료 (**`AdminDebugPanel`의 D-day 및 동반자 수 슬라이더가 미연결 No-op인 버그 확인**)

---

## 1. 개요 (Overview)

개발자 및 QA 팀이 **디버그 빌드(`BuildConfig.DEBUG == true`)** 환경에서 배터리 위험 시뮬레이션, 응원 쿨타임/일일제한/큐 리셋, 가상 응원 주입, Gemini Nano AI 시스템 프롬프트 커스터마이징, 대화 보관기간 설정, 멤버십 티어 전환을 단일 모달에서 제어하는 관리자 전용 컨트롤 타워입니다.

---

## 2. 화면 설계 (`AdminPasswordDialog` & `AdminControlTowerDialog`)

### 2.1 진입 및 인증 (`SettingsTab.kt` → `AdminPasswordDialog`)
* **진입 조건**: `BuildConfig.DEBUG == true`일 때만 설정 탭 하단 앱 버전 행 5회 연속 탭 시 오픈 (Release 빌드에서는 `onClick = null`).
* **인증 UI**: 암호 입력창 + 디버그 전용 자동입력 버튼(`"QA 테스트 암호 자동 입력 (IrisFit@2026!)"`) + 잠금 시 1초 실시간 카운트다운.

### 2.2 3카세트 컨트롤 타워 (`AdminControlTowerDialog.kt`, max `500×640dp`)
```
┌────────────────────────────────────────────────────────┐
│ 🛡️  IrisFit 관리자 컨트롤 타워 (Admin v2)              │
├────────────────────────────────────────────────────────┤
│ [카세트 1] 센서 · 쿨타임 · 큐 · 가상 응원 테스트        │
│  ├─ 배터리 15% 위험 강제 적용 / 원복 (forceDangerBattery)│
│  ├─ 응원 10초 쿨타임 즉시 리셋 (resetCheerCooldown)      │
│  ├─ 일일 응원 보내기/답장 초기화 (resetDailyCheerLimit)  │
│  ├─ 수신 눈송이 큐 초기화 (확인 Dialog, 대기 N건 표시)   │
│  └─ 임시 응원 수신 테스트 스위치 → [가상 응원 1건 주입]  │
├────────────────────────────────────────────────────────┤
│ [카세트 2] Gemini Nano 프롬프트 & 대화 보관기간          │
│  ├─ Multi-line OutlinedTextField (기본 지침 사전 로드)  │
│  │   [ 기본값 복원 ]                    [ 지침 저장 ]    │
│  └─ 보관기간 FilterChip: [3일][7일][14일][30일][영구(0)]│
├────────────────────────────────────────────────────────┤
│ [카세트 3] QA 멤버십 티어 스위처 (AdminDebugPanel)       │
│  ├─ ○ 무료 버전 (Free)                                  │
│  ├─ ○ 90일 체험 (Pro Trial) + D-day 슬라이더 (⚠️ No-op)  │
│  └─ ○ 유료 Pro (Host/Member) + 동반자 슬라이더 (⚠️ No-op)│
└────────────────────────────────────────────────────────┘
```

---

## 3. 데이터 및 보안 설계 (`AdminManager.kt`)

* **암호 검증**: `BuildConfig.DEBUG`가 `false`이면 무조건 `(false, "")` 반환. 입력값 트림 후 `SHA-256` 해시를 `DEBUG_QA_PASSWORD_SHA256`과 비교.
* **잠금 정책**: 연속 5회 실패 시 10분(`LOCKOUT_DURATION_MS = 600_000L`) 메모리 락아웃 (프로세스 재시작 시 초기화).
* **휘발성 QA 상태**: `isSessionAuthenticated`, `forcedBatteryLevel: Int?` (`15` 또는 `null`), `isMockCheerAllowed: Boolean`.
* **영속 저장소**: `eye_exercise_prefs` / `custom_gemini_system_prompt`, `chat_retention_days` (기본 `7`).

---

## 4. 현행 코드 감사 및 결함/개선 과제

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **MEDIUM** | `AdminDebugPanel.kt` | (1) `trialDaysSlider` (`1..90`)와 `companionCountSlider` (`0..3`)가 로컬 Compose `remember` 상태만 변경하고 **`entitlementManager`를 전혀 호출하지 않는 No-op 버그** 존재. (2) 상태 변경 시 `setDebugAdminOverride(true)`를 호출하지 않아 Play Billing 동기화 시 덮어쓰여질 수 있음. |
| **LOW** | `AdminManager.kt` | `toggleProStatus(entitlementManager)` 메서드는 호출부 0건의 데드 코드. |
| **LOW** | `AdminControlTowerDialog.kt` | 내부 디버그 전용 UI이나 대부분 한국어로 하드코딩되어 있음. |
