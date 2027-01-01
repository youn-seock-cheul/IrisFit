# [상세 설계서 08] 위젯, 눈먼지 외출 오버레이, 수신기 & 릴리스 경계 (Widgets & System)

- **문서 ID**: `SPEC-08-SYSTEM`
- **관련 파일**: `IrisFitWidgetProviders.kt` (`IrisFitWidget1Provider` / `BitmapWidgetProvider`), `IrisBuddyOverlayService.kt`, `IrisBuddyFloatingView.kt`, `LumiOutingTileService.kt`, `IrisOutingRestoreReceiver.kt`, `CheerNotificationDeleteReceiver.kt`, `CareReminderReceiver`, `ProcessStartReminderRecovery.kt`, `IrisFitFirebaseMessagingService.kt`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/debug/AndroidManifest.xml`
- **데드 코드 / 스텁**: `IrisFitWidgetProvider.kt` (미등록), `IrisFitWidget2Provider.kt` (4라인 허위 주석 스텁), 위젯 2~6 잔존 XML 16개, `production/.../BlueLightFilterService.kt`, `debug/.../YouTubeDetectionAccessibilityService.kt`, `debug/.../EyeExerciseOverlayService.kt`
- **상태**: `[!]` **릴리스 빌드 경계 위반 확인** (`main/AndroidManifest.xml`의 `CAMERA` 권한 잔존) · 2027-01-01 갱신: 먼지 루미 팝업 아바타 프로필 얼굴 일치(#67); 보행 감지 레드 톤 경고는 PR 진행 중(미머지)

---

## 1. 개요 (Overview)

앱 외부/상단에서 눈 건강을 지속 케어하는 **홈 화면 위젯 1종**, **눈먼지 루미 외출 모드 오버레이 서비스**, **인앱 플로팅 독**, **Quick Settings 타일**, **시스템 브로드캐스트 수신기**, 그리고 **Gradle 릴리스 검증 경계**를 정의합니다.

---

## 2. 화면·서비스 설계: 위젯 & 오버레이 4종

1. **홈 화면 눈 건강 요약 위젯 (`IrisFitWidget1Provider`, 유일 등록)**:
   - `@xml/iris_fit_widget_info_1` (`250×110dp`, 4×2 리사이징), `800×380` 플랫 다크 네이비(`#121924`) `Bitmap` 렌더링 (`EyeBatterySnapshotStore.readToday()` + 오늘 휴식/5 · 훈련/3 달성률 `%`). 탭 시 홈 이동, `GuidedSessionViewModel` 5지점에서 갱신.
2. **눈먼지 외출 모드 (`IrisBuddyOverlayService`, `specialUse` FGS)**:
   - 채널 `irisfit_lumi_outing_channel`(ID `3042`), `SYSTEM_ALERT_WINDOW` 필요, `2,500ms` 폴링(`SCREEN_OFF` 일시정지, 1시간 스누즈 지원).
   - `UsageStatsManager.queryEvents(now - 12s, now)` 기반: 자사·금융/결제·카메라·전화·런처·시스템UI 제외, `isOutingVideoReadingOnly=true` 시 21개 영상/웹툰/독서/브라우저 앱 또는 `CATEGORY_VIDEO/GAME/NEWS`에서만 노출.
   - `34.dp` 맥동 반딧불이 오비(좌/우 자석 흡착) 탭 시 네이티브 다크 카드(`max 276dp`) 전개 → 제자리 20초 미니 눈 휴식, 전체 훈련 이동, 1시간 숨김, 종료.
   - **팝업 아바타 = 선택된 프로필 얼굴(PR #67 `c9e208f`)**: 카드의 `48.dp` 아바타는 `PreferencesManager.selectedProfileZodiacId`를 `getProfileAvatarDrawableRes(zodiacId)`로 변환한다. 무드 아바타 `101..104`는 `lumi_mood_1_optimal`~`lumi_mood_4_danger`(`isMoodSticker`, `FIT_CENTER` + `3dp` 패딩), 12지 `1..12`는 `snowman_zodiac_face_01..12`, 그 외(No.00 포함)는 `lumi_origin_profile_3d`를 `CENTER_CROP`으로 표시해 프로필·오버레이 아바타를 일치시켰다.
3. **인앱 플로팅 루미 독 (`IrisBuddyFloatingView`)**:
   - `MainScreen` 5개 탭 위 부유 고정 반딧불이(`58dp` narrow / `66dp` normal), 자세(`DEVICE_FLAT`/`FACE_DOWN` 시 반투명 수면) 및 배터리 반응 꼬리 말풍선(`45%` 좌우 자동 반전, `lumi_pos_x/y` 저장), 탭 시 `AiCoachBottomSheet` 오픈.
4. **Quick Settings 타일 (`LumiOutingTileService`)**: 상단 빠른 설정 패널에서 외출 모드 1-Tap 토글.

> **[계획/진행 중 — 미머지]** 보행(스몸비) 감지 시 먼지 루미 오버레이를 반투명 장밋빛 레드 톤으로 물들이는 경고: `Sensor.TYPE_STEP_DETECTOR`(필요 시 `ACTIVITY_RECOGNITION`) 기반 슬라이딩 윈도우로 걷는 중임을 판정해 오비 색조만 바꾸고, 투명도(반투명)를 유지하는 안. 2027-01-01 기준 PR 작업 중이며 `master`에는 머지되지 않았다. 확정 구현이 머지되면 본 문서를 갱신한다.

---

## 3. 매니페스트 등록 수신기·서비스 & Gradle 릴리스 경계

* **수신기/복구**: `IrisOutingRestoreReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` 시 외출 모드 자동 복원), `CheerNotificationDeleteReceiver`, `CareReminderReceiver`, `BreakReminderReceiver`, `ProcessStartReminderRecovery` (`MainActivity.onCreate()` 1회).
* **Gradle 소스셋 분리 (`app/build.gradle.kts`)**:
  - `main`: `src/production/kotlin` + `src/main/java/.../{ai, data, reminder, ui/theme}`
  - `debug` 전용: `src/main/java/.../{service, vision}` + CameraX `1.6.2` + ML Kit Face Detection `16.1.7`
* **자동화 릴리스 가드 3종**: `verifyReleaseBoundary` (금지 권한 `CAMERA` 등·금지 서비스·금지 모듈 차단), `verifyReleaseSigningConfig`, `verifyReleaseBundleNativeAlignment` (64비트 16KB ELF ALIGN 검증).

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **BLOCKER** | `app/src/main/AndroidManifest.xml:18` | `main` 매니페스트에 `android.permission.CAMERA`가 선언되어 있어 **`verifyReleaseBoundary`가 Release 시 무조건 실패**함 (`debug/AndroidManifest.xml`에만 유지 필요). |
| **MEDIUM** | `IrisBuddyOverlayService.kt` | `12초` 폴링 윈도우만 조회하여 영상 시청 중 서비스 재시작 시 앱 전환 전까지 미노출; `isOutingVideoReadingOnly` 토글 UI 부재. |
| **LOW** | `LumiOutingTileService.kt` | `stop()` 직후 동기 `refreshTileState()` 호출로 타일 상태 반영이 한 박자 지연됨. |
| **LOW** | `IrisFitWidgetProvider`, `IrisFitWidget2Provider`, XML 16개 | 미등록 데드 위젯 클래스 및 잔존 XML 16개 정리 필요. |

---

## 5. 2027-01-01 갱신 내역

* **PR #67 (`c9e208f`) — 먼지 루미 팝업 아바타 일치 (`IrisBuddyOverlayService.kt`)**: 기존에는 12지·무드 모두 전신 아트(`snowman_zodiac_XX`)와 `lumi_origin_00`을 썼다. 프로필 얼굴 이미지(`lumi_origin_profile_3d`, `snowman_zodiac_face_01..12`)로 교체하고 `isMoodSticker = zodiacId in 101..104` 분기를 추가해 무드 스티커만 `FIT_CENTER + 3dp 패딩`, 나머지는 `CENTER_CROP`으로 표시한다(프로필 팝업·상단 아바타와 동일 규칙).
* **진행 중(미머지)**: 보행 감지(`TYPE_STEP_DETECTOR`) 반투명 레드 톤 먼지 루미 경고는 별도 PR 진행 중이며, 2027-01-01 기준 머지된 변경이 아니다.
