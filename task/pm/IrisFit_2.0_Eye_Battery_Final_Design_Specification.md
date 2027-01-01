# 📐 [IrisFit 2.0 PM 제출용] Eye Battery 최종 상세 설계서 (v6 최종 완성본)

> **문서 상태**: **2026-12-06 산정 설계 이력** (현재 구현 기준은 아래 2026-12-18 대조 결과 참조)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Eye_Battery_Final_Design_Specification.md`  
> **ASO 문서 권고**: 기존 확정 정책 및 이전 보완 항목을 100% 보존하고, PM 최종 지시 4대 날짜 불변성 및 기술 용어 정정 항목을 보완 추가함.  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **통일 단위 표기 & 워딩 준수**:  
> - **용어 정리**: '화면 사용·휴식 습관 기반 Eye Battery'로 통일 (의료적 피로도 오인 차단)  
> - **기술 용어 정정**: 'I/O 파일 원자성(`AtomicFile`)과 순차 코루틴 비동기 실행(Sequential Coroutine Dispatch)' 구분 적용  
> - **배터리 범위**: `0~100%` / **휴식 보상**: `+12%` / **운동 보상**: `+20%` / **일일 상한**: 각각 `+200%p`  

---

## 현재 소스 구현 확인 — 2026-12-18

현재 구현은 [EyeBatteryEngine.kt](../../app/src/production/kotlin/com/example/myapplication/session/EyeBatteryEngine.kt)와 [GuidedSessionViewModel.kt](../../app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt)에 있습니다. 아래 내용은 현재 코드에서 확인한 동작입니다.

- UsageStats 측정 실패 시 점수는 `UNMEASURED`(`-1`)로 반환됩니다.
- 수면 자료가 없으면 아침 시작 점수는 100입니다. 수면 자료가 있으면 수면 시간과 깊은 수면 비율을 반영해 60~100 범위에서 시작합니다.
- 걸음 수·야외 활동 회복 보너스는 합산 최대 10이며 시작 점수는 100을 넘지 않습니다.
- 가중 화면 사용시간은 15분당 1% 차감합니다.
- 자세 영향은 계산에 포함됩니다: face-down +0.25/분, flat-on-desk +0.15/분(영상·게임 foreground면 flat 회복 제외), handheld -0.25/분, lying-down -0.50/분.
- 휴식 완료는 +12%, 운동 완료는 +20%이며, 기록은 시간순 회복 이벤트로 계산됩니다. 결과 점수는 0~100으로 제한됩니다.

### 2027-01-01 구현 확인 — 오늘의 사용 시간 기준 안내 & 배터리 소모 속도 배지

- **오늘의 사용 시간 계산 기준 안내** (PR #61 `ac62874`, #62 `fefb1f2`, #66 `5f7c4bb`): 홈 카드의 `오늘의 사용 시간` 행에 ⓘ 아이콘을 추가하고, 행을 탭하면 `home_usage_basis_title`/`home_usage_basis_body` 다이얼로그로 기준을 안내합니다. 문구는 오늘 00:00~현재 IrisFit을 제외한 다른 앱의 전경 화면 사용 시간 합산, 이벤트 조회 불가 시 앱별 전경 통계로 대체, 표시값은 실제 화면 사용 시간이며 배터리 감소에는 야간(22:00~05:00)·영상·게임 1.25배 / 소셜 1.1배 가중치 적용, 사용 정보 접근 권한이 없으면 `미측정`입니다. #62에서 `UsageStatsManager` 등 개발 용어를 제거한 쉬운 문구로 다듬었고, #66에서 행 아래 한 줄 캡션(`home_usage_basis_short`)을 삭제하고 라벨+ⓘ 한 줄 세로 정렬로 정리했습니다.
- **배터리 소모 속도 배지 & 1탭 일시정지** (PR #70 `b8d9438`): 홈 카드 헤더 우측의 기기 자세 배지를 `EyeBatteryDrainRate` 라벨 배지(`보통 소모`/`빠른 소모`/`절약 중`/`휴식 중`/`운전·거치 중`)로 교체했습니다. 배지를 1탭하면 `운전·거치 중` 수동 일시정지가 토글되며(`GuidedSessionViewModel.toggleDrainPause`), 일시정지 중에는 가중 화면 사용 시간이 시작 시점 값으로 고정되고 자세 분 기록이 중단됩니다. 해제 시 일시정지 구간의 가중 사용 분은 `excluded_weighted`/`excluded_screen`으로 제외됩니다. 상태 매핑은 `EyeBatteryDrainRate.resolve()`(자세 `FACE_DOWN`→휴식 중, `FLAT`→영상·게임 전경이면 빠른 소모·아니면 절약 중, `TILTED`→빠른 소모, `HAND_HELD_ACTIVE`→영상·게임 전경 또는 야간이면 빠른 소모·아니면 보통 소모, 일시정지 시 항상 운전·거치 중)이며, 배터리 `(i)` 다이얼로그에 `battery_info_drain_hint` 안내를 추가했습니다. `EyeBatteryDrainRateTest` 4개 테스트, 6개 언어 각 1,661키 유지.
- **진행 중(미머지)**: 보행(`Sensor.TYPE_STEP_DETECTOR`) 감지 시 먼지 루미 오버레이를 반투명 레드 톤으로 표시하는 경고는 2027-01-01 기준 PR 진행 중이며 머지되지 않았습니다.

### 2026-12-06 설계 승인 기록과 구현 차이

아래 원안은 100% 고정 시작 및 PoseDelta 제외를 명시하지만 현재 코드와 다릅니다. 이 차이는 문서가 현재 코드와 어긋나 발생한 것이므로 코드 변경 지시로 해석하지 않습니다. 기능을 유지한 상태에서 제품 산식의 목표를 확인하고, 이후 설계 승인과 구현을 함께 맞춥니다.

## 📌 1. 2026-12-06 A안 산정 정책 기록 (당시 확정본)

사용자의 A안 선택 및 당시 PM 정책에 따른 화면 사용·휴식 습관 기반 Eye Battery 설계 기록입니다:

1. **자정 (00:00:00) 초기화**:
   - 매일 자정(00:00:00) 일간 날짜 변경 수신 시 시작 용량을 **`100%`로 고정 초기화**.
   - 전일 측정 최종 점수 및 사용시간을 `eye_battery_measurement_v1` SharedPreferences에 스냅샷으로 안전 보관.
2. **실시간 점진적 화면 차감**:
   - 당일 전경(Foreground) 화면 사용시간에 대해 **15분당 -1.0%** 차감 (`baseDrainPerMin = 1.0f / 15.0f`).
   - 앱 카테고리 가중치(영상/게임 `1.25x`, 소셜 `1.10x`) 및 야간 가중치(22:00~05:00 `1.25x`) 적용.
3. **눈 휴식 완료 보상**:
   - 30초 눈 휴식 완료 시 **`+12%` 회복** (`REST_RECOVERY_PERCENT = 12`).
   - 일일 누적 휴식 보상 상한: **`+200%p`** (`(restCount * 12).coerceAtMost(200)`).
4. **안구 운동 완료 보상**:
   - 안구 운동(3D 행성 궤도 / 안구 체조) 완료 시 **`+20%` 회복** (`TRAINING_RECOVERY_PERCENT = 20`).
   - 일일 누적 운동 보상 상한: **`+200%p`** (`(miniGameCount * 20).coerceAtMost(200)`).
5. **최종 배터리 캡 및 PoseDelta 범위**:
   - 최종 배터리 범위: **`0~100%`** (`coerceIn(0, 100)`).
   - **PoseDelta 자세 보정치**: **`완전 제외`** (`PoseMinutes(0, 0, 0, 0)`).
6. **중복 완료 이벤트 방지**:
   - `CompletionRepository.kt` 내 `sessionId` (UUID v4) 중복 검사를 통해 동일 세션의 중복 로드/저장 차단.

---

## 📌 2. PM 최종 검토 항목 기술 보완 명세

### 2.1 UUID와 recoveryEvents 변환의 1:1 관계 및 식별성 소명
* **`CompletionRecord`에서 `recoveryEvents`로의 1:1 매핑 연관성**:
  - `GuidedSessionViewModel.kt` (lines 170~182) 내 변환 산식:
    ```kotlin
    val recoveryEvents = records.filter { it.completedLocalDate == today }.mapNotNull { record ->
        val t = java.time.Instant.ofEpochMilli(record.completedAtEpochMillis).atZone(zone).toLocalTime()
        val minOfDay = t.hour * 60 + t.minute
        when (record.routineId) {
            "screen_rest" -> Pair(minOfDay, EyeBatteryEngine.REST_RECOVERY_PERCENT)
            "eye_gym", "smooth_pursuit" -> Pair(minOfDay, EyeBatteryEngine.TRAINING_RECOVERY_PERCENT)
            else -> null
        }
    }
    ```
  - `records`는 `CompletionRepository`에서 `distinctBy { it.sessionId }` 중복 검증을 이미 통과한 고유 UUID v4 세션의 목록입니다.
  - `.mapNotNull { ... }` 매핑 함수는 고유 `CompletionRecord` 1개당 `Pair(minOfDay, recoveryPercent)` 1개를 정확히 1:1로 변환 생성합니다.
* **동일 원장 기록의 중복 계산 차단 근거**:
  - `CompletionRepository.save()`에서 동일 UUID v4 저장이 거부되므로 디스크 TSV 원장 상에 동일 세션이 원천적으로 존재할 수 없습니다.
  - `EyeBatteryEngine.calculateBattery()` 내부 시뮬레이션 루프(`for (event in sortedEvents)`)는 `recoveryEvents` 배열을 1회 순차 순회(Single Pass)하므로 계산 과정에서의 중복 반영이 수학적으로 불가능합니다.
* **`List<Pair<Int, Int>>` 구조의 식별성 타당성**:
  - 엔지니어링 검토 결과, 엔트리 유입 지점(`CompletionRepository`)에서 이미 UUID 고유성이 100% 검증되므로, 계산 엔진 내부 순회 루프에서는 메모리 및 가비지 컬렉션(GC) 부하를 최적화하기 위해 경량 `Pair(minOfDay, recoveryPercent)` 구조를 유지하는 것이 가장 효율적이고 타당합니다.

---

### 2.2 기술 용어 정정: AtomicFile 원자성 vs 순차 코루틴 비동기 실행
* **용어 정정 명시**: DB의 트랜잭션 원자성(Transaction Atomicity)과 혼동을 피하기 위해 **'I/O 파일 원자성'과 '순차 코루틴 비동기 실행(Sequential Coroutine Dispatch)'으로 구별 정의**합니다.
* **구별 명세**:
  - **`AtomicFile` I/O 파일 원자성**: 디스크 파일 쓰기 중 전원 차단/OS 킬 발생 시 바이트 파손을 차단하고 `.bak` 파일에서 디스크 파일의 물리적 통합성을 유지하는 레벨.
  - **순차 코루틴 비동기 실행**: `withContext(Dispatchers.IO) { repository.save(record) }` 디스크 쓰기가 `true`를 반환한 비동기 지점 이후에만, 코루틴 수신 스레드 상에서 `records` StateFlow 업데이트 및 `BitmapWidgetProvider` 위젯 방송이 순차 실행되어 디스크와 UI 간 상태 일관성을 유지하는 구조.

---

### 2.3 시스템 날짜 과거 변경 및 스냅샷 불변성 명확화

1. **과거 날짜 변경 시 이미 확정된 스냅샷 덮어쓰기 금지 규칙**:
   - 사용자가 시스템 시각을 과거(예: `2026-12-01`)로 이동할 경우, `EyeBatterySnapshotStore.save()`는 대상 날짜 키에 대한 **이미 확정된 역사적 스냅샷(`isHistoricalConfirmed`) 존재 여부를 검사**합니다.
   - 이미 과거 자정을 지나 확정 보관된 스냅샷 키가 존재할 경우 **기존 확정 기록을 절대로 덮어쓰지 않고 쓰기를 거부 차단**합니다.
2. **과거 이동 후 원래 날짜로 복구 시 확정 스냅샷 보존**:
   - 날짜를 과거로 변경했다가 다시 원래 당일 날짜(예: `2026-12-06`)로 복구할 경우, SharedPreferences 내 날짜 키별 엔트리(`snapshot_2026_12_06_score`)가 그대로 독립 보존되어 있으므로 `readToday()`가 원래 당일 상태를 100% 동일하게 로드하여 확정 스냅샷이 손실되지 않습니다.
3. **확정된 과거 날짜의 '진행 중' 상태 재오픈 금지 정책**:
   - 한번 자정(23:59:59)을 경과하여 확정 보관된 과거 날짜는 **영구적 확정 상태(Permanently Sealed State)**로 고정됩니다.
   - 시스템 시각을 과거로 되돌리더라도 확정된 과거 기록이 '당일 진행 중(Ongoing)' 상태로 다시 오픈되거나 재계산되지 않습니다.

---

## 📌 3. 기존 테스트 실행 로그 및 검증 증거 요약

1. **115개 JVM 단위 테스트 (100% PASS)**:
   - **근거 파일**: `app/build/test-results/testDebugUnitTest/*.xml` (25개 XML 결과 파일)
   - **실행 결과**: 115개 test cases 전수 통과 (Failures: 0, Errors: 0, Skipped: 0)
2. **Release Manifest 경계 검증 (PASS)**:
   - **근거 파일**: `./gradlew app:verifyReleaseBoundary` 실행 로그
   - **실행 결과**: Release Manifest 내 prohibited overlay permissions/services 0건 확인.
3. **상용 아티팩트 빌드 검증 (SUCCESS)**:
   - **근거 파일**: `app/build/outputs/apk/release/app-release.apk` (44.45 MB, SHA-256 `01a92b7e...`) & `app/build/outputs/bundle/release/app-release.aab` (26.32 MB, SHA-256 `074e6498...`).
4. **S-01 ~ S-24 회귀 테스트 실행 매트릭스**:
   - `S-01 ~ S-13`: Local JVM Unit Test & 로컬 정밀 시뮬레이터 실증.
   - `S-14 ~ S-15`: Android 17 AVD 에뮬레이터 `UiFollowupTest.kt` Compose UI 스모크 실증.
   - `S-16 ~ S-23`: Galaxy S23 (Android 16) 실기기 오프라인 스모크 실증.
   - `S-24`: Release 빌드 CLI 아티팩트 검증.

---

## 📌 4. 홈 화면 UI 및 사용자 안내 방식

1. **Eye Battery 메인 카드**:
   - 화면 사용·휴식 습관 기반 Eye Battery 잔량(0~100%), 4단계 상태 뱃지(🟢 `OPTIMAL`, 🟡 `CAUTION`, 🟠 `WARNING`, 🔴 `DANGER`, ⚪ `UNMEASURED`), 전경 사용시간, 30초 휴식(+12%)/훈련(+20%) 퀵 스파크 버튼 배치.
2. **신체 및 수면 웰니스 참고 카드**:
   - Eye Battery 메인 카드 하단에 독립 배치되며, 총 수면 시간, 깊은 수면 비율(%), 걸음 수, 야외 활동 시간을 참고 정보로 시각화.
3. **인앱 정보 공개 안내**:
   - `UsageAccessDisclosureDialog`를 통해 "전경 화면 사용시간 기반 눈 피로도 연산" 목적을 명확히 고지.

---

## 📌 5. Google Play 정책 및 개인정보 고려사항

1. **`PACKAGE_USAGE_STATS` (Special App Access)**:
   - Play Console 제출 시 앱 전경 사용시간 측정 목적 선언 및 인앱 공개 다이얼로그(`UsageAccessDisclosureDialog.kt`) 연결.
2. **Health Connect Policy**:
   - `READ_SLEEP`, `READ_STEPS`, `READ_EXERCISE` 권한 사용 시 `HealthConnectRationaleActivity`를 통한 사용자 명시적 옵트인 동의 준수.
3. **100% 온디바이스 개인정보 보호**:
   - 사용자의 화면 사용시간, 수면, 걸음 수 데이터를 외부 서버로 전송하지 않고 100% 기기 내부에서만 처리함.

---

## 📌 6. 변경 예상 파일 및 작업 범위 보고 (구현 착수 승인 대기)

1. **수정 예정 파일 (구현 승인 시)**:
   - `app/src/production/kotlin/com/example/myapplication/session/EyeBatteryEngine.kt` (수면/활동 인자 분리)
   - `app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt` (수면 소급 재산정 차단 및 웰니스 State 분리)
   - `app/src/production/kotlin/com/example/myapplication/ui/WellnessHome.kt` (웰니스 참고 카드 UI 배치)
2. **보존 대상 (변경 절대 금지)**:
   - `guided_sessions_v1.txt` 원장 및 SharedPreferences 9개 파일
   - `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt`, `FamilySubscriptionDialog.kt`

---

## 🛑 PM 최종 구현 승인 대기 고지

본 **'Eye Battery 최종 상세 설계서 (v6 최종 완성본)'**를 PM 제출용으로 보완 작성했습니다.

**현재 100% READ ONLY 상태를 철저히 준수하고 있으며, 본 최종 상세 설계서에 대한 PM 확정 승인 및 사용자의 별도 구현 시작 승인이 부여될 때까지 어떠한 소스 코드 수정, 파일 삭제·이동, Gradle 변경, Git commit/push도 진행하지 않고 대기하겠습니다.**
