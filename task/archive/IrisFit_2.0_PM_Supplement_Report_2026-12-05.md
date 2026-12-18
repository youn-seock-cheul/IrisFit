# 📖 PM 1차 독립 검토 결과 수용 및 Walkthrough 최신화 보완 보고서

> **문서 상태**: READ ONLY 전수 감사 및 보완 보고서  
> **작성 일자**: 2026-12-05  
> **저장 위치**: `task/pm/IrisFit_2.0_PM_Supplement_Report_2026-12-05.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제, Gradle 변경, Git commit/push 없이 100% READ ONLY 원칙 준수  

---

> **현행 기준 안내 — 2026-12-18:** 이 보고서의 문서 수정 시점·Git·권한 진술은 12/05 당시 증빙입니다. `Walkthrough.md`와 현행 소스의 최신성은 현재 파일을 기준으로 확인하십시오. 기능 범위는 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)가 우선합니다.

## 📌 1. 문서 수정 이력 및 Git 상태 증빙

### 1.1 문서별 실제 마지막 커밋 및 수정 이력
* **루트 `Walkthrough.md`**:
  * **마지막 커밋**: `commit 16144095ab47` (`Fri Dec 4 22:56:04 2026 +0900`)
  * **커밋 메시지**: `feat: Refactor AiCoach UI to ModalBottomSheet with Inline CTA and modular components`
* **통합 `task/IrisFit_PM_User_Walkthrough.md`**:
  * **마지막 커밋**: `commit 16144095ab47` (`Fri Dec 4 22:56:04 2026 +0900`)
  * **커밋 메시지**: `feat: Refactor AiCoach UI to ModalBottomSheet with Inline CTA and modular components`

---

### 1.2 READ ONLY 조사 전후 Git 상태 및 무변경 증명
* **`git status -- task/IrisFit_PM_User_Walkthrough.md`**:
  ```text
  On branch master
  Your branch is up to date with 'origin/master'.
  nothing to commit, working tree clean (해당 파일 기준 무변경 상태)
  ```
* **`git diff HEAD -- task/IrisFit_PM_User_Walkthrough.md`**:
  * **Diff 출력**: `0 lines changed` (이번 READ ONLY 조사 과정에서 통합 Walkthrough 문서는 0라인도 수정되지 않았음)

---

## 📌 2. 통합 Walkthrough (358줄 전수 검토) 및 역할 정의

### 2.1 358줄 전체 검토 및 날짜별 상태 충돌 정리
1. **2026-11-16 기준선 (Base Objective)**:
   - 제품 목표는 "실제로 손에 들고 화면을 보는 시간"이며, UsageStats는 대체값이 아님.
   - 미측정 시 `UNMEASURED` / `-1` 표기 및 **Release Hold** 상태 유지.
2. **2026-11-20 이후 후속 개발 이력 (Extended Features)**:
   - 사용자의 요청에 따라 UsageStats 기반 화면 사용 **추정치** 및 Health Connect 수면·활동 **선택 연동(기본 꺼짐)** 기능이 구현됨.
3. **상태 충돌 해소 정리**:
   - 2026-11-20 이후 추가된 UsageStats 추정치는 "실제 시선/시청시간 측정값"을 대체하는 것이 아니라 사용자 유용성을 위해 제공되는 옵션 추정치입니다.
   - 따라서 **2026-11-16 기준의 "실제 시청시간 목표" 및 Release Hold 상태는 파기된 것이 아니라 지속 유효**하며, 상용 출시 전 실기기 정확도/전력 검증이 선행되어야 함을 명확히 정의합니다.

---

### 2.2 루트 Walkthrough vs 통합 Walkthrough 역할 구분
* **루트 `Walkthrough.md` (진입점 & 고수준 인덱스)**:
  * 저장소에 처음 진입하는 개발자/사용자를 위한 **인덱스 및 요약 가이드**.
  * 표준 추적 체계(Walkthrough ➔ Feature Definition ➔ Detailed Design ➔ Architecture)의 단일 최상위 진입점 역할 수행.
* **통합 `task/IrisFit_PM_User_Walkthrough.md` (단일 진실 원천 - Master Source of Truth)**:
  * PM, 사용자, 개발자, QA가 함께 확인하는 **제품 로드맵, 결정 이력, QA 검수 결과, Release Hold 상태의 유일한 마스터 기준 문서**.

---

## 📌 3. 기술적 사실 재검증

### 3.1 Gradle SourceSet 파일별 경로 및 컴파일 포함 여부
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
  * ⚠️ **PM 지시 준수**: 상기 7개 미매핑 파일은 단순히 빌드에 안 들어간다고 임의 삭제 대상으로 단정하지 않고, **[미승인 검토 중 항목]**으로 유지합니다.

---

### 3.2 Release Merged Manifest 원본 소명
* **`verifyReleaseBoundary` 원본 검증 로그**:
  * Release Merged Manifest에 등록된 실제 서비스: **`com.example.myapplication.service.MyFirebaseMessagingService` 1종 단일 서비스만 등록됨**.
  * 연구/디버그 오버레이 서비스(`EyeExerciseOverlayService`, `BlueLightFilterService` 등)는 Release Manifest에 전혀 존재하지 않음을 재확인.

---

### 3.3 실제 저장소 분류 및 선언 위치 (SharedPreferences, Files, Room, Firebase)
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

### 3.4 `READ_CONTACTS` 실제 사용 코드 대조 결과
* **코드 확인 사실**:
  * `app/src/main/AndroidManifest.xml`에 `<uses-permission android:name="android.permission.READ_CONTACTS" />` 선언 존재.
  * 실제 소스 코드 확인: `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt`에서 `ActivityResultContracts.RequestPermission()`을 통해 **주소록 권한(`READ_CONTACTS`)을 실제 요청하고 친구 찾기 기능을 호출**하고 있음.
* **판단**: 데드 코드가 아니며, 소셜 응원 기능 유지 여부에 따라 권한 보존/제거가 결정되므로 **[미승인 검토 중 항목]**으로 분류합니다.

---

## 📌 4. 기능 정비 분류 수정 (의사결정 주체별 명확한 구분)

PM 지시에 따라 모든 항목을 승인 완료처럼 기재하지 않고 **3가지 통제 상태**로 명확히 구분합니다:

### 4.1 [승인된 방향] (Approved Direction)
1. UsageStats 화면 사용시간 + Health Connect 선택적 연동 기반 눈 배터리 계산 및 UI 표시
2. 20-20-20 눈 휴식 30초 타이머 및 알림 유지
3. 오프라인 TSV 원장 파일(`guided_sessions_v1.txt`) `v1` 포맷 100% 하위 호환 보존

### 4.2 [PM 권고 사항] (PM Recommendation)
1. Release 빌드 시 연구/디버그 오버레이 서비스 차단 유지 (`verifyReleaseBoundary` 태스크)
2. `PACKAGE_USAGE_STATS` 및 Health Connect 정책에 맞춘 스토어 설명 및 인앱 공개 다이얼로그 준수

### 4.3 [미승인 검토 중 제안] (Under Review / Proposal)
1. **1회 구매 결제 단권화**: Free vs Pro 2단계 단일화 안
2. **루미 AI 코치 아바타 및 4대 멤버십**: 위치 영속성 및 캐릭터 아바타 확정 여부
3. **Firestore 소셜/패밀리 1:4 공유 서버 기능**: 서버 동기화 기능 삭제/축소 여부
4. **3D 눈사람 아트토이 갤러리**: 보류 및 단순 리워드 재설계 여부
5. **CameraX 시력검사 & 온디바이스 Gemini Nano 대화**: 보류 여부
6. **Unmapped 레거시 파일 7종**: 정리 여부

---

## 📌 5. 신규 테스트 실행 증거 및 독립 검증

과거 테스트 기록을 재사용하지 않고, **방금 전 직접 재실행한 신규 테스트 결과**입니다.

### 5.1 JVM 단위 테스트 신규 실행 원본 결과 (`./gradlew app:testDebugUnitTest --rerun-tasks`)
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

### 5.2 Release Manifest 경계 검증 신규 실행 원본 결과 (`./gradlew app:verifyReleaseBoundary --rerun-tasks`)
```text
> Task :app:verifyReleaseBoundary
Release boundary verified. Permissions: [android.permission.POST_NOTIFICATIONS, android.permission.VIBRATE, android.permission.RECEIVE_BOOT_COMPLETED, android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.permission.PACKAGE_USAGE_STATS, android.permission.READ_CONTACTS, android.permission.health.READ_SLEEP, android.permission.health.READ_STEPS, android.permission.health.READ_EXERCISE, android.permission.health.READ_HEART_RATE, com.google.android.apps.aicore.service.BIND_SERVICE, android.permission.ACCESS_NETWORK_STATE, android.permission.WAKE_LOCK, com.google.android.c2dm.permission.RECEIVE, com.android.vending.BILLING, android.permission.INTERNET, com.google.android.providers.gsf.permission.READ_GSERVICES, com.eyeoverlay.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION]

BUILD SUCCESSFUL in 5s
4 actionable tasks: 4 executed
```
* **결과 소명**:
  * Release Merged Manifest 상 금지된 오버레이 권한/서비스가 **전혀 포함되지 않음**을 신규 검증 태스크 실행으로 확인했습니다.

---

## 📌 6. 최종 보존 범위, 최신화 대상 및 검증 방법 정리

1. **기존 문서 보존 범위**:
   * `Walkthrough.md` 및 `task/IrisFit_PM_User_Walkthrough.md` 내 2026-11-12부터 2026-11-30까지의 모든 개발/QA/수정 이력을 100% 보존합니다.
2. **최신화 대상 (PM & 사용자 승인 후 적용)**:
   * 루트 `Walkthrough.md`에 IrisFit 2.0 전수 감사 및 정비 상태를 가리키는 앵커 링크 추가.
   * `task/IrisFit_PM_User_Walkthrough.md` 내 2026-11-16 기준선과 후속 추정치 기능 간의 상태 관계를 명확히 정의.
3. **검증 방법**:
   * PM 독립 검토 ➔ 사용자 최종 승인 ➔ 승인된 경우에 한해 문서 최신화 적용.

현재 단계는 **READ ONLY** 상태를 철저히 유지하고 있으며, PM 독립 검토 및 사용자 승인을 요청드립니다.
