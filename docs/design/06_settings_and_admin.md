# [상세 설계서 06] 설정 탭, 케어 알림, 다국어, 데이터 파기 & 관리자 타워 (Settings & Admin)

- **문서 ID**: `SPEC-06-SETTINGS`
- **관련 파일**: `SettingsTab.kt`, `CareReminderSettings.kt`, `ColorToneDialog.kt`, `CareReminderScheduler.kt`, `BreakReminderScheduler.kt` (부분 미사용), `ProcessStartReminderRecovery.kt`, `PreferencesManager.kt`, `UserPreferencesRepository.kt`, `LanguageManager.kt`, `AppLocalization.kt` (`Ko/En/Ja/Es/Zh/Fr`), `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt`
- **데드 코드 / 스텁**: `EyeComfortSettingsTab.kt`, `PrivacyPolicyDialog.kt` (중복 2부), `production/.../BlueLightFilterService.kt` (4라인 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt` (즉시 `disableSelf()`)
- **상태**: `[~]` 설정 4섹션·케어 알림·Debug 관리자 타워 가동 중 (4개 언어 71키 누락, 알림 로케일 불일치, `AdminDebugPanel` 슬라이더 No-op 확인)

---

## 1. 개요 (Overview)

설정 탭(`SettingsTab.kt`, Tab `4`)의 **알림 · 일반 · 지원 · 데이터 파기** 4섹션, **케어 알림 스케줄러**, **6개 국어 다국어 엔진(`AppLocalization`)**, 그리고 `BuildConfig.DEBUG` 전용 **관리자 컨트롤 타워(`AdminControlTowerDialog`)**를 정의합니다. *(구 설계서의 설정 탭 내 4종 음성 페르소나 카드, 블루라이트 오버레이 서비스, 유튜브 접근성 토글은 현행 코드에 존재하지 않습니다.)*

---

## 2. 화면 설계 (`SettingsTab.kt` & `AdminControlTowerDialog.kt`)

### 2.1 설정 탭 4섹션 (`SettingsTab.kt` — `520.dp` 1열 + 스크롤 단서)
1. **알림 (`settings_section_noti`)**: `CareReminderSettings` (스위치 + `POST_NOTIFICATIONS` 요청 + 주기 `20/40/60분` + 시간대 `08~22시`/`평일 09~18시`/`24시간`) + 시스템 알림음 채널 이동.
2. **일반 (`settings_section_general`)**: 언어 선택(`""/ko/en/ja/es/zh/fr`) | 화면 사용 기록 접근(`UsageStats`) | Health Connect 연동(`[PRO]` 게이트 + 고지 Dialog + 권한) | 루미 외출 모드 스위치(`IrisBuddyOverlayService` + `canDrawOverlays`) | 화면 컬러톤(`ColorToneDialog`, 6종 `AppColorTone`, 0번 무료 / 1~5번 Pro) | 눈 편한 화면(`Settings.ACTION_DISPLAY_SETTINGS` OS 설정 직행).
3. **지원 (`settings_section_support`)**: 멤버십 상태(`PlanStatusBadge`) | 피드백 이메일(`mailto:support@irisfit.app`) | 개인정보처리방침(인라인 Dialog + Notion URL) | 앱 버전 `v1.0.0 (Build 26112920)` (**Debug 전용**: 5연속 탭 시 `AdminPasswordDialog` 진입).
4. **데이터 (`settings_section_data`)**: `[모든 데이터 삭제]` 확인 Dialog → `GuidedSessionViewModel.clearAll()`.

### 2.2 관리자 컨트롤 타워 (`AdminControlTowerDialog.kt` — Debug 전용)
* **인증 (`AdminPasswordDialog` + `AdminManager`)**: `!BuildConfig.DEBUG`이면 무조건 차단. 입력값 `SHA-256` 해시 비교(`IrisFit@2026!`), 5회 실패 시 10분 메모리 락아웃.
* **3카세트 UI (`max 500×640dp`)**:
  - **카세트 1**: 배터리 15% 강제 적용 / 10초 쿨다운 리셋 / 일일 응원·답장 초기화 / 수신 큐 초기화(확인 Dialog) / 가상 임시 응원 1건 주입.
  - **카세트 2**: Gemini Nano 시스템 프롬프트 편집·복원 + 대화 보관기간 칩(`3일/7일/14일/30일/영구(0)`).
  - **카세트 3 (`AdminDebugPanel`)**: Free / 90일 Trial / Paid Pro 스위처. *(⚠️ D-day 및 동반자 수 슬라이더는 현재 미연결 No-op)*

---

## 3. 데이터 설계 (Reminders, Localization & Data Wipe)

* **케어 알림 (`CareReminderScheduler`)**: `SharedPreferences("care_reminder")` (`enabled`, `interval` ∈ `{20,40,60}`, `hours` ∈ `0..2`, `deadline`, `boot`). 비정확 알람 `setAndAllowWhileIdle`, 채널 `"care_reminders"` ID `2010`, 3액션(원근 열기 / 20분 뒤 / 끄기). `CareReminderReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`) + `ProcessStartReminderRecovery` 복구.
* **다국어 (`AppLocalization`)**: `iris_fit_language_pref` / `key_language` (`UserPreferencesRepository`). 폴백: 선택 언어 → `En` → `Ko` → 키.
  - **현행 키 동기화**: `Ko`/`En`/`Ja`/`Es`/`Zh`/`Fr` **6개 언어 키 100% 일치** (기존 71개 누락 키 복구 + Adaptive UX 단축 라벨/스크롤 힌트/Gym 키 추가 반영, `AppLocalizationTest` 통과).
* **전체 삭제 (`clearAll()`)**: `CompletionRepository`, `MarkerPreferences`, `ColorTonePreferences`(`WHITE`), `eye_battery_measurement_v1`, `eye_exercise_prefs`, `iris_voice_mappings`, `eye_battery_snapshot_v1`, `care_reminder`, `break_reminder`, `EyeCheckHistoryStore`, `SnowmanGalleryManager`, `GlobalCheerManager.clearAllLocalCheerData`, `CareReminderScheduler.disable`, `IrisBuddyOverlayService.stop`, `AppFontScaleManager.reset`, `snowman_overflow_log.json`.

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `AppLocalization{Ja,Es,Zh,Fr}.kt` | ~~`Ko`/`En` 대비 71개 키 누락~~ → `feature/adaptive-foldable-ux`에서 6개 언어 100% 키 동기화 및 `AppLocalizationTest` 검증 완료. |
| **MEDIUM** | `CareReminderScheduler.kt` | `context.getString(R.string.care_*)` 사용으로 앱 내 언어 설정과 무관하게 OS 로케일로 알림 표시. |
| **MEDIUM** | `SettingsTab.kt:183` | `UsageAccessDisclosureDialog` 사전 고지 없이 OS Usage Access 설정으로 직행. |
| **MEDIUM** | `AdminDebugPanel.kt` | D-day / 동반자 수 슬라이더가 `EntitlementManager`에 연결되지 않은 No-op; `setDebugAdminOverride(true)` 미호출. |
| **LOW** | `BreakReminderScheduler`, `EyeComfortSettingsTab`, `PrivacyPolicyDialog`, `AdminManager.toggleProStatus` | 데드/반-데드 코드 정리 대상. |
