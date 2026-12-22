# [상세 설계서] Vision 2.0 4대 안과 검진 & 3D 안구 운동 미니게임 (Vision & 3D Games Spec)

- **문서 ID**: `DES-GAME-VISION-3D-01`
- **관련 파일**: `EyeExamScreen.kt`, `CameraEyeExamDialog.kt`, `SmartDistanceEyeCheckDialog.kt`, `SmartCameraDistanceProvider.kt`, `GazeTracker.kt`, `GazeEvaluator.kt`, `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt`, `PursuitOrbitSelectDialog.kt`, `EyeGymGameScreen.kt`
- **상태**: `[x]` 현행 스펙 반영 완료

---

## 1. 개요 (Overview)

본 설계서는 Eye Gym 탭에서 구동되는 **Vision 2.0 4대 안과 자가 점검**과 **CameraX 40cm 스마트 거리 측정**, **3D 위성/행성 궤도 추적(Smooth Pursuit)** 및 **원근 조절(Focus Shift)** 미니게임의 정밀 비즈니스 로직과 UI 인터랙션을 정의합니다.

---

## 2. Vision 2.0 4대 안과 자가 점검 명세 (`EyeExamScreen.kt`)

1. **란돌트 C 시표 (Visual Acuity)**:
   - 4방향(상/하/좌/우) C 고리의 트여진 방향을 맞히는 비전 테스트.
2. **방사형 스포크 검사 (Astigmatism)**:
   - 방사형 선의 굵기와 선명도를 비교하여 난시 징후 자가 점검.
3. **3D 바둑판 큐브 검사 (Amsler Grid / Central Vision)**:
   - 중심점 응시 시 3D 바둑판 선의 왜곡이나 암점 여부 확인.
4. **저대비 명암 검사 (Contrast Sensitivity)**:
   - 단계별 명암 대비 회색 문자를 판별하는 저대비 시력 측정.

---

## 3. CameraX 스마트 40cm 거리 측정 (`SmartCameraDistanceProvider.kt`)

- CameraX 라이브 프레임과 ML Kit Face Detection을 결합하여 안면 눈동자 간격(Interpupillary Distance)을 240dp 센서 기준으로 캘리브레이션.
- 화면과 얼굴의 거리가 40cm 미만일 경우 ⚠️ **"너무 가까워요! 40cm 거리를 유지해 주세요"** 피드백 레이어 팝업.

---

## 4. 3D 행성/위성 궤도 추적 미니게임 (`SmoothPursuitGameScreen.kt`)

```
[ 3D 위성 궤도 선택 다이얼로그 ] (PursuitOrbitSelectDialog)
  ├─ 지구 궤도 (무한대 ∞ 궤도)
  ├─ 목성 궤도 (8자 궤도)
  ├─ 토성 궤도 (원형 Ring 궤도)
  └─ 금성 궤도 (부드러운 S자 궤도)
        │
        ▼
[ SmoothPursuitGameScreen ] (60fps Canvas)
  └─ 3D 행성 주위를 회전하는 반짝이는 위성을 따라 눈동자 움직임
```

- 60fps Compose Canvas 애니메이션으로 부드러운 안구 추적 유도.
- 훈련 종료 시 **`[ 이전으로 돌아가기 ]` (`leaveTraining(false)`)**를 통해 머물던 눈동자 훈련 탭으로 복귀.
