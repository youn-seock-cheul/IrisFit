# [상세 설계서] 폴더블·S시리즈 일관 Look & Feel 적응형 UX 개선 (Adaptive & Foldable UX Spec)

- **문서 ID**: `DES-UI-ADAPTIVE-01`
- **관련 코어 파일**: `IrisAdaptiveLayout.kt`, `IrisComponents.kt`, `MainScreen.kt`, `AppFontScale.kt`, `AppLocalization.kt` (`Ko/En/Ja/Es/Zh/Fr`)
- **적용 대상 12개 화면/시트/팝업**:
  1. 5개 메인 탭: `HomeTab.kt` (`WellnessHome.kt`, `RestHistoryCard.kt`), `GymTab.kt` (`GoalAchievementCard.kt`), `CheerTab.kt`, `ProLoungeTab.kt`, `SettingsTab.kt`
  2. 3개 훈련·자가점검 전체화면: `EyeExamScreen.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`
  3. 3개 모달·시트·팝업: `PaywallScreen.kt`, `AiCoachBottomSheet.kt` (`ChatBubbleItem.kt`), `IrisQuickProfileDialog.kt`
- **상태**: `[ ]` **요구사항 확정 & 상세 설계 완료** (개발 착수 대기 — 4단계 추적 체계 1단계)

---

## 1. 배경 및 확정 요구사항 (Locked Requirements)

### 1.1 해결 대상 문제
1. **폴드 접힘(커버 화면, `< 360dp`) 시 버튼 가독성 저하**: 가로 2~3분할 버튼 및 긴 다국어 문구가 `maxLines = 1` + 고정 높이에 갇혀 `...` 말줄임 처리되어 내용을 읽기 어려움.
2. **폴드 펼침(내부 대화면, `>= 600dp`) 시 비율 붕괴 및 스크롤 인지 불가**: 1열 본문 폭이 최대 `640~720dp`까지 넓어지고 카드가 세로로 길어져 하단 버튼이 화면 밖으로 밀려나며, 하단 스크롤 단서(흐림/표시)가 없어 사용자가 아래 내용을 놓치기 쉬움.

### 1.2 확정된 기획 의사결정 (User-Confirmed Decisions)
| 항목 | 확정 기준 |
| :--- | :--- |
| **대상 기기** | Galaxy Z Fold 커버(`< 360dp`) · Z Fold 펼침 세로/가로(`>= 600dp`) · 일반 S 시리즈 폰(`360..599dp`) |
| **펼침 화면 배치** | **1열 유지 + 본문 최대 폭 `520.dp` 가운데 정렬** (폰과 동일한 비율 유지, 양옆 여백 확보) |
| **펼침 탭 내비게이션** | `widthDp >= 600.dp` 시 좌측 세로 **`NavigationRail` 유지** (`MainScreen.kt`) |
| **버튼 텍스트 정책 (기본값 1줄)** | ① 미커밋 `IrisComponents.kt` 빌드 오류(`import` 위치) 수정 후 **기본값 `maxLines = 1`**로 재사용<br>② **실측 폭**에서 1줄이 안 들어갈 때만 **짧은 문구(6개 국어 `*_short`)** 자동 교체<br>③ 그래도 안 들어가면 **최소 `12.sp`**까지 자동 축소<br>④ 그래도 넘치면 **2번째 줄 허용(안전망)** + 버튼 높이 자동 확장(`heightIn(min = ...)`) |
| **접근성 예외 (글씨 크게)** | 사용자가 `AppFontScaleStep.LARGE(115%)` / `EXTRA_LARGE(130%)`를 설정한 경우 **폰트 자동 축소 금지** — 짧은 문구 교체 + 2줄 안전망만 작동 |
| **스크롤 단서** | 스크롤 가능한 대상 화면/시트/팝업에 **하단 그라데이션 흐림 + `▼ 더 보기` (`scroll_more_hint`)** 표시 (최하단 도달 시 자동 숨김) |
| **완료 검증 기준** | 폴드 커버·펼침·S24 Compose `@Preview` 이미지 비교 + 단위 테스트 + 실기기(Galaxy S24) 검증 |

---

## 2. 화면 설계 (Screen & Component Visual Architecture)

### 2.1 폼팩터별 공통 레이아웃 비교
```
[1] 폴드 커버 (344dp, NARROW)        [2] 일반 S시리즈 (411dp)        [3] 폴드 펼침 세로/가로 (674~841dp, EXPANDED)
┌────────────────────────┐         ┌─────────────────────────┐     ┌───┬─────────────────────────────────────────┐
│ 타이틀          [아바타]│         │ 타이틀           [아바타]│     │   │      ┌───────────────────────────┐      │
├────────────────────────┤         ├─────────────────────────┤     │   │      │ 타이틀             [아바타]│      │
│ ┌────────────────────┐ │         │ ┌─────────────────────┐ │     │ N │      ├───────────────────────────┤      │
│ │ 카드 (여백 14dp)   │ │         │ │ 카드 (여백 18dp)    │ │     │ a │      │ ┌───────────────────────┐ │      │
│ │ [버튼1] [버튼2]    │ │         │ │ [버튼1]  [버튼2]    │ │     │ v │ 여백 │ │ 카드 (max 520dp 중앙)  │ │ 여백 │
│ │ (실측→축소→2줄안전)│ │         │ └─────────────────────┘ │     │ R │      │ │ [버튼1]    [버튼2]    │ │      │
│ └────────────────────┘ │         │                         │     │ a │      │ └───────────────────────┘ │      │
│▓▓▓ 하단 흐림 + [▼더보기]│         │▓▓▓▓ 하단 흐림 + [▼더보기]│     │ i │      │                           │      │
├────────────────────────┤         ├─────────────────────────┤     │ l │      │▓▓▓▓▓ 하단 흐림 + [▼더보기]▓▓│      │
│ [홈][훈련][응원][P][설]│         │ [홈][훈련][응원][P][설] │     │   │      │                           │      │
└────────────────────────┘         └─────────────────────────┘     └───┴──────┴───────────────────────────┴──────┘
```

### 2.2 버튼 텍스트 3단계 적응형 상태 다이어그램
```mermaid
flowchart TD
    Start["버튼 렌더링 (BoxWithConstraints 가용 폭 W 측정)"] --> M1{"기본 폰트 크기로<br/>원본 text가 W 내 1줄 적합?"}
    M1 -- "예" --> Out1["원본 text · 1줄 · 기본 폰트"]
    M1 -- "아니오" --> S1{"shortText 제공 &&<br/>shortText가 W 내 1줄 적합?"}
    S1 -- "예" --> Out2["shortText · 1줄 · 기본 폰트"]
    S1 -- "아니오" --> Acc{"AppFontScale != NORMAL<br/>(글씨 크게 115%/130%)?"}
    Acc -- "예 (축소 금지)" --> Out3["후보 문구(shortText ?: text)<br/>기본 폰트 유지 · 2줄 안전망(heightIn)"]
    Acc -- "아니오 (표준 글꼴)" --> Shrink{"0.5sp씩 12.sp까지 축소해<br/>1줄에 들어가는가?"}
    Shrink -- "예" --> Out4["후보 문구 · 축소 폰트(>=12sp) · 1줄"]
    Shrink -- "아니오" --> Out5["후보 문구 · 12.sp · 2줄 안전망(heightIn)"]
```

### 2.3 스크롤 단서 오버레이 (`IrisScrollMoreOverlay`) 규격
* **하단 흐림 레이어**: 높이 `52.dp`, `Brush.verticalGradient(listOf(Color.Transparent, surfaceOrBgColor.copy(alpha = 0.94f)))` (`touchable = false`로 하위 버튼 클릭 방해 없음).
* **`▼ 더 보기` 플로팅 필**:
  - 구성: `Surface(shape = CircleShape, tonalElevation = 4.dp, border = outlineVariant)` + `Icons.Rounded.KeyboardArrowDown` (`16.dp`) + `Text(tr("scroll_more_hint"))` (`12.sp`, `FontWeight.SemiBold`).
  - 위치: `Alignment.BottomCenter`, 하단 내비바/플로팅 루미 독(`IrisBuddyFloatingView`)과 겹치지 않는 여백(`padding(bottom = 12.dp)`).
  - 인터랙션: 클릭 시 `coroutineScope.launch { scrollState.animateScrollBy(viewportHeight * 0.65f) }`로 부드럽게 1화면 아래로 스크롤.
  - 노출 조건: `AnimatedVisibility(visible = canScrollForward, enter = fadeIn(), exit = fadeOut())` — 최하단 도달 또는 스크롤 불필요 시 즉시 소멸.

---

## 3. 데이터 설계 (Metrics, Models & 6개 국어 Localization)

### 3.1 `IrisAdaptiveMetrics` 규격 변경 (`IrisAdaptiveLayout.kt`)
| 프로퍼티 | 기존 값 | 변경 확정 값 | 설명 |
| :--- | :--- | :--- | :--- |
| `useNavigationRail` | `widthDp >= 600.dp` | `widthDp >= 600.dp` (유지) | 폴드 펼침/태블릿 좌측 세로 레일 유지 |
| `isTwoPane` | `widthDp >= 760.dp` | **`false`** (1열 통일) | `HomeTab`, `GymTab` 모두 1열 유지 |
| `contentMaxWidth` | `if (isTwoPane) 1040.dp else 640.dp` | **`520.dp`** | 전 화면 동일 비율·가운데 정렬 |
| `maxButtonWidth` | `if (EXPANDED) 440.dp else Unspecified` | **`480.dp`** (또는 부모 `520.dp` 내 `fillMaxWidth()`) | 카드 내부 패딩(`18dp*2`) 고려 시 자연 일치 |
| `scrollMoreFadeHeight` | *(신규)* | **`52.dp`** | 하단 흐림 그라데이션 높이 |

### 3.2 버튼 적응형 해결 모델 (`IrisButtonTextResolution`)
```kotlin
data class IrisButtonTextResolution(
    val displayText: String,
    val fontSize: TextUnit,
    val maxLines: Int,
    val usedShortText: Boolean,
    val wrappedTwoLines: Boolean
)
```
* **입력 파라미터**: `text: String`, `shortText: String?`, `baseFontSize: TextUnit` (기본 `14.5.sp` / `14.sp`), `minFontSize: TextUnit = 12.sp`, `defaultMaxLines: Int = 1`, `allowTwoLineFallback: Boolean = true`, `allowFontShrink: Boolean` (`AppFontScaleManager.currentStep == AppFontScaleStep.NORMAL && systemFontScale <= 1.05f`), `availableWidthPx: Int`.

### 3.3 신규 6개 국어 키 명세 (`AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt`)
> **원칙**: 6개 국어 파일 모두에 동일 키를 동시 추가하며, 하드코딩 한국어/영문도 이번 기회에 모두 키로 치환합니다.

| 키 이름 | 한국어 (`ko`) | 영어 (`en`) | 일본어 (`ja`) | 스페인어 (`es`) | 중국어 (`zh`) | 프랑스어 (`fr`) | 용도 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `scroll_more_hint` | 더 보기 | More | もっと見る | Ver más | 查看更多 | Voir plus | 하단 스크롤 단서 필 |
| `home_card_focus_short` | 원근 | Focus | 遠近 | Enfoque | 调焦 | Focus | 홈 3타일 좁은 폭 폴백 |
| `home_card_pursuit_short` | 시선 | Pursuit | 追跡 | Seguir | 追踪 | Suivi | 홈 3타일 좁은 폭 폴백 |
| `home_rest_tile_short` | 휴식 | Rest | 休憩 | Descanso | 休息 | Repos | 홈 3타일 좁은 폭 폴백 |
| `gym_start_exam_btn` / `_short` | 눈동자 자가 점검 시작하기 / 자가 점검 | Start Vision Check / Vision Check | 視力セルフチェック開始 / セルフチェック | Iniciar chequeo visual / Chequear | 开始视力自测 / 视力自测 | Lancer le bilan / Bilan | `GymTab` 하드코딩 제거 + 짧은 문구 |
| `gym_start_focus_btn` / `_short` | 원근 조절 훈련 시작 / 원근 훈련 | Start Focus Training / Focus | 遠近調節トレ開始 / 遠近トレ | Iniciar enfoque / Enfoque | 开始调焦训练 / 调焦训练 | Lancer Focus / Focus | `GymTab` 하드코딩 제거 + 짧은 문구 |
| `gym_start_pursuit_btn` / `_short` | 시선 추적 훈련 시작 / 시선 추적 | Start Pursuit Training / Pursuit | 視線追跡トレ開始 / 視線追跡 | Iniciar seguimiento / Seguimiento | 开始追视训练 / 追视训练 | Lancer Suivi / Suivi | `GymTab` 하드코딩 제거 + 짧은 문구 |
| `cheer_inbox_btn_short_fmt` | 받은 응원(%d) | Inbox (%d) | 受信(%d) | Buzón (%d) | 收到(%d) | Reçus (%d) | `CheerTab` 2분할 버튼 폴백 |
| `cheer_upgrade_keep_short` | 업그레이드 | Upgrade | アップグレード | Mejorar | 升级 | Passer Pro | `CheerTab` Stage 5 2분할 버튼 |
| `cheer_free_reset_short` | 초기화 | Reset | リセット | Reiniciar | 重置 | Réinit. | `CheerTab` Stage 5 2분할 버튼 |
| `pro_vip_btn_outing_short` | 외출 모드 | Outing | 外出モード | Modo Salida | 外出模式 | Mode Sortie | `ProLoungeTab` VIP 2분할 버튼 |
| `pro_vip_btn_chat_short` | 1:1 챗팅 | 1:1 Chat | 1:1チャット | Chat 1:1 | 1对1聊天 | Chat 1:1 | `ProLoungeTab` VIP 2분할 버튼 |
| `pro_subscribe_btn` / `_short` | 정식 멤버십 구독 / 멤버십 구독 | Subscribe to Pro / Subscribe | Pro メンバー登録 / 登録する | Suscribirse a Pro / Suscribir | 订阅正式会员 / 订阅会员 | S'abonner Pro / S'abonner | `ProLoungeTab` 1단 배너 |
| `paywall_cta_short` | Pro 시작 | Start Pro | Pro開始 | Iniciar Pro | 开启Pro | Démarrer | `PaywallScreen` CTA 폴백 |
| `paywall_restore_short` | 구매 복원 | Restore | 購入復元 | Restaurar | 恢复购买 | Restaurer | `PaywallScreen` 복원 버튼 |

---

## 4. 기능 설계 (Functional Architecture & 12-Screen Migration Plan)

### 4.1 코어 UI 컴포넌트 리팩토링 (`IrisComponents.kt` & `IrisAdaptiveLayout.kt`)
1. **컴파일 오류 즉시 복구 (`IrisComponents.kt:191`)**: 파일 중간에 삽입된 `import` 문들을 파일 최상단으로 이동.
2. **공통 적응형 텍스트 해결 함수 `resolveAdaptiveButtonText(...)` & `rememberAdaptiveButtonTextLayout(...)`**:
   - `TextMeasurer`를 사용해 실제 버튼 내부 텍스트 가용 폭(`maxButtonInnerWidthPx`)을 기준으로 3단계(원본 1줄 → `shortText` 1줄 → `12sp`까지 축소[일반 폰트 시만] → 2줄 안전망) 결정.
   - 순수 함수 부분은 Kotlin Unit Test(`IrisButtonTextResolverTest`)로 6개 국어·좁은 폭·확대 글꼴 경계값 검증이 가능하도록 분리.
3. **`IrisPrimaryButton` & `IrisTonalButton` 개편**:
   - 시그니처: `(text, icon, onClick, modifier, enabled, shortText: String? = null, maxLines: Int = 1, fontSize: TextUnit = TextUnit.Unspecified)`
   - 높이 정책: `height(buttonHeight)` 고정 대신 **`heightIn(min = buttonHeight)` + 수직 패딩(`vertical = 8.dp`)**을 적용해 2줄 안전망 발동 시 글자 잘림 방지.
4. **일반 `Button`/`OutlinedButton`용 공용 래퍼 `IrisActionButton` / `IrisAdaptiveButtonLabel`**:
   - 커스텀 색/테두리를 쓰는 버튼(`CheerTab`, `ProLoungeTab`, `PaywallScreen`, `GymTab`)에서도 동일한 실측·단축어·축소·2줄 안전망이 작동하도록 공용 라벨 컴포저블 제공.
5. **`IrisAdaptiveScrollContainer` (`IrisAdaptiveLayout.kt`) 개편**:
   - 기본 `maxContentWidth`를 **`520.dp`**로 통일.
   - 내부 `Box`에 `IrisScrollMoreOverlay(scrollState, bottomOffset)`를 결합해 전 화면에 일관된 하단 흐림 + `▼ 더 보기` 제공.
   - `LazyColumn` 기반 화면(`AiCoachBottomSheet`)용 오버로드 `IrisScrollMoreOverlay(listState)` 별도 제공.

### 4.2 대상 12개 화면/시트/팝업 적용 매트릭스
| 대상 파일 | 폭/배치 변경 (`520.dp` 1열) | 스크롤 단서 적용 | 버튼/텍스트 적응형 적용 |
| :--- | :--- | :--- | :--- |
| `HomeTab.kt` | `metrics.isTwoPane` 분기 제거(1열 `520.dp` 유지) | `IrisAdaptiveScrollContainer` 자동 적용 | 피로 팝업 내 3버튼 `IrisPrimaryButton`/`IrisTonalButton` (`shortText`, `maxLines=1` 기본) |
| `WellnessHome.kt` | 부모 `520.dp` 추종 | — | 3액션 타일 `TileLabelAutoSize`를 공용 해결기(`min 12sp`, 확대 글꼴 비축소, `shortText`, 2줄 안전망)로 교체 + `rest_completed`→`home_rest_tile` 키 교정 |
| `RestHistoryCard.kt` | 부모 `520.dp` 추종 | 리포트 다이얼로그 본문 스크롤 단서 | AI 리포트 버튼 및 다이얼로그 버튼 `IrisAdaptiveButtonLabel` 적용 |
| `GymTab.kt` | `metrics.isTwoPane` 분기 제거(원근/시선 카드 1열 `520.dp`) | `IrisAdaptiveScrollContainer` 자동 적용 | 자가점검/원근/시선 버튼 한국어 하드코딩 제거 + `shortText` + `IrisPrimaryButton` |
| `CheerTab.kt` | `520.dp` 중앙 정렬 | 메인 탭 + 보내기/수신함 시트/도감 다이얼로그 스크롤 단서 | Stage 5 2분할 버튼, `[응원 보내기]`/`[받은 응원(N)]`의 `softWrap = false` 제거 → `IrisAdaptiveButtonLabel` (`shortText` + `12sp` + 2줄 안전망) |
| `ProLoungeTab.kt` | `520.dp` 중앙 정렬 | `IrisAdaptiveScrollContainer` 자동 적용 | 1단 멤버십 버튼(하드코딩 제거 포함) + 2단 VIP 2분할 버튼(`shortText` 적용) + 4단 아이콘 그리드 |
| `SettingsTab.kt` | 기존 `maxContentWidth = 680.dp` 제거 → 기본 `520.dp` 통일 | `IrisAdaptiveScrollContainer` 자동 적용 | 케어 알림 `FilterChip` 및 삭제 다이얼로그 버튼 줄바꿈 안전망 |
| `EyeExamScreen.kt` | 기존 `maxContentWidth = 720.dp` → **`520.dp`** 통일 | `IrisAdaptiveScrollContainer` 자동 적용 | 상단 4단계 `FilterChip` 래핑 + `IrisPrimaryButton` / 선택지 버튼 2줄 안전망 |
| `EyeGymGameScreen.kt` | `READY`/`PAUSED`/`FINISHED` 본문 `.widthIn(max = 520.dp)` 가운데 정렬 | `READY` 스크롤 컨테이너에 `IrisScrollMoreOverlay` 적용 | 상단 4모드 `FilterChip` + `PLAYING` Pause/Stop 버튼 `IrisAdaptiveButtonLabel` |
| `SmoothPursuitGameScreen.kt` | `READY`/`PAUSED`/`FINISHED` 카드 `.widthIn(max = 520.dp)` 가운데 정렬 (`PLAYING` 풀스크린 캔버스 유지) | `READY` 스크롤 컨테이너에 `IrisScrollMoreOverlay` 적용 | 상단 4모드 `FilterChip` + `PLAYING` Pause/Stop 버튼 `IrisAdaptiveButtonLabel` |
| `PaywallScreen.kt` | 기존 `.widthIn(max = 600.dp)` → **`520.dp`** 통일 | 스크롤 영역에 `IrisScrollMoreOverlay` 적용 | CTA 버튼(`paywall_cta_short`) 및 구매 복원(`paywall_restore_short`) 적응형 적용 |
| `AiCoachBottomSheet.kt` & `ChatBubbleItem.kt` | 시트 최대 폭 `.widthIn(max = 520.dp)` 통일 | `LazyColumn` (`listState`)에 `IrisScrollMoreOverlay` 적용 (`canScrollForward` 시 하단 힌트) | `ChatBubbleItem` 3×3 그리드 9버튼(고정 `30.dp`/`9.5.sp` 제거 → `minHeight 34.dp`, `12sp` 하한/2줄 안전망) + `[이동하기]` 버튼 |
| `IrisQuickProfileDialog.kt` | 기존 `max = 460.dp` 유지 (`520.dp` 이하 적합) | 다이얼로그 본문 스크롤에 `IrisScrollMoreOverlay` 적용 | `[이름 변경]`/`[저장]`/`[취소]` 및 글씨 크기 3버튼 1줄→축소→2줄 안전망 |

---

## 5. 단계별 QA 및 완료 검증 계획 (4단계 추적 체계 3단계)

1. **단위 테스트 (`./gradlew :app:testDebugUnitTest`)**:
   - `IrisAdaptiveLayoutTest.kt` 갱신: `contentMaxWidth == 520.dp`, `isTwoPane == false`, `useNavigationRail` 경계(`599dp` vs `600dp`) 검증.
   - `IrisButtonTextResolverTest.kt` 신규:
     - 좁은 폭(`344dp` 폴드 커버) + 긴 언어(프랑스어/스페인어)에서 `shortText` 우선 교체 → `12.sp` 축소 → 2줄 안전망 전이 검증.
     - `AppFontScaleStep.LARGE` / `EXTRA_LARGE`일 때 폰트가 `12.sp`로 축소되지 않고 즉시 2줄 안전망으로 전이되는지 검증.
   - `AppLocalizationTest.kt`: 6개 국어 신규 `*_short` 및 `scroll_more_hint` 키 누락 `0건` 검증.
2. **Compose 멀티 폼팩터 프리뷰 시각 검증 (`studio_render_compose_preview`)**:
   - 대상 4대 프리뷰 규격:
     - `Fold Cover` (`spec:width=344dp,height=820dp,dpi=420`)
     - `Galaxy S24` (`spec:width=411dp,height=915dp,dpi=420`)
     - `Fold Unfolded Portrait` (`spec:width=674dp,height=841dp,dpi=380`)
     - `Fold Unfolded Landscape` (`spec:width=841dp,height=674dp,dpi=380`)
   - 모든 프리뷰에서 ① 커버 화면 말줄임 해소, ② 펼침 화면 `520.dp` 중앙 비율 및 좌측 레일, ③ 하단 흐림 + `▼ 더 보기` 노출, ④ `AppFontScaleStep.EXTRA_LARGE` 2줄 안전망 확인.
3. **실기기 확인 (Samsung Galaxy S24)**:
   - 디버그 빌드 설치 후 5개 메인 탭 + 훈련/자가점검 + 페이월 + AI 코치 시트 + 프로필 팝업 스크롤 단서 및 글씨 크게(`130%`) 전환 실기기 점검.
