# [상세 설계서] 홈 위젯 & 오버레이 시스템 서비스 명세 (Widgets & System Overlay Spec)

- **문서 ID**: `DES-SYS-WIDGET-OVERLAY-01`
- **관련 파일**: `IrisFitWidgetProvider.kt`, `IrisFitWidgetProviders.kt`, `IrisBuddyOverlayService.kt`, `IrisBuddyFloatingView.kt`, `LumiOutingTileService.kt`, `YouTubeDetectionAccessibilityService.kt`, `IrisOutingRestoreReceiver.kt`
- **상태**: `[x]` 현행 스펙 반영 완료

---

## 1. 개요 (Overview)

본 설계서는 앱이 닫혀 있거나 사용자가 웹서핑, 유튜브, 다른 앱을 사용하는 도중에도 눈 건강 배터리 잔량을 모니터링하고 케어할 수 있는 **홈 화면 위젯**, **눈먼지 루미 화면 플로팅 오버레이**, **안드로이드 Quick Settings Tile**, **유튜브 감지 접근성 서비스**의 기술 명세서입니다.

---

## 2. 홈 화면 눈 배터리 위젯 (`IrisFitWidgetProvider.kt`)

```
┌──────────────────────────────────────┐
│ 🧊 IrisFit 눈 건강 배터리            │
│ 😃 95%  [ 최상 | 자세 🟢 ]           │  <-- 2x2 컴팩트 위젯
│ ⚡ 실시간 화면 사용량 반영           │
└──────────────────────────────────────┘
```

- **지원 크기**: 2x2 컴팩트 위젯 & 4x2 상세 위젯.
- **업데이트 파이프라인**: `EyeBatteryEngine` 상태 변화 시 `RemoteViews`를 통해 위젯 텍스트, 배터리 잔량(%), 표정 이모지 및 프로그래스 바를 실시간 갱신.

---

## 3. 화면 떠있는 '눈먼지 루미' 외출 모드 (`IrisBuddyOverlayService.kt`)

- **기능**: 사용자가 스마트폰을 사용할 때 화면 귀퉁이에 조그만 반딧불이/눈먼지 형태의 루미 캐릭터가 떠서 실시간 피로 상태에 반응.
- **인터랙션**:
  - 루미 아이콘 터치 시 1:1 대화 말풍선 팝업 (`AiCoachChatDialog`).
  - 드래그 앤 드롭으로 화면 원하는 구석으로 이동 및 가장자리 자석 흡착.
- **시스템 복원 (`IrisOutingRestoreReceiver.kt`)**:
  - 스마트폰 재부팅(`BOOT_COMPLETED`) 또는 앱 업데이트(`MY_PACKAGE_REPLACED`) 시 사용자가 이전에 켜둔 외출 모드 플로팅 뷰 상태를 자동 복원.

---

## 4. Quick Settings Tile (`LumiOutingTileService.kt`) & 유튜브 접근성 서비스

1. **상단 빠른 설정 타일 (`LumiOutingTileService`)**:
   - 안드로이드 상단 Quick Settings 패널에 `IrisFit 외출 모드` 타일을 등록하여 앱을 열지 않고 1-Tap 온/오프.
2. **유튜브 감지 접근성 서비스 (`YouTubeDetectionAccessibilityService`)**:
   - `com.google.android.youtube` 패키지 실행 감지 시 스마트 휴식 알림 타이머 가이드 표출.
