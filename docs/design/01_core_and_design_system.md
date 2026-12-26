# [상세 설계서 01] 코어 앱 쉘, 네비게이션 & 적응형 디자인 시스템 (Core Shell & Adaptive UX)

- **문서 ID**: `SPEC-01-CORE`
- **관련 파일**: `MainActivity.kt`, `MainScreen.kt`, `IrisAdaptiveLayout.kt`, `IrisComponents.kt`, `AppFontScale.kt`, `LanguageManager.kt`, `OnboardingScreen.kt` (Dead), `BetaNoticeDialog` (Dead)
- **빌드 사양**: `applicationId = "com.irisfit.app"`, `namespace = "com.example.myapplication"`, `minSdk = 33`, `targetSdk = 36`, `compileSdk = 36`, `versionName = "1.0.0"`, `versionCode = 26112920`
- **상태**: `[x]` **적응형 UX 개편(1열 `520.dp` + 3단계 버튼 + 스크롤 단서 + 6개 국어 누락 71키 복구 포함) 구현 및 단위 테스트(140/140)·5종 폼팩터 프리뷰 검증 완료** (`feature/adaptive-foldable-ux`)

---

## 1. 개요 (Overview)

IrisFit의 루트 액티비티(`MainActivity`), 5개 탭 적응형 쉘(`MainScreen`), 딥링크/푸시 알림 라우팅, 폼팩터별 일관된 Look & Feel(폴드 커버·폴드 펼침·일반 S시리즈), 실측 폭 기반 3단계 적응형 버튼 텍스트, 하단 스크롤 단서 오버레이(`IrisScrollMoreOverlay`), 전역 글꼴/컬러톤 적용을 정의합니다.

---

## 2. 화면 설계: 루트 라우팅 & 폼팩터 레이아웃

### 2.1 루트 라우팅 계층 (`MainActivity.kt`)
```
MainActivity (SingleTop, adjustResize)
  ├─ [Global Theme & Density Wrapper]
  │    ├─ LocalDensity: fontScale * AppFontScaleStep.multiplier (clamp 0.85f..1.85f)
  │    └─ MyApplicationTheme(colorTone = sessionModel.colorTone)
  ├─ currentScreen == "exam"                ──▶ EyeExamScreen (전체 화면)
  ├─ currentScreen == "gym"                 ──▶ EyeGymGameScreen(initialMode) (전체 화면)
  ├─ currentScreen == "pursuit"             ──▶ SmoothPursuitGameScreen(initialMode) (전체 화면)
  ├─ currentScreen == "pursuit_orbit_select"──▶ PursuitOrbitSelectScreen [⚠️ UNREACHABLE]
  └─ else ("home")                          ──▶ MainScreen (5탭 쉘 + Root Paywall)
```

### 2.2 5탭 적응형 메인 쉘 (`MainScreen.kt` + `IrisAdaptiveLayout.kt`)
| 탭 | 식별자 | 아이콘 | 대상 Composable | 상세 설계 |
| :-: | :--- | :--- | :--- | :--- |
| `0` | `nav_home` | `ic_ms_home` / `_fill` | `WellnessHomeTab` (`HomeTab.kt`) | [02_home_tab.md](02_home_tab.md) |
| `1` | `nav_gym` | `ic_ms_visibility` / `_fill` | `GymAndExamTab` (`GymTab.kt`) | [03_gym_and_vision.md](03_gym_and_vision.md) |
| `2` | `nav_cheer` | `ic_ms_snowflake` | `CheerTab` (`CheerTab.kt`) | [04_cheer_tab.md](04_cheer_tab.md) |
| `3` | `nav_pro_lounge` | `ic_ms_workspace_premium` | `ProSubscriptionTab` (`ProLoungeTab.kt`) | [05_pro_and_billing.md](05_pro_and_billing.md) |
| `4` | `nav_settings` | `ic_ms_settings` / `_fill` | `SettingsTab` (`SettingsTab.kt`) | [06_settings_and_admin.md](06_settings_and_admin.md) |

* **전역 호스팅 컴포넌트 (`MainScreen`)**: `LocalQuickProfileLauncher` (`IrisQuickProfileDialog`), `IrisBuddyFloatingView`, `AiCoachBottomSheet`, `SmartDistanceEyeCheckDialog`, `PaywallScreen` (`Dialog`).

### 2.3 폼팩터별 일관 Look & Feel (`520.dp` 1열 + 전 폼팩터 하단 5탭 바)
```
[폴드 커버 <360dp]          [일반 S시리즈 360~599dp]      [폴드 펼침 >=600dp]
┌──────────────────┐        ┌───────────────────────┐    ┌─────────────────────────────┐
│ 타이틀    [아바타]│        │ 타이틀         [아바타]│    │      ┌────────────────┐     │
│ ┌──────────────┐ │        │ ┌───────────────────┐ │    │      │ 카드 (520dp)   │     │
│ │ 카드 (14dp)  │ │        │ │ 카드 (18dp)       │ │    │ 여백 │ [버튼] [버튼]  │ 여백│
│ │ [버튼][버튼] │ │        │ │ [버튼]   [버튼]   │ │    │      └────────────────┘     │
│ └──────────────┘ │        │ └───────────────────┘ │    │                             │
│▓ 흐림 + [▼더보기]│        │▓▓ 흐림 + [▼더보기]▓▓▓▓│    │   ▓▓▓ 흐림 + [▼더보기]▓▓▓   │
├──────────────────┤        ├───────────────────────┤    ├─────────────────────────────┤
│ [홈][훈][응][P][설]│        │ [홈][훈][응][P][설]  │    │  [홈] [훈] [응] [P] [설]    │
└──────────────────┘        └───────────────────────┘    └─────────────────────────────┘
```

---

## 3. 데이터 & 다국어 설계 (`IrisAdaptiveMetrics` & 6개 국어 단축 키)

### 3.1 `IrisAdaptiveMetrics` 확정 규격 (`IrisAdaptiveLayout.kt`)
| 프로퍼티 | 확정 값 | 설명 |
| :--- | :--- | :--- |
| `useNavigationRail` | `false` (전 폼팩터) | 폴드 펼침/태블릿 포함 전 화면 하단 `NavigationBar` 통일 |
| `isTwoPane` | `false` | `HomeTab`, `GymTab` 포함 전 화면 **1열 유지** |
| `contentMaxWidth` | `520.dp` | 폰 비율과 동일한 1열 가운데 정렬 폭 상한 |
| `maxButtonWidth` | `480.dp` (컨테이너 내부 `fillMaxWidth`) | 넓은 화면 과도한 버튼 팽창 방지 |
| `scrollMoreFadeHeight` | `52.dp` | 하단 그라데이션 흐림 오버레이 높이 |

### 3.2 버튼 적응형 해결 모델 (`IrisButtonTextResolution`) & 신규 6개 국어 키
* `IrisButtonTextResolution(displayText, fontSize, maxLines, usedShortText, wrappedTwoLines)`
* **신규 6개 국어 키 (`AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt`)**:
  - `scroll_more_hint`: 더 보기 / More / もっと見る / Ver más / 查看更多 / Voir plus
  - `home_rest_tile_short`, `home_card_focus_short`, `home_card_pursuit_short`
  - `gym_start_exam_btn` + `_short`, `gym_start_focus_btn` + `_short`, `gym_start_pursuit_btn` + `_short` (`GymTab` 한국어 하드코딩 제거 병행)
  - `cheer_inbox_btn_short_fmt`, `cheer_upgrade_keep_short`, `cheer_free_reset_short`
  - `pro_subscribe_btn` + `_short`, `pro_vip_btn_outing_short`, `pro_vip_btn_chat_short`
  - `paywall_cta_short`, `paywall_restore_short`

---

## 4. 기능 설계: 3단계 버튼 파이프라인, 스크롤 단서 & 12개 화면 적용

### 4.1 실측 폭 기반 3단계 버튼 텍스트 파이프라인 (`IrisComponents.kt`)
```mermaid
flowchart TD
    Start["BoxWithConstraints 가용 폭 W 실측 (TextMeasurer)"] --> M1{"원본 text가<br/>기본 폰트로 1줄 적합?"}
    M1 -- "예" --> Out1["원본 · 1줄 · 기본 폰트"]
    M1 -- "아니오" --> S1{"shortText != null &&<br/>shortText가 1줄 적합?"}
    S1 -- "예" --> Out2["shortText · 1줄 · 기본 폰트"]
    S1 -- "아니오" --> Acc{"AppFontScale != NORMAL<br/>(글씨 크게 115%/130%)?"}
    Acc -- "예 (축소 금지)" --> Out3["후보 문구 · 기본 폰트 유지 · 2줄 안전망(heightIn)"]
    Acc -- "아니오" --> Shrink{"0.5sp씩 12.sp까지 축소해<br/>1줄에 들어가는가?"}
    Shrink -- "예" --> Out4["후보 문구 · 축소 폰트(>=12sp) · 1줄"]
    Shrink -- "아니오" --> Out5["후보 문구 · 12.sp · 2줄 안전망(heightIn)"]
```
* **`IrisPrimaryButton` / `IrisTonalButton`**: `IrisComponents.kt:191` 중간 `import` 오류 복구, **기본 `maxLines = 1`**, `heightIn(min = buttonHeight)` 가변 높이로 2줄 안전망 시 클리핑 방지.
* **일반 `Button`/`OutlinedButton` 공용 라벨 `IrisAdaptiveButtonLabel`**: 타일/분할 버튼에서도 동일 로직 공유.

### 4.2 하단 스크롤 단서 (`IrisScrollMoreOverlay`)
* `ScrollState` 및 `LazyListState` 모두 지원: `canScrollForward`일 때만 `AnimatedVisibility(fadeIn/fadeOut)`로 하단 `52.dp` 그라데이션 흐림 + `▼ 더 보기` 필 노출, 탭 시 뷰포트 65% 부드러운 스크롤(`animateScrollBy`), 최하단 도달 시 자동 숨김.

### 4.3 적용 대상 12개 화면/시트/팝업 매트릭스
1. **5개 메인 탭**: `HomeTab.kt`(1열 `520dp` 통일 + 피로 팝업 버튼), `WellnessHome.kt`(3타일 `min 12sp` + 확대 글꼴 비축소 + `shortText` + `home_rest_tile` 키 교정), `RestHistoryCard.kt`(리포트 팝업 스크롤/버튼), `GymTab.kt`(1열 `520dp` 통일 + 하드코딩 제거 + 적응형 버튼), `CheerTab.kt`(`softWrap=false` 제거 + 분할 버튼 적응형 + 바텀시트/도감 스크롤 단서), `ProLoungeTab.kt`(1단/2단 버튼 적응형 + 3단/프리뷰 스크롤 단서), `SettingsTab.kt`(`680dp`→`520dp` 통일 + 칩/다이얼로그 적응형).
2. **3개 훈련·점검 전체화면**: `EyeExamScreen.kt`(`720dp`→`520dp` 통일), `EyeGymGameScreen.kt` & `SmoothPursuitGameScreen.kt`(`READY`/`PAUSED`/`FINISHED` `520dp` 중앙 정렬 + `READY` 스크롤 단서 + 상단 칩/하단 Pause·Stop 적응형).
3. **3개 모달·시트·팝업**: `PaywallScreen.kt`(`600dp`→`520dp` 통일 + 스크롤 단서 + CTA/복원 적응형), `AiCoachBottomSheet.kt` & `ChatBubbleItem.kt`(`640dp`→`520dp` + `LazyColumn` 스크롤 단서 + 3×3 그리드 `minHeight 34dp` 및 `12sp` 하한/2줄 안전망), `IrisQuickProfileDialog.kt`(내부 스크롤 단서 + 이름 변경/글씨 크기 버튼 적응형).

### 4.4 액티비티 생명주기 & 딥링크 라우팅 (`MainActivity.kt`)
* **`attachBaseContext`**: `LanguageManager.wrapContext(newBase)`.
* **`onResume`/`onPause`/`onStop`**: `EndSignalPlayer` 바인딩, 센서 등록/해제, `billingManager.queryPurchases()`, 구성 변경(폴드 접기/펴기·회전) 시 세션 유지.
* **딥링크/알림**: `irisfit://cheer` / `https://irisfit.app/cheer*` / `https://irisfit-c05e5.web.app/cheer*` (`from` ≤32자, `msg` ≤120자) → Tab 2 이동; `fatigue_action`(`rest`/`gym`/`pursuit`); `target_screen` 라우팅 (`clear_message_id` 선삭제 제거).

### 4.5 전 화면 표준 UX 패턴 (IrisFit Standard UX Rules)
1. **Zero-Scroll 즉시 실행 (Time-to-First-Action ≤ 3탭·10초)**: 핵심 선택지와 시작(`CTA`) 버튼이 첫 화면에 스크롤 없이 바로 노출되며 `"▼ 더 보기"`에 가려지지 않음.
2. **점진적 정보 공개 (`(?)` 툴팁)**: 장황한 원리/의학 설명은 본문에서 제거하고 **`(?)` 아이콘 툴팁 다이얼로그**로 분리.
3. **2×2 4분면 비주얼 선택 카드 (`IrisQuadrantGrid`)**: 4종 모드 선택 시 작은 상단 칩 대신 아이콘·제목·핵심 효과·추천/잠금 배지가 포함된 2×2 4분면 카드 사용.
4. **3계층 리포트 & 기술용어/한영 혼재 금지**: 요약 리포트는 `한 줄 결론 + 3종 KPI 지표 + 3줄 실행 불릿`으로 구성하며 내부 기술명(`Gemini Nano` 등)·프롬프트 태그(`[Status]` 등)·영문 혼재 금지.
5. **무장식 훈련 캔버스 & 3종 퀵 스위처 (`IrisTrainingModeSwitcher`)**: 훈련 중(`PLAYING`)에는 상단 스위처/크롬을 숨기고, 준비/완료(`READY`/`FINISHED`) 상태에서는 `자가점검 ↔ 원근조절 ↔ 시선추적` 간 1탭 이동 제공.

---

## 5. 현행 코드 감사 결함 & QA 검증 기준

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **CRITICAL** | `IrisComponents.kt:191` | 미커밋 변경 중 파일 중간 `import` 삽입 컴파일 오류 (즉시 수정 대상). |
| **HIGH** | `MainActivity.kt:127-131` | 응원 알림 탭 시 `clear_message_id`가 즉시 삭제를 호출해 수신함 감사 답장 전 메시지 삭제 시도. |
| **MEDIUM** | `MainScreen.kt:283` vs `GymTab.kt:85` | `AiCoachBottomSheet` 경유 `onNavigateToPursuit`는 모드 0까지 Pro 잠금 처리. |
| **LOW** | `OnboardingScreen.kt`, `BetaNoticeDialog`, `PursuitOrbitSelectScreen` | 도달 불가 데드 코드 (`MainScreen`이 `isOnboardingCompleted=true` 강제 설정). |

* **적응형 UX 완료 검증**: `IrisAdaptiveLayoutTest` + `IrisButtonTextResolverTest` + `AppLocalizationTest` 통과, 4대 폼팩터(`Fold Cover 344dp`, `S24 411dp`, `Fold Unfolded 674dp/841dp`) Compose 프리뷰 비교, S24 실기기 검증.
