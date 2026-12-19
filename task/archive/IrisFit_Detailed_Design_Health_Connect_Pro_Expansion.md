# [상세 설계서] 헬스 커넥트 프로(Pro) 확장: 수분 섭취량(Hydration) 및 심박수(Heart Rate) 연동

- **문서 ID**: `DES-HEALTH-PRO-02`
- **관련 페르소나**: ASO & Lead (`@role-aso.md`), Senior Android Dev (`@role-dev.md`), QA Engineer (`@role-qa.md`)
- **대상 모듈**: `HealthConnectManager.kt`, `EyeBatteryEngine.kt`, `WellnessHome.kt`, `AppLocalization.kt`

---

## 1. 📐 상세 설계 (Detailed Design)

### 1.1 배경 및 목적
- 안구건조증 예방에 직결되는 **수분 섭취량(Hydration)**과 전신 피로도를 반영하는 **심박수/스트레스(Heart Rate)** 데이터를 안드로이드 헬스 커넥트(Health Connect)로부터 추가 수신하여 눈 건강 배터리 회복 점수에 정밀 반영합니다.
- **비즈니스 모델(Monetization) 연동**: 기존 정책(`FamilySubscriptionDialog` 및 `EntitlementManager`)에 따라 **헬스 커넥트 연동은 Pro(유료) 전용 기능**입니다. 무료 사용자(Non-Pro)의 경우 생체 정보 연동 기능이 비활성화되며, 관련 생체 데이터는 수집 및 저장되지 않습니다.
- **비파괴 원칙 (Non-Destructive Principle)**: 기존 수면, 걸음 수, 등산(야외활동) 연동 기능은 절대 삭제하거나 변경하지 않고, **새로운 생체 지표(수분, 심박수)를 안전하게 확장(Add-on)**합니다.

### 1.2 UX/UI 자연스러운 노출 방식 (Home Tab Integration)
1. **프로 사용자 (Pro Unlocked + 연동 완료 시)**:
   - 홈 화면의 `EyePedometerCard` 하단 건강 요약 칩(`health_battery_summary`)에 기존 수면/걸음 외에 **수분 섭취량(예: `물 1.2L`)**과 **안정시 심박수(예: `심박 72bpm`)**가 자연스럽게 한 줄 칩 형태로 추가 노출됩니다.
   - 예시 텍스트: `지난밤 수면 7시간 · 걸음 8,000보 · 수분 1.2L · 심박 72bpm (회복 +8%)`
2. **무료 사용자 (Free / Non-Pro)**:
   - 헬스 커넥트 연동 영역에 **`🔒 Pro 전용 기능`** 뱃지가 표시되며, 클릭 시 페이웨이(Paywall)로 유도됩니다.
   - 유료 결제가 이루어지지 않은 상태이므로 **어떠한 생체 정보도 로컬에 수집되거나 백그라운드에서 조회되지 않습니다.** (프라이버시 및 비즈니스 모델 완벽 방어).

---

## 2. 🏗️ 개발 문서 및 주의사항 (Developer Instructions & Non-Destructive Guidelines)

### 2.1 개발자 필독 주의사항 (`@role-dev.md`)
- **⚠️ 절대 기존 기능 삭제 금지**: 기존 `READ_SLEEP`, `READ_STEPS`, `READ_EXERCISE` 권한 및 관련 산식(`morningBattery`, `activityBonus`)은 1코딩도 손상시키지 않고 그대로 유지해야 합니다.
- **신규 권한 추가 (`HealthConnectManager.kt`)**:
  - `android.permission.health.READ_HYDRATION` (수분 섭취량)
  - `android.permission.health.READ_HEART_RATE` (심박수)
- **Pro 게이트웨이 검증**:
  - `EntitlementManager.isHealthConnectUnlocked()`가 false인 경우, 헬스 커넥트 API 호출을 원천 차단하고 생체 데이터를 0으로 처리합니다.

---

## 3. 🔍 QA 검증 계획 (Verification Plan)
1. **무료 사용자 테스트**: Non-Pro 상태에서 헬스 커넥트 메뉴 진입 시 Pro 잠금 상태 확인 및 생체 데이터 수집 차단 검증.
2. **프로 사용자 테스트**: Pro 구독 상태에서 수분(Hydration) 및 심박수(Heart Rate) 데이터가 정상 동기화되어 배터리 회복 점수에 올바르게 반영되는지 확인 (`115 passed` 테스트 유지 및 신규 테스트 추가).
