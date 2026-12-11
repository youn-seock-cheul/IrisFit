# [IrisFit 2.0] 저장소 전수 조사 및 Repository 데이터 레이어 보존 설계서 (v2.2 Final Specification)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: 기존 감사 자료(9개)와 현재 소스(11개) 대조 및 100% 바이트 무결성 보존 6대 Repository 캡슐화 정밀 설계
- **모드**: **100% READ ONLY 준수 (설계안 제출 전용, 코드 수정 0건)**
- **문서 위치**: `task/pm/IrisFit_2.0_Repository_Architecture_And_Migration_Plan.md`

---

## 1. SharedPreferences 저장소 파일명 전수 대조 및 명칭 정정 (11개 전체)

프로덕션 소스 코드(`getSharedPreferences`) 검색 결과와 과거 문서 간 명칭 표기 차이를 전수 조사하여 확정한 **실제 11개 SharedPreferences 파일의 원본 스키마 및 6대 Repository 매핑표**입니다.

| 번호 | 실제 소스 `PREF_NAME` 상수명 | 과거 감사 문서 표기 (12/05) | 실제 소스 선언 및 사용 위치 | 주요 Key 명칭 | 읽기/쓰기 담당 소스 위치 | 6대 담당 Repository |
|:---:|---|---|---|---|---|---|
| **1** | `eye_exercise_prefs` | `eye_exercise_prefs` | `PreferencesManager.kt` (9L) | `completed_date_list`, `total_workout_sec`, `completion_count`, `streak_days` | `PreferencesManager.kt`<br>`WellnessHome.kt` | `WorkoutCompletionRepository` |
| **2** | `irisfit_entitlements_v1` | `iris_app_entitlements` | `EntitlementManager.kt` (14L) | `sub_tier`, `sub_expiry`, `is_unlocked_flag` | `EntitlementManager.kt` | `EntitlementRepository` |
| **3** | `iris_family_subscription_prefs` | *(과거 누락)* | `FamilySubscriptionManager.kt` (22L) | `family_members_json`, `family_invite_code`, `host_uid` | `FamilySubscriptionManager.kt` | `EntitlementRepository` |
| **4** | `iris_global_cheer_prefs` | `iris_global_cheer_prefs` | `GlobalCheerManager.kt` (888L) | `key_cheer_sent_count_today`, `key_last_sent_timestamp`, `key_reward_applied_$uuid`, `key_outbox_queue` | `GlobalCheerManager.kt`<br>`AdminManager.kt` (수선) | `CheerRelayRepository` |
| **5** | `iris_snowman_gallery_prefs` | `prefs_snowman_gallery` | `SnowmanGalleryManager.kt` (22L) | `snowman_collection_json`, `snowman_cycle_count`, `snowman_raw_backup_v1` | `SnowmanGalleryManager.kt` | `SnowmanGalleryRepository` |
| **6** | `eye_battery_snapshots_v1` | `eye_battery_snapshots_v1` | `EyeBatterySnapshotStore.kt` (18L) | `snapshot_history_json`, `last_snapshot_time` | `EyeBatterySnapshotStore.kt` | `EyeBatteryRepository` |
| **7** | `eye_battery_measurement_v1` | `eye_battery_measurement_v1` | `GuidedSessionViewModel.kt` (49L) | `screen_time_min`, `heavy_app_time_min`, `night_time_min` | `GuidedSessionViewModel.kt` | `EyeBatteryRepository` |
| **8** | `break_reminder` | `break_reminder` | `BreakReminderScheduler.kt` (22L) | `reminder_enabled`, `reminder_interval_min` | `BreakReminderScheduler.kt` | `UserPreferencesRepository` |
| **9** | `care_reminder` | `care_reminder` | `CareReminderScheduler.kt` (25L) | `care_enabled`, `care_interval_min` | `CareReminderScheduler.kt` | `UserPreferencesRepository` |
| **10** | `app_language_prefs` | `app_language_prefs` | `LanguageManager.kt` (12L) | `selected_language_code` | `LanguageManager.kt` | `UserPreferencesRepository` |
| **11** | `iris_session_timer_v1` | *(과거 누락)* | `AppSessionTimer.kt` (6L) | `session_start_ms` | `AppSessionTimer.kt` | `UserPreferencesRepository` |

> [!NOTE]
> **대조 결론**: 
> 1. 과거 12/05 문서의 `prefs_snowman_gallery` 및 `iris_app_entitlements`는 문서 작성 시의 약칭이었으며, 소스 코드 상수는 **`iris_snowman_gallery_prefs`** 및 **`irisfit_entitlements_v1`**임을 확인했습니다.
> 2. `iris_family_subscription_prefs`와 `iris_session_timer_v1` 2개는 소스 전수 조사에서 발굴되어, **실제 프로덕션 내 SharedPreferences 파일 개수는 총 11개**로 확인 완료했습니다.

---

## 2. Git 커밋 이력 (`d33d473` ➔ `a2a17b4`) 및 Untracked 파일 경위

- **HEAD 이동 원본 로그 (`git log d33d473..a2a17b4 --oneline`)**:
  `a2a17b4 feat: Apply Stage 1 P1 hotfixes (Admin security, Firestore idempotency, Gallery data preservation) and Smooth Pursuit navigation fix`
  - 두 커밋 사이에는 **단 1개의 핫픽스 커밋(`a2a17b4`)만 존재**함을 원본 셸 로그로 입증했습니다.
- **21개 Untracked 파일 상태 표**:

| 번호 | Untracked 파일 경로 | 최초 생성 시점 / 계기 | 검증 상태 |
|:---:|---|---|:---:|
| 1~17 | `.scratch/*.py` | 12월 8일 PM 지시 검증 및 목업 스크립트 | **[실기기 미반영 / 로컬 스크립트]** |
| 18~21 | `task/pm/*.md` | 12월 8일 PM 검증 보고서 및 계획서 | **[실기기 미반영 / 검증 문서]** |

---

## 3. Single ByteArray Rule & 5대 실패 상황별 원본 보존 절차

1. **단일 바이트 배열 규칙 (Single ByteArray Rule)**:
   - 인메모리 Clean JSON 문자열을 생성한 후 `val targetBytes = jsonString.toByteArray(Charsets.UTF_8)`로 단 1회의 바이트 배열을 생성.
   - **`HASH_CLEAN = sha256(targetBytes)` 계산과 디스크 쓰기(`commit()`)에 반드시 이 동일한 `targetBytes` 바이트 배열을 사용**합니다. (LF 개행 `0x0A` 고정, BOM 없음).

2. **5대 저장 실패 및 복구 절차**:
   - **쓰기 실패 (`commit() == false`)**: 성공으로 간주하지 않고 메모리 상태를 디스크 실제 판독 상태로 동기화 롤백.
   - **부분 쓰기 및 강제 종료**: `AtomicFile` 사용으로 불완전 `.new` 파일은 자동 파기되고 `.bak` 원본 보존.
   - **Cold Start 읽기 실패 / JSON 구조 파손**: 읽기 실패 시 빈 리스트로 덮어쓰지 않고 `snowman_raw_backup_v1` 및 `KEY_COLLECTION_raw_corrupted`에 원본 불변 보존 후 `DATA_PRESERVATION_HALT` 세팅.
   - **`HASH_WRITTEN != HASH_CLEAN` 불일치**: 정본으로 승격하지 않고, `snowman_raw_backup_v1` (`HASH_ORIGINAL` 보존본)을 읽어와 재복구 시도.
   - **기존 데이터 보존**: 어떠한 저장/복구 실패 상황에서도 유저의 최초 원본 데이터는 삭제되지 않음.

---

## 4. `RepositoryLock` 교착 상태(Deadlock) 및 교차 호출 방지 규격

1. **교차 호출 금지 (No Cross-Repository Calls inside Locks)**:
   - 어떠한 Repository 메서드도 `@Synchronized` 또는 락 임계 구역 내부에서 **타 Repository의 메서드를 상호 호출하는 것을 엄격히 금지**합니다.
2. **단일 프로세스 보장**:
   - `AndroidManifest.xml` 정적 분석 결과 `android:process` 속성이 없으므로 단일 프로세스 JVM 환경이 보장됩니다.

---

## 5. Step 1 (공통 기반) 구현 범위 및 안전 롤백 정책

- **Step 1 구현 한정 범위**: `RepositoryLock` 싱글톤 및 공통 베이스 인터페이스 작성에 한정.
- **안전 롤백 정책**: 기존 키, 포맷, 파일명 변경 0건으로 기존 코드와 100% 호환되며, 실패 시 신규 파일만 제거하여 기존 기능에 0.001%의 영향도 주지 않고 완벽한 원상 복구가 가능합니다.

---

## 6. 6대 Repository 7단계 순차적 구현 로드맵 (7-Step Rollout Plan)

| 단계 | 대상 Repository | 주요 구현 내용 | 성공 완료 조건 (Acceptance Criteria) |
|:---:|---|---|---|
| **Step 1** | **Repository 공통 기반** | 싱글톤 베이스 인터페이스 및 `RepositoryLock` 작성 | 기존 소스 컴파일 성공 및 단위 테스트 100% PASS |
| **Step 2** | **`UserPreferences`<br>`EyeBattery`** | 언어/알림 설정 및 눈 배터리 스냅샷 캡슐화 | 설정 변경 및 배터리 타임라인 렌더링 정상 동작 |
| **Step 3** | **`WorkoutCompletion`** | 운동 완수 기록(`eye_exercise_prefs`) 및 TSV 원장 파일 캡슐화 | 운동 완수 및 연속 달성일(Streak) 수치 보존 확인 |
| **Step 4** | **`Entitlement`** | PRO 구독 권한 및 4인 공유 캡슐화 | 결제 권한 조회 및 넷플릭스 스타일 4인 공유 동작 |
| **Step 5** | **`SnowmanGallery`** | 눈사람 보관함 및 `AtomicFile` 이관 캡슐화 | `snowman_raw_backup_v1` 보존 및 `DATA_PRESERVATION_HALT` 검증 |
| **Step 6** | **`CheerRelay`** | 응원/보상, Outbox 대기열 캡슐화 | 보상 멱등성, `performOutboxCrossAudit` 대조 검증 |
| **Step 7** | **통합 회귀 검증** | 앱 전체 회귀 검증 및 실기기 패키지 출하 테스트 | 119개 유닛 테스트 PASS + 실기기 데이터 유실 0건 |

---

## 7. 검증 및 준수 원칙 선언

1. **지투(Zero-Migration) 유지**: 기존 저장소 키 이름, 포맷, XML 파일 명칭을 100% 동일하게 유지합니다.
2. **100% READ ONLY 대기**: 본 명세서 제출 후 PM 독립 검토 및 대표님의 각 단계별 명시적 구현 승인이 내릴 때까지 소스/데이터 변경 없이 대기합니다.
