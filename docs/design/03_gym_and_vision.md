# [상세 설계서 03] 눈동자 훈련 탭, Vision 2.0 자가점검 & 안구 운동 게임 (Eye Gym & Vision)

- **문서 ID**: `SPEC-03-GYM`
- **관련 파일**: `GymTab.kt`, `GoalAchievementCard.kt`, `EyeExamScreen.kt`, `SmartDistanceEyeCheckDialog.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt`, `SharedGymComponents.kt` (`ClinicalTrainingSetupSection`), `GuidedSessionCard.kt`, `GuidedSession.kt`, `MarkerPath.kt`, `MarkerPreferences.kt`, `WorkoutCompletion.kt`, `CompletionRepository.kt`, `FileCompletionStorage.kt`, `EndSignalMode.kt`, `EndSignalPlayer.kt`, `IrisChimePlayer.kt`, `RingDirection.kt`, `EyeCheckHistoryStore.kt`, `debug/release/.../SmartCameraDistanceProvider.kt`
- **디버그 전용 / 데드 코드**: `main/java/.../vision/CameraEyeExamDialog.kt` (`CameraXLiveView` — Debug 전용!), `GazeTracker.kt` (Debug 전용), `PursuitOrbitSelectDialog.kt` (Dead), `PursuitOrbitSelectScreen.kt` (Unreachable), `TrainingSetupCard.kt` (Dead), `GymRxModeSelectableList.kt` (Dead), `GymRxModeGrid` (Dead)
- **상태**: `[!]` **릴리스 차단 결함 존재** (`EyeExamScreen.kt`의 Debug 전용 `CameraXLiveView` 참조 + 시력 검사 가짜 채점 + `GymTab` 한국어 하드코딩)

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
│ [1] 1탭 스마트 맞춤 처방 스트립 (PrimaryContainer 0.65) │  <-- 점수·시각 기반 추천 즉시 진입 (잠금 시 Paywall)
├────────────────────────────────────────────────────────┤
│ [2] 눈동자 자가 점검 카드 (최근 기록 N건 요약)           │  ──▶ EyeExamScreen ("exam")
├────────────────────────────────────────────────────────┤
│ [3] 원근 조절 훈련 카드                                 │  ──▶ EyeGymGameScreen(-1) ("gym")
├────────────────────────────────────────────────────────┤
│ [4] 시선 추적 훈련 카드                                 │  ──▶ SmoothPursuitGameScreen(-1) ("pursuit")
├────────────────────────────────────────────────────────┤
│ [5] 오늘의 눈 건강 목표 카드 (GoalAchievementCard)       │  <-- 미완료 최대 3건 + [전체 보기] 10단계 Dialog
└────────────────────────────────────────────────────────┘
```

### 2.2 Vision 2.0 4대 자가 점검 (`EyeExamScreen.kt` — `"exam"`)
* **Phase 0 (`VisionIntroScreen`)**: 안내 배너 + 카메라 거리 측정 박스(`240.dp`, `35~45cm` 적정 판정, 루미 AR 마스크 `lumi_origin_00`) + 4대 검사 목록 + 시작 버튼.
* **Phase 1 (`VisionAssessmentFlow`)**: 상단 4 `FilterChip` 자유 점프 가능:
  1. `01. Visual Acuity`: 란돌트 C (`130, 90, 60, 40, 26, 18 dp`, `270°` 호, 4방향×3시행×6단계×양안=36탭). *(⚠️ 현행 정오답 미비교 & 좌우안 스왑 버그)*
  2. `02. Astigmatism`: 16개 방사선(`22.5°` 간격), 20초 주기 360° 회전, 3지선다.
  3. `03. Clinical Grid Cube`: 3D 투시 정육면체(6면 5분할 격자, `rotX 54s`/`rotY 72s`, 중앙 루비 점), 3지선다 + 비의료 배너.
  4. `04. Contrast`: 백색 박스 내 고정 `"E S D N"` (`34.sp`, `alpha = 0.35f`), 3지선다.
* **Phase 2 (`VisionReportScreen`)**: `EyeCheckHistoryStore` 기록(`score=4/4` 고정) + 결과 요약 + 원근/시선 바로가기 + 재검사.

### 2.3 40cm 스마트 7단계 명료도 팝업 (`SmartDistanceEyeCheckDialog.kt` — AI 코치 전용)
* **진입**: `AiCoachBottomSheet` → `MainScreen.kt:306` 경유로만 오픈.
* **3단계**: Stage 0 (Debug `SmartCameraDistancePreview` `340dp` 또는 Release 40cm 센서·수동 체크박스) → Stage 1 (7단계 란돌트 C `104~18dp`, `288°` 호, 연속 방향 중복 방지, **실제 정오답 채점**) → Stage 2 (`correctCount / 7` 저장 `type="clarity_40cm"`).

### 2.4 원근 조절 (`EyeGymGameScreen.kt`) & 시선 추적 (`SmoothPursuitGameScreen.kt`)
* **공통 상태 머신**: `READY` (`ClinicalTrainingSetupSection`: 해부학/기전/자세, 범위 `L1/L2/L3`, 시간 `20/40/60s`, `.widthIn(max = 520.dp)`) → `PLAYING` (`keepScreenOn`, 백그라운드 자동 일시정지) ↔ `PAUSED` → `FINISHED` (`[이전으로 돌아가기]` `leaveTraining(false)`).
* **원근 조절 4종 모드 (`300.dp` Canvas)**: `0` 펄스 줌(무료, 5초 근/원) · `1` 완전 깜빡임(Pro) · `2` 동심원 파동(Pro) · `3` 좌우 듀얼 타겟(Pro). 범위 배율 `0.72x / 1.00x / 1.24x`.
* **시선 추적 4종 궤도 (`SatelliteOrbitCanvas`, Vsync `withFrameNanos`, `#060B12`)**:
  - **렌더링 현실**: 3D 행성/위성 그래픽 없이 **2D 미니멀 흰색 레티클("Option B Target": 글로우 `20.25dp` + 링 `15dp` + 점 `4dp`)**을 그리며 상단 HUD에만 행성명(`지구/목성/토성/금성`) 표기.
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
| **10단계 목표** (`GoalAchievementCard`) | `battery>=50, rests>=1, streak>=3, ex>=1, battery>=70, rests>=3, streak>=7, ex>=2, battery>=85, streak>=30` (3배수 달성 시 알림) |
| **완료 원장** (`CompletionRepository`) | `filesDir/guided_sessions_v1.txt` TSV (`sessionId`, `epochMs`, `localDate`, `routineId` ∈ `{screen_rest, eye_gym, smooth_pursuit}`, `duration` ∈ `{20,30,40,60}`) |
| **자가점검 기록** (`EyeCheckHistoryStore`) | `SharedPreferences("iris_eye_check_history_v1")` / `records_json` (최대 30건) |
| **카메라 거리 추정** | Debug `SmartCameraDistanceProvider`: `14.5f / (boxWidth / shortEdge)` + EMA `0.65/0.35` (IPD 아님); Release: No-op 스텁; Debug `CameraXLiveView`: `7200 / boxWidth` |
| **오디오/진동** | `IrisChimePlayer` (44.1kHz PCM 차임, `RINGER_MODE_NORMAL`); `EndSignalPlayer` (`VIBRATION` 180ms 기본, DND/무음 시 억제) |

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **BLOCKER** | `EyeExamScreen.kt:78, 259` | 프로덕션 소스셋에서 Debug 전용 `CameraXLiveView`를 직접 import/호출하여 **Release 컴파일 실패**. `SmartCameraDistanceProvider`로 교체 필수. |
| **CRITICAL** | `EyeExamScreen.kt:369-437` | 란돌트 C `handleAnswer()`가 입력 방향을 전혀 비교하지 않고 항상 `"1.3 / 1.1"` 반환 + 좌/우안 스왑 + 리포트 `4/4` 고정. |
| **HIGH** | `GymTab.kt` & `EyeExamScreen.kt` | `GymTab` 6개+ 한국어 하드코딩(오타 `"모체근"` 포함); `EyeExamScreen` 영/한 하드코딩 혼재; 카메라 미허용 시 시작 버튼 활성 & 캘리브레이션 건너뜀. |
| **MEDIUM** | `EyeGymGameScreen` / `SmoothPursuit` / `SmartDistance` | Mode 0 4초 원 애니메이션과 5s/5s 주기 비동기; PAUSED 취소 동작 불일치(`EyeGym` READY vs `Pursuit` 이탈); `SmartDistance` 카메라 건너뛰기 플래그 잔류; `GymTab` `hour` 미갱신. |
| **LOW** | `PursuitOrbitSelect*`, `TrainingSetupCard`, `GymRxMode*`, `CameraEyeExamDialog` | 프로덕션 미사용 데드 코드 정리 필요. |
