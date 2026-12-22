# [상세 설계서] 시스템 브로드캐스트 수신기, 부팅 복원 & 빌드 릴리스 경계 (System Receivers & Release Boundary Spec)

- **문서 ID**: `DES-SYS-INTEGRATION-01`
- **관련 파일**: `IrisOutingRestoreReceiver.kt`, `CheerNotificationDeleteReceiver.kt`, `CareReminderScheduler.kt` (`CareReminderReceiver`), `ProcessStartReminderRecovery.kt`, `IrisFitFirebaseMessagingService.kt`, `HealthConnectRationaleActivity.kt`, `app/build.gradle.kts` (`VerifyReleaseBoundary`, `VerifyNativeAlignment`, `verifyReleaseSigningConfig`), `app/src/main/AndroidManifest.xml`, `app/src/debug/AndroidManifest.xml`
- **상태**: `[!]` **릴리스 빌드 경계 위반 확인** (`main/AndroidManifest.xml`의 `CAMERA` 권한 및 `EyeExamScreen.kt`의 Debug `CameraXLiveView` 참조)

---

## 1. 개요 (Overview)

IrisFit의 안드로이드 OS 시스템 이벤트 수신기(재부팅·앱 업데이트·시간 변경·알림 스와이프 삭제·FCM 수신)와 Google Play 출시 품질을 강제하는 Gradle 릴리스 검증 경계(`VerifyReleaseBoundary`, `VerifyNativeAlignment`, `verifyReleaseSigningConfig`)를 통합 정의합니다.

---

## 2. 매니페스트 등록 시스템 수신기 & 서비스 전수 목록 (`AndroidManifest.xml`)

| 컴포넌트 | 종류 | `exported` | 수신 액션 / 역할 | 비고 |
| :--- | :---: | :---: | :--- | :--- |
| `IrisOutingRestoreReceiver` | Receiver | `true` | `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` | `isLumiOutingEnabled && canDrawOverlays` 시 `IrisBuddyOverlayService.start()` 자동 복원 (`runCatching` 방어) |
| `CheerNotificationDeleteReceiver` | Receiver | `false` | `com.irisfit.app.ACTION_DELETE_CHEER_NOTIFICATION` | 응원 알림 스와이프 삭제 시 Firestore 메시지 삭제 시도 (⚠️ `firestore.rules` `allow delete: if false` 충돌) |
| `CareReminderReceiver` | Receiver | `false` | `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` | 케어 알림 알람 자동 재예약 (`CareReminderScheduler.restore()`) |
| `BreakReminderReceiver` | Receiver | `false` | 명시적 알람 브로드캐스트 | 20분 휴식 알림 수신 (프로덕션 UI 미호출) |
| `IrisFitWidget1Provider` | Receiver | `true` | `APPWIDGET_UPDATE` | 홈 화면 4×2 캔버스 위젯 유일 등록자 |
| `IrisFitFirebaseMessagingService` | Service | `false` | `com.google.firebase.MESSAGING_EVENT` | `onNewToken` 토큰 갱신 및 `onMessageReceived` 응원 푸시 처리 |
| `IrisBuddyOverlayService` | Service | `false` | `foregroundServiceType="specialUse"` | 눈먼지 루미 외출 모드 오버레이 |
| `LumiOutingTileService` | Service | `true` | `QS_TILE` (`BIND_QUICK_SETTINGS_TILE`) | 상단 빠른 설정 타일 |
| `EyeExerciseOverlayService` | Service (Debug Only) | `false` | `foregroundServiceType="camera"` | `app/src/debug/AndroidManifest.xml` 전용 |

---

## 3. 프로세스 시작 복구 (`ProcessStartReminderRecovery.kt`)

* `MainActivity.onCreate()`에서 1회 호출(`restoredThisProcess` 가드).
* `CareReminderScheduler.restore()` 및 `BreakReminderScheduler.restore()`를 안전하게 실행하여 부팅/프로세스 종료 후 누락된 알람을 복구합니다.

---

## 4. Gradle 소스셋 분리 및 릴리스 검증 경계 (`app/build.gradle.kts`)

### 4.1 소스셋 구성 (`sourceSets`)
* **`main` (Production + Release)**: `src/production/kotlin`, `src/main/java/.../{ai,data,reminder,ui/theme}`.
* **`debug` 전용**: `src/main/java/.../{service,vision}` + `debugImplementation` (`face-detection:16.1.7`, `camera-core/camera2/lifecycle/view:1.6.2`, `lifecycle-service:2.8.7`).
* **미컴파일 레거시 디렉토리**: `src/main/java/.../ui/` (`WellnessHome.kt`, `AiCoachChatDialog.kt`, `CalibrationScreen.kt`, `DynamicIconSelectorDialog.kt`, `YouTubeAccessibilityGuideDialog.kt`, `PrivacyPolicyDialog.kt`) 및 `src/main/java/.../MainActivity.kt`는 `sourceSets.main`에서 제외되어 컴파일되지 않음.

### 4.2 자동화 릴리스 검증 태스크 3종
1. **`verifyReleaseBoundary`** (`packageRelease` / `bundleRelease` 선행 의존):
   - 금지 권한: `CAMERA`, `REQUEST_INSTALL_PACKAGES`, `READ_CONTACTS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `health.READ_HEART_RATE`, `health.READ_EXERCISE`.
   - 금지 서비스: `EyeExerciseOverlayService`, `MyFirebaseMessagingService`.
   - 금지 런타임 모듈: `firebase-analytics`, `firebase-crashlytics`, `firebase-database`, `firebase-iid`, `firebase-core`, `face-detection`, `androidx.camera`.
2. **`verifyReleaseSigningConfig`**: 루트 `keystore.properties` 및 서명 파일/키 유효성 검증.
3. **`verifyReleaseBundleNativeAlignment` / `verify*NativeAlignment`**: Android 15+ 필수 요건인 64비트(`.so`) 16 KB ELF LOAD 세그먼트 정렬 검증.

---

## 5. 현행 코드 감사 및 릴리스 차단 결함 (Release Blockers)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **BLOCKER** | `app/src/main/AndroidManifest.xml:18` | `main` 매니페스트에 `android.permission.CAMERA`가 선언되어 있어 **`verifyReleaseBoundary`가 Release 빌드 시 무조건 실패**함 (`debug/AndroidManifest.xml`로만 격리 필요). |
| **BLOCKER** | `EyeExamScreen.kt:78, 259` | 프로덕션 소스셋에서 Debug 전용 `CameraXLiveView`를 직접 import/호출하여 **Release 컴파일 실패**. `SmartCameraDistanceProvider`로 교체 필수. |
| **MEDIUM** | `app/src/main/AndroidManifest.xml:10` | `SYSTEM_ALERT_WINDOW` 및 `FOREGROUND_SERVICE_SPECIAL_USE`는 `IrisBuddyOverlayService`를 위해 `main`에 포함되어 있으며 `verifyReleaseBoundary`에서는 허용되나, Google Play 심사 시 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` 소명 동영상 제출이 필수임. |
