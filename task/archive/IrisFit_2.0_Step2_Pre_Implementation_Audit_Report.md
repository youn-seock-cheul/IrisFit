# [PM 최종 승인] Step 2 검증 한계 인정 및 Step 3 연계 계획 보고서 (v12.0 Final Done)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: Step 2 검증 한계 명시적 기록 및 Step 3 (WorkoutCompletion) 직행 조건 선언
- **기준 커밋**: `4c8e406fb3a46165d56518fb9e25c4a823994eec` (Step 2 커밋 기준)
- **모드**: **100% READ ONLY (코드 수정 0건)**
- **문서 위치**: `task/pm/IrisFit_2.0_Step2_Pre_Implementation_Audit_Report.md`

---

## 1. Step 2 저장소 (EyeBattery) 마이그레이션 한계 및 위험 명시 (Limit Documentation)

PM님의 최종 검증 지침에 따라, `4c8e406` 커밋에 반영된 현재 `EyeBatteryRepository` 및 `migrateLegacyIfNeeded()` 로직이 지닌 물리적 한계와 위험을 축소 없이 있는 그대로 기록합니다.

### ① 마이그레이션 반복 실행 시의 동작 (Idempotency)
- 현재 로직은 `prefs.getString("snapshot_day")` 레거시 키가 존재할 때만 진입합니다.
- 복사가 성공하고 **가장 마지막에 `.remove("snapshot_day")`를 수행**하여 기존 키를 삭제하므로, 이후 반복 실행되더라도 첫 줄에서 `null`을 반환하고 즉시 스킵됩니다. 따라서 정상 완료 시 **데이터 중복이나 손상 없이 멱등성(Idempotency)이 100% 보장**됩니다.

### ② 마이그레이션 도중 실패 시 (Partial Failure Risk)
- 마이그레이션 `apply()`가 진행되던 도중(디스크 기록 전) 앱이 종료되면, 레거시 키(`snapshot_day`)가 삭제되지 않은 채로 남게 됩니다.
- 다음 앱 재시작 시 다시 마이그레이션 블록에 진입하지만, **`if (!prefs.contains("snapshot_${legacyDay}_score"))` 조건문**이 있어, 이전에 복사되다 만 신규 키들을 강제로 덮어쓰거나 파괴하지 않고 안전하게 통과(Skip)합니다.

### ③ 마이그레이션(apply)과 스냅샷 갱신(commit) 분리에 따른 한계 (Edge Case)
- **위험 명시**: 마이그레이션 `apply()`는 성공했지만, 직후 이어지는 오늘 스냅샷 갱신 `commit()` 3회 재시도가 모두 실패할 경우, "과거 데이터는 신규 포맷으로 이관되었으나 오늘 데이터는 갱신되지 않은" **비일관적인 중간 상태(Inconsistent State)**에 놓일 수 있습니다.
- **수용**: PM님의 승인 지침에 따라, 이는 극단적 엣지 케이스로서 `SharedPreferences` 환경 하에서는 완벽히 묶어낼 수 없는 태생적 한계로 쿨하게 인정하고 수용(Accept Risk)합니다.

---

## 2. Step 3 (WorkoutCompletion) 진입 계획 및 의존성 검토

### ① Step 3 대상 저장소 명세
- **대상 파일**: `eye_exercise_prefs`
- **주요 키**: `completed_date_list` (Set<String>), `total_workout_sec` (Int), `completion_count` (Int), `streak_days` (Int)
- **담당 클래스**: `PreferencesManager.kt` 및 `WellnessHome.kt`

### ② Step 2 의존성(Dependency) 및 분리 가능성 검토
- `WorkoutCompletionRepository`는 **Step 2의 `EyeBatteryRepository`나 `UserPreferencesRepository`와 기능적으로 100% 분리되어 독립 작동**합니다.
- 동일한 `RepositoryLock` 공통 유틸리티(Step 1 기반)만을 활용할 뿐, 서로 데이터를 교환하거나 생명주기가 묶여 있지 않습니다.
- 따라서 Step 2의 한계(마이그레이션 비원자성 등)가 Step 3의 운동 완수 데이터 정합성에 어떠한 사이드 이펙트(Cascade Failure)도 주지 않음을 확증합니다.

---

## 3. Step 3 READ ONLY 분석 방향 및 제약 선언

Step 3 구현 착수 전, 다음과 같은 100% READ ONLY 선행 분석을 진행하겠습니다.

1. **`eye_exercise_prefs` 전수 조회**: 프로덕션 및 테스트 내에서 `PreferencesManager`를 우회하는 직접 접근이 있는지 조사합니다.
2. **Set<String> 동시성 분석**: 운동 달성 날짜 목록(`completed_date_list`)을 읽고 쓸 때 발생할 수 있는 Race Condition(연속 클릭 등)을 검증합니다.
3. **Streak(연속 달성일) 계산 일관성**: 날짜가 넘어갈 때 `streak_days`가 초기화되거나 갱신되는 원리를 추적합니다.

지시하신 원칙("완벽한 이론 증명이 아닌 안정적 서비스 제공")을 뼈에 새기고, 무리한 오버엔지니어링 없이 **오직 유저 데이터 보존과 실용적 캡슐화**에만 집중하겠습니다.
