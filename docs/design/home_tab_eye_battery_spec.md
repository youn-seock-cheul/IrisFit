# [상세 설계서] 홈 탭 대시보드 & 눈 건강 배터리 코어 수식 (Home Tab & Eye Health Battery Spec)

- **문서 ID**: `DES-TAB-HOME-01`
- **관련 파일**: `HomeTab.kt`, `WellnessHome.kt`, `EyeBatteryCalculator.kt`, `EyeBatteryEngine.kt`, `SmartDevicePoseDetector.kt`, `PoseClassifier.kt`, `HealthConnectManager.kt`, `RestHistoryCard.kt`, `BatteryTrendCard.kt`, `GoalAchievementCard.kt`
- **상태**: `[x]` 현행 스펙 반영 완료

---

## 1. 개요 (Overview)

홈 탭은 사용자의 스마트폰 화면 사용시간, 기기 자이로/가속도 센서 기반 자세, 가깝거나 어두운 환경 노출, 수면/활동 데이터(Health Connect)를 실시간 종합 분석하여 **4단계 눈 건강 배터리 잔량(%)**으로 시각화하고, 24시간 타임라인 캔버스 및 Gemini Nano AI 24시간 피로 심층 분석 리포트를 제공하는 핵심 대시보드 화면입니다.

---

## 2. 화면 구성 및 카드 단위 레이아웃 (Layout Architecture)

```
┌────────────────────────────────────────────────────────┐
│  눈 건강 대시보드 (Home Tab)            🔔  ⚙️  😺  │  <-- 상단 헤더 & 빠른 프로필/설정/루미
├────────────────────────────────────────────────────────┤
│ 1. 상단 대시보드 카드 (Eye Health Battery)              │
│    ┌────────────────────────────────────────────────┐  │
│    │  😃 최상 (95%)  [ ⚡ 15분당 -1% 실시간 차감 ]  │  │  <-- 4단계 배터리 게이지 링 (Best/Caution/Warning/Danger)
│    │  바른 자세 🟢 | 밝은 조경 🟢 | 적정 거리 🟢      │  │  <-- 자세/조도/거리 실시간 상태 인디케이터
│    └────────────────────────────────────────────────┘  │
├────────────────────────────────────────────────────────┤
│ 2. 건강 웰니스 참고 지표 카드 (Health Connect Indicator)│
│    ├─ 수면 시간: 7시간 30분 (+15% 회복 가중치 반영)    │
│    └─ 일간 걸음 수: 6,420걸음                         │
├────────────────────────────────────────────────────────┤
│ 3. 눈 배터리 타임라인 카드 (RestHistoryCard)           │
│    ├─ 24시간 눈 피로도 타임라인 곡선 Canvas            │
│    └─ [ AI 24시간 심층 리포트 보기 (Beta) ] 버튼      │  <-- Gemini Nano AI 리포트 팝업 연동
├────────────────────────────────────────────────────────┤
│ 4. 최근 7일 회복 리듬 카드 (BatteryTrendCard)           │
│    └─ 주간 평균 배터리 회복률 & 연속 웰니스 스트릭     │
└────────────────────────────────────────────────────────┘
```

---

## 3. 핵심 수식 및 데이터 설계 (Data & Formula Architecture)

### 3.1 눈 건강 배터리 감쇄 & 회복 공식 (`EyeBatteryCalculator.kt`)
1. **기본 시간 감쇄 (Time Decay Rate)**:
   - 스마트폰 화면 켜짐 시간(`UsageStatsManager`) 15분당 **-1%** 차감.
2. **자세 센서 가중치 (Posture Sensor Weighting - `SmartDevicePoseDetector`)**:
   - **바른 자세 / 입식 (Sitting/Standing)**: 기본 감쇄율 ($1.0\times$)
   - **거북목 / 숙인 자세 (Slouched)**: 감쇄 가속 ($1.3\times$)
   - **누워서 응시 (Lying Down)**: 감쇄 대폭 가속 ($1.6\times$)
   - **상하 흔들림 / 이동 중 응시 (Active Motion)**: 최고 감쇄 가속 ($1.8\times$)
3. **4단계 배터리 상태 구분**:
   - **90% ~ 100%**: 😃 **최상 (Best)** - 눈이 매우 상쾌한 상태
   - **70% ~ 89%**: 🙂 **주의 (Caution)** - 가벼운 휴식이 필요한 상태
   - **40% ~ 69%**: 😐 **경고 (Warning)** - 3D 안구 트레이닝 권장
   - **0% ~ 39%**: 😴 **위험 (Danger)** - 즉시 화면 응시 중단 및 휴식 필요

### 3.2 Health Connect 회복 지수 반영 (`HealthConnectManager.kt`)
- 권한: `READ_SLEEP`, `READ_STEPS`
- 수면 시간 7시간 이상 달성 시 기본 배터리 보충 +15% 가중치 적용.
- 하루 5,000걸음 이상 활동 시 혈류 개선 보정치 +5% 반영.

---

## 4. 기능 및 인터랙션 설계 (Feature & Interaction Design)

1. **AI 24시간 심층 리포트 팝업 (`RestHistoryCard.kt` -> `AiCoachChatDialog.kt`)**:
   - `[ AI 24시간 심층 리포트 보기 (Beta) ]` 버튼 클릭 시 Gemini Nano 오프라인 AI가 지난 24시간의 화면 사용 시간, 피로 하강 곡선, 자이로 센서 수치를 종합 분석하여 임상 웰니스 리포트를 생성.
   - **[이메일로 리포트 보내기]** 버튼 제공 ➔ 스마트폰의 기본 이메일 앱으로 리포트 내보내기 지원.
2. **눈 편한 나이트 필터 연동**:
   - 홈 화면 상단 제어 바 및 컬러톤 다이얼로그에서 나이트 스크린 필터 토글 시 `BlueLightFilterService`가 구동하여 스크린 색온도 조절.
