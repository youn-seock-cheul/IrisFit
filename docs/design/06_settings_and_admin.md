# [상세 설계서 06] 설정 탭, 케어 알림, 다국어, 데이터 파기 & 관리자 타워 (Settings & Admin)

- **문서 ID**: `SPEC-06-SETTINGS`
- **관련 파일**: `SettingsTab.kt`, `CareReminderSettings.kt`, `ColorToneDialog.kt`, `CareReminderScheduler.kt`, `BreakReminderScheduler.kt` (부분 미사용), `ProcessStartReminderRecovery.kt`, `PreferencesManager.kt`, `UserPreferencesRepository.kt`, `LanguageManager.kt`, `AppLocalization.kt` (`Ko/En/Ja/Es/Zh/Fr`), `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt`
- **데드 코드 / 스텁**: `EyeComfortSettingsTab.kt`, `PrivacyPolicyDialog.kt` (중복 2부), `production/.../BlueLightFilterService.kt` (4라인 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt` (즉시 `disableSelf()`)
- **상태**: `[x]` 설정 상단 멤버십 카드·`(?)` 3종 툴팁·릴리스 버전 표기·6개국어(각 1,661키 동기화, 2027-01-01 기준)·케어 알림·Debug 관리자 타워 완비 (AnalyticsManager 디바운스 가드 추가)

---

## 1. 개요 (Overview)

설정 탭(`SettingsTab.kt`, Tab `4`)의 **알림 · 일반 · 지원 · 데이터 파기** 4섹션, **케어 알림 스케줄러**, **6개 국어 다국어 엔진(`AppLocalization`)**, 그리고 `BuildConfig.DEBUG` 전용 **관리자 컨트롤 타워(`AdminControlTowerDialog`)**를 정의합니다. *(구 설계서의 설정 탭 내 4종 음성 페르소나 카드, 블루라이트 오버레이 서비스, 유튜브 접근성 토글은 현행 코드에 존재하지 않습니다.)*

---

## 2. 화면 설계 (`SettingsTab.kt` & `AdminControlTowerDialog.kt`)

### 2.1 설정 탭 상단 카드 & 4섹션 (`SettingsTab.kt` — `520.dp` 1열 + 스크롤 단서)
0. **상단 멤버십 · Google 계정 · 연장 결제 사전 알림 카드**: 7상태 구독 요약(`PaywallScreen` 연간 `DEFERRED` 변경/관리 진입) | **Google 계정 연결**(`GoogleAuthManager.signInWithGoogle` + `FirebaseSubscriptionRepository` 동기화) | **연장 결제 사전 알림**(만료 D-30, 15, 7~1일 전 자동 안내).
1. **알림 (`settings_section_noti`)**: `CareReminderSettings` (스위치 + `POST_NOTIFICATIONS` 요청 + 주기 `20/40/60분` + 시간대 `08~22시`/`평일 09~18시`/`24시간`) + 시스템 알림음 채널 이동.
2. **일반 (`settings_section_general`)**: 언어 선택(`""/ko/en/ja/es/zh/fr`) | 화면 사용 기록 접근 + **`(?)` `settings_usage_tooltip`** | 건강 데이터 연동 + **`(?)` `settings_health_tooltip`** | 루미 외출 모드 스위치 + **`(?)` `settings_outing_tooltip`** | 화면 컬러톤(`ColorToneDialog`, 6종 `AppColorTone`) | 눈 편한 화면(`Settings.ACTION_DISPLAY_SETTINGS` OS 설정 직행).
3. **지원 (`settings_section_support`)**: 사용자 피드백 보내기(`ErrorReportManager.reportError` 연동) | 피드백 이메일(`mailto:support@irisfit.app`) | 개인정보처리방침 | 앱 버전 (`settings_version_release_sub` 프로덕션 표기, `BuildConfig.DEBUG`일 때만 `(Build ...)` 노출 및 5연속 탭 `AdminPasswordDialog` 진입).
4. **데이터 (`settings_section_data`)**: `[모든 데이터 삭제]` 확인 Dialog → `GuidedSessionViewModel.clearAll()` (`SubscriptionRenewalReminderScheduler.cancel` 포함).

### 2.2 관리자 컨트롤 타워 (`AdminControlTowerDialog.kt` — Debug 전용)
* **인증 (`AdminPasswordDialog` + `AdminManager`)**: `!BuildConfig.DEBUG`이면 무조건 차단. 입력값 `SHA-256` 해시 비교(`IrisFit@2026!`), 5회 실패 시 10분 메모리 락아웃.
* **3카세트 UI (`max 500×640dp`)**:
  - **카세트 1**: 배터리 15% 강제 적용 / 10초 쿨다운 리셋 / 일일 응원·답장 초기화 / 수신 큐 초기화(확인 Dialog) / 가상 임시 응원 1건 주입.
  - **카세트 2**: 시스템 프롬프트 편집·복원 + 대화 보관기간 칩(`3일/7일/14일/30일/영구(0)`).
  - **카세트 3 (`AdminDebugPanel`)**: 7상태 구독 QA 시뮬레이터(`NONE` / `TRIAL 1..60d` / `ACTIVE Monthly $3.99` / `ACTIVE Yearly $24.99` / `CANCELED` / `BILLING_RETRY` / `EXPIRED` / `REFUNDED`).

---

## 3. 데이터 설계 (Reminders, Localization & Data Wipe)

* **케어 알림 (`CareReminderScheduler`)**: `SharedPreferences("care_reminder")` (`enabled`, `interval` ∈ `{20,40,60}`, `hours` ∈ `0..2`, `deadline`, `boot`). 비정확 알람 `setAndAllowWhileIdle`, 채널 `"care_reminders"` ID `2010`, 3액션(원근 열기 / 20분 뒤 / 끄기). `CareReminderReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`) + `ProcessStartReminderRecovery` 복구.
* **다국어 (`AppLocalization`)**: `iris_fit_language_pref` / `key_language` (`UserPreferencesRepository`). 폴백: 선택 언어 → `En` → `Ko` → 키.
  - **현행 키 동기화**: `Ko`/`En`/`Ja`/`Es`/`Zh`/`Fr` **6개 언어 키 100% 일치** (2027-01-01 기준 각 **1,661키**; 60일 체험·전면 게이트·연간 `DEFERRED`·7상태·D-30..D-1 연장 결제 알림 키에 이어 2027-01-01 PR #61·#62·#63·#66·#70에서 `home_usage_basis_title`·`home_usage_basis_body`, `drain_rate_{normal,fast,saving,resting,paused}`, `battery_info_drain_hint`, 응원 성장 상한 문구를 반영하고 `home_usage_basis_short`를 삭제). `AppLocalizationTest`가 6개 언어 키 집합·`%d/%s` 포맷 인자·비한국어 한글 혼입을 검증한다.
* **전체 삭제 (`clearAll()`)**: `CompletionRepository`, `MarkerPreferences`, `ColorTonePreferences`(`WHITE`), `eye_battery_measurement_v1`, `eye_exercise_prefs`, `iris_voice_mappings`, `eye_battery_snapshot_v1`, `care_reminder`, `break_reminder`, `EyeCheckHistoryStore`, `SnowmanGalleryManager`, `GlobalCheerManager.clearAllLocalCheerData`, `CareReminderScheduler.disable`, `IrisBuddyOverlayService.stop`, `AppFontScaleManager.reset`, `snowman_overflow_log.json`.

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `AppLocalization{Ja,Es,Zh,Fr}.kt` | ~~`Ko`/`En` 대비 71개 키 누락~~ → `feature/adaptive-foldable-ux`에서 6개 언어 100% 키 동기화 및 `AppLocalizationTest` 검증 완료. |
| **RESOLVED** | `CareReminderScheduler.kt` | ~~OS 로케일로 알림 표시~~ → `LanguageManager.effectiveLanguage` + 6개 언어 `AppLocalization` 연동 완료. |
| **RESOLVED** | `SettingsTab.kt` | ~~`UsageAccessDisclosureDialog` 미호출~~ → 권한 미허용 시 사전 고지 다이얼로그 연결 완료. |
| **RESOLVED** | `AdminDebugPanel.kt` | ~~D-day / 동반자 수 슬라이더 No-op~~ → `EntitlementManager` 디버그 오버라이드 연동 완료. |
| **LOW** | `BreakReminderScheduler`, `EyeComfortSettingsTab`, `PrivacyPolicyDialog`, `AdminManager.toggleProStatus` | 데드/반-데드 코드 정리 대상. |
