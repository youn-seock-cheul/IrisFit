# [상세 설계서] Vision 2.0 4대 자가점검, 40cm 명료도 팝업 & 안구 운동 게임 (Vision & Eye Gym Games Spec)

- **문서 ID**: `DES-GAME-VISION-3D-01`
- **관련 파일**: `EyeExamScreen.kt`, `SmartDistanceEyeCheckDialog.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt`, `SharedGymComponents.kt` (`ClinicalTrainingSetupSection`), `IrisChimePlayer.kt`, `RingDirection.kt`, `debug/.../SmartCameraDistanceProvider.kt`, `release/.../SmartCameraDistanceProvider.kt`
- **디버그 전용 / 미사용(Dead Code) 파일**: `main/java/.../vision/CameraEyeExamDialog.kt` (`CameraXLiveView` — Debug 소스셋 전용!), `GazeTracker.kt` (Debug 전용), `PursuitOrbitSelectDialog.kt` (Dead), `PursuitOrbitSelectScreen.kt` (Unreachable)
- **상태**: `[!]` **릴리스 빌드 차단 결함 존재** (`EyeExamScreen.kt`의 Debug 전용 `CameraXLiveView` 참조 + `main/AndroidManifest.xml`의 `CAMERA` 권한 잔존 + 시력 채점 미구현 버그)

---

## 1. 개요 (Overview)

본 설계서는 IrisFit의 4개 핵심 시각 점검/운동 인터랙션 모듈의 실제 구현 사양을 정의합니다:
1. **Vision 2.0 4대 자가 점검 (`EyeExamScreen.kt`)** — 훈련 탭 진입 전체 화면
2. **40cm 스마트 거리 7단계 명료도 자가 점검 (`SmartDistanceEyeCheckDialog.kt`)** — AI 코치 시트 경유 팝업
3. **원근 조절 안구 체조 (`EyeGymGameScreen.kt`)** — 4종 모드, L1~L3, 20/40/60초
4. **시선 추적 훈련 (`SmoothPursuitGameScreen.kt` + `SatelliteOrbitCanvas.kt`)** — 4종 궤도, L1~L3, 20/40/60초

---

## 2. 화면 및 기능 설계 (Module-by-Module Specification)

### 2.1 Vision 2.0 4대 자가 점검 (`EyeExamScreen.kt`)
* **상태 머신**: `currentPhase = 0` (Intro & 40cm 캘리브레이션) → `1` (4대 검사 플로우) → `2` (리포트).
* **Phase 0 (`VisionIntroScreen`)**:
  - 상단 안내 배너(`exam_intro_banner_title/text`) + 카메라 거리 측정 카드(`240.dp`).
  - `Manifest.permission.CAMERA` 허용 시 `CameraXLiveView`(Debug 전용!) + 얼굴 감지 시 `130.dp` 원형 루미 AR 마스크(`lumi_origin_00`) 오버레이.
  - 적정 거리 범위: `35..45cm` (`<35` 너무 가까움 / `>45` 너무 멂 / `35..45` 적정 `#00E676`).
  - 4대 검사 목록 카드(`exam_suite_1..4`) + 시작 버튼.
* **Phase 1 (`VisionAssessmentFlow`)**:
  - 상단 4개 `FilterChip` (`01. Acuity`, `02. Astigmatism`, `03. Clinical Grid`, `04. Contrast` — 자유 점프 가능).
  1. **01. 란돌트 C 시력 (`VisualAcuity3DAssessmentScreen`)**: 6단계 크기(`130, 90, 60, 40, 26, 18 dp`, 맥동 `0.96~1.04x`), `270°` 호(`stroke = width * 0.22`), 4방향 버튼 × 3시행 × 6단계 × 양안(총 36탭). *(⚠️ 현행 코드에서 정답 비교 없이 하드코딩 결과 반환 — §5 참조)*
  2. **02. 동적 난시 방사형 (`Astigmatism3DAssessmentScreen`)**: 16개 방사선(`22.5°` 간격, 4개마다 굵은 선), 20초 주기 360° 연속 회전, 3지선다.
  3. **03. 3D 바둑판 큐브 중심시야 (`CentralVisionClinicalGridCubeAssessmentScreen`)**: 3D 투시 투영 정육면체(6면 5분할 격자, `rotX 54s` / `rotY 72s`, 중앙 루비 고정점), 3지선다 + 비의료 안전 배너.
  4. **04. 저대비 명암 (`Contrast3DAssessmentScreen`)**: 백색 박스 내 고정 단일 대비 문자열 `"E S D N"` (`34.sp`, `alpha = 0.35f`), 3지선다.
* **Phase 2 (`VisionReportScreen`)**:
  - 진입 시 `EyeCheckHistoryStore.recordClarityCheck(score = 4, maxScore = 4, type = "vision_2.0_3d_smart_assessment", ...)` 저장.
  - 5개 결과 요약 + 신뢰도 안내 + 원근 조절/시선 추적 바로가기 + 다시 검사 버튼.

### 2.2 40cm 스마트 거리 7단계 명료도 자가 점검 (`SmartDistanceEyeCheckDialog.kt`)
* **진입 경로**: **오직 `AiCoachBottomSheet` → `MainScreen.kt:306` 경유로만 오픈** (훈련 탭에는 미연결).
* **3단계 플로우**:
  - **Stage 0 (40cm 거리 설정)**:
    - Debug 빌드(`isLiveCameraDistanceSupported == true`): `[카메라 모드]` (`340.dp` `SmartCameraDistancePreview`, `35..45cm` 판정) vs `[센서 모드]` 전환 가능.
    - Release 빌드(`isLiveCameraDistanceSupported == false`): 100% 카메라 없이 40cm 인체공학 가이드 + 실시간 `poseDetector.currentPose` 배지 + 수동 확인 체크박스(`clarity_confirm_40cm_checkbox`).
  - **Stage 1 (7단계 란돌트 C)**: `104, 84, 66, 50, 36, 26, 18 dp`, `288°` 호(`72°` 트임), 연속 중복 방지(`nextNonRepeatingDirection`), 단계별 1시행 실제 정오답 채점(`correctCount`), 조기 종료(`camera_exam_btn_see_here`) 지원.
  - **Stage 2 (결과 & 저장)**: `correctCount / 7` 표시, 비의료 고지 배지, 확인 시 `EyeCheckHistoryStore.recordClarityCheck(score = correctCount, maxScore = 7, type = "clarity_40cm")` 저장.

### 2.3 원근 조절 안구 체조 (`EyeGymGameScreen.kt`)
* **상태 머신**: `READY` → `PLAYING` ↔ `PAUSED` → `FINISHED`.
* **공통 설정 UI (`ClinicalTrainingSetupSection`)**: 대상 해부학·임상 기전·자세 가이드 + 이동 범위(`L1 0.72x` / `L2 1.00x` / `L3 1.24x`) + 시간(`20s` / `40s` / `60s`).
* **4종 훈련 모드**:
  | 모드 | 키 / 명칭 | 과금 | 시각 애니메이션 및 사양 (`300.dp` Canvas) |
  | :---: | :--- | :---: | :--- |
  | `0` | `focus_mode_pulse` (원근 펄스 줌) | **무료** | 5초 근거리 / 5초 원거리(원 투명도 `0.25f`) 교대 + `4,000ms` 줌 호흡 + 차임/햅틱 큐 |
  | `1` | `focus_mode_flash` (의식적 완전 깜빡임) | **Pro** | 열림 유지(`2.6/2.1/1.8s`) → 닫힘(`300ms` + 햅틱) → 감고 유지(`2.0s`) → 열림(`250ms`) |
  | `2` | `focus_mode_wave` (동심원 파동 이완) | **Pro** | 3중 확장 링(`stroke 2.5dp`), 주기 `2.4/1.9/1.5s` |
  | `3` | `focus_mode_dual` (좌우 교대 듀얼 타겟) | **Pro** | 좌측 채움 원(`primary`) ↔ 우측 외곽선 원(`tertiary`) 역위상 `4,000ms` 교대 |
* **오디오 & 저장**: `IrisChimePlayer` (44.1kHz PCM 풍경 차임), `keepScreenOn`, 백그라운드 자동 일시정지, 완료 시 `WorkoutCompletion` → `"eye_gym"` 저장, 하단 `[이전으로 돌아가기]` (`leaveTraining(false)`).

### 2.4 시선 추적 훈련 (`SmoothPursuitGameScreen.kt` + `SatelliteOrbitCanvas.kt`)
* **상태 머신**: `READY` → `PLAYING` (상단 바 숨김 풀스크린 다크 네이비 `#060B12`) ↔ `PAUSED` → `FINISHED`.
* **시각 렌더링 현실 (코드 기준)**:
  - **2D 미니멀 클리니컬 레티클("Option B Target")**: 외곽 글로우(`20.25dp`, alpha `0.08`) + 정밀 링(`15dp`, stroke `1.8dp`, alpha `0.75`) + 중심점(`4dp`, 백색).
  - *(⚠️ 과거 설계서/마케팅 문구의 "3D 행성·별·반짝이는 위성" 그래픽은 현재 프로덕션 `SatelliteOrbitCanvas`에 렌더링되지 않으며, 상단 HUD 필에만 행성 이름(`pursuit_planet_*`)이 텍스트로 노출됨. `SatelliteOrbitGeometry` 3D 투영 수식은 단위 테스트 전용 호환 레이어로만 잔존.)*
* **정밀 2D 궤도 수식 (`PrecisionTrackingGeometry`, Vsync `withFrameNanos`, 범위 `L1 0.65` / `L2 0.80` / `L3 0.90`)**:
  - **Mode 0 (수평 무한대 ∞ — 무료, 지구)**: $\omega = 1.15\text{ rad/s}$, $x = c_x + W\sin(\omega t)$, $y = c_y + 0.52H\sin(2\omega t)$
  - **Mode 1 (수직 8자 — Pro, 목성)**: $\omega = 1.15\text{ rad/s}$, $x = c_x + 0.62W\sin(2\omega t)$, $y = c_y + H\sin(\omega t)$
  - **Mode 2 (360° 원형 — Pro, 토성)**: $\omega = 1.25\text{ rad/s}$, $r = \min(W, H)$, $x = c_x + r\cos(\omega t)$, $y = c_y + r\sin(\omega t)$
  - **Mode 3 (부드러운 S자 — Pro, 금성)**: 6.4초 왕복 코사인 이징 $u \in [0, 1]$, $x = c_x - W + 2Wu$, $y = c_y + 0.72H\sin(2\pi u)$
* **저장**: 완료 시 `"smooth_pursuit"` 원장 저장, `[이전으로 돌아가기]` (`leaveTraining(false)`).

---

## 3. 데이터 설계: 카메라 거리 측정 (Debug vs Release 경계)

| 구현체 | 빌드 범위 | 거리 추정 수식 (ML Kit 얼굴 바운딩 박스 기반, IPD 아님) | 스무딩 및 리소스 해제 |
| :--- | :--- | :--- | :--- |
| `debug/.../SmartCameraDistanceProvider.kt` | **Debug 전용** (`isLiveCameraDistanceSupported = true`) | `faceRatio = (box.width / min(imgW, imgH)).coerceAtLeast(0.08f)`<br>`rawCm = (14.5f / faceRatio).roundToInt().coerceIn(15, 80)` | EMA (`0.65*prev + 0.35*rawCm`), `unbindAll()` + executor/detector 정상 해제 |
| `release/.../SmartCameraDistanceProvider.kt` | **Release 전용** (`false`) | No-op 스텁 (카메라·CameraX·ML Kit 완전 배제) | 해당 없음 |
| `main/java/.../CameraEyeExamDialog.kt` (`CameraXLiveView`) | **Debug 소스셋 전용** (⚠️ `EyeExamScreen`이 불법 참조!) | `calculatedDistanceCm = (7200 / box.width.coerceAtLeast(50)).coerceIn(15, 80)` | 스무딩 없음, 백그라운드 스레드 콜백, `unbindAll()` 누락 |

---

## 4. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **BLOCKER** | `EyeExamScreen.kt:78, 259` | 프로덕션 소스(`src/production`)가 Debug 전용 `CameraXLiveView`를 직접 import/호출하여 **Release 빌드가 컴파일 실패**함. `SmartCameraDistanceProvider`로 교체 필수. |
| **BLOCKER** | `app/src/main/AndroidManifest.xml:18` | `main` 매니페스트에 `android.permission.CAMERA`가 선언되어 있어 `app/build.gradle.kts`의 `VerifyReleaseBoundary` 검증이 **Release 패키지/번들 시 무조건 실패**함 (`debug/AndroidManifest.xml`에만 유지해야 함). |
| **CRITICAL** | `EyeExamScreen.kt:369-370, 392-394, 422-437` | 란돌트 C 시력 검사 `handleAnswer()`가 사용자 입력 방향을 전혀 비교하지 않고 항상 `"1.3 (우안)" / "1.1 (좌안)"`을 하드코딩 반환하며, 좌안/우안 변수가 서로 뒤바뀌어 저장됨. 리포트 점수도 항상 `4/4` 고정. |
| **HIGH** | `EyeExamScreen.kt:347-354` | 카메라 권한이 없을 때도 시작 버튼이 활성화되어 있고, 탭 시 권한 요청 대신 캘리브레이션을 건너뛰고 Phase 1로 직행함. |
| **HIGH** | `EyeExamScreen.kt` 전반 | `"01. Acuity"` 등 영문 하드코딩과 `"스마트 40cm..."`, `"시선 추적 훈련 시작"` 등 한국어 하드코딩이 혼재. |
| **MEDIUM** | `EyeGymGameScreen.kt` / `SmoothPursuitGameScreen.kt` | (1) Mode 0의 4초 원 애니메이션과 5초/5초(10초) 원근 안내 주기가 비동기화됨. (2) 일시정지 취소 시 `EyeGym`은 `READY`로 복귀하나 `SmoothPursuit`는 화면을 이탈해 UX 불일치. (3) `SatelliteOrbitCanvas`의 `orbitColor` 파라미터 미사용. |
| **MEDIUM** | `SmartDistanceEyeCheckDialog.kt` | 카메라 건너뛰기 후 다시 카메라 모드로 돌아가도 `manualDistanceConfirmed = true`가 남아 적정 거리 검증이 무력화됨. |
| **LOW** | `PursuitOrbitSelectDialog.kt`, `PursuitOrbitSelectScreen.kt`, `CameraEyeExamDialog.kt` | 프로덕션 미사용 데드 코드 / 도달 불가 라우트. |
