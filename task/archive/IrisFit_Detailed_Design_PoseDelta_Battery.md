# [상세 설계서 & QA 검증 리포트] 눈 건강 배터리 자세 보정치(PoseDelta) 및 24시간 시나리오 10종

- **문서 ID**: `DES-BATTERY-POSE-01`
- **관련 페르소나**: ASO & Lead (`@role-aso.md`), Senior Android Dev (`@role-dev.md`), QA Engineer (`@role-qa.md`)
- **대상 모듈**: `EyeBatteryEngine.kt`, `SmartDevicePoseDetector.kt`, `EyeBatteryCalculatorTest.kt`

---

## 1. 📐 상세 설계 (Detailed Design)

### 1.1 배경 및 목적
기존의 눈 건강 배터리 산식은 단순 화면 사용 시간(UsageStats)만을 기준으로 하여, 유저가 스마트폰을 어떤 자세로 보는지(누워서 보기, 책상 위에 두기, 엎어두기 등) 안구 건강에 미치는 영향이 반영되지 않았습니다. 이에 **기기 자세 보정치(PoseDelta)**와 **헬스 커넥트(Health Connect) 건강 데이터 연동**을 결합하여 실제 시청 환경 및 생체 리듬에 따른 피로도 가감과 회복을 정밀 산출합니다.

### 1.2 핵심 산식 및 기준
- **기본 시작 잔량 (Morning Baseline)**:
  - 헬스 커넥트 수면 데이터가 연동된 경우: 수면 시간(최대 8시간)과 깊은 수면 비율을 환산하여 **60% ~ 100%** 사이로 유동적 결정
  - 미연동 상태인 경우: 기본 **100%**
- **활동 보너스 (Activity Bonus)**:
  - 걸음 수 및 야외 활동 시간에 따라 최대 **+10%** 추가 충전 부여
- **기본 소모율**: 15분당 `-1.0%` 차감 (분당 `-0.0667%`)
- **실시간 자세별 분당 가중치 (`PoseMinutes`) & 예외 처리**:
  1. 엎어둠 (`FACE_DOWN`): **1분당 `+0.25%` 회복** (전혀 보지 않음 / 완전 이완)
  2. 책상 위 놓임 (`FLAT_ON_DESK`): **1분당 `+0.15%` 회복** (단, 현재 전면 실행 중인 앱이 동영상(`CATEGORY_VIDEO`) 또는 게임(`CATEGORY_GAME`)인 경우 회복(+0.15%)을 차단하고 중립(0) 처리)
  3. 손에 쥐고 사용 (`HAND_HELD_ACTIVE`): **1분당 `-0.25%` 차감** (기본 일반 시청)
  4. 누워서 보기 (`LYING_DOWN_VIEWING`): **1분당 `-0.50%` 차감** (안구 피로 가중 페널티)
- **회복 이벤트**: 
  - 30초 눈 휴식 (`screen_rest`): `+12%`
  - 눈동자 훈련 (원근 조절 / 시선 추적): `+20%`
- **상하한선 방어**: 0% 미만 방전(Debt) 방지 및 100% 초과 저축(Surplus) 방지 (시간순 정밀 시뮬레이터 적용).

---

## 2. 🏗️ 개발 문서 및 코드 주석 (Developer Documentation & Comments)

### 2.1 아키텍처 및 구현체 (`EyeBatteryEngine.kt`)
- `PoseMinutes` 데이터 클래스를 신설하여 4가지 자세별 분당 누적 시간을 입력받도록 설계.
- `calculateBattery(...)` 내부에서 `netScreenImpact = poseNetImpact - baseTotalDrain`을 계산하고, `recoveryEvents`가 주어질 경우 시간순(Time-series) 구간별 시뮬레이션을 통해 0%와 100% 사이에 엄격히 클램핑(Clamp)합니다.

### 2.2 외부 개발자 인계 주석 요약
```kotlin
/**
 * [EyeBatteryEngine]
 * - baseTotalDrain: 15분당 1.0% (분당 0.0667%) 소모
 * - poseNetImpact: FACE_DOWN(+0.25/m), FLAT_ON_DESK(+0.15/m), HAND_HELD_ACTIVE(-0.25/m), LYING_DOWN_VIEWING(-0.50/m)
 * - Temporal Simulation ensures 0% floor (No Debt) and 100% ceiling (No Surplus Shield).
 */
```

---

## 3. 🔍 QA 검증 및 시뮬레이션 리포트 (QA Simulation & Verification Report)

### 3.1 24시간 화면 사용 시나리오 10종 검증 결과 (`EyeBatteryCalculatorTest.kt`)
총 10가지 가상 시나리오(최악 ~ 최상)를 단위 테스트로 시뮬레이션한 결과, 모든 테스트가 오류 없이 통과(`115 passed, 0 failed`)했습니다.

| 시나리오 | 상황 및 사용자 행동 패턴 | 조건 (분 및 자세) | 최종 산출 점수 | 피로도 상태 | 검증 판정 |
| :--- | :--- | :--- | :---: | :---: | :---: |
| **S1 (최악)** | 누워서 6시간 폭풍 시청 | 누워서 360분, 휴식 0회 | **0%** | 🔴 위험 | **PASS** |
| **S2** | 헤비 유저 연속 시청 | 손에 쥐고 300분, 휴식 0회 | **5%** | 🔴 위험 | **PASS** |
| **S3** | 누워서 시청 + 중간 휴식 | 누워서 240분, 휴식 2회 | **24%** | 🔴 위험 | **PASS** |
| **S4** | 일반 시청 + 가끔 휴식 | 손에 쥐고 180분, 휴식 1회 | **55%** | 🟠 경고 | **PASS** |
| **S5** | 균형 잡힌 일상 시청 | 손에 쥐고 120분, 휴식 3회, 훈련 1회 | **100%** | 🟢 최상 | **PASS** |
| **S6** | 책상 위 방치형 | 책상 위 180분, 휴식 2회 | **100%** | 🟢 최상 | **PASS** |
| **S7** | 핸드헬드 + 엎드려 이완 | 손 90분 + 엎드림 30분, 휴식 4회 | **100%** | 🟢 최상 | **PASS** |
| **S8** | 책상 위 + 엎드림 + 훈련 | 책상 120분 + 엎드림 60분, 훈련 2회 | **100%** | 🟢 최상 | **PASS** |
| **S9** | 엎드려 휴식 위주 생활 | 엎드림 60분, 훈련 3회 | **100%** | 🟢 최상 | **PASS** |
| **S10 (최상)**| 완벽 휴식 (미사용) | 미사용 0분, 휴식 0회 | **100%** | 🟢 최상 | **PASS** |

---

## 4. 📦 최종 완성본 패키지 검수 (Final Package Audit)
- **설계서 (`DES-BATTERY-POSE-01`)**: 완성 ✅
- **개발 문서 및 코드 (`EyeBatteryEngine.kt`)**: 완성 ✅
- **QA 검증 리포트 (`EyeBatteryCalculatorTest.kt`)**: 115개 테스트 통과 완료 ✅
- **결론**: 본 기능은 4단계 표준 추적 체계의 모든 요건을 완벽히 충족하며 무결성 검증을 완료했습니다.
