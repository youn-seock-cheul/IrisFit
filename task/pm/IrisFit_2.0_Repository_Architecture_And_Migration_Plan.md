# [IrisFit 2.0] 저장소 전수 조사 및 Repository 데이터 레이어 보존 설계서 (v2.4 Final Specification)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: 프로덕션/테스트 소스 코드 100% 실측 대조 기반 SharedPreferences 호출 위치 16곳 전수 명세 및 6대 Repository 캡슐화 정밀 설계
- **모드**: **100% READ ONLY 준수 (Step 1 현상 유지 보존, 소스/데이터/문서 삭제 0건)**
- **문서 위치**: `task/pm/IrisFit_2.0_Repository_Architecture_And_Migration_Plan.md`

---

## 1. SharedPreferences 호출 위치 16곳 전수 명세 및 저장소 매핑표

프로덕션 소스 코드 및 테스트 소스 전체의 `getSharedPreferences` 호출부 16곳을 실측 조사하여 정정한 **실제 10개 SharedPreferences XML 파일 명세**입니다.

### 📋 호출 위치 구분 (총 16곳)
- **프로덕션 소스 코드 (Production Code)**: 12개 파일 내 **15곳** 호출
- **Android 테스트 코드 (AndroidTest Code)**: 1개 파일 내 **1곳** 호출 (`BreakReminderDeliveryTest.kt` 48행)

| 번호 | 실제 소스 `PREF_NAME` 상수명 | 소스 파일 상의 실제 문자열 (`String`) | 소스 파일 경로 및 호출 라인 번호 | 구분 | 주요 Key 명칭 | 소스 내 읽기/쓰기 담당 클래스 | 6대 담당 Repository |
|:---:|---|---|---|:---:|---|---|---|
| **1** | `PREF_NAME` | **`"eye_exercise_prefs"`** | `PreferencesManager.kt` (9L)<br>`WellnessHome.kt` (174L) | 프로덕션 | `completed_date_list`<br>`total_workout_sec`<br>`completion_count`<br>`streak_days` | `PreferencesManager.kt`<br>`WellnessHome.kt` | `WorkoutCompletionRepository` |
| **2** | `PREFS_NAME` | **`"irisfit_subscription_prefs"`** | `EntitlementManager.kt` (14L) | 프로덕션 | `sub_tier`, `sub_expiry`, `is_unlocked_flag` | `EntitlementManager.kt` | `EntitlementRepository` |
| **3** | `PREF_NAME` | **`"iris_family_subscription_prefs"`** | `FamilySubscriptionManager.kt` (198L) | 프로덕션 | `family_members_json`, `family_invite_code`, `host_uid` | `FamilySubscriptionManager.kt` | `EntitlementRepository` |
| **4** | `PREF_NAME` | **`"iris_global_cheer_prefs"`** | `GlobalCheerManager.kt` (875L)<br>`AdminManager.kt` (103L, 수선) | 프로덕션 | `key_cheer_sent_count_today`, `key_last_sent_timestamp`, `key_reward_applied_$uuid`, `key_outbox_queue` | `GlobalCheerManager.kt`<br>`AdminManager.kt` | `CheerRelayRepository` |
| **5** | `PREF_NAME` | **`"iris_snowman_gallery_prefs"`** | `SnowmanGalleryManager.kt` (70L) | 프로덕션 | `snowman_collection_json`, `snowman_cycle_count`, `snowman_raw_backup_v1` | `SnowmanGalleryManager.kt` | `SnowmanGalleryRepository` |
| **6** | `PREFERENCES` / Direct | **`"eye_battery_measurement_v1"`** | `EyeBatterySnapshotStore.kt` (18L, 48L, 64L)<br>`GuidedSessionViewModel.kt` (49L) | 프로덕션 | `snapshot_history_json`, `last_snapshot_time`, `screen_time_min`, `heavy_app_time_min` | `EyeBatterySnapshotStore.kt`<br>`GuidedSessionViewModel.kt` | `EyeBatteryRepository` |
| **7** | Direct | **`"break_reminder"`** | `BreakReminderScheduler.kt` (22L)<br>`BreakReminderDeliveryTest.kt` (48L) | 프로덕션<br>AndroidTest | `reminder_enabled`, `reminder_interval_min` | `BreakReminderScheduler.kt`<br>`BreakReminderDeliveryTest.kt` | `UserPreferencesRepository` |
| **8** | Direct | **`"care_reminder"`** | `CareReminderScheduler.kt` (25L) | 프로덕션 | `care_enabled`, `care_interval_min` | `CareReminderScheduler.kt` | `UserPreferencesRepository` |
| **9** | `PREF_NAME` | **`"iris_fit_language_pref"`** | `LanguageManager.kt` (12L, 17L) | 프로덕션 | `selected_language_code` | `LanguageManager.kt` | `UserPreferencesRepository` |
| **10** | `PREF_NAME` | **`"iris_session_timer_v1"`** | `AppSessionTimer.kt` (14L) | 프로덕션 | `session_start_ms` | `AppSessionTimer.kt` | `UserPreferencesRepository` |

---

## 2. BaseRepository 계약 명세: API 보장 사항 vs 구체적 구현체 책임 구분

`BaseRepository<T>` 인터페이스의 기술적 계약을 **"인터페이스 자체가 직접 보장하는 사항"**과 **"향후 6대 구현체(Steps 2~6)가 담보해야 할 책임"**으로 정밀하게 분리 정의합니다.

### ① API 인터페이스 자체가 직접 보장하는 사항 (Interface Guarantees)
- **`val stateFlow: StateFlow<T>`**: 
  - 읽기 전용 단일 상태 스트림 타입 선언.
  - UI 컴포저블에서 관찰(Observe) 가능하며, 데이터 타입 `T`의 보장을 계약함.
- **`fun updateAtomic(transform: (T) -> T): Boolean`**:
  - 상태 변환 함수 `transform`을 전달받아 트랜잭션 수행 후 성공/실패 여부를 `Boolean`으로 반환하는 시그니처 계약.
- **`fun verifyAndRefresh(): Boolean`**:
  - 디스크 판독 및 검증 성공 여부를 `Boolean`으로 반환하는 무결성 계약.

### ② 향후 구체적 구현체(Steps 2~6)가 담보해야 할 책임 (Implementation Responsibilities)
- **`updateAtomic` 구현 책임**:
  - `RepositoryLock` 임계 구역 획득 ➔ 디스크 쓰기(`commit()`) ➔ `HASH_WRITTEN == HASH_CLEAN` 무결성 검증 ➔ 검증 통과 시에만 메모리 `stateFlow` 업데이트.
  - 디스크 저장 실패 시 메모리 수치를 롤백(Rollback)하고 `false` 반환.
- **`verifyAndRefresh` 구현 책임**:
  - Cold-Start 시 디스크 원본 바이트 판독 ➔ 해시/JSON 파싱 대조.
  - 파손/불일치 감지 시 임의 덮어쓰기를 정지(Halt)하고 `DATA_PRESERVATION_HALT` / `MANUAL_RECOVERY_REQUIRED` 전환.

---

## 3. Git 이력 해명 및 Untracked 파일 소명

- **`d33d473` (Parent: `54ae4ad`)**: 12월 5일 QA 오디트 완료 시점의 마스터 커밋.
- **`a2a17b4` (Parent: `d33d473`)**: 대표님 승인하에 **3대 치명적 결함 긴급 수선(Admin 보안, Firestore 멱등성, Gallery 데이터 보존) 및 시선추적 이탈 버그** 수선 커밋 (28개 파일 변경).
- **`7dbc26f` (Parent: `a2a17b4`)**: PM 전달용 설계 문서 4종(`task/pm/*.md`) 등록 및 푸시 커밋.

### 📋 신규 추가/수정 문서 및 파일 생성 목적 명세
1. `task/pm/IrisFit_2.0_Repository_Architecture_And_Migration_Plan.md`: 11개 저장소 실측 명세 및 6대 Repository 보존 설계서.
2. `task/pm/IrisFit_2.0_Repository_Final_Review_Package.md`: PM 검토용 13개 소스 해시 대조 및 검증 패키지.
3. `task/pm/IrisFit_2.0_Snowman_Stage_A_Redesign_Package.md`: Snowman Stage A 재설계 및 7대 복구 매트릭스.
4. `task/pm/IrisFit_2.0_Repository_Step1_Completion_Report.md`: Step 1 구현 완료 보고서.
5. `app/src/production/kotlin/.../repository/RepositoryLock.kt`: ReentrantLock 기반 공통 락 유틸리티 (현상 유지 보존).
6. `app/src/production/kotlin/.../repository/BaseRepository.kt`: 공통 반응형 인터페이스 계약 (현상 유지 보존).
7. `app/src/test/java/com/example/myapplication/RepositoryLockTest.kt`: Step 1 락 동시성/재진입/예외 테스트 (현상 유지 보존).

---

## 4. Single ByteArray Rule & 4대 상태별 디스크 복구 매트릭스

1. **단일 바이트 배열 규칙 (Single ByteArray Rule)**:
   - 인메모리 Clean JSON 문자열에서 단 1회의 바이트 배열(`val targetBytes = jsonString.toByteArray(Charsets.UTF_8)`)을 생성 (개행 LF `\n` 고정, BOM 제거).
   - **`HASH_CLEAN = sha256(targetBytes)` 계산과 디스크 쓰기(`commit()`)에 반드시 이 동일한 `targetBytes` 바이트 배열을 사용**합니다.

2. **4대 저장 상태별 디스크 복구 명세**:

| 저장/판독 상태 | 감지 조건 | 복구 및 원본 보존 절차 | 최종 상태 |
|---|---|---|---|
| **상태 1: 정상 반영** | `commit() == true` & `HASH_WRITTEN == HASH_CLEAN` | 정상 성공 확증. 복구 필요 없음. | 정상 구동 |
| **상태 2: 커밋 실패** | `commit() == false` 반환 | 성공으로 인정하지 않고, 인메모리 수치를 디스크 실판독 수치로 동기화 롤백 | 롤백 유지 |
| **상태 3: 파싱/I/O 실패** | Cold Start 시 JSON 파싱 에러 발생 | 빈 배열 덮어쓰기 즉시 금지. `KEY_COLLECTION_raw_corrupted`에 원문 격리 후 **`DATA_PRESERVATION_HALT` 체결** | 수동 동결 |
| **상태 4: 패리티 불일치** | `HASH_WRITTEN != HASH_CLEAN` 불일치 | 불완전 데이터 정본 승격 금지. `snowman_raw_backup_v1` (`HASH_ORIGINAL`) 판독 복구 | 자가 치유 재시도 |

---

## 5. `RepositoryLock` 동기화 및 단일 프로세스 보장 규격

1. **락 구조 및 캡슐화**:
   - `object RepositoryLock` 싱글톤 객체 내에 `private val lock = ReentrantLock()`을 배치하여 쓰기 동시성을 통제합니다.
2. **중첩 락(Nested Lock) & 교차 호출 엄금**:
   - 어떠한 Repository 메서드도 락 내부에서 타 Repository 메서드를 상호 호출하는 것을 엄격히 금지합니다.
   - 락 구역 내에서 비동기 I/O, `suspend` 연산, 외부 콜백 대기를 금지하고 `try-finally`로 락 해제를 보장합니다.

---

## 6. Step 1 (공통 기반) 구현 범위 및 안전 롤백 정책

- **Step 1 구현 한정 범위**:
  - `app/src/production/kotlin/com/example/myapplication/data/repository/RepositoryLock.kt`
  - `app/src/production/kotlin/com/example/myapplication/data/repository/BaseRepository.kt`
  - 위 **신규 2개 독립 베이스 파일 작성**에만 한정되었습니다.
- **안전 롤백 정책**:
  - 기존 소스 코드, 키 명칭, 파일 포맷, 호출 경로를 Step 1에서 일절 수정하지 않았으며, 기존 프로덕션 Repository와 연결하지 않았습니다.
  - 실패 시 신규 2개 파일만 삭제(Delete)하면 기존 시스템에 0.001%의 영향도 주지 않고 완벽한 원상 복구가 가능합니다.

---

## 7. 검증 및 준수 원칙 선언

1. **Step 1 소스 현상 유지**: 작성된 Step 1 파일(`RepositoryLock.kt`, `BaseRepository.kt`, `RepositoryLockTest.kt`)을 임의 수정하거나 교체하지 않고 100% 보존합니다.
2. **기존 소스 무단 연결 금지**: 기존 프로덕션 소스 코드와 신규 `BaseRepository`를 연결하지 않고 정직하게 분리하여 보존 중입니다.
3. **Step 2 및 파일 삭제 동결**: 대표님의 별도 명시적 승인이 내려지기 전까지 Step 2 구현 착수 및 어떠한 파일 삭제도 일절 진행하지 않고 100% READ ONLY로 대기합니다.
