# 💾 IrisFit 2.0 Data Preservation and Migration Plan (데이터 보존 및 마이그레이션 보완 계획서 v2)

> **문서 상태**: READ ONLY 전수 감사 2차 추가 보완 완료  
> **기준 일자**: 2026-12-05  
> **핵심 원칙**: 기존 사용자 데이터 100% 보존, 오프라인 완전성 보장, `AtomicFile` 정확한 보장 범위 명시, Firebase 및 TSV 오류 격리 수립  

---

## 📌 [코드 확인 사실] 1. 데이터 저장 매체 및 시나리오별 보존 분석

### 1.1 저장 매체 매핑 표

| 데이터 종류 | 저장 매체 | 파일명 / SharedPreferences 키 | 주요 보존 항목 |
| :--- | :--- | :--- | :--- |
| **완주 원장 로그** | 원자적 파일 (`AtomicFile`) | `files/guided_sessions_v1.txt` | 30초 휴식, 눈 운동 완주 기록 (`sessionId`, `completedAtEpochMillis`, `completedLocalDate`, `routineId`, `routineVersion`, `plannedDurationSeconds`, `confirmation`) |
| **눈 배터리 스냅샷** | SharedPreferences | `eye_battery_measurement_v1` | 당일 측정 날짜, 점수, 사용 시간 분, 헬스연동 여부 (`snapshot_day`, `snapshot_measured`, `snapshot_score`, `snapshot_screen_minutes`, `health_connect_enabled`, `last_fatigue_status`) |
| **사용자 환경설정** | SharedPreferences | `prefs_eye_overlay` | 닉네임, 온보딩 완료 여부, 루미 화면 좌표 (`lumi_pos_x`, `lumi_pos_y`), 운동 스트릭 카운트, 음성/TTS 토글, 색톤 선택 |
| **휴식/케어 알림** | SharedPreferences | `break_reminder`, `care_reminder` | 휴식 주기(분), 아침/저녁 알림 시각, 알림 활성화 여부 |
| **눈사람 컬렉션** | SharedPreferences | `prefs_snowman_gallery` | 눈사람 수집 해금 ID 리스트 (`unlocked_snowmen`) |
| **구독 및 인앱 권한** | SharedPreferences | `iris_app_entitlements` | Pro 활성화 여부 (`is_pro_active`), 만료 시각, 트라이얼 사용 여부 |
| **색톤 / 마커 설정** | 파일 저장소 | `appearance_v1.txt`, `marker_preferences_v1.txt` | 선택된 색톤 (`selected_color_tone`), 마커 속도/범위 스텝 |

---

### 1.2 사용자 행동 시나리오별 데이터 보존 영향 분석

1. **앱 업데이트 시 (App Update)**:
   - Android OS 특성상 앱 버전을 덮어씌워 업데이트(`versionCode` 상향)하더라도 `/data/data/com.eyeoverlay.app/` 내부 데이터(`filesDir`, `shared_prefs`)는 **100% 그대로 보존**됩니다.
   - `AppVersionManager.kt`는 `last_app_version_code` 키를 감지하여 기존 설정을 초기화하지 않고 신규 키에 대해서만 기본값을 제공합니다 (Soft Migration).
2. **앱 삭제 후 재설치 시 (App Uninstall & Reinstall)**:
   - `AndroidManifest.xml`에 `android:allowBackup="false"`로 설정되어 있으므로, 사용자가 앱을 삭제하면 기기 내 데이터가 **100% 손실**됩니다.
   - 2.0 버전에서도 오프라인 단일 기기 앱이므로 앱 삭제 시 데이터 손실은 불가피하며, 필요한 경우 수동 파일 내보내기/불러오기 기능을 제공해야 합니다.
3. **기기 변경 시 (Device Migration)**:
   - 백엔드 서버 동기화가 없는 오프라인 모델 특성상 기기 변경 시 데이터가 자동으로 전송되지 않습니다. 

---

## 📌 [코드 확인 사실] 2. SharedPreferences 전수 키 목록 대조 및 완주 규격

### 2.1 SharedPreferences 10개 저장소 전수 키 대조표

1. `eye_exercise_prefs` (`PreferencesManager.kt`, `WellnessHome.kt`):
   - `user_level` (Int), `user_exp` (Int), `has_calibrated` (Boolean), `key_notifications_enabled` (Boolean)
   - `calib_center_x`, `calib_center_y`, `calib_tl_x`, `calib_tl_y`, `calib_tr_x`, `calib_tr_y`, `calib_bl_x`, `calib_bl_y`, `calib_br_x`, `calib_br_y` (Float)
   - `ocular_speed`, `ocular_accom`, `ocular_field` (Int), `chat_history` (String), `track_mode_index` (Int)
   - `is_dms_enabled` (Boolean), `is_exercise_enabled` (Boolean), `user_nickname` (String), `user_tag_code` (String)
   - `is_onboarding_completed` (Boolean), `share_battery` (Boolean), `user_emoji` (String), `user_goal` (String)
   - `user_cheer_count` (Int), `last_buddy_dismiss_time` (Long), `is_tts_enabled` (Boolean), `ai_tone` (String)
   - `lumi_pos_x`, `lumi_pos_y` (Float), `is_lumi_voice_wake_up_enabled` (Boolean), `lumi_interaction_count` (Int)
   - `lumi_workout_completed_count` (Int), `lumi_intimacy_score` (Int), `lumi_first_met_time` (Long), `last_app_version_code` (Int)
2. `eye_battery_measurement_v1` (`EyeBatterySnapshotStore.kt`, `GuidedSessionViewModel.kt`):
   - `snapshot_day` (String), `snapshot_measured` (Boolean), `snapshot_score` (Int), `snapshot_screen_minutes` (Int)
   - `health_connect_enabled` (Boolean), `last_fatigue_status` (String)
3. `break_reminder` (`BreakReminderScheduler.kt`):
   - `break_reminder_interval_minutes` (Int), `break_reminder_enabled` (Boolean), `last_scheduled_time` (Long)
4. `care_reminder` (`CareReminderScheduler.kt`):
   - `morning_care_hour`, `morning_care_minute` (Int), `evening_care_hour`, `evening_care_minute` (Int)
   - `morning_care_enabled`, `evening_care_enabled` (Boolean)
5. `prefs_snowman_gallery` (`SnowmanGalleryManager.kt`):
   - `unlocked_snowmen` (Set<String>)
6. `iris_app_entitlements` (`EntitlementManager.kt`):
   - `is_pro_active` (Boolean), `pro_expiration_timestamp` (Long), `trial_start_timestamp` (Long), `trial_used` (Boolean), `entitlement_source` (String)
7. `iris_global_cheer_prefs` (`GlobalCheerManager.kt`, `AdminManager.kt`):
   - `last_cheer_send_timestamp` (Long), `saved_cheer_cards` (String), `admin_forced_battery_level` (Int)
8. `app_language_prefs` (`LanguageManager.kt`):
   - `selected_language` (String)
9. `app_session_timer` (`AppSessionTimer.kt`):
   - `session_start_time` (Long)
10. 커스텀 파일Preference (`ColorTonePreferences.kt`, `MarkerPreferences.kt`):
   - `appearance_v1.txt`: `selected_color_tone`
   - `marker_preferences_v1.txt`: `marker_speed_step`, `marker_range_step`

---

### 2.2 완주 원장 규격 (`guided_sessions_v1.txt`)
- **포맷**: UTF-8 탭 구분자 TSV 포맷 (`v1` 헤더 고정)
  ```
  v1
  <sessionId>\t<completedAtEpochMillis>\t<completedLocalDate>\t<routineId>\t<routineVersion>\t<plannedDurationSeconds>\t<confirmation>
  ```

---

## 📌 [개발자 판단 & 향후 제안 사항] 3. TSV 파싱 오류 격리·백업·복구 방안

단순 Skip 시 발생할 수 있는 데이터 유실을 방지하기 위해 **3단계 손상 격리 및 원장 복구 정책**을 도입합니다:

1. **1단계: 손상 라인 격리 (Line Isolation)**:
   - 파싱 중 무효한 라인(컬럼 부족, UUID/포맷 오류) 발견 시, 해당 라인을 무조건 버리지 않고 `guided_sessions_corrupted.log` 파일에 격리 기록합니다.
   - 정상 라인은 100% 로드하여 데이터 활용성을 보존합니다.
2. **2단계: `AtomicFile` .bak 백업 스냅샷 자동 복구**:
   - TSV 원장 파일 읽기 시 파일 전체가 0바이트이거나 구조가 완전히 훼손된 경우, `AtomicFile` 쓰기 직전 자동 보관된 `.bak` 백업 스냅샷에서 원상 복구를 즉시 시도합니다.
3. **3단계: 자체 치유 및 수동 내보내기/불러오기**:
   - 격리 파일(`guided_sessions_corrupted.log`)을 자가 치유(Self-Healing) 유틸리티를 통해 복구 가능한 행에 한해 원장에 재합병(Re-merge)합니다.
   - 설정 화면에서 "TSV 기록 내보내기/가져오기" 백업 기능을 제공하여 기기 간 수동 이전 및 완전 복구를 지원합니다.

---

## 📌 [개발자 판단 & 향후 제안 사항] 4. Firebase 서버 데이터 보존·삭제·복구 종합 관리 계획

Firebase 기능 축소 및 제거 시, 서버 데이터를 **유형별로 구분하여 체계적으로 관리**합니다:

| 데이터 분류 | 대상 컬렉션 / 항목 | 보존 기간 | 삭제 의무 및 파기 규정 | 향후 복구 가능성 |
| :--- | :--- | :--- | :--- | :--- |
| **1. 개인 식별 및 소셜 데이터** | `users`, `cheer_cards`, `community_relays` | 서비스 종료 통지 후 **최대 30일** | 개인정보보호법에 의거 30일 유예 후 Firebase Admin SDK / Cloud Functions 파기 스크립트로 **영구 파기** | 30일 유예 기간 내 복구 가능, 30일 후 영구 파기되어 복구 불가 |
| **2. 결제 및 구독 영수증 데이터** | `family_subscriptions`, `companion_groups`, Play Billing 내역 | **전자상거래법 5년 영구 보존** | 소셜 그룹 기능이 종료되어도 구매 영수증 내역은 5년간 과세/소비자보호용으로 보존 | 앱 재설치 시 '구독 복원(Restore Purchases)'을 통해 **100% 즉시 복원 가능** |
| **3. 익명 집계 통계 데이터** | `global_stats` (누적 운동 횟수 등) | **영구 보존** | 개인을 식별할 수 없는 익명 데이터이므로 파기 의무 없음 | 분석 목적으로 상시 활용 |

---

## 📌 [코드 확인 사실] 5. AtomicFile 실제 보장 범위와 명확한 한계
- **`AtomicFile` 실제 보장 범위**: 동일 기기 내 쓰기 도중 앱 강제 종료, OS 충돌, 갑작스러운 전원 차단 시, 임시 파일(`.new`)과 백업 파일(`.bak`)을 이용하여 **단일 쓰기 트랜잭션의 원자성을 보장하고 파손을 방지**.
- **`AtomicFile`이 보장하지 못하는 범위**: 사용자 앱 삭제, 기기 물리적 메모리 손상, OS 파일 시스템 붕괴, 다중 스레드 동시 쓰기 경합.
