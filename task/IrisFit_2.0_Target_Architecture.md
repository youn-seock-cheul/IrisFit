# 🏗️ IrisFit 2.0 Target Architecture (목표 아키텍처 및 보완 제안서)

> **문서 상태**: READ ONLY 보완 제안서  
> **핵심 목표**: 저전력·간결한 4대 모듈 중심 Clean Architecture 재구성  
> **핵심 원칙**: 무작정 ViewModel 분리 금지 ➔ 도메인/데이터 계층 선(先) 독립 분리 및 회귀 테스트 보장  

---

## 📌 [개발자 판단 & 향후 제안 사항] 1. 계층적 아키텍처 재구성 계획

```
                    ┌───────────────────────────────────────────┐
                    │               MainActivity                │
                    └─────────────────────┬─────────────────────┘
                                          │
                    ┌─────────────────────▼─────────────────────┐
                    │            WellnessAppScaffold            │
                    └──────┬────────────┬────────────┬──────────┘
                           │            │            │
       ┌───────────────────┴──┐     ┌───┴──────┐  ┌──┴────────────────┐
       │   1. Eye Battery     │     │ 2. Rest  │  │ 3. Eye Training   │
       └───────────┬──────────┘     └───┬──────┘  └──┬────────────────┘
                   │                    │            │
                   └────────────────────┼────────────┘
                                        │
                            ┌───────────▼───────────┐
                            │    4. My Wellness     │
                            └───────────────────────┘
```

---

## 📌 [개발자 판단 & 향후 제안 사항] 2. GuidedSessionViewModel 분리 및 회귀 테스트 계획

### 2.1 기존 책임 분석 및 무분별한 4개 분리 방지 전략
PM 보완 지시사항에 따라, `GuidedSessionViewModel`을 단순 개수 맞추기식 4개 ViewModel로 나누지 않고 **데이터 계층 및 비즈니스 로직을 먼저 독립적인 Repository / UseCase로 분리**합니다.

```
                  ┌───────────────────────────────────────────┐
                  │          GuidedSessionViewModel           │
                  └─────┬───────────────┬───────────────┬─────┘
                        │               │               │
        ┌───────────────▼─┐     ┌───────▼─────────┐   ┌─▼──────────────┐
        │ EyeBattery      │     │ GuidedSession   │   │ Entitlement    │
        │ Repository      │     │ Repository      │   │ Repository     │
        │ (ScreenTime +   │     │ (Timer & File   │   │ (Play Billing  │
        │ HealthConnect)  │     │ Ledger Storage) │   │ & Pro Status)  │
        └─────────────────┘     └─────────────────┘   └────────────────┘
```

1. **1단계: 데이터 계층 및 도메인 로직 독립 분리**
   - `EyeBatteryRepository`: `ScreenTimeManager` query + `HealthConnectManager` read + `EyeBatteryEngine` 비동기 비즈니스 계산 독립 추출
   - `GuidedSessionRepository`: `GuidedSession` 타이머 메커니즘 + `FileCompletionStorage` TSV 파일 읽기/쓰기 원자적 관리 독립 추출
   - `EntitlementRepository`: `BillingManager` & `EntitlementManager` 결제 상태 관찰 독립 추출
   - `AppearanceRepository`: `ColorTonePreferences` & `MarkerPreferences` 독립 추출

2. **2단계: UI 화면 뷰모델 경량화 (UI State Mapping)**
   - UI ViewModel은 화면 단의 UI State 매핑 및 이벤트 처리만 담당하고, 실제 계산 로직은 상기 추출된 Repository/UseCase를 주입받아 처리합니다.

---

### 2.2 회귀 테스트 계획 (Regression Testing Plan)
기존 `GuidedSessionViewModel` 분리 시 피로도 점수 계산 결과 및 세션 저장 동작이 변경되지 않도록 **전수 회귀 테스트**를 수행합니다:

1. **EyeBatteryEngine 계산 로직 회귀 검증**:
   - `EyeBatteryCalculatorTest.kt` (191라인):
     - 24시간 화면 사용시간 시나리오 (0분 ~ 480분+)
     - 야간 사용 가중치 (`weightedScreenTimeMinutes`)
     - 20-20-20 휴식 완료 회복 이벤트 (회복률 % 계산)
     - 3D 위성 안구 운동 완료 회복 이벤트
     - 헬스 커넥트 수면/활동 신호 결합 연산
     - `OPTIMAL`, `CAUTION`, `WARNING`, `DANGER` 4단계 상태 전이 검증
   - **합격 기준**: 분리 전후 동일한 입력에 대해 100% 동일한 점수(0~100) 및 상태를 반환함을 단위 테스트로 증명.

2. **완주 기록 저장 및 수치 갱신 회귀 검증**:
   - `CompletionRepositoryTest.kt` (73라인) & `GuidedSessionUiTest.kt`:
     - 30초 휴식 및 훈련 완주 시 TSV 원장 파일에 정확한 규격(`v1`)으로 원자적 저장됨을 검증.

---

## 📌 [개발자 판단 & 향후 제안 사항] 3. 4대 핵심 모듈 명세

### 3.1 Module 1: Eye Battery (눈 배터리 모듈)
- **책임**: UsageStats 기반 오늘 앱 전경 사용시간 집계, 야간 가중치 산출, 선택적 Health Connect 수면/활동 데이터 수신, 실시간 피로도 점수(0~100%) 및 상태(`OPTIMAL`, `CAUTION`, `WARNING`, `DANGER`, `UNMEASURED`) 산출.

### 3.2 Module 2: Eye Training (눈 운동 모듈)
- **책임**: 4대 행성 3D 시선 추적(지구, 목성, 토성, 금성 Smooth Pursuit 궤도) 및 안구 근육 스트레칭 훈련 세션 관리.

### 3.3 Module 3: Eye Rest (눈 휴식 모듈)
- **책임**: 20-20-20 규칙 30초 눈 휴식 타이머 관리, 정시 휴식 알림(`BreakReminderScheduler`), 눈 케어 스케줄러(`CareReminderScheduler`).

### 3.4 Module 4: My Wellness (통합 웰니스 Dashboard 모듈)
- **책임**: 일일 눈 배터리 현황, 휴식/훈련 완주 스트릭, 루미 AI 코치 아바타 상호작용, 사용자 설정(색톤, 알림, 언어) 통합 제공.
