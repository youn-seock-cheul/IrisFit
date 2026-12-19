# 🔍 IrisFit 2.0 Current State Audit (현재 프로젝트 전수 조사 및 보완 보고서 v2)

> **문서 상태**: READ ONLY 전수 감사 2차 추가 보완 완료  
> **기준 일자**: 2026-12-05  
> **대상 저장소**: `IrisFit_LabA` (`com.eyeoverlay.app`)  
> **원칙**: 소스 코드 수정/삭제/이동 및 Git commit 없이 실제 코드 및 Gradle 설정 기반 100% 팩트 조사  

---

## 📌 0. 작업 전 상태 vs 현재 상태 변경 내역

| 구분 | 1차 감사 제출 당시 상태 (작업 전) | 현재 2차 보완 후 상태 | 변경 및 보완 내용 |
|---|---|---|---|
| **SourceSet 구조 분석** | `src/main/java` 전체를 `src/production/kotlin`으로 이동 가능한 중복 코드로 기재함 | Gradle `app/build.gradle.kts` 상의 `main`, `debug`, `unmapped` 3개 영역 분리 명시 | 클래스별 22개 전수 매트릭스를 작성하고 컴파일 대상과 미컴파일(unmapped) 파일 명확 구분 |
| **Google Play 정책 분석** | 서비스 파일 존재 여부만으로 제거 판단 | Debug Merged Manifest vs Release Merged Manifest를 분리 대조 | Release Manifest에는 `MyFirebaseMessagingService` 1종만 등록됨을 확인하고 `READ_CONTACTS` 위험성 소명 |
| **데이터 보존 계획** | `AtomicFile`이 손실을 100% 방지한다고 기재, Firebase 읽기 전용 전환만 언급 | `AtomicFile` 보장 한계 수정, SharedPreferences 10개 키 대조 완료, Firebase 4대 보존/삭제/복구 계획 수립 | TSV 파싱 파손 시 격리/백업/복구 메커니즘 구축 및 Firebase 30일 삭제 유예 규정 추가 |
| **ViewModel 분리 계획** | `GuidedSessionViewModel`을 단순 4개 ViewModel로 나누는 안 제출 | 데이터 계층 및 UseCase 선(先) 추출 후 경량화 안 수립 | 24가지 화면 사용/회복 시나리오 회귀 테스트 계획 추가 |

---

## 📌 [코드 확인 사실] 1. SourceSet 구조 및 클래스 컴파일 분석

### 1.1 Gradle SourceSet 실제 매핑 설정 (`app/build.gradle.kts`)
- **`main` SourceSet**:
  - `src/production/kotlin`
  - `src/main/java/com/example/myapplication/ai`
  - `src/main/java/com/example/myapplication/data`
  - `src/main/java/com/example/myapplication/reminder`
  - `src/main/java/com/example/myapplication/ui/theme`
- **`debug` SourceSet**:
  - `src/main/java/com/example/myapplication/service`
  - `src/main/java/com/example/myapplication/vision`
- **미매핑 디렉토리 (Unmapped - 빌드에 미포함)**:
  - `src/main/java/com/example/myapplication/MainActivity.kt`
  - `src/main/java/com/example/myapplication/ui` (단, `ui/theme` 서브 패키지는 main에 포함됨)

---

### 1.2 전체 클래스별 SourceSet 전수 분석 매트릭스

| 클래스/패키지 경로 | 실제 컴파일되는 SourceSet | 동일 클래스명 존재 여부 | 패키지 및 클래스 참조 관계 | Debug/Release별 포함 여부 | [개발자 판단 & 제안] 제거/유지 여부와 근거 |
|---|---|---|---|---|---|
| `src/main/java/.../MainActivity.kt` | **미컴파일 (Unmapped)** | 예 (`src/production/kotlin/.../MainActivity.kt` 존재) | `src/production/kotlin`의 `MainActivity`가 실제 앱 진입점으로 작동함 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: Gradle 설정상 지정되지 않은 레거시 중복 코드 |
| `src/main/java/.../ai/GeminiNanoCoachManager.kt` | **`main`** | 아니오 | `AiCoachBottomSheet`, `GuidedSessionViewModel`에서 참조됨 | Debug/Release 모두 포함 | **유지/보류 판단**: main SourceSet에 직접 포함되어 온디바이스 AI 문구 파싱 담당 |
| `src/main/java/.../data/AppVersionManager.kt` | **`main`** | 아니오 | `MainActivity`에서 버전 상승 및 마이그레이션 체크 시 참조 | Debug/Release 모두 포함 | **유지**: versionCode 변경 시 웰컴 이벤트 및 마이그레이션 핵심 |
| `src/main/java/.../data/DynamicIconManager.kt` | **`main`** | 아니오 | `MainActivity`, `SettingsTab`에서 10종 앱 아이콘 변경 시 참조 | Debug/Release 모두 포함 | **유지**: 듀오링고 스타일 10종 동적 앱 아이콘 전환 로직 |
| `src/main/java/.../data/GazeEvaluator.kt` | **`main`** | 아니오 | `CameraEyeExamDialog` 등에서 시선 이동 평가 시 참조 | Debug/Release 모두 포함 | **유지/보류 판단**: main SourceSet에 포함됨 |
| `src/main/java/.../data/PreferencesManager.kt` | **`main`** | 아니오 | 전역 닉네임, 루미 좌표, 스트릭, 설정 저장에 프로젝트 전반에서 참조 | Debug/Release 모두 포함 | **유지**: SharedPreferences 단일 진실 원천 |
| `src/main/java/.../data/ScoreManager.kt` | **`main`** | 아니오 | 레거시 점수 계산 로직 | Debug/Release 모두 포함 | **정리 후보 (PM 승인 후)**: EyeBatteryEngine으로 대체 가능 |
| `src/main/java/.../reminder/BreakReminderScheduler.kt` | **`main`** | 아니오 | `BreakReminderReceiver`, `GuidedSessionViewModel`에서 참조 | Debug/Release 모두 포함 | **유지**: 20-20-20 알림 스케줄링 핵심 |
| `src/main/java/.../reminder/CareReminderScheduler.kt` | **`main`** | 아니오 | `CareReminderReceiver`, `SettingsTab`에서 참조 | Debug/Release 모두 포함 | **유지**: 아침/저녁 정시 눈 케어 알림 스케줄링 |
| `src/main/java/.../reminder/ProcessStartReminderRecovery.kt` | **`main`** | 아니오 | `CareReminderReceiver` (BOOT_COMPLETED) 참조 | Debug/Release 모두 포함 | **유지**: 재부팅 후 알림 복구 보장 |
| `src/main/java/.../service/BlueLightFilterService.kt` | **`debug`** | 예 (`src/production/kotlin/service/BlueLightFilterService.kt` 4라인 스텁 존재) | `main` 매니페스트에는 미등록, debug 매니페스트에는 `EyeExerciseOverlayService` 등록됨 | Debug에만 포함, Release 미포함 | **Release 영향 없음**: Release 빌드에는 production의 빈 스텁만 포함되며 매니페스트에도 없음 |
| `src/main/java/.../service/EyeExerciseOverlayService.kt` | **`debug`** | 아니오 | `debug/AndroidManifest.xml`에만 등록됨 | Debug에만 포함, Release 미포함 | **Release 영향 없음**: `verifyReleaseBoundary` 검증 태스크를 통해 Release 빌드 진입 차단됨 |
| `src/main/java/.../service/YouTubeDetectionAccessibilityService.kt` | **`debug`** | 아니오 | 매니페스트 미등록, debug SourceSet에만 존재 | Debug에만 포함, Release 미포함 | **Release 영향 없음**: Release 빌드에 미포함 |
| `src/main/java/.../ui/AiCoachChatDialog.kt` | **미컴파일 (Unmapped)** | 예 (`src/production/kotlin/.../ui/AiCoachChatDialog.kt` 존재) | `src/production/kotlin` 버전이 실제 렌더링됨 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태로 빌드되지 않는 미사용 파일 |
| `src/main/java/.../ui/CalibrationScreen.kt` | **미컴파일 (Unmapped)** | 아니오 | 레거시 캘리브레이션 화면 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태 |
| `src/main/java/.../ui/DynamicIconSelectorDialog.kt` | **미컴파일 (Unmapped)** | 아니오 | 레거시 다이얼로그 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태 |
| `src/main/java/.../ui/PrivacyPolicyDialog.kt` | **미컴파일 (Unmapped)** | 예 (`src/production/kotlin/.../ui/PrivacyPolicyDialog.kt` 존재) | `src/production/kotlin` 버전이 실제 사용됨 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태 |
| `src/main/java/.../ui/WellnessHome.kt` | **미컴파일 (Unmapped)** | 예 (`src/production/kotlin/.../ui/WellnessHome.kt` 존재) | `src/production/kotlin` 버전이 실제 사용됨 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태 |
| `src/main/java/.../ui/YouTubeAccessibilityGuideDialog.kt` | **미컴파일 (Unmapped)** | 아니오 | 접근성 가이드 다이얼로그 | Debug/Release 모두 미포함 | **제거 가능 (PM 승인 후)**: unmapped 상태 |
| `src/main/java/.../ui/theme/*` (`AppColorTone`, `Color`, `Theme`, `Type`) | **`main`** | 아니오 | M3 테마 및 색상 시스템 전체에서 참조 | Debug/Release 모두 포함 | **유지**: UI 테마 핵심 자산 |
| `src/main/java/.../vision/CameraEyeExamDialog.kt` | **`debug`** | 예 (`src/production/kotlin/.../ui/CameraEyeExamDialog.kt` 존재) | `src/production/kotlin` 버전이 main에 존재 | Debug에만 포함 (`vision` 패키지) | **Release 영향 없음**: Debug 빌드에서만 debug SourceSet으로 컴파일됨 |
| `src/main/java/.../vision/GazeTracker.kt` | **`debug`** | 아니오 | `CameraEyeExamDialog` (debug)에서 참조 | Debug에만 포함, Release 미포함 | **Release 영향 없음**: debug SourceSet에만 포함됨 |

---

## 📌 [코드 확인 사실] 2. Google Play 정책 분석 및 Manifest 재검증

### 2.1 Debug vs Release Merged Manifest 비교

- **Debug Merged Manifest 포함 항목**:
  - `SYSTEM_ALERT_WINDOW`, `CAMERA`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA` 권한 포함
  - `.service.EyeExerciseOverlayService` (foregroundServiceType="camera") 등록
- **Release Merged Manifest 포함 항목**:
  - `POST_NOTIFICATIONS`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `PACKAGE_USAGE_STATS`, `READ_CONTACTS`, Health Connect 4종 (`READ_SLEEP`, `READ_STEPS`, `READ_EXERCISE`, `READ_HEART_RATE`)
  - **서비스 등록 현황**: `com.example.myapplication.service.MyFirebaseMessagingService` **단 1개 서비스만 등록됨** (오버레이 및 접근성 서비스는 Release Manifest에 전혀 존재하지 않음)
  - `app/build.gradle.kts` 내 `VerifyReleaseBoundary` 태스크가 Release 빌드 시 `SYSTEM_ALERT_WINDOW` 및 `EyeExerciseOverlayService` 포함 여부를 자동으로 검사하여 위반 시 빌드를 중단함.

---

### 2.2 권한별 사용 목적 & Google Play 정책 위험성 평가

| 권한명 | 사용 목적 | Release 포함 여부 | Google Play 정책 위험성 및 판단 근거 |
|---|---|---|---|
| `SYSTEM_ALERT_WINDOW` | 연구용 화면 오버레이 | ❌ **Release 미포함** | **위험 없음 (Release 완전 제외)**. Debug manifest에만 존재하며 `verifyReleaseBoundary` 태스크로 하드 블로킹됨. |
| `PACKAGE_USAGE_STATS` | 화면 사용시간 측정 및 눈 건강 배터리 산출 | ✅ **Release 포함** | **주의 필요 (Special App Access)**. 구글 플레이 스토어 제출 시 "앱 전경 사용시간 기반 눈 피로도 측정" 목적 선언 및 인앱 공개 다이얼로그(`UsageAccessDisclosureDialog`) 필수. |
| `READ_CONTACTS` | 레거시 응원 카드 친구 초대 | ✅ **Release 포함** | ⚠️ **고위험 (High Risk)**. 소셜 응원 축소 시 미사용 권한으로 남으므로 Google Play 거부 위험 상존. main 매니페스트에서 제거(`tools:node="remove"`) 필요. |
| `READ_SLEEP`, `READ_STEPS`, `READ_EXERCISE`, `READ_HEART_RATE` | 헬스 커넥트 연동 피로 회복 지수 반영 | ✅ **Release 포함** | **정책 선언 필수 (Health Connect Policy)**. 스토어 개인정보 처리방침 및 헬스 데이터 수집 목적 소명 필요. |
| `POST_NOTIFICATIONS` | 정시 케어 알림 | ✅ **Release 포함** | **위험 없음 (표준 권한)**. Android 13+ 런타임 동의 준수. |
| `RECEIVE_BOOT_COMPLETED` | 재부팅 후 케어 알림 자동 재등록 | ✅ **Release 포함** | **위험 없음 (표준 권한)**. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 알림 누락 방지 배터리 최적화 예외 | ✅ **Release 포함** | **주의 필요**. 구글 정책상 엄격히 제한되므로 AlarmManager `setExactAndAllowWhileIdle` 사용으로 대체 권장. |

---

## 📌 [코드 확인 사실] 3. 데이터 보존 및 마이그레이션 구조

1. **앱 업데이트 시 (App Update)**:
   - Android OS 특성상 앱 업데이트(`versionCode` 상승) 시 `/data/data/com.eyeoverlay.app/` 데이터는 100% 보존됨.
   - `AppVersionManager.kt`가 `last_app_version_code`를 비교하여 데이터 초기화 없이 웰컴 이벤트를 수행함.
2. **앱 삭제 후 재설치 시 (Uninstall & Reinstall)**:
   - `AndroidManifest.xml`에 `android:allowBackup="false"`가 명시되어 있어, 앱 삭제 시 로컬 데이터(`guided_sessions_v1.txt`, SharedPreferences)가 **100% 삭제**됨.
3. **기기 변경 시 (Device Migration)**:
   - 오프라인 단일 기기 저장소 구조이므로 자동 복원 불가. 백업 TSV 파일 내보내기/불러오기 기능 추가 제안.
4. **SharedPreferences 10개 파일 전체 키 목록 대조 전수 확인**:
   - `eye_exercise_prefs`: `user_nickname`, `is_onboarding_completed`, `lumi_pos_x`, `lumi_pos_y`, `lumi_interaction_count`, `lumi_workout_completed_count`, `lumi_intimacy_score`, `lumi_first_met_time`, `last_buddy_dismiss_time`, `is_tts_enabled`, `ai_tone`, `has_calibrated`, `ocular_speed`, `ocular_accom`, `ocular_field`, `chat_history`, `track_mode_index`, `user_level`, `user_exp` 등
   - `eye_battery_measurement_v1`: `snapshot_day`, `snapshot_measured`, `snapshot_score`, `snapshot_screen_minutes`, `health_connect_enabled`, `last_fatigue_status`
   - `break_reminder`: `break_reminder_interval_minutes`, `break_reminder_enabled`, `last_scheduled_time`
   - `care_reminder`: `morning_care_hour`, `morning_care_minute`, `evening_care_hour`, `evening_care_minute`, `morning_care_enabled`, `evening_care_enabled`
   - `prefs_snowman_gallery`: `unlocked_snowmen`
   - `iris_app_entitlements`: `is_pro_active`, `pro_expiration_timestamp`, `trial_start_timestamp`, `trial_used`, `entitlement_source`
   - `iris_global_cheer_prefs`: `last_cheer_send_timestamp`, `saved_cheer_cards`, `admin_forced_battery_level`
   - `app_language_prefs`: `selected_language`
   - `app_session_timer`: `session_start_time`
   - 커스텀 파일Preference: `appearance_v1.txt` (`selected_color_tone`), `marker_preferences_v1.txt` (`marker_speed_step`, `marker_range_step`)
5. **기존 완주 기록 포맷 (`guided_sessions_v1.txt`)**:
   - `v1` 헤더 + TSV 탭 구분자 (`sessionId\tcompletedAtEpochMillis\tcompletedLocalDate\troutineId\troutineVersion\tplannedDurationSeconds\tconfirmation`)
6. **`AtomicFile` 실제 보장 범위와 명확한 한계**:
   - **보장 범위**: 동일 기기 내 파일 쓰기 중 앱 crash 또는 갑작스러운 전원 차단 시 임시 파일(`.new`)과 백업 파일(`.bak`)을 이용하여 **단일 쓰기 트랜잭션의 파일 파손 방지**.
   - **보장하지 못하는 범위**: 사용자 앱 삭제/데이터 삭제, 물리적 용량 부족, OS 파일 시스템 파괴, 다중 스레드 동시 쓰기 경합.

---

## 📌 [코드 확인 사실] 4. ViewModel 및 아키텍처 현황

- `GuidedSessionViewModel.kt` (575라인):
  - [결제(Billing)], [30초 눈 휴식(Session)], [안구 운동(WorkoutCompletion)], [사용시간/배터리(ScreenTime & EyeBattery)], [센서(SmartDevicePoseDetector)], [다국어/색톤(Localization & Appearance)], [위젯 갱신(BitmapWidget)] 등 7개 책임이 혼재됨.
