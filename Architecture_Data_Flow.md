# IrisFit 애플리케이션 아키텍처 및 데이터 흐름 (Architecture & Data Flow)

본 문서는 **2026-12-22 현행 소스 코드 기준**(2027-01-01 PR #58~#70 반영)으로 IrisFit(`applicationId = com.irisfit.app`, `namespace = com.example.myapplication`, `minSdk = 33`, `targetSdk/compileSdk = 36`)의 빌드 소스셋, MVVM 계층 구조, 로컬/클라우드/결제 데이터 흐름을 정의하는 단일 진실 공급원(SSOT)입니다.

---

## 1. 빌드 소스셋 및 모듈 경계 (`app/build.gradle.kts`)

IrisFit은 출시용 프로덕션 코드와 카메라/실험용 디버그 코드를 Gradle `sourceSets` 단계에서 물리적으로 분리합니다.

| SourceSet | 포함 경로 | 주요 역할 |
| :--- | :--- | :--- |
| **`main` (Production + Release)** | `src/production/kotlin`<br>`src/main/java/.../{ai, data, reminder, ui/theme}` | 출시 대상 전체 Compose UI, ViewModel, 배터리 엔진, Health Connect, Firebase 응원, Play Billing `9.2.1`, Gemini Nano, 위젯 1종, 외출 모드 오버레이 |
| **`debug` 전용** | `src/debug/kotlin` (`SmartCameraDistanceProvider`)<br>`src/main/java/.../{service, vision}` | CameraX `1.6.2` + ML Kit Face Detection `16.1.7` 거리 측정, `EyeExerciseOverlayService`, 디버그 스텁(`BlueLightFilterService`, `YouTubeDetectionAccessibilityService`) |
| **`release` 전용** | `src/release/kotlin` (`SmartCameraDistanceProvider` No-op) | 100% 카메라 프리 경계 (`verifyReleaseBoundary` + `verifyReleaseBundleNativeAlignment` 16KB ELF 검증 자동 실행) |
| **미컴파일 레거시** | `src/main/java/.../ui/*`, `src/main/java/.../MainActivity.kt` | `sourceSets.main`에서 명시적으로 제외된 과거 프로토타입 파일 |

> [!WARNING]
> 현행 코드에서 `src/production/.../EyeExamScreen.kt`가 Debug 전용 `CameraXLiveView`를 import하고 있으며 `src/main/AndroidManifest.xml`에 `CAMERA` 권한이 남아 있어 Release 빌드 경계가 위반된 상태입니다. (조치 예정 — [08_widgets_and_system.md](docs/design/08_widgets_and_system.md) 참조)

---

## 2. 패키지 계층 구조 (MVVM + Repository)

* **`com.example.myapplication.ui`**: Jetpack Compose Material 3 기반 5탭 쉘(`MainScreen`), 화면(`HomeTab`, `GymTab`, `CheerTab`, `ProLoungeTab`, `SettingsTab`, `EyeExamScreen`, `EyeGymGameScreen`, `SmoothPursuitGameScreen`, `PaywallScreen`), 카드/팝업(`WellnessHome`, `RestHistoryCard`, `GoalAchievementCard`, `AiCoachBottomSheet`, `IrisQuickProfileDialog`, `SmartDistanceEyeCheckDialog`, `AdminControlTowerDialog`), 디자인 시스템(`IrisComponents`, `IrisAdaptiveLayout`).
* **`com.example.myapplication.session`**: 핵심 비즈니스 로직 및 상태 관리
  - `GuidedSessionViewModel` (861라인 — 앱 전역 상태 허브)
  - `EyeBatteryEngine` / `EyeBatteryCalculator` / `EyeBatteryDrainRate`·`EyeBatteryDrainPause` / `EyeBatterySnapshotStore` / `EyePedometerCalculator`
  - `GuidedSession` / `WorkoutCompletion` / `CompletionRepository` / `FileCompletionStorage` (`guided_sessions_v1.txt`)
  - `AppLocalization` + 6개 국어 정적 맵 (`AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt` — 자동 번역 API 미사용, 순수 정적 맵 + `En → Ko` 폴백)
* **`com.example.myapplication.ai`**: `GeminiNanoCoachManager` (ML Kit GenAI Prompt API + 6개 국어 응급 증상 가드레일 + 로컬 폴백), `LumiActionRouter` (14종 결정론적 명령 라우터).
* **`com.example.myapplication.data`**:
  - 기기/건강 센서: `ScreenTimeManager` (`ScreenUseWeighting`), `SmartDevicePoseDetector` (`PoseClassifier`), `HealthConnectManager`
  - 소셜/음성/설정: `GlobalCheerManager`, `FirebaseCheerRepository`, `SnowmanGalleryManager`, `ProfileAvatarManager`, `IrisVoiceManager`, `SnowmanSoundManager`, `IrisChimePlayer`, `DynamicIconManager`, `PreferencesManager`, `EyeBatteryRepository`, `UserPreferencesRepository` (`RepositoryLock`)
* **`com.example.myapplication.billing` & `model`**: `BillingManager` (Play Billing `9.2.1`), `EntitlementManager` (90일 체험 + Pro 게이트), `SubscriptionState`.
* **`com.example.myapplication.service` & `receiver` & `reminder`**: `IrisBuddyOverlayService` (`specialUse` FGS), `LumiOutingTileService`, `IrisOutingRestoreReceiver`, `CheerNotificationDeleteReceiver`, `CareReminderScheduler`/`CareReminderReceiver`, `ProcessStartReminderRecovery`, `IrisFitFirebaseMessagingService`.
* **`com.example.myapplication.widget`**: `IrisFitWidget1Provider` (`BitmapWidgetProvider`, `800×380` 캔버스 — 유일 등록 위젯).
* **`com.example.myapplication.admin`**: `AdminManager` (`BuildConfig.DEBUG` + SHA-256 + 10분 락아웃).

---

## 3. 도메인별 데이터 흐름 (Data Flow Pipelines)

### 3.1 눈 건강 배터리 & 로컬 영속화 (Local-First)
```mermaid
flowchart LR
    Usage["UsageStatsManager<br/>(앱 카테고리·야간 배율)"] --> Engine["EyeBatteryEngine<br/>(-1%/15m, 자세 델타, 시간순 회복)"]
    Pose["SmartDevicePoseDetector<br/>(가속도·자이로·근접)"] --> Engine
    HC["HealthConnectManager<br/>(READ_SLEEP, READ_STEPS)"] --> Engine
    Ledger["CompletionRepository<br/>(guided_sessions_v1.txt)"] --> Engine
    Engine --> VM["GuidedSessionViewModel"]
    VM --> UI["HomeTab / RestHistoryCard"]
    VM --> Snap["EyeBatteryRepository<br/>(eye_battery_measurement_v1)"]
    Snap --> Widget["IrisFitWidget1Provider<br/>(BitmapWidgetProvider)"]
```

* **1탭 `운전·거치 중` 일시정지 (2027-01-01 PR #70 `b8d9438`)**: 홈 배터리 카드의 소모 속도 배지(`EyeBatteryDrainRate`)를 탭하면 `GuidedSessionViewModel.toggleDrainPause()`가 실행된다. 일시정지 시작 시점의 가중 사용 분·자세 누적·시각을 `eye_battery_measurement_v1`의 `drain_pause_<date>_*` 키에 저장하고, 일시정지 중에는 `EyeBatteryDrainPause.effectiveWeightedMinutes()`가 가중 화면 사용 시간을 시작 시점으로 고정하며 자세 기록도 멈춘다. 해제 시 그 사이 누적분을 `excluded_weighted`/`excluded_screen`에 합산해 이후 계산에서 제외하고 스냅샷·위젯을 갱신한다.
* **보안/로컬 원칙**: 화면 사용 시간, 자세 센서, Health Connect 수면/걸음, 휴식/훈련 기록, 온디바이스 Gemini Nano 대화 이력은 100% 기기 내부(`SharedPreferences`, `AtomicFile`, `allowBackup="false"`)에서만 처리되며 외부 서버로 송신되지 않습니다.

### 3.2 선택적 소셜 응원 파이프라인 (Firebase)
* **구성**: Firebase Auth(익명 로그인) → Firestore (`users/{uid}`, `handles/{sha256}`, `user_devices/{uid}`, `cheer_messages/{id}`, `cheer_reactions/{id}`, `cheer_rate_limits/{uid}`) → Cloud Functions v2 (`functions/index.js`: `sendCheerPushNotification`, `sendCheerReactionNotification`) → FCM (`IrisFitFirebaseMessagingService`) + 로컬 알림(`irisfit_cheer_channel_v2`).
* **감사 주의**: 현행 클라이언트 `FirebaseCheerRepository.kt`와 서버 `firestore.rules`/`functions/index.js` 간 6건의 계약 불일치가 존재하며, [04_cheer_tab.md](docs/design/04_cheer_tab.md)에 상세 정리되어 있습니다.

### 3.3 온디바이스 AI 파이프라인 (Gemini Nano)
* `AiCoachBottomSheet` 입력 → 1차 `LumiActionRouter.parse()` (14종 로컬 액션 즉시 실행) → 2차 `GeminiNanoCoachManager.containsUrgentSymptom()` (6개 국어 의료 응급 증상 차단) → 3차 `ML Kit GenAI Prompt API` (Android AICore 온디바이스 추론) → 미지원/오류 시 6개 국어 로컬 규칙 폴백.

### 3.4 Google Play 결제 파이프라인 (PBL `9.2.1`)
* `BillingManager`가 `ProductType.SUBS` (`irisfit_pro_monthly`, `irisfit_pro_yearly`) 동적 가격 조회 및 구매 승인(`acknowledgePurchase`) 수행 → `EntitlementManager` (`irisfit_subscription_prefs`)에 반영 → `MainActivity.onResume()` 시 `queryPurchases()` 자동 동기화.

### 3.5 동적 런처 아이콘 & 글꼴/테마
* **10종 동적 아이콘**: `AndroidManifest.xml`의 `<activity-alias>` 10종(`.MainActivityDefault`..`.MainActivityGalaxy`)을 `DynamicIconManager`가 2단계(Target Enable → Others Disable)로 안전 스위칭.
* **테마/글꼴**: `MyApplicationTheme(colorTone)` 6종 컬러톤(`appearance_v1.txt`) + `AppFontScaleManager`(100%/115%/130%) `LocalDensity` 오버라이드.
