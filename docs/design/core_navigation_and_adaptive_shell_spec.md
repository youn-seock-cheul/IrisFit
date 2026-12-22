# [상세 설계서] 코어 앱 쉘, 네비게이션 & 적응형 레이아웃 (Core Navigation & Adaptive Shell)

- **문서 ID**: `DES-CORE-NAV-01`
- **관련 파일**: `MainActivity.kt`, `MainScreen.kt`, `IrisAdaptiveLayout.kt`, `IrisComponents.kt`, `AppFontScale.kt`, `LanguageManager.kt`, `OnboardingScreen.kt` (Dead), `BetaNoticeDialog` (Dead)
- **하위 적응형 UX 개편 설계**: [adaptive_foldable_ux_spec.md](adaptive_foldable_ux_spec.md) (`DES-UI-ADAPTIVE-01` — 1열 `520.dp` 통일, 3단계 버튼 적응형, 스크롤 단서)
- **빌드 사양**: `applicationId = "com.irisfit.app"`, `namespace = "com.example.myapplication"`, `minSdk = 33`, `targetSdk = 36`, `compileSdk = 36`, `versionName = "1.0.0"`, `versionCode = 26112920`
- **상태**: `[~]` 프로덕션 코어 동작 중 (일부 데드 코드 및 `IrisComponents.kt` 미커밋 컴파일 오류 확인)

---

## 1. 개요 (Overview)

IrisFit의 루트 액티비티(`MainActivity`)와 5개 탭 메인 쉘(`MainScreen`)의 화면 전환, 딥링크/푸시 알림 라우팅, 폼팩터별 적응형 레이아웃(Phone / Foldable / Tablet), 앱 전역 글꼴 스케일 및 컬러톤 테마 적용, 글로벌 오버레이(루미 플로팅 독, 프로필 팝업, AI 코치 시트, 페이월) 호스팅 구조를 정의합니다.

---

## 2. 화면 설계 (Screen & Navigation Architecture)

### 2.1 루트 라우팅 계층 (`MainActivity.kt`)
```
MainActivity (SingleTop, adjustResize)
  ├─ [Global Theme & Density Wrapper]
  │    ├─ LocalDensity: fontScale * AppFontScaleStep.multiplier (clamp 0.85f..1.85f)
  │    └─ MyApplicationTheme(colorTone = sessionModel.colorTone)
  │
  ├─ currentScreen == "exam"                ──▶ EyeExamScreen (전체 화면)
  ├─ currentScreen == "gym"                 ──▶ EyeGymGameScreen(initialMode) (전체 화면)
  ├─ currentScreen == "pursuit"             ──▶ SmoothPursuitGameScreen(initialMode) (전체 화면)
  ├─ currentScreen == "pursuit_orbit_select"──▶ PursuitOrbitSelectScreen [⚠️ UNREACHABLE]
  └─ else ("home")                          ──▶ MainScreen (5탭 쉘)
       └─ Root Paywall Overlay (showRootPaywall)
```

### 2.2 5탭 적응형 메인 쉘 (`MainScreen.kt` + `IrisAdaptiveLayout.kt`)
| 탭 인덱스 | 식별자 | 아이콘 리소스 | 대상 Composable | 비고 |
| :---: | :--- | :--- | :--- | :--- |
| `0` | `nav_home` | `ic_ms_home` / `ic_ms_home_fill` | `WellnessHomeTab` (`HomeTab.kt`) | 눈 건강 배터리 대시보드 |
| `1` | `nav_gym` | `ic_ms_visibility` / `ic_ms_visibility_fill` | `GymAndExamTab` (`GymTab.kt`) | 눈동자 훈련 & 자가점검 |
| `2` | `nav_cheer` | `ic_ms_snowflake` | `CheerTab` (`CheerTab.kt`) | 눈송이 3D 눈사람 응원 |
| `3` | `nav_pro_lounge` | `ic_ms_workspace_premium` | `ProSubscriptionTab` (`ProLoungeTab.kt`) | Pro 라운지 & 3D 갤러리 & 아이콘 |
| `4` | `nav_settings` | `ic_ms_settings` / `ic_ms_settings_fill` | `SettingsTab` (`SettingsTab.kt`) | 알림/권한/테마/데이터 관리 |

* **적응형 크롬 (`computeAdaptiveMetrics`)**:
  - `useRail == true` (Fold 펼침 / 태블릿): 좌측 `NavigationRail` + `VerticalDivider` + 우측 탭 콘텐츠.
  - `useRail == false` (일반 폰 / 커버 화면): 하단 `NavigationBar` (`IrisScreenSizeClass.NARROW` 시 컴팩트 모드).
* **전역 호스팅 컴포넌트 (`MainScreen` 내부)**:
  - `CompositionLocalProvider(LocalQuickProfileLauncher)` → 어느 탭에서나 우상단 아바타 터치 시 `IrisQuickProfileDialog` 오픈.
  - `IrisBuddyFloatingView`: 5개 탭 콘텐츠 위에 상시 부유하는 인앱 반딧불이 루미 독 (터치 시 `AiCoachBottomSheet` 오픈).
  - `AiCoachBottomSheet`: AI 눈 코치 루미 모달 시트.
  - `SmartDistanceEyeCheckDialog`: AI 코치 경유 40cm 7단계 명료도 자가점검 팝업.
  - `PaywallScreen`: `Dialog(usePlatformDefaultWidth = false)` 래핑 풀스크린 구독 페이월.

---

## 3. 데이터 설계 (Data & State Design)

| 상태 / 저장소 | 타입 / 키 | 설명 |
| :--- | :--- | :--- |
| `currentScreen` | `rememberSaveable` (`String`) | `"home"`, `"exam"`, `"gym"`, `"pursuit"`, `"pursuit_orbit_select"` |
| `selectedTab` | `rememberSaveable` (`Int`, `0..4`) | `MainScreen` 활성 탭 인덱스 |
| `eyeGymModeIdx` / `pursuitModeIdx` | `rememberSaveable` (`Int`, default `-1`) | 특정 훈련 모드 직접 진입 인덱스 (`-1`이면 모드 선택 칩 노출) |
| `AppFontScaleManager` | `eye_exercise_prefs` / `app_font_scale_step` | `NORMAL(1.00f)`, `LARGE(1.15f)`, `EXTRA_LARGE(1.30f)` |
| `LanguageManager` / `UserPreferencesRepository` | `iris_fit_language_pref` / `key_language` | `""`(자동), `"ko"`, `"en"`, `"ja"`, `"es"`, `"zh"`, `"fr"` |
| `PreferencesManager.isOnboardingCompleted` | `eye_exercise_prefs` / `is_onboarding_completed` | `MainScreen` 진입 시 무조건 `true` 강제 설정 (`OnboardingScreen` 바이패스) |

---

## 4. 기능 설계 (Functional & Routing Logic)

### 4.1 액티비티 생명주기 (`MainActivity.kt`)
1. **`attachBaseContext`**: `LanguageManager.wrapContext(newBase)`로 앱 선택 언어 로케일 컨텍스트 래핑.
2. **`onCreate`**:
   - `ProcessStartReminderRecovery.observe(this)` (프로세스 기동 시 1회 알림 복구)
   - `AppFontScaleManager.init(this)` (저장된 글꼴 배율 복원)
   - `FirebaseCheerRepository.initialize(this)` (익명 인증 + 프로필/FCM 토큰 초기화)
   - `savedInstanceState == null`일 때만 `handleIncomingIntent(intent)` 실행.
3. **`onResume` / `onPause` / `onStop`**:
   - `onResume`: `sessionModel.onEndSignal` 콜백 연결(`EndSignalPlayer`, 무음/방해금지 시 `signal_limited` 토스트), `sessionModel.activityResumed()`(센서 재등록), `billingManager.queryPurchases()`.
   - `onPause`: `sessionModel.activityPaused()`(센서 해제 및 진행 중인 휴식 일시정지), `signalPlayer.stop()`.
   - `onStop`: `sessionModel.activityStopped(isChangingConfigurations)` (화면 회전 시 세션 유지).

### 4.2 딥링크 및 알림 인텐트 라우팅 (`handleIncomingIntent` / `onNewIntent`)
1. **응원 딥링크 (`ACTION_VIEW`)**:
   - 지원 스킴/호스트: `irisfit://cheer`, `http(s)://irisfit.app/cheer*`, `https://irisfit-c05e5.web.app/cheer*`, `https://irisfit-c05e5.firebaseapp.com/cheer*`.
   - 쿼리 파라미터: `from` (최대 32자), `msg` (최대 120자).
   - 처리: `intent.data = null` 소비 → `GlobalCheerManager.receiveIncomingDeepLinkCheer()` → `pendingCheerTabRequest = true` (Tab 2 응원 탭 자동 이동).
2. **피로도 알림 액션 (`fatigue_action`)**:
   - `"rest"` → `pendingScreenRoute = "home"` + `pendingRestLaunch = true` (`recordsReady && !busy` 시 `sessionModel.prepare()` 즉시 실행).
   - `"gym"` → `"gym"` / `"pursuit"` → `"pursuit"`.
3. **알림 클릭 메시지 정리 (`clear_message_id`)**:
   - `FirebaseCheerRepository.deleteCheerMessage(this, clearMsgId)` 호출.
4. **일반 화면 이동 (`target_screen`)**:
   - `"cheer"` → Tab 2, `"gym"` → `eyeGymModeIdx = 0; currentScreen = "gym"`, `"pursuit"` → `pursuitModeIdx = 0; currentScreen = "pursuit"`, `"exam"` → `"exam"`, 기타 → Tab 0.

---

## 5. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **CRITICAL** | `IrisComponents.kt:191` (워킹트리 미커밋 변경) | 파일 중간(191행)에 `import` 구문이 삽입되어 Kotlin 컴파일 불가. 파일 최상단으로 이동 필요. |
| **HIGH** | `MainActivity.kt:127-131` | 응원 푸시 알림을 탭하면 `clear_message_id`가 즉시 `deleteCheerMessage()`를 호출해 사용자가 수신함에서 `[감사 답장 (+1)]`을 누르기도 전에 메시지 삭제를 시도함. |
| **MEDIUM** | `MainScreen.kt:283` vs `GymTab.kt:85` | `AiCoachBottomSheet` 경유 `onNavigateToPursuit`는 모드 0(무료)까지 모두 `isSmoothPursuitUnlocked()`로 차단하여 `GymTab`의 무료 정책과 불일치. |
| **MEDIUM** | `MainActivity.kt` Root Paywall | `showRootPaywall`은 `Surface` 내부에 직접 렌더링되는 반면 `MainScreen`은 `Dialog`로 래핑하여 백버튼/포커스 동작이 이원화됨. |
| **LOW** | `OnboardingScreen.kt`, `MainScreen.kt:363` (`BetaNoticeDialog`), `PursuitOrbitSelectScreen` | 모두 프로덕션에서 도달 불가능한 데드 코드(`MainScreen`이 `isOnboardingCompleted = true`를 강제 설정하고, `onNavigateToPursuitSelect`가 `"pursuit"`로 직행). |
