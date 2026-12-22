# [상세 설계서] 설정 탭, 케어 알림, 테마, 다국어 & 데이터 관리 (Settings Tab & Reminders Spec)

- **문서 ID**: `DES-TAB-SETTINGS-01`
- **관련 파일**: `SettingsTab.kt`, `CareReminderSettings.kt`, `ColorToneDialog.kt`, `PolicyAndReportActions.kt`, `CareReminderScheduler.kt`, `BreakReminderScheduler.kt` (부분 미사용), `ProcessStartReminderRecovery.kt`, `PreferencesManager.kt`, `UserPreferencesRepository.kt`, `LanguageManager.kt`, `AppLocalization.kt` (`Ko/En/Ja/Es/Zh/Fr`)
- **미사용(Dead Code) / 스텁 파일**: `EyeComfortSettingsTab.kt` (Dead), `PrivacyPolicyDialog.kt` (Dead & 중복), `production/.../BlueLightFilterService.kt` (4라인 주석 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt` (자동 비활성화 스텁)
- **상태**: `[~]` 설정 4섹션 및 케어 알림 구현 완료 (**구 설계서에 있던 4종 페르소나/음성 선택기, 블루라이트 오버레이 서비스, 유튜브 감지 토글은 실제 설정 탭에 존재하지 않음**; 다국어 71개 키 누락 및 알림 로케일 버그 확인)

---

## 1. 개요 (Overview)

설정 탭(`SettingsTab.kt`, Tab index `4`)은 **알림(케어 리마인더 + 시스템 알림음)**, **일반(언어, 사용정보 접근, Health Connect, 루미 외출 모드, 컬러톤, OS 디스플레이 설정)**, **지원(Pro 상태, 피드백 이메일, 개인정보처리방침, 앱 버전 및 Debug 전용 히든 관리자 진입)**, **데이터(전체 로컬 데이터 영구 삭제)** 4개 섹션을 제공합니다.

---

## 2. 화면 설계 (`SettingsTab.kt` — 4-Section Architecture)

`IrisAdaptiveScrollContainer(maxContentWidth = 680.dp)` 내에 다음 4개 섹션이 배치됩니다:

```
┌────────────────────────────────────────────────────────┐
│  설정 (settings_header)          [아바타 ──▶ QuickProfile]│
├────────────────────────────────────────────────────────┤
│ [섹션 1] 알림 (settings_section_noti)                   │
│  ├─ 눈 휴식 케어 알림 스위치 (CareReminderSettings)     │
│  │   ├─ 권한 차단 시: 경고 문구 + [알림 설정 열기]      │
│  │   ├─ 주기 칩: [20분] [40분] [60분]                  │
│  │   └─ 시간대 칩: [08~22시] [평일 09~18시] [24시간]   │
│  └─ 시스템 알림음 설정 ──▶ 알림 채널 설정               │
├────────────────────────────────────────────────────────┤
│ [섹션 2] 일반 (settings_section_general)                │
│  ├─ 언어 선택 ──▶ Dialog (Auto / 한 / En / 日 / Es / 中 / Fr)
│  ├─ 화면 사용 기록 접근 권한 ──▶ OS Usage Access 설정   │
│  ├─ Health Connect 연동 [PRO] ──▶ 고지 Dialog → 권한    │
│  ├─ 루미 외출 모드 스위치 ──▶ IrisBuddyOverlayService   │
│  ├─ 화면 컬러톤 ──▶ ColorToneDialog (6종 Material3 테마) │
│  └─ 눈 편한 화면(야간 모드) ──▶ OS Display 설정 직행    │
├────────────────────────────────────────────────────────┤
│ [섹션 3] 지원 (settings_section_support)                │
│  ├─ 멤버십 상태 (PlanStatusBadge) ──▶ Play 관리 / Paywall│
│  ├─ 버그 제보 / 피드백 ──▶ mailto:support@irisfit.app  │
│  ├─ 개인정보처리방침 ──▶ 인라인 Dialog + Notion 웹 링크 │
│  └─ 앱 버전 v1.0.0 (Build 26112920)                    │
│     (※ BuildConfig.DEBUG 전용: 5회 연속 탭 → Admin 팝업)│
├────────────────────────────────────────────────────────┤
│ [섹션 4] 데이터 (settings_section_data)                 │
│  └─ [모든 데이터 삭제] (destructive) ──▶ 확인 Dialog    │
└────────────────────────────────────────────────────────┘
```

> [!NOTE]
> **구 설계서 대비 제거/미구현 항목 정리**:
> - **AI 친구 루미 4종 페르소나/성우 선택 카드**: `SettingsTab.kt`에 존재하지 않음 (`LumiActionRouter`의 음성/텍스트 명령으로 `"calm"`/`"friendly"` 2종만 전환 가능).
> - **블루라이트 오버레이 서비스 (`BlueLightFilterService`)**: 프로덕션은 4라인 주석 스텁이며, 설정 탭은 OS 기본 `Settings.ACTION_DISPLAY_SETTINGS`로 이동함.
> - **유튜브 감지 접근성 토글 (`YouTubeDetectionAccessibilityService`)**: 제거됨 (디버그 전용 자동 종료 스텁; 외출 모드 `IrisBuddyOverlayService`의 `UsageStatsManager` 21개 앱 감지로 대체됨).

---

## 3. 데이터 설계 (Reminders, Theme, Localization & Data Wipe)

### 3.1 케어 알림 스케줄러 (`CareReminderScheduler.kt` & `CareReminderReceiver`)
* **저장소**: `SharedPreferences("care_reminder")` — `enabled`(false), `interval`(60; 허용 `{20, 40, 60}`), `hours`(0; `0`=매일 08:00~22:00, `1`=평일 09:00~18:00, `2`=24시간), `deadline`(elapsedRealtime), `boot`(`BOOT_COUNT`).
* **알람 방식**: 비정확 알람 `AlarmManager.setAndAllowWhileIdle(ELAPSED_REALTIME_WAKEUP)` (`SCHEDULE_EXACT_ALARM` 불필요).
* **알림 채널/액션**: 채널 `"care_reminders"`, ID `2010`, 3액션(`원근 훈련 열기`, `20분 뒤 다시`, `알림 끄기`).
* **복구**: `CareReminderReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`) + `ProcessStartReminderRecovery` (`MainActivity.onCreate()` 1회).
* *(참고: `BreakReminderScheduler`는 `AndroidManifest.xml`과 단위 테스트에 남아있으나 프로덕션 UI에서 `start()`를 호출하는 곳이 없는 반-데드 상태.)*

### 3.2 컬러톤 테마 (`ColorToneDialog.kt` & `AppColorTone.kt`)
* 6종 Material 3 컬러톤(`WHITE`, `GREEN`, `BLUE`, `LAVENDER`, `PEACH`, `GRAY`), 저장소 `filesDir/appearance_v1.txt`. `WHITE`(0번) 무료, 1~5번 Pro 게이트.

### 3.3 6개 국어 다국어 엔진 (`AppLocalization.kt` + `AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt`)
* 저장소: `iris_fit_language_pref` / `key_language` (`UserPreferencesRepository`, `RepositoryLock` 동기화).
* 폴백 체인: 선택 언어 → `stringsEn` → `stringsKo` → 키 문자열 포맷팅.
* **현행 키 정합성 감사 결과**:
  - `Ko`: **1,132키** / `En`: **1,132키** (완벽 일치)
  - `Ja`, `Es`, `Zh`, `Fr`: 각 **1,061키** (**71개 키 누락** — Eye Exam 62키 + Pro VIP/Gallery/Sanctuary 9키 → 런타임 영어 폴백 발생!)

### 3.4 전체 데이터 초기화 (`GuidedSessionViewModel.clearAll()`)
* 삭제 대상: `CompletionRepository`, `MarkerPreferences`, `ColorTonePreferences`(`WHITE` 복원), `eye_battery_measurement_v1`, `eye_exercise_prefs`, `iris_voice_mappings`, `eye_battery_snapshot_v1`, `care_reminder`, `break_reminder`, `EyeCheckHistoryStore`, `SnowmanGalleryManager`, `GlobalCheerManager.clearAllLocalCheerData`, `CareReminderScheduler.disable`, `IrisBuddyOverlayService.stop`, `AppFontScaleManager.reset`, `snowman_overflow_log.json`. *(언어 설정 `iris_fit_language_pref`는 유지)*

---

## 4. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `AppLocalization{Ja,Es,Zh,Fr}.kt` | `Ko`/`En`(1,132키) 대비 **71개 키 누락**(Eye Exam 62키 + Pro VIP/Gallery/Sanctuary 9키)으로 일본어·스페인어·중국어·프랑스어 환경에서 영어 혼재 발생. |
| **MEDIUM** | `CareReminderScheduler.kt` | 알림 텍스트가 `AppLocalization`이 아닌 `context.getString(R.string.care_*)`을 사용해, 앱 내 선택 언어가 기기 OS 언어와 다를 때 OS 언어로 알림이 발송됨. |
| **MEDIUM** | `SettingsTab.kt:183` | Usage Access 클릭 시 `UsageAccessDisclosureDialog` 사전 고지 없이 바로 OS 설정 화면으로 이동함 (Google Play 정책 소명 리스크). |
| **LOW** | `BreakReminderScheduler.kt`, `EyeComfortSettingsTab.kt`, `PrivacyPolicyDialog.kt` | 프로덕션 미호출 데드 코드 및 중복 파일(`main/java`와 `production/kotlin` 양쪽에 `PrivacyPolicyDialog.kt` 공존). |
