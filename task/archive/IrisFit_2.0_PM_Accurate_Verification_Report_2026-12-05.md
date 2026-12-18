# 📊 [IrisFit 2.0 PM 제출용] 선행 조사 정확성 확정 및 전수 검증 보고서

> **문서 상태**: READ ONLY 선행 조사 정확성 확정 보고서  
> **작성 일자**: 2026-12-05  
> **저장 위치**: `task/pm/IrisFit_2.0_PM_Accurate_Verification_Report_2026-12-05.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제, Gradle 변경, Git commit/push 없이 100% READ ONLY 원칙 준수  

---

> **현행 기준 안내 — 2026-12-18:** 이 보고서의 권한·저장소·Release 주장은 12/05 당시 조사 결과이며, 최신 소스 상태와 다를 수 있습니다. 실행 판단에는 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)를 사용하십시오. 기능 제거 제안은 현재 승인 범위가 아닙니다.

## 📌 1. [확인된 사실] (Confirmed Facts)

### 1.1 최초 지시사항부터 현재까지의 시간순 진행 이력 (Chronological Timeline)
1. **1단계 (최초 지시)**: PM/사용자의 IrisFit 2.0 현황 전수 조사 및 감사 지시 (READ ONLY). 초기 감사 문서 4종 작성.
2. **2단계 (PM 2차 독립 검토 지시)**: SourceSet 구조 재검증, Release Manifest 서비스/권한 검증, 데이터 보존 계획(`AtomicFile` 한계 및 SharedPreferences 키 목록 대조), ViewModel 분리 계획 보완, Git 상태 소명 요구.
3. **3단계 (ASO 페르소나 및 4단계 표준 추적 체계 고지)**: ASO Specialist 페르소나 적용 및 4개 감사 문서 보완 업데이트.
4. **4단계 (PM 1차 독립 검토 - Walkthrough.md 최신화 지시)**: `Walkthrough.md` 최신화 검증, 357줄 통합 Walkthrough 전수 검토, `READ_CONTACTS` 실제 사용처 대조, 기능 정비 분류의 의사결정 주체별 3단계 구분.
5. **5단계 (현재 단계 - 선행 조사 정확성 확정)**: 선행 조사 결과의 정확성을 확정하기 위해 시간순 정리, 4개 문서 간 일치성 대조, Git 19개 변경/미추적 파일 발생 경위 조사, SourceSet/권한/저장소/TSV복구/테스트 원본 로그를 5가지 항목으로 최종 정리.

---

### 1.2 Git 변경 파일 19개 및 미추적 파일 19개 발생 경위
* **Modified 19개 파일**: `GeminiNanoCoachManager.kt`, `PreferencesManager.kt`, `GlobalCheerManager.kt`, `AppLocalization.kt` (및 En, Es, Fr, Ja, Ko, Zh), `AdminControlTowerDialog.kt`, `AiCoachBottomSheet.kt`, `CheerCard1Snowman.kt`, `IrisBuddyFloatingView.kt`, `OnboardingScreen.kt`, `ProfileEditDialog.kt`, `Walkthrough.md`, `.idea/deploymentTargetSelector.xml`, `IrisFit_Master_Requirements_Index.md`
  * **발생 경위**: AI 코치 UI refactoring 및 6개 국어 다국어 키 추가 작업(커밋 `c1c39ade906e` - `2026-12-04 23:52:21`) 과정에서 변경됨.
* **Untracked 19개 파일**: `.ai-roles/role-archi.md`, `LumiVoiceWakeUpManager.kt`, `AdminDebugPanel.kt`, `LumiAvatarCanvas.kt`, `MembershipStatusBadge.kt`, `task/IrisFit_2.0_*.md` 4종, 상세 설계서 및 QA 리포트 등.
  * **발생 경위**: 루미 멤버십/AI 코치 지속성 기능 개발 및 선행 감사 조사 과정에서 작성된 파일임.
* **현재 READ ONLY 검증 단계**: 이번 조사 과정에서는 소스 코드(`.kt`) 및 Gradle 파일(`.kts`)에 대한 수정/생성이 **0건(0 lines changed)**이며, 오직 문서 조사 및 검증만 진행됨.

---

### 1.3 Gradle SourceSet 및 클래스별 실제 빌드 포함 여부

* **`main` SourceSet (Debug & Release 모두 포함)**:
  * `src/production/kotlin/com/example/myapplication/...` (80+ 개 프로덕션 Kotlin 소스)
  * `src/main/java/com/example/myapplication/ai/GeminiNanoCoachManager.kt`
  * `src/main/java/com/example/myapplication/data/{AppVersionManager, DynamicIconManager, GazeEvaluator, PreferencesManager, ScoreManager}.kt`
  * `src/main/java/com/example/myapplication/reminder/{BreakReminderScheduler, CareReminderScheduler, ProcessStartReminderRecovery}.kt`
  * `src/main/java/com/example/myapplication/ui/theme/{AppColorTone, Color, Theme, Type}.kt`
* **`debug` SourceSet (Debug 빌드에만 포함)**:
  * `src/main/java/com/example/myapplication/service/{BlueLightFilterService, EyeExerciseOverlayService, YouTubeDetectionAccessibilityService}.kt`
  * `src/main/java/com/example/myapplication/vision/{CameraEyeExamDialog, GazeTracker}.kt`
* **미매핑 디렉토리 (`unmapped` - 미컴파일 영역, PM 검토 중)**:
  * `src/main/java/com/example/myapplication/MainActivity.kt`
  * `src/main/java/com/example/myapplication/ui/{AiCoachChatDialog, CalibrationScreen, DynamicIconSelectorDialog, PrivacyPolicyDialog, WellnessHome, YouTubeAccessibilityGuideDialog}.kt`

---

### 1.4 실제 저장소 분류 및 선언 위치 (100% 대조 완료)
* **SharedPreferences (총 9개 전용 저장소)**:
  1. `eye_exercise_prefs` (`PreferencesManager.kt`, `WellnessHome.kt`)
  2. `eye_battery_measurement_v1` (`EyeBatterySnapshotStore.kt`, `GuidedSessionViewModel.kt`)
  3. `break_reminder` (`BreakReminderScheduler.kt`)
  4. `care_reminder` (`CareReminderScheduler.kt`)
  5. `prefs_snowman_gallery` (`SnowmanGalleryManager.kt`)
  6. `iris_app_entitlements` (`EntitlementManager.kt`)
  7. `iris_global_cheer_prefs` (`GlobalCheerManager.kt`, `AdminManager.kt`)
  8. `app_language_prefs` (`LanguageManager.kt`)
  9. `app_session_timer` (`AppSessionTimer.kt`)
* **DataStore**: **사용 안 함** (Room/DataStore 의존성 없음).
* **일반 파일 저장소 (Custom Text / AtomicFile)**:
  1. `files/guided_sessions_v1.txt` (`FileCompletionStorage.kt` - TSV 원장)
  2. `files/appearance_v1.txt` (`ColorTonePreferences.kt` - 색톤)
  3. `files/marker_preferences_v1.txt` (`MarkerPreferences.kt` - 마커)
* **Room / SQLite DB**: **사용 안 함**.
* **Firebase Cloud Data**:
  1. Cloud Firestore: `users`, `cheer_cards`, `global_stats`, `community_relays`, `family_subscriptions`, `companion_groups`
  2. FCM: Push Notification 토큰 및 메시징 수신

---

### 1.5 `READ_CONTACTS` 실제 사용처 확인
* **코드 확인 결과**: `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt`에서 `ActivityResultContracts.RequestPermission()`을 호출하여 **주소록 권한(`READ_CONTACTS`)을 실제로 요청하고 친구 찾기 기능을 수행**하고 있음.
* **결론**: 단순 데드 코드가 아니며, 소셜 응원 기능 유지 여부에 따라 권한 보존/제거가 결정되어야 함.

---

## ❓ 2. [미확인 사항] (Unconfirmed / Pending Items)

1. **미매핑 레거시 파일 7종 처리 방향**: `src/main/java/ui/` 아래 6개 파일 및 `src/main/java/MainActivity.kt`는 현재 빌드에 포함되지 않는 미매핑 파일이나, PM/사용자의 삭제 승인 전까지는 정리 작업을 착수하지 않음.
2. **1회 구매 결제 / 루미 아바타 멤버십 정책**: 단일 결제(Free vs Pro 2단계)로의 통합 및 루미 AI 아바타 스펙은 확정되지 않은 검토 중 상태임.
3. **Firestore 소셜/패밀리 1:4 공유 서버 기능 정비 여부**: 서버 동기화 기능 삭제/축소 여부는 사용자 승인 대기 중.

---

## 📁 3. [근거 자료] (Supporting Evidences & Logs)

### 3.1 JVM 단위 테스트 신규 실행 원본 결과 (`./gradlew app:testDebugUnitTest --rerun-tasks`)
```text
BUILD SUCCESSFUL in 1m 43s
28 actionable tasks: 28 executed
Configuration cache entry reused.

실행 결과: 115개 완료, 0개 실패, 0개 건너뜀 (100% PASS)
- AppLocalizationTest: PASS (6 tests)
- CareReminderScheduleTest: PASS (24 tests)
- EyeBatteryCalculatorTest: PASS (16 tests)
- IrisColorSchemeTest: PASS (3 tests)
- IrisFitBetaMvpQaTest: PASS (5 tests)
- IrisFitQaRegressionTest: PASS (34 tests)
- SmartDevicePoseDetectorTest: PASS (33 tests)
```

---

### 3.2 Release Manifest 경계 검증 신규 실행 원본 결과 (`./gradlew app:verifyReleaseBoundary --rerun-tasks`)
```text
> Task :app:verifyReleaseBoundary
Release boundary verified. Permissions: [android.permission.POST_NOTIFICATIONS, android.permission.VIBRATE, android.permission.RECEIVE_BOOT_COMPLETED, android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.permission.PACKAGE_USAGE_STATS, android.permission.READ_CONTACTS, android.permission.health.READ_SLEEP, android.permission.health.READ_STEPS, android.permission.health.READ_EXERCISE, android.permission.health.READ_HEART_RATE, com.google.android.apps.aicore.service.BIND_SERVICE, android.permission.ACCESS_NETWORK_STATE, android.permission.WAKE_LOCK, com.google.android.c2dm.permission.RECEIVE, com.android.vending.BILLING, android.permission.INTERNET, com.google.android.providers.gsf.permission.READ_GSERVICES, com.eyeoverlay.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION]

BUILD SUCCESSFUL in 5s
4 actionable tasks: 4 executed
```
* **Release 빌드 서비스 소명**: Release Merged Manifest에는 `com.example.myapplication.service.MyFirebaseMessagingService` **단 1개 서비스만 포함**되어 있음.

---

## ⚠️ 4. [위험 요소] (Risk Analysis & Policy Factors)

1. **`PACKAGE_USAGE_STATS` (Special App Access)**:
   - 구글 플레이 제출 시 "앱 전경 사용시간 기반 눈 피로도 측정" 목적 선언 및 인앱 공개 다이얼로그(`UsageAccessDisclosureDialog`) 필수 제공.
2. **`READ_CONTACTS` (High Risk)**:
   - 소셜 응원 기능이 축소/제거될 경우, 사용하지 않는 `READ_CONTACTS` 권한이 매니페스트에 남아 있으면 Google Play 거부 위험이 발생함. 소셜 기능 미사용 확정 시 `tools:node="remove"`로 차단해야 함.
3. **Health Connect Data Policy**:
   - `READ_SLEEP`, `READ_STEPS`, `READ_EXERCISE`, `READ_HEART_RATE` 권한에 대한 플레이 콘솔 정책 선언 및 개인정보 처리방침 일치 필수.

---

## 💡 5. [추가 조치 제안] (Proposed Next Actions)

1. **TSV 손상 데이터 3단계 손상 격리 및 원장 복구 정책 도입 제안**:
   - 1단계: 파싱 중 무효 라인 발생 시 `guided_sessions_corrupted.log` 파일에 따로 격리 저장하고 정상 라인은 100% 로드.
   - 2단계: `AtomicFile` .bak 백업 스냅샷 자동 원상 복구.
   - 3단계: 설정 메뉴 내 수동 파일 내보내기/가져오기 백업 지원.
2. **Firebase 서버 데이터 보존·삭제·복구 규정 수립 제안**:
   - 개인 식별 데이터(`users`, `cheer_cards`): 30일 유예 후 영구 파기.
   - 결제 영수증 데이터(`family_subscriptions`): 전자상거래법 5년 보존 및 Play Billing 앱 재설치 시 100% 즉시 복원.
3. **PM 및 사용자 승인 절차 준수**:
   - 본 정확성 확정 보고서 제출 후 PM 독립 검토 및 사용자 승인이 있기 전까지 어떠한 코드 수정/삭제/이동 및 정비 작업도 시작하지 않고 **READ ONLY 대기**합니다.
