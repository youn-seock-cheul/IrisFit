# 눈동자 훈련 탭 (Eye Gym & Vision Assessment Tab) 종합 상세 설계서

본 문서는 IrisFit 앱의 **눈동자 훈련 탭(`GymAndExamTab.kt`)**에 대한 전체 아키텍처, UI 컴포넌트 구조, 모든 버튼별 인터랙션 동작, 그리고 미니게임 및 자가 점검 팝업으로 연계되는 상세 실행 과정을 정의합니다.

---

## 1. 개요 및 목적 (Overview & Purpose)
눈동자 훈련 탭은 사용자의 실시간 안구 피로도, 시간대(주간/야간), 화면 응시 패턴을 지능적으로 분석하여 **1탭 맞춤형 안구 운동(원근 조절 및 시선 추적)**을 제공하고, **4대 정밀 안과 자가 점검(Vision 2.0)**과 연계하여 시각 웰니스를 체계적으로 관리하는 핵심 탭입니다.

---

## 2. 화면 구성 및 컴포넌트 구조 (UI Component Architecture)

눈동자 훈련 탭은 `IrisAdaptiveScrollContainer` 내에서 상단부터 하단까지 다음과 같은 순서로 카드가 배치됩니다.

```
[ 눈동자 훈련 탭 헤더 ] (Title & Subtitle)
  │
  ├─ 1. 1탭 스마트 맞춤 처방 스트립 (Smart Recommendation Strip)
  │      └─ 실시간 눈 피로도 및 시간대 분석 기반 추천 훈련 1탭 실행
  │
  ├─ 2. 눈동자 자가 점검 카드 (Vision 2.0 Assessment Card)
  │      ├─ 4대 정밀 자가 진단 안내
  │      ├─ 최근 측정 이력 및 총 횟수 뱃지
  │      └─ [ 눈동자 자가 점검 시작하기 ] 버튼 -> EyeExamScreen 진입
  │
  ├─ 3. 원근 조절 훈련 카드 (Focus Shift Training Card)
  │      ├─ 모양체근 이완 및 장시간 응시 피로 해소
  │      └─ [ 원근 조절 훈련 시작 ] 버튼 (중앙 정렬) -> EyeGymGameScreen 팝업
  │
  ├─ 4. 시선 추적 훈련 카드 (Smooth Pursuit Training Card)
  │      ├─ 외안근 긴장 해소 및 안구 유연성 향상
  │      └─ [ 시선 추적 훈련 시작 ] 버튼 (중앙 정렬) -> SmoothPursuitGameScreen 팝업
  │
  └─ 5. 오늘의 눈 건강 목표 카드 (Goal Achievement Card)
         └─ 게이미피케이션 도전 과제 및 일일 달성도 (맨 하단 배치)
```

---

## 3. 버튼별 상세 인터랙션 및 훈련 팝업 연계 과정 (Button Actions & Workflow)

아래는 사용자가 각 버튼을 터치했을 때 실행되는 구체적인 상태 전환 및 팝업 연계 흐름입니다.

```mermaid
sequenceDiagram
    autonumber
    actor User as 사용자 (User)
    participant GymTab as 눈동자 훈련 탭 (GymAndExamTab)
    participant ViewModel as GuidedSessionViewModel
    participant ExamScr as 자가 진단 (EyeExamScreen)
    participant GameScr as 훈련 미니게임 (EyeGym / Pursuit)

    %% 1. Smart Prescription Strip
    User->>GymTab: 스마트 맞춤 처방 스트립 터치
    alt 잠긴 콘텐츠 (Pro Only)
        GymTab-->>User: 프리미엄 결제 페이월(Paywall) 오픈
    else 해제된 콘텐츠
        GymTab->>ViewModel: prepareWorkoutSessionSafe() 호출
        ViewModel-->>GameScr: 훈련 세션 준비 및 미니게임 팝업 오픈
    end

    %% 2. Self Check
    User->>GymTab: [ 눈동자 자가 점검 시작하기 ] 터치
    GymTab->>ExamScr: onNavigateToExam() -> Vision 2.0 3D 검진 진입
    ExamScr-->>User: 40cm 카메라 거리 캘리브레이션 & 4대 검사 진행

    %% 3. Focus Shift / Pursuit Training
    User->>GymTab: [ 원근 조절 훈련 시작 ] 또는 [ 시선 추적 훈련 시작 ] 터치
    GymTab->>ViewModel: prepareWorkoutSessionSafe() 실행
    ViewModel-->>GameScr: 60fps Canvas 애니메이션 훈련 게임 화면 오픈
    Note over GameScr: 20초간 호흡 초점 / 궤도 추적 훈련 진행
    GameScr->>GameScr: 훈련 완료 및 세션 결과 자동 저장
    User->>GameScr: [ 이전으로 돌아가기 ] 터치
    GameScr-->>GymTab: leaveTraining(false) -> 눈동자 훈련 탭으로 복귀
```

---

## 4. 세부 컴포넌트별 동작 명세

1. **스마트 맞춤 처방 스트립 (`SmartRecommendation`)**:
   - 현재 시각과 `eyeHealthScore`(눈 배터리 점수)를 비교하여 `모니터 집중 사용자 모드`, `안구건조 예방 모드`, `야간 블루라이트 이완 모드` 중 최적의 훈련을 동적으로 추천합니다.
   - 우측 화살표/잠금 아이콘을 통해 즉시 해당 미니게임으로 진입합니다.

2. **눈동자 자가 점검 카드**:
   - 란돌트 C 시표(시력), 방사형 스포크(난시), 3D 바둑판 큐브(중심시야), 저대비 명암(대비 감도)의 4대 검사를 지원합니다.
   - 최근 측정 기록(`EyeCheckHistoryStore`)을 카드 내부에 실시간 요약하여 보여줍니다.

3. **원근 조절 및 시선 추적 훈련 버튼**:
   - 아이콘과 텍스트가 버튼 박스 정중앙에 위치하도록 수평 정렬(`Arrangement.Center`)되어 있습니다.
   - 훈련 완료 시 나타나는 하단 버튼은 기존 홈 화면 강제 이동 방식에서 **`[ 이전으로 돌아가기 ]` (leaveTraining(false))**로 변경되어, 사용자가 머물던 눈동자 훈련 탭으로 곧바로 자연스럽게 복귀합니다.

---

## 5. 다국어 지원 (Localization)
- 훈련 탭의 모든 타이틀, 버튼 레이블, 안내 문구는 `AppLocalization` 엔진을 통해 한국어, 영어, 일본어 등 6개 국어 환경에서 완벽하게 호환됩니다.
