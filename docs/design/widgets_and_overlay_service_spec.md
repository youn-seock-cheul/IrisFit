# [상세 설계서] 홈 화면 위젯, 눈먼지 외출 모드 오버레이 & 인앱 플로팅 독 (Widgets & Overlay Spec)

- **문서 ID**: `DES-SYS-WIDGET-OVERLAY-01`
- **관련 파일**: `IrisFitWidgetProviders.kt` (`IrisFitWidget1Provider` / `BitmapWidgetProvider`), `IrisBuddyOverlayService.kt`, `IrisBuddyFloatingView.kt`, `LumiOutingTileService.kt`, `IrisOutingRestoreReceiver.kt`
- **미사용(Dead Code) / 스텁 파일**: `IrisFitWidgetProvider.kt` (미등록 데드), `IrisFitWidget2Provider.kt` (4라인 허위 주석 스텁), 위젯 2~6 잔존 XML 16개, `production/.../BlueLightFilterService.kt` (4라인 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt` (자동 종료 스텁), `debug/.../EyeExerciseOverlayService.kt` (디버그 카메라 프로토타입)
- **상태**: `[~]` 단일 4×2 캔버스 위젯, 시스템 오버레이, 인앱 플로팅 독, QS 타일 가동 중 (QS 타일 상태 지연 버그, 미등록 위젯/리소스 정리 필요)

---

## 1. 개요 (Overview)

본 설계서는 앱 외부/상단에서 눈 건강 상태를 지속 케어하는 4가지 프로덕션 컴포넌트의 실제 구현 규격을 정의합니다:
1. **홈 화면 눈 건강 요약 위젯 (`IrisFitWidget1Provider` / `BitmapWidgetProvider`)** — 유일한 등록 위젯
2. **시스템 오버레이 '눈먼지 루미 외출 모드' (`IrisBuddyOverlayService`)** — 타 앱 위 플로팅 포그라운드 서비스
3. **인앱 플로팅 루미 독 (`IrisBuddyFloatingView`)** — 앱 내 5개 탭 위 부유 Compose 오버레이
4. **안드로이드 Quick Settings 타일 (`LumiOutingTileService`)**

---

## 2. 홈 화면 위젯 (`IrisFitWidget1Provider` — `IrisFitWidgetProviders.kt`)

### 2.1 화면 및 레이아웃 설계
* **매니페스트 등록**: `IrisFitWidget1Provider` 1종만 등록 (`@xml/iris_fit_widget_info_1`, `minWidth=250dp`, `minHeight=110dp`, `resizeMode="horizontal|vertical"`, `updatePeriodMillis=86400000`, `@layout/iris_fit_widget_1`). *(위젯 2~6은 2026-11-12 제거 완료)*
* **렌더링 방식**: `800×380` 픽셀 플랫 다크 네이비(`#121924`) 라운드 `Bitmap`을 코드로 그려 `ImageView(R.id.widget_image)`에 주입 (이모지/그림자/애니메이션 없음).
  - **좌측**: 원형 눈 건강 배터리 게이지 (`EyeBatterySnapshotStore.readToday(context)` 기반 4단계 색상 `#00E676`/`#FFC107`/`#FF9800`/`#FF5252`, 미측정 `#A0A0A0`).
  - **우측**: 오늘 휴식 완료(`screen_rest` / 5회), 오늘 훈련 완료(`eye_gym` + `smooth_pursuit` / 3회), 일일 목표 달성률(두 진행률 평균 `%`) + 2개 진행 막대.
* **인터랙션 & 갱신**: 탭 시 `MainActivity` (`target_screen = "home"`) 실행; `GuidedSessionViewModel` 5개 지점에서 `BitmapWidgetProvider.updateWidget1(context)` 호출.

---

## 3. 시스템 오버레이 '눈먼지 루미 외출 모드' (`IrisBuddyOverlayService.kt`)

### 3.1 포그라운드 서비스 & 권한
* **매니페스트**: `exported="false"`, `foregroundServiceType="specialUse"` (`PROPERTY_SPECIAL_USE_FGS_SUBTYPE`).
* **알림**: 채널 `irisfit_lumi_outing_channel` (`IMPORTANCE_LOW`), ID `3042`, `[외출 모드 끄기]` 액션(`ACTION_STOP`).
* **필수 권한**: `SYSTEM_ALERT_WINDOW` (`Settings.canDrawOverlays`).

### 3.2 타 앱 감지 & 자동 숨김 규칙 (`2,500ms` 폴링)
* **화면 상태 수신**: `SCREEN_OFF` 시 오버레이 숨김 및 폴링 정지, `SCREEN_ON`/`USER_PRESENT` 시 400ms 후 재개.
* **1시간 스누즈**: `prefs.lastBuddyDismissTimeEpoch` 기준 `SNOOZE_MS = 3,600,000ms` 동안 숨김 (명시적 `start()` 시 초기화).
* **포그라운드 패키지 판별 (`UsageStatsManager.queryEvents(now - 12s, now)`)**:
  - Usage Stats 미허용 시 안전 폴백(`true` — 항상 노출).
  - **항상 숨김 (`SENSITIVE_EXCLUSIONS`)**: 자사 앱(`com.irisfit.app`), 금융/결제(`bank, pay, card, wallet, kakaopay, toss, samsungpay`), `camera`, `dialer`, `incallui`, `launcher`, `trebuchet`, `systemui`, `settings`.
  - **`isOutingVideoReadingOnly == true` (기본값)**: 21개 영상/웹툰/독서/브라우저 화이트리스트 앱(YouTube, Netflix, Disney+, Prime, 네이버/카카오웹툰, Kindle, 리디, 밀리, Instagram, TikTok, Twitch, 치지직, 아프리카, Chrome, 삼성 브라우저, 네이버 등) 또는 `CATEGORY_VIDEO / GAME / NEWS` 앱에서만 노출. *(접근성 서비스 `YouTubeDetectionAccessibilityService`는 사용하지 않음!)*

### 3.3 오버레이 UI 2단계 (`TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE`)
1. **눈먼지 오비 (`LumiDustOrbView`)**: `34.dp` 반투명 민트/시안 맥동 반딧불이 + 눈 2점. 자유 드래그 후 놓으면 좌/우 가장자리(`6.dp` 여백)로 자석 흡착.
2. **확장 미니 휴식 카드 (`expandLumiFacePanel`)**: 오비 탭 시 `AiCoachChatDialog`가 아닌 **네이티브 `WindowManager` 다크 카드(`max 276dp`)**가 펼쳐짐:
   - 사용자 선택 3D 조디악 아바타 + **제자리 20초 미니 눈 휴식 타이머** (`20~13s` 멀리 보기 → `12~7s` 깜빡임 → `6~1s` 이완 → `90ms` 진동 + 1.8초 후 자동 접힘)
   - `[전체 훈련 열기]` (`MainActivity` `target_screen = "gym"`), `[1시간 숨기기]`, `[외출 모드 종료]`.

---

## 4. 인앱 플로팅 루미 독 (`IrisBuddyFloatingView.kt`)

* `MainScreen.kt` 5개 탭 위에 상시 부유하는 **고정 반딧불이 오비** (`58dp` narrow / `66dp` normal, 프로필 아바타 변경과 무관하게 반딧불이 유지).
* **자세·피로 반응**: `DEVICE_FLAT` / `DEVICE_FACE_DOWN` 시 `alpha = 0.50f` 수면 모드; 배터리 점수별 색상 및 꼬리 고정 말풍선(`LumiAnchoredSpeechBubble`, 화면 `45%` 기준 좌우 자동 반전, `3.2s/4.8s` 자동 숨김).
* **위치 영속화**: 드래그 종료 시 정규화 좌표(`lumi_pos_x`, `lumi_pos_y` `0f..1f`) 저장; 탭 시 `AiCoachBottomSheet` 오픈.

---

## 5. Quick Settings 타일 (`LumiOutingTileService.kt`)

* 상단 빠른 설정 패널에서 1-Tap으로 `IrisBuddyOverlayService` 토글. 오버레이 권한 부재 시 Android 14+ `startActivityAndCollapse(PendingIntent)`로 설정 화면 이동.

---

## 6. 현행 코드 감사 및 결함/개선 과제

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **MEDIUM** | `IrisBuddyOverlayService.kt` | `detectForegroundPackage()`가 최근 `12초` 이벤트만 조회하므로, 영상 시청 도중 서비스가 재시작되면 `lastKnownForegroundPkg == null` 상태가 되어 사용자가 앱을 전환할 때까지 오비가 표시되지 않음. 또한 `isOutingVideoReadingOnly`를 끌 수 있는 UI 토글이 없음. |
| **LOW** | `LumiOutingTileService.kt` | `onClick()`에서 `stop()` 직후 `refreshTileState()`를 동기 호출하여 `onDestroy()` 완료 전까지 타일이 `STATE_ACTIVE`로 남는 미세 지연 버그. |
| **LOW** | `IrisFitWidgetProvider.kt`, `IrisFitWidget2Provider.kt`, 위젯 2~6 XML 16개 | 미등록 데드 클래스 및 미사용 레이아웃/XML/프리뷰 리소스 16개 정리 필요. |
