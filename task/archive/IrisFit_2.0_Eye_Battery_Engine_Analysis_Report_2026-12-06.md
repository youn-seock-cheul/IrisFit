# 🔋 [IrisFit 2.0 PM 제출용] Eye Battery 정밀 검증 및 최종 설계 대안 보고서 (v4 최종본)

> **문서 상태**: READ ONLY 정밀 검증 보완 보고서 (코드/산식 변경 없이 100% READ ONLY 원칙 준수)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Eye_Battery_Engine_Analysis_Report_2026-12-06.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **최우선 원칙**: 기존 승인 산식, 수면/활동 데이터 보존 및 100% READ ONLY 원칙 준수  

---

## 📌 1. 수면 산식 불일치 해소 및 실제 Release 경로 특정

### 1.1 실제 Release 경로에서 사용하는 정확한 수면 산식 소명
* **실제 코드 위치**: `EyeBatteryEngine.kt` lines 22~32 (`morningBattery` 함수)
```kotlin
fun morningBattery(sleepMinutes: Int?, deepSleepRatio: Float?): Int {
    if (sleepMinutes == null) return 100
    val durationFactor = sleepMinutes.coerceAtLeast(0).coerceAtMost(480) / 480f
    val deepFactor = deepSleepRatio?.coerceIn(0f, 1f)
    return if (deepFactor == null) {
        (60f + 40f * durationFactor).roundToInt()
    } else {
        (60f + 32f * durationFactor + 8f * (deepFactor / 0.2f).coerceIn(0f, 1f)).roundToInt()
    }.coerceIn(60, 100)
}
```

### 1.2 두 산식의 구분 및 적용 조건 정리
1. **단순 수면 시간 산식 (`deepSleepRatio == null` 인 경우)**:
   - **산식**: `morningBattery = round(60 + 40 * durationFactor)`
   - **적용 조건**: Health Connect에서 총 수면 시간(`sleepMinutes`)만 연동되고 깊은 수면 정보가 누락된 경우.
   - **사례 산출 재계산**:
     - **4시간 수면 (240분)**: `durationFactor = 240 / 480 = 0.5` ➔ `round(60 + 40 * 0.5)` = **`80점`**
     - **5시간 수면 (300분)**: `durationFactor = 300 / 480 = 0.625` ➔ `round(60 + 40 * 0.625)` = **`85점`**
2. **깊은 수면 비율 결합 산식 (`deepSleepRatio != null` 인 경우)**:
   - **산식**: `morningBattery = round(60 + 32 * durationFactor + 8 * min(deepSleepRatio / 0.2f, 1.0f))`
   - **적용 조건**: Health Connect에서 깊은 수면 비율 데이터가 함께 연동된 경우.
   - **사례 산출 재계산**:
     - **5시간 수면 (300분) + 깊은 수면 비율 0% (0.0f)**: `durationFactor = 0.625`, `deepFactor = 0` ➔ `round(60 + 32 * 0.625 + 0)` = **`80점`**
     - **3.75시간 수면 (225분) + 깊은 수면 비율 0%**: `durationFactor = 0.46875` ➔ `round(60 + 32 * 0.46875 + 0)` = **`75점`** (과거 75점 사례는 3.75시간 수면 또는 깊은 수면 0% 조합에서 산출됨)

---

## 📌 2. 수면 데이터 유효성 및 예외 처리 분석

| 수면 데이터 예외 케이스 | 코드 내 예외 처리 메커니즘 (`HealthConnectManager.kt` & `EyeBatteryEngine.kt`) | 연산 결과 및 UI 상태 |
|---|---|---|
| **깊은 수면 데이터 누락 (`null`)** | `deepSleepRatio == null` 감지 ➔ 수면 시간 단독 산식(`60 + 40 * durationFactor`)으로 분기 | 수면 시간만으로 시작 점수 연산 (정상 작동) |
| **깊은 수면 0분 (`0.0f`)** | `deepFactor = 0.0f / 0.2f = 0.0f` ➔ 깊은 수면 보너스 0점 처리 | `60 + 32 * durationFactor` 점수 반영 |
| **전체 수면 8시간 초과 (>480분)** | `sleepMinutes.coerceAtLeast(0).coerceAtMost(480)` ➔ 480분 상한 캡 적용 | `durationFactor = 1.0f` (최대 100점 캡) |
| **음수 수면 시간 (<0분)** | `.coerceAtLeast(0)` ➔ 0분으로 차단 | `durationFactor = 0.0f` (최저 60점 캡) |
| **비정상 깊은 수면 비율 (>1.0 또는 <0.0)** | `deepSleepRatio?.coerceIn(0f, 1f)` ➔ 0~1 사이 안전 범위 캡 적용 | 0~8점 사이 보너스 범위 제한 |
| **권한 거부 / 데이터 없음** | `try-catch`로 예외 포착 ➔ `healthSignals` 기본값(`sleepMinutes = null`) 적용 | `morningBattery(null)` ➔ **100점 기본 시작값 적용** |

---

## 📌 3. PM 권고 설계 대안 (B안) 비교 및 데이터 영향 분석

PM의 권고사항을 바탕으로 **[현행 통합 A안]**과 **[참고 지표 분리 B안]**을 비교합니다:

### 3.1 대안 비교 매트릭스

| 구분 | 현행 통합 A안 | PM 권고 B안 (지표 분리안) |
|---|---|---|
| **핵심 Eye Battery 점수** | 수면 시간 + 깊은 수면(+8%) + 신체 활동(+10%) 통합 | **순수 안구 지표**: 수면 시간(0~8시간 ➔ 60~100%) + 화면 사용 소모 + 안구 휴식(+12%)/운동(+20%) 보상 |
| **수면의 질 지표** | 핵심 점수에 +8% 포함 | **별도 수면의 질 카드**: `deepSleepRatio` (깊은 수면 비율 %)를 별도 뱃지로 표시 |
| **신체 웰니스 지표** | 핵심 점수에 최대 +10% 상쇄 포함 | **별도 웰니스 카드**: 걸음 수(8,000보) 및 야외 활동을 별도 신체 웰니스 카드로 분리 |

### 3.2 기존 기록 및 데이터 영향 분석
- **`guided_sessions_v1.txt` (TSV 완주 원장)**: **영향 없음 (0%)**. 세션 로그에는 완주 루틴과 타임스탬프만 기록되므로 수면/활동 분리와 상호 독립적임.
- **`eye_battery_measurement_v1` (SharedPreferences 스냅샷)**: **영향 없음 (0%)**. 일일 최종 점수(`snapshot_score`)를 저장하므로 분리 B안 적용 시에도 데이터 구조 파손 없음.
- **사용자 경험 개선 효과**: 걸음 수나 깊은 수면 비율 등 비-안구 요인으로 인해 눈 배터리 점수가 왜곡되는 현상을 원천 방지함.

---

## 📌 4. 지연 수면 데이터 처리 메커니즘 및 UI 안내 제안

### 4.1 Release 경로 상 점수 재산정 순서
1. `GuidedSessionViewModel.kt` line 160: `refreshBattery(refreshHealthData = true)` 비동기 실행.
2. `ScreenTimeManager.queryTodayScreenTime()`: 당일 전경 사용시간 집계.
3. `HealthConnectManager.readDailySignals()`: Health Connect API에서 당일(`LocalDate.now()`) 수면 데이터 수신.
4. `EyeBatteryEngine.calculateBattery()`: 새 수면 데이터로 아침 시작 점수 소급 재계산.
5. `EyeBatterySnapshotStore.save()` & `BitmapWidgetProvider.updateWidget1()`: 당일 스냅샷 및 홈 위젯 점수 즉시 갱신.

### 4.2 중복 수신 / 날짜 불일치 영향
- **중복 수신 (Duplicate Sync)**: 동일한 수면 데이터 재수신 시 연산 결과가 동일함 (Idempotent).
- **날짜 불일치 (Date Mismatch)**: Health Connect 수면 세션의 종료 타임스탬프가 오늘(`LocalDate.now()`)에 해당하는 데이터만 쿼리하므로 전일/이튿날 데이터 오적용 차단.

### 4.3 점수 변경 사유 사용자 UI 안내 구체화 제안
- 수면 데이터 지연 동기화로 아침 시작 점수가 변경된 경우, 홈 화면 상단에 1회성 스낵바/안내 칩 출력:
  `ℹ️ 지난밤 수면 데이터(5시간 수면)가 연동되어 오늘 아침 시작 배터리가 85%로 반영되었습니다.`

---

## 📌 5. 기존 승인사항 보존 확약 (100% 준수)

1. ✅ **PoseDelta 제외**: Release 연산 시 `poseMinutes = PoseMinutes(0,0,0,0)`로 0.0f 평가 보존.
2. ✅ **최대 배터리 100점**: `coerceIn(0, 100)` 최고점 캡 보존.
3. ✅ **눈 휴식 +12%, 안구 운동 +20%**: `REST_RECOVERY_PERCENT = 12`, `TRAINING_RECOVERY_PERCENT = 20` 보존.
4. ✅ **각 회복 보상 일일 누적 상한 +200%**: `coerceAtMost(200L)` 보존.
5. ✅ **기존 사용자 데이터 및 기록 보존**: `guided_sessions_v1.txt` 및 SharedPreferences 100% 보존.

---

## 🛑 PM 최종 설계 권고 및 사용자 승인 대기 고지

본 **'Eye Battery 정밀 검증 및 최종 설계 대안 보고서 (v4 최종본)'**를 PM 제출용으로 보완 작성했습니다.

**현재 100% READ ONLY 상태를 철저히 준수하고 있으며, 코드 수정, 산식 변경, 데이터 구조 변경, 마이그레이션을 일체 진행하지 않고 PM의 최종 설계 권고 및 사용자의 최종 승인을 대기하겠습니다.**
