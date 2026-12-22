# [상세 설계서] 눈동자 훈련 탭 종합 명세 (Eye Gym & Vision Assessment Tab)

- **문서 ID**: `DES-TAB-GYM-01`
- **관련 파일**: `GymTab.kt` (`GymAndExamTab`), `GoalAchievementCard.kt`, `GuidedSessionCard.kt`, `GuidedSession.kt`, `MarkerPath.kt`, `MarkerPreferences.kt`, `WorkoutCompletion.kt`, `CompletionRepository.kt`, `FileCompletionStorage.kt`, `EndSignalMode.kt`, `EndSignalPlayer.kt`, `EyeCheckHistoryStore.kt`
- **연계 전체화면**: `EyeExamScreen.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt` (세부 명세는 [vision_assessment_and_3d_gym_games_spec.md](vision_assessment_and_3d_gym_games_spec.md) 참조)
- **미사용(Dead Code) 참조 파일**: `TrainingSetupCard.kt`, `GymRxModeSelectableList.kt`, `SharedGymComponents.kt`의 `GymRxModeGrid`
- **상태**: `[~]` 프로덕션 탭 및 훈련 연계 완료 (하드코딩 한국어 6건 및 시간 갱신 버그 식별됨)

---

## 1. 개요 (Overview)

눈동자 훈련 탭(`GymTab.kt`의 `GymAndExamTab`)은 실시간 눈 건강 배터리 점수와 현재 시각을 기반으로 **1탭 스마트 맞춤 처방 스트립**을 제공하고, **눈동자 자가 점검(Vision 2.0)**, **원근 조절 훈련(Focus Shift)**, **시선 추적 훈련(Smooth Pursuit)** 진입 카드 및 **오늘의 눈 건강 목표 달성 카드(`GoalAchievementCard`)**를 통합 관리하는 훈련 허브 화면입니다.

---

## 2. 화면 설계 (Screen & Card Layout Architecture)

`IrisAdaptiveScrollContainer` 내부에서 상단부터 하단으로 5개 섹션이 배치됩니다. 태블릿/폴더블 펼침(`metrics.isTwoPane`)에서는 **원근 조절 카드**와 **시선 추적 카드**가 2열 `Row`로 나란히 배치됩니다.

```
┌────────────────────────────────────────────────────────┐
│  눈동자 훈련 (GymTab.kt)                                 │  <-- IrisScreenHeader(gym_header, gym_sub)
├────────────────────────────────────────────────────────┤
│ [1] 1탭 스마트 맞춤 처방 스트립                          │  <-- Surface(primaryContainer 0.65)
│     (아이콘) 상황별 맞춤 추천 · 모니터 집중 모드    [▶/🔒]│
│     💡 현재 눈 피로도와 시간대를 실시간 분석하여...      │
├────────────────────────────────────────────────────────┤
│ [2] 눈동자 자가 점검 카드 (IrisCard)                    │
│     ├─ 최근 측정 기록 배너 (dateLabel · score/max · N건) │  <-- EyeCheckHistoryStore.records
│     └─ [ ✓ 눈동자 자가 점검 시작하기 ] ──▶ EyeExamScreen │
├────────────────────────────────────────────────────────┤
│ [3] 원근 조절 훈련 카드      │ [4] 시선 추적 훈련 카드   │  <-- isTwoPane 시 좌우 2열 / 폰에서는 세로 스택
│     모양체근 원근 교차 이완   │     외안근 유연성 추적     │
│     [ 원근 조절 훈련 시작 ]   │     [ 시선 추적 훈련 시작 ]│
│     ──▶ EyeGymGameScreen(-1) │     ──▶ SmoothPursuit(-1)│
├────────────────────────────────────────────────────────┤
│ [5] 오늘의 눈 건강 목표 카드 (GoalAchievementCard)       │
│     ├─ 미완료 목표 최대 3개 (10단계 계층형 챌린지)       │
│     └─ [ 전체 보기 ] ──▶ 10단계 전체 목표 팝업           │
└────────────────────────────────────────────────────────┘
```

---

## 3. 데이터 설계 (Data Models & Storage)

### 3.1 스마트 맞춤 처방 매트릭스 (`GymTab.kt` — `remember(score, hour)`)
| 우선순위 | 조건 (`eyeHealthScore` / `hour`) | 추천 훈련 및 모드 인덱스 | Pro 잠금 여부 |
| :---: | :--- | :--- | :---: |
| 1 | `score < 0` (미측정) | 원근 조절 Mode `0` (`gym_sit_monitor_title`) | **무료** |
| 2 | `hour >= 21 || hour < 5` (야간) | 원근 조절 Mode `2` (`gym_sit_night_title`, 파동) | **Pro 전용** |
| 3 | `score in 0..55` (고피로) | 원근 조절 Mode `0` (`gym_sit_monitor_title`, 펄스) | **무료** |
| 4 | `score in 56..75` (중피로) | 원근 조절 Mode `1` (`gym_sit_dry_title`, 완전 깜빡임) | **Pro 전용** |
| 5 | `score > 75` (양호) | 시선 추적 Mode `1` (`gym_sit_scroll_title`, 수직 8자) | **Pro 전용** |

* 잠금 판정: `isRecLocked = if (isPursuit) (!isPursuitUnlocked && modeIndex > 0) else (!isFocusUnlocked && modeIndex > 0)`. 잠김 시 탭하면 `PaywallScreen` 오픈.

### 3.2 10단계 눈 건강 목표 (`GoalAchievementCard.kt` — `EyeGoalItem`)
| 단계 | 조건 | 단계 | 조건 |
| :---: | :--- | :---: | :--- |
| Lv.1 | `battery >= 50` | Lv.6 | `todayRests >= 3` |
| Lv.2 | `todayRests >= 1` | Lv.7 | `streak >= 7` |
| Lv.3 | `streak >= 3` | Lv.8 | `todayExercises >= 2` |
| Lv.4 | `todayExercises >= 1` | Lv.9 | `battery >= 85` |
| Lv.5 | `battery >= 70` | Lv.10 | `streak >= 30` |

* 3의 배수(`3, 6, 9`개) 달성 시 `goal_batch_completed_toast` 및 `GlobalCheerManager.showCheerNotification()` 발송.

### 3.3 세션 완료 원장 및 기록 저장소
| 저장소 | 파일 / 키 | 스키마 및 규칙 |
| :--- | :--- | :--- |
| `CompletionRepository` (`FileCompletionStorage`) | `filesDir/guided_sessions_v1.txt` (`AtomicFile`) | `"v1\n"` + TSV (`sessionId`, `epochMs`, `localDate`, `routineId` ∈ `{"screen_rest","eye_gym","smooth_pursuit"}`, `version=1`, `plannedDurationSeconds` ∈ `{20,30,40,60}`, `"user_confirmed"`). `sessionId` UUID 멱등성 보장. |
| `EyeCheckHistoryStore` | `SharedPreferences("iris_eye_check_history_v1")` / `records_json` | 최신 **30건** JSON 배열 (`timestampMs`, `dateLabel`, `type`, `score`, `maxScore`, `note`). |
| `MarkerPreferences` | `filesDir/marker_preferences_v1.txt` | `"v1,$speedStep,$rangeStep"` (`0..4`). 현행 프로덕션 UI에 편집 컨트롤 없음. |

---

## 4. 기능 설계 (Navigation & Session Lifecycle)

```mermaid
sequenceDiagram
    autonumber
    actor User as 사용자
    participant GymTab as GymAndExamTab (Tab 1)
    participant MainAct as MainActivity 라우터
    participant Game as EyeGym / SmoothPursuit / EyeExam
    participant VM as GuidedSessionViewModel

    User->>GymTab: [원근 조절/시선 추적 시작] 또는 [자가 점검] 탭
    GymTab->>MainAct: currentScreen = "gym" / "pursuit" / "exam" (전체화면 전환)
    Note over Game: READY 단계에서 ClinicalTrainingSetupSection(L1~L3, 20/40/60s) 설정
    User->>Game: [훈련 시작] 탭
    Game->>VM: prepareWorkoutSessionSafe(routineId, durationSec)
    Note over Game: PLAYING (keepScreenOn=true, 백그라운드 시 자동 PAUSED)
    Game->>VM: completeWorkout(id, routineId) ──▶ TSV 저장 + 배터리/위젯 갱신
    User->>Game: [이전으로 돌아가기] 탭
    Game->>MainAct: leaveTraining(false) ──▶ currentScreen = "home" (Tab 1 유지)
```

* **30초 가이드 휴식 세션 (`GuidedSession.kt` & `EndSignalPlayer.kt`)**:
  - 단조 시계(`SystemClock::elapsedRealtime`) 기반 `HOME → READY → RUNNING ↔ PAUSED → CONFIRM → COMPLETED / ENDED`.
  - `RUNNING → CONFIRM` 전환 시 `EndSignalPlayer`로 종료 신호 재생 (기본값 `EndSignalMode.VIBRATION` 180ms 진동, DND/무음 시 억제 후 토스트 안내). 현재 프로덕션 UI에 `EndSignalMode` 변경 선택기는 미노출.

---

## 5. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `GymTab.kt` 전반 | 스마트 처방 하단 안내문, `"눈동자 자가 점검"`, 자가점검 카드 본문/버튼, 원근/시선 카드 본문 및 버튼 2종 등 **총 6개 이상의 문자열이 한국어 하드코딩**되어 6개 국어 다국어 미반영. |
| **LOW** | `GymTab.kt` Focus 카드 본문 | 해부학 용어 오타: `"모양체근"`이 `"모체근"`으로 오기됨. |
| **LOW** | `GymTab.kt` `remember(score, hour)` | `val hour = remember { LocalTime.now().hour }`가 최초 컴포지션 시 1회 고정되어 시간대가 바뀌어도 야간 처방으로 자동 전환되지 않음. |
| **LOW** | `EndSignalMode.kt` | 열거형 레이블(`"무음"`, `"짧은 소리"` 등)이 한국어 하드코딩이며, 프로덕션 설정 UI에서 `signalMode` 변경 불가. |
| **LOW** | `TrainingSetupCard.kt`, `GymRxModeSelectableList.kt`, `GymRxModeGrid` | 0개 호출부의 데드 코드. 정리 또는 아카이브 필요. |
