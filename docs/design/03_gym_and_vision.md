# [상세 설계서 03] 눈동자 훈련 탭, Vision 2.0 자가점검 & 안구 운동 게임 (Eye Gym & Vision)

- **문서 ID**: `SPEC-03-GYM`
- **관련 파일**: `GymTab.kt`, `GoalAchievementCard.kt`, `EyeExamScreen.kt`, `SmartDistanceEyeCheckDialog.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt`, `SharedGymComponents.kt` (`ClinicalTrainingSetupSection`), `GuidedSessionCard.kt`, `GuidedSession.kt`, `MarkerPath.kt`, `MarkerPreferences.kt`, `WorkoutCompletion.kt`, `CompletionRepository.kt`, `FileCompletionStorage.kt`, `EndSignalMode.kt`, `EndSignalPlayer.kt`, `IrisChimePlayer.kt`, `RingDirection.kt`, `EyeCheckHistoryStore.kt`, `debug/release/.../SmartCameraDistanceProvider.kt`
- **디버그 전용 / 데드 코드**: `main/java/.../vision/CameraEyeExamDialog.kt` (`CameraXLiveView` — Debug 전용!), `GazeTracker.kt` (Debug 전용), `PursuitOrbitSelectDialog.kt` (Dead), `PursuitOrbitSelectScreen.kt` (Unreachable), `TrainingSetupCard.kt` (Dead), `GymRxModeSelectableList.kt` (Dead), `GymRxModeGrid` (Dead)
- **상태**: `[~]` 프로덕션 릴리스 컴파일/경계/채점 수정 및 유료앱 UX(`(?)` 툴팁·1줄 카피·Lv.8 실계산·명료도 스티키 푸터) 반영 완료

---

## 1. 개요 (Overview)

훈련 탭(`GymTab.kt`의 `GymAndExamTab`)과 연계 전체화면 3종(**Vision 2.0 4대 자가점검**, **원근 조절 안구 체조**, **시선 추적 훈련**), 그리고 AI 코치 시트 경유 **40cm 스마트 7단계 명료도 팝업** 및 **완료 원장(`guided_sessions_v1.txt`) / 10단계 목표 달성 카드**의 전체 명세를 정의합니다.

---

## 2. 화면 설계: 훈련 탭 & 연계 전체화면/팝업

### 2.1 훈련 탭 허브 (`GymTab.kt` — `520.dp` 1열 + 스크롤 단서)
```
┌────────────────────────────────────────────────────────┐
│  눈동자 훈련 (gym_header / gym_sub)      [아바타]       │
├────────────────────────────────────────────────────────┤
│ [1] 1탭 스마트 맞춤 처방 스트립 + (?) 툴팁 (PrimaryContainer) │  <-- 점수·시각 기반 추천 즉시 진입 / gym_situation_hint 다이얼로그
├────────────────────────────────────────────────────────┤
│ [2] 눈동자 자가 점검 카드 (1줄 혜택 문구)                │  ──▶ EyeExamScreen ("exam")
├────────────────────────────────────────────────────────┤
│ [3] 원근 조절 훈련 카드 (1줄 혜택 · 6개국어 메타)         │  ──▶ EyeGymGameScreen(-1) ("gym")
├────────────────────────────────────────────────────────┤
│ [4] 시선 추적 훈련 카드 (1줄 혜택 · 6개국어 메타)         │  ──▶ SmoothPursuitGameScreen(-1) ("pursuit")
├────────────────────────────────────────────────────────┤
│ [5] 오늘의 눈 건강 목표 카드 (GoalAchievementCard)       │  <-- Lv.8 exerciseStreakDays 실계산 + [전체 보기] 10단계 Dialog
└────────────────────────────────────────────────────────┘
```

### 2.2 Vision 2.0 4대 자가 점검 (`EyeExamScreen.kt` — `"exam"`)
* **Phase 0 (`VisionIntroScreen`)**: 안내 배너 + `SmartCameraDistancePreview`(`240.dp`, `35~45cm` 적정 판정, 루미 AR 마스크 `lumi_origin_00`) + 4대 검사 목록 + 시작 버튼.
* **Phase 1 (`VisionAssessmentFlow`)**: 상단 4 `FilterChip` 자유 점프 가능:
  1. `01. Visual Acuity`: **비스크롤 단일 오로라 화면**(Dark/Light 적응형, 가로 2단 대응, `weight(1f)` 고대비 백색 시표 박스). 상단 **`[ C표 ] [ 숫자 ] [ 동물 ]` 3종 선택 칩**(단일 또는 3종 전체 측정 지원, 완료 시 `✓` 표시, 측정 요약에서 미측정 시표 바로 이어가기). 눈별 **5단계(`102/56/32/21/15dp`, `0.4 · 0.7 · 1.0 · 1.5 · 2.0`)** 우안→좌안 진행(`2.0/1.5/1.0/0.7/0.4/0.2` 실채점): **C표** 컴팩트 4방향 패드(`270°` 호), **숫자** `3×2` 6지선다(`2,3,5,6,8,9`), **동물** `3×2` 고대비 실루엣 6지선다(`물고기, 나비, 토끼, 새, 고양이, 거북이`, 6개국어). 상단 HUD 단일 `Row`에 `측정 시력 X.X` 필과 `0.4 · 0.7 · 1.0 · 1.5 · 2.0` 5단계 스케일 배치.
  2. `02. Astigmatism`: 16개 방사선(`22.5°` 간격), 20초 주기 360° 회전, 3지선다.
  3. `03. Clinical Grid Cube`: 3D 투시 정육면체(6면 5분할 격자, `rotX 54s`/`rotY 72s`, 중앙 루비 점), 3지선다 + 비의료 배너.
  4. `04. Contrast`: 백색 박스 내 고정 `"E S D N"` (`34.sp`, `alpha = 0.35f`), 3지선다.
* **Phase 2 (`VisionReportScreen`)**: `EyeCheckHistoryStore` 기록 + 결과 요약 + 원근/시선 바로가기 + 재검사.

### 2.3 40cm 스마트 7단계 명료도 팝업 (`SmartDistanceEyeCheckDialog.kt` — AI 코치 전용)
* **진입**: `AiCoachBottomSheet` → `MainScreen` 경유로 오픈.
* **3단계**: 헤더 `(?)` `HelpOutline` (`clarity_tooltip` 다이얼로그) + 스크롤 영역(Stage 0 Debug `SmartCameraDistancePreview` `240dp` 또는 Release 40cm 센서·수동 체크박스 `camera_exam_guide_sub`/`pose_*_label`) + **스티키 하단 시작 버튼**(`camera_exam_btn_test_start`) → Stage 1 (7단계 란돌트 C `104~18dp`, `288°` 호, 연속 방향 중복 방지, 실제 정오답 채점) → Stage 2 (`correctCount / 7` 저장 `type="clarity_40cm"`).

### 2.4 원근 조절 (`EyeGymGameScreen.kt`) & 시선 추적 (`SmoothPursuitGameScreen.kt`)
* **공통 상태 머신**: `READY` (`ClinicalTrainingSetupSection`: `2×2` 선택 + `(?)` 해부학/기전 툴팁, 범위 `L1/L2/L3`, 시간 `20/40/60s`, `.widthIn(max = 520.dp)`) → `PLAYING` (`keepScreenOn`, 백그라운드 자동 일시정지) ↔ `PAUSED` → `FINISHED` (`[이전으로 돌아가기]` `leaveTraining(false)`).
* **원근 조절 4종 모드 (`300.dp` Canvas)**: `0` 펄스 줌(무료, 5초 근/원) · `1` 완전 깜빡임(Pro) · `2` 동심원 파동(Pro) · `3` 좌우 듀얼 타겟(Pro). 범위 배율 `0.72x / 1.00x / 1.24x`.
* **시선 추적 4종 궤도 (`SatelliteOrbitCanvas`, Vsync `withFrameNanos`, `#060B12`)**:
  - **렌더링**: 2D 미니멀 흰색 레티클("Option B Target": 글로우 `20.25dp` + 링 `15dp` + 점 `4dp`) + 상단 HUD 행성명.
  - **궤도 수식 (`PrecisionTrackingGeometry`, 범위 `L1 0.65 / L2 0.80 / L3 0.90`)**:
    - Mode 0 수평 무한대(∞, 무료): $\omega = 1.15$, $x = c_x + W\sin(\omega t)$, $y = c_y + 0.52H\sin(2\omega t)$
    - Mode 1 수직 8자(Pro): $\omega = 1.15$, $x = c_x + 0.62W\sin(2\omega t)$, $y = c_y + H\sin(\omega t)$
    - Mode 2 원형(Pro): $\omega = 1.25$, $r = \min(W, H)$, $(r\cos\omega t, r\sin\omega t)$
    - Mode 3 S자(Pro): 6.4초 왕복 코사인 이징 $u \in [0,1]$, $y = c_y + 0.72H\sin(2\pi u)$

---

## 3. 데이터 & 오디오/센서 경계 설계

| 구분 | 상세 규격 |
| :--- | :--- |
| **스마트 처방 5분기** (`GymTab`) | `score < 0` → Focus 0(무료) \| `21~05시` → Focus 2(Pro) \| `0..55` → Focus 0(무료) \| `56..75` → Focus 1(Pro) \| `> 75` → Pursuit 1(Pro) |
| **10단계 목표** (`GoalAchievementCard`) | `battery>=50, rests>=1, streak>=3, ex>=1, battery>=70, rests>=3, streak>=7, exStreak>=3, battery>=85, streak>=30` (3배수 달성 시 알림) |
| **완료 원장** (`CompletionRepository`) | `filesDir/guided_sessions_v1.txt` TSV (`sessionId`, `epochMs`, `localDate`, `routineId` ∈ `{screen_rest, eye_gym, smooth_pursuit}`, `duration` ∈ `{20,30,40,60}`) |
| **자가점검 기록** (`EyeCheckHistoryStore`) | `SharedPreferences("iris_eye_check_history_v1")` / `records_json` (최대 30건) |
| **카메라 거리 추정** | Debug `SmartCameraDistanceProvider`: `14.5f / (boxWidth / shortEdge)` + EMA `0.65/0.35`; Release: No-op 스텁 |
| **오디오/진동** | `IrisChimePlayer` (44.1kHz PCM 차임, `RINGER_MODE_NORMAL`); `EndSignalPlayer` (`VIBRATION` 180ms 기본, DND/무음 시 억제) |

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `EyeExamScreen.kt` | `SmartCameraDistancePreview` 교체(`compileReleaseKotlin` 통과), 란돌트 C 실채점 및 좌/우안 순서 복구 완료. |
| **RESOLVED** | `GymTab.kt` / `GoalAchievementCard.kt` | `gym_situation_hint` `(?)` 툴팁화, 영어 혼재(`gym_*_meta`) 및 1줄 혜택 카피 정화, Lv.8 3일 연속 `exerciseStreakDays` 실계산 적용. |
| **RESOLVED** | `SmartDistanceEyeCheckDialog.kt` | `240.dp` 카메라 박스, `(?)` `clarity_tooltip` 다이얼로그, 스티키 하단 `camera_exam_btn_test_start` 푸터 및 6개국어 키 반영. |
| **LOW** | `PursuitOrbitSelect*`, `TrainingSetupCard`, `GymRxMode*`, `CameraEyeExamDialog` | 프로덕션 미사용 데드 코드 정리 대상. |
