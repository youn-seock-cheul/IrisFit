# [상세 설계서] 홈 탭 대시보드 & 눈 건강 배터리 엔진 (Home Tab & Eye Health Battery Spec)

- **문서 ID**: `DES-TAB-HOME-01`
- **관련 파일**: `HomeTab.kt`, `WellnessHome.kt`, `RestHistoryCard.kt`, `GuidedSessionCard.kt`, `EyeBatteryEngine.kt`, `EyeBatteryCalculator.kt`, `EyeBatterySnapshotStore.kt`, `EyeBatteryRepository.kt`, `EyePedometerCalculator.kt`, `HealthBatterySummaryFormatter.kt`, `ScreenTimeManager.kt`, `ScreenUseWeighting.kt`, `SmartDevicePoseDetector.kt`, `PoseClassifier.kt`, `HealthConnectManager.kt`, `HealthConnectRationaleActivity.kt`, `GuidedSessionViewModel.kt`
- **미사용(Dead Code) 참조 파일**: `BatteryTrendCard.kt` (인라인 `rhythmCard`로 대체됨), `UsageAccessDisclosureDialog.kt` (호출부 없음)
- **상태**: `[~]` 프로덕션 핵심 기능 구현 완료 (하드코딩 한국어, Health Connect 홈 팝업 미연결, 자정 캐시 및 48슬롯 자세 스케일링 등 결함 식별됨)

---

## 1. 개요 (Overview)

홈 탭(`WellnessHomeTab`)은 사용자의 스마트폰 화면 사용량(`UsageStatsManager`), 앱 카테고리/야간 가중치, 4축 기기 자세 센서(`SmartDevicePoseDetector`), 선택형 Health Connect 수면·걸음 데이터를 종합하여 **실시간 눈 건강 배터리(0~100%)**를 계산하고, **24시간 48슬롯 상태 타임라인**, **Gemini Nano 24시간 AI 심층 리포트 팝업**, **최근 7일 회복 리듬(휴식+훈련 횟수)** 및 **피로 경고 시작 팝업 / 30초 가이드 휴식 모달**을 제공하는 핵심 대시보드입니다.

---

## 2. 화면 설계 (Screen, Card & Popup Architecture)

### 2.1 홈 탭 전체 레이아웃 (`HomeTab.kt` — `WellnessHomeTab`)
* **반응형 레이아웃 (`IrisAdaptiveScrollContainer`)**:
  - **2-Pane (태블릿/폴더블 펼침 `metrics.isTwoPane`)**: 좌측(`weight 1.1f`) = `EyePedometerCard`, 우측(`weight 0.9f`) = `RestHistoryCard` + 인라인 `rhythmCard`.
  - **1-Column (폰)**: 헤더 → 오늘 화면 사용량 서브라인 → `EyePedometerCard` → `RestHistoryCard` → 인라인 `rhythmCard`.

```
┌────────────────────────────────────────────────────────┐
│  눈 건강 홈   [Health Connect 연동됨]  [배지] [아바타]   │  <-- Header (PlanStatusBadge + IrisProfileAvatarButton)
│  오늘 화면 사용: 2시간 15분                             │  <-- ScreenTimeManager.formatScreenTime()
├────────────────────────────────────────────────────────┤
│ [카드 1] EyePedometerCard (WellnessHome.kt)            │
│  ┌──────────────────────────────────────────────────┐  │
│  │ (맥동 아이콘) 눈 건강 배터리 ⓘ      [바른자세 배지] │  │
│  │  84%   ● 주의                                    │  │
│  │  [████████████████████░░░░░]  (14dp 수평 게이지)  │  │
│  │  💡 가벼운 휴식이 필요한 상태예요...               │  │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────┐       │  │
│  │  │ 30초 휴식│  │ 원근 조절│  │ 시선 추적│       │  │  <-- 3종 빠른 실행 타일
│  │  └──────────┘  └──────────┘  └──────────┘       │  │
│  │  ┌────────────────────────────────────────────┐ │  │
│  │  │ ♥ 건강 웰니스 참고 지표      [🔄] [관리]    │ │  │  <-- Health Connect 인라인 서브섹션
│  │  │ 수면 7시간 30분 (94%) · 오늘 6,200걸음 (+3%)│ │  │
│  │  └────────────────────────────────────────────┘ │  │
│  │           [ 나의 눈 건강 배터리 공유하기 ]        │  │
│  └──────────────────────────────────────────────────┘  │
├────────────────────────────────────────────────────────┤
│ [카드 2] RestHistoryCard (RestHistoryCard.kt)          │
│  ├─ 48슬롯(30분 단위) 24시간 수평 상태 세그먼트 바       │
│  ├─ 00:00 · 06:00 · 12:00 · 18:00 · 24:00 축 + 4색 범례 │
│  ├─ 상태별 인사이트 콜아웃 + 3종 요약 필(휴식/연속/훈련)  │
│  └─ [ ✨ AI 24시간 심층 리포트 보기 ] (Pro 게이트)     │
├────────────────────────────────────────────────────────┤
│ [카드 3] 최근 7일 회복 리듬 (HomeTab.kt 인라인)         │
│  ├─ 헤더 + 연속 스트릭 필 (🔥 Nd)                       │
│  └─ 최근 7일간 일별 (휴식+훈련) 완료 횟수 막대 차트       │
└────────────────────────────────────────────────────────┘
```

### 2.2 카드 및 팝업 단위 명세

#### A. 상단 눈 건강 배터리 카드 (`EyePedometerCard`, `WellnessHome.kt`)
* **컨테이너 스타일 (`LegacyBatteryTheme`)**: 다크 모드 `#131A22`(테두리 `#25303E`) / 라이트 모드 `#F4FBF7`(테두리 `#A7F3D0`), `24.dp` 라운드.
* **상태별 색상 팔레트 (다크 / 라이트)**:
  - `OPTIMAL` (`85..100`): `#00E676` / `#059669`
  - `CAUTION` (`65..84`): `#FFC107` / `#D97706`
  - `WARNING` (`45..64`): `#FF9800` / `#EA580C`
  - `DANGER` (`0..44`): `#FF5252` / `#DC2626`
  - `UNMEASURED` (`<0`): `#A0A0A0` / `#64748B`
* **주요 UI 요소**:
  1. 맥동(`1.0f..1.12f`, `700ms`) 앱 로고 + 제목 + `ic_ms_info`(현재 비클릭) + 실시간 자세 배지(`poseDetector.currentPose`).
  2. 대형 숫자(`32.sp`, 미측정 시 `"--%"`) + 상태 도트 필 + **`14.dp` 수평 `LinearProgressIndicator`** (원형 링 아님).
  3. 상태별 설명 콜아웃 박스(`fatigueStatus.descKey`).
  4. **3종 액션 타일**: 휴식 시작(`sessionModel.prepare()`), 원근 조절(`onNavigateToGym()`), 시선 추적(`onNavigateToPursuit()`).
  5. **건강 웰니스 참고 지표 서브섹션**: `[새로고침]`(`refreshBattery(refreshHealthData = true)`), `[관리]`(`HealthConnectManager.openHealthConnectSettings`), 단일 라인 수면/걸음 요약.
  6. **공유 버튼**: 시스템 공유 시트(`ACTION_SEND`)로 점수/상태 + Play Store URL 전송.

#### B. 24시간 타임라인 & AI 심층 리포트 팝업 (`RestHistoryCard.kt`)
* **카드 본문**:
  - 48개 `Box`로 구성된 `16.dp` 수평 세그먼트 바 (30분 단위 `computeTodaySlotBreakdown()`, 미래 슬롯은 `#222732`/`#E2E8F0`).
  - 4색 범례(위험/경고/주의/최적 각각 `slots * 30`분 표시) + 인사이트 콜아웃 + 3종 요약 필(오늘 휴식, 이번 달 활동 일수, 이번 달 훈련 횟수).
  - `[AI 24시간 심층 리포트 보기]` 버튼: `subscriptionState.isUnlocked`일 때만 인라인 `AlertDialog` 오픈, 미해제 시 토스트 + `onOpenPaywall()`.
* **AI 24시간 심층 리포트 팝업 (`showFatigueReportDialog`, `RestHistoryCard.kt:275-471`)**:
  - 헤더(`Verified` 아이콘 + `pro_report_dialog_title` + `"CLINICAL GRADE"` 필), 메타데이터(Report ID + Gemini Nano Beta 표기), 4색 비율 분포 막대, KPI 2타일(눈 배터리 점수 / 누적 훈련 횟수), `GeminiNanoCoachManager.generate24hFatigueReport()` 응답 영역.
  - 하단 버튼: `[이메일로 전송]`(`ACTION_SENDTO`, `mailto:`), `[닫기]`.

#### C. 최근 7일 회복 리듬 카드 (`HomeTab.kt:256-329`, 인라인 `rhythmCard`)
* 최근 7일(`today - 6..0`)간 일별 `RestHistory.counts(records, date, date)` (`rests + exercises`) 막대 차트(`92.dp` 높이, `maxDaily.coerceAtLeast(3)` 정규화) 및 연속 달성 스트릭(`streakDays`) 배지 표시.
* *(참고: 과거 `BatteryTrendCard.kt`는 미사용 데드 코드이며, `GoalAchievementCard`는 훈련 탭 `GymTab.kt`에 배치되어 있음.)*

#### D. 피로 경고 시작 팝업 (`showFatigueStartupDialog`, `HomeTab.kt:130-254`)
* 세션당 1회(`rememberSaveable` `hasShownStartupPopup`), `fatigueStatus`가 `WARNING` 또는 `DANGER`일 때 자동 노출.
* 3종 즉시 실행 버튼: `[30초 휴식 시작]` (`sessionModel.prepare()`), `[원근 조절 훈련]` (`onNavigateToGym(0)`), `[시선 추적 훈련]` (`onNavigateToPursuit()`) + `[취소]`.

#### E. 30초 가이드 휴식 모달 (`HomeTab.kt:424-438` → `GuidedSessionCard.kt`)
* `sessionModel.state.phase != SessionPhase.HOME`일 때 닫기 불가 `Dialog(onDismissRequest = {})`로 노출.
* `RUNNING` / `PAUSED` (`160.dp` 원형 타이머, 30초 카운트다운, 일시정지/계속/그만하기) → `CONFIRM` (완료 저장 확인/건너뛰기) → `COMPLETED` / `ENDED`.

---

## 3. 데이터 설계 & 코어 수식 (Data & Formula Architecture)

### 3.1 눈 건강 배터리 계산 엔진 (`EyeBatteryEngine.kt`)
1. **미측정 방어**: `!screenTimeMeasured`이면 `eyeHealthScore = -1`, `fatigueStatus = UNMEASURED` 반환.
2. **아침 시작 배터리 (`morningBattery`)**:
   - 수면 기록 없음(`sleepMinutes == null`): **`100%`**
   - 수면 시간만 존재: $\text{round}(60 + 40 \times \frac{\text{clamp}(\text{sleepMin}, 0, 480)}{480})$ (범위 `60~100%`, 8시간=100%)
   - 깊은 수면 비율(`deepSleepRatio`) 포함: $\text{round}(60 + 32 \times \frac{\text{sleepMin}}{480} + 8 \times \min(1, \frac{\text{deepRatio}}{0.20}))$ (범위 `60~100%`)
3. **활동 회복 보너스 (`activityBonus`)**:
   - 걸음 보너스: `floor(steps / 2,000)` (+1% / 2,000걸음)
   - 야외 활동 보너스: `outdoorActivityMinutes / 30` *(현행 코드에서 항상 `0`)*
   - 최대 상한 **`+10%`**, 시작 용량 `startCapacity = min(100, initialBattery + activityRecovery)`.
4. **가중 화면 사용량 (`ScreenTimeManager.kt` + `ScreenUseWeighting.kt`)**:
   - `UsageEvents`를 `[startOfDay - 24h, now]` 구간 조회 후 당일 `[startOfDay, now]`로 클리핑 (자사 패키지 제외).
   - **앱 카테고리 배율**: `CATEGORY_GAME` / `CATEGORY_VIDEO` = **`1.25x`**, `CATEGORY_SOCIAL` = **`1.10x`**, 기타 = **`1.00x`**.
   - **야간 배율 (`22:00 ~ 04:59`)**: **`1.25x`** (앱 배율과 곱연산 → 예: 야간 게임/영상 `1.5625x`).
   - **기본 화면 감쇄**: 가중 사용 시간 **15분당 -1.0%** (`weightedScreenTimeMinutes * (1f / 15f)`).
5. **자세별 가감 델타 (`PoseMinutes`, 가산 방식)**:
   - `faceDown` (엎어둠): **`+0.25%/분`**
   - `flatOnDesk` (책상 위 평평): **`+0.15%/분`** *(단, `isVideoOrGameForeground == true`이면 `0`으로 무효화)*
   - `handheld` (일반 파지): **`-0.25%/분`** *(⚠️ 현행 `GuidedSessionViewModel`에서 누적 기록하지 않아 항상 `0`)*
   - `lyingDown` (`DEVICE_TILTED`, 누워 시청): **`-0.50%/분`**
6. **시간순 회복 이벤트 시뮬레이션 (Hidden Debt/Surplus 차단)**:
   - 완료 기록을 `minuteOfDay` 오름차순 정렬 후 구간별로 감쇄 적용(`coerceAtLeast(0f)`) → 회복 가산(`coerceAtMost(100f)`).
   - **회복량**: 30초 휴식(`screen_rest`) **`+12%`**, 안구 훈련(`eye_gym` / `smooth_pursuit`) **`+20%`**.
7. **4단계 피로 상태 임계치 (`EyeFatigueStatus.fromScore`)**:
   - **`85 ~ 100%`**: `OPTIMAL` (최적)
   - **`65 ~ 84%`**: `CAUTION` (주의)
   - **`45 ~ 64%`**: `WARNING` (경고)
   - **`0 ~ 44%`**: `DANGER` (위험)
   - **`< 0`**: `UNMEASURED` (미측정)

### 3.2 기기 자세 센서 분류 (`SmartDevicePoseDetector.kt` + `PoseClassifier.kt`)
* 등록 센서 (`SENSOR_DELAY_UI`, `onResume` 등록 / `onPause` 해제): `ACCELEROMETER`, `GYROSCOPE`, `PROXIMITY`, `LIGHT` (`LIGHT`는 현재 미사용).
* 유효성/신선도 검증: `NaN`/무한대/범위초과/비단조 타임스탬프 즉시 리셋, 센서별 신선도 창 `3,000ms`, 전체 신선도 `5,000ms` (500ms 주기 감시).
* 분류 규칙 (`stationary` = 자이로 각속도 $\omega \le 0.08\text{ rad/s}$ 2.5초 이상 유지):
  - `DEVICE_FACE_DOWN`: $z < -7$ AND 근접 센서 가려짐(`< maxRange && < 2f`)
  - `DEVICE_TILTED` (누워 시청): $z < -7$ AND 근접 센서 미가려짐
  - `DEVICE_FLAT`: $z > 8$ AND $|x| < 2.5$ AND $|y| < 2.5$ AND `stationary`
  - `HAND_HELD_ACTIVE`: 그 외 기본값

### 3.3 Health Connect 연동 (`HealthConnectManager.kt` + `HealthConnectRationaleActivity.kt`)
* 요청 권한: `READ_SLEEP`, `READ_STEPS` (부분 허용 시에도 동작).
* 수면 조회: 최근 48시간 `SleepSessionRecord` 중 `STAGE_TYPE_AWAKE` 제외, 다중 소스(워치+폰) 중복 구간 병합(`mergeIntervalsMillis`), 깊은 수면 비율(`STAGE_TYPE_DEEP`) 산출.
* 걸음 조회: 당일 `StepsRecord.COUNT_TOTAL` 집계.
* `HealthConnectRationaleActivity`: 시스템 `ACTION_SHOW_PERMISSIONS_RATIONALE` 및 `VIEW_PERMISSION_USAGE` 진입 시 데이터 사용 고지 팝업 노출.

### 3.4 로컬 영속 저장소 키
* `SharedPreferences("eye_battery_measurement_v1")`: `health_connect_enabled`, `manual_sleep_minutes`, `last_fatigue_status`, `last_observed_day`, `snapshot_<date>_{measured,score,screen_minutes,confirmed}`, `pose_<date>_{facedown,flat,lying}`.
* `AtomicFile`: `guided_sessions_v1.txt` (완료 이력 TSV), `appearance_v1.txt` (컬러톤), `marker_preferences_v1.txt` (마커 설정).

---

## 4. 기능 설계 (Periodic Loops & Side-Effects)

1. **60초 주기 백그라운드 갱신 (`WellnessHome.kt`)**: 홈 탭 체류 중 60초마다 `recordPoseMinuteIfFresh()` → `refreshDate()` → `refreshBattery()` 실행.
2. **스냅샷 & 위젯 동기화**: 배터리 갱신/운동 완료 시 `EyeBatteryRepository.saveSnapshotAtomic()` 호출 및 `BitmapWidgetProvider.updateWidget1()` 트리거.
3. **눈 만보기 포인트 (`EyePedometerCalculator`)**: `smooth_pursuit`(250보/120pt), `eye_gym`(200보/100pt), `screen_rest`(100보/50pt), 야간(`22:00~05:59`) `1.5x` 가중.

---

## 5. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `WellnessHome.kt:395, 512-550` | `showHealthDisclosureDialog`가 어디서도 `true`로 설정되지 않아 홈 카드 내 Health Connect 권한 요청 런처 및 거부 팝업이 도달 불가(Dead). |
| **HIGH** | `UsageAccessDisclosureDialog.kt` / `WellnessHome.kt` | Usage Access 미허용 시 홈에 권한 안내 CTA 배너가 없고, Play 정책용 사전 고지 다이얼로그(`UsageAccessDisclosureDialog`)가 어디서도 호출되지 않음. |
| **HIGH** | `RestHistoryCard.kt` & `WellnessHome.kt` | AI 리포트 팝업(`CLINICAL GRADE`, `분석 엔진`, `이메일 전송` 등 10+건) 및 공유 버튼/Health Connect 폴백 문구가 한국어로 하드코딩되어 다국어(6개국어) 깨짐. |
| **MEDIUM** | `GuidedSessionViewModel.kt:429` | `computeTodaySlotBreakdown()`이 당일 누적 `currentPoseMinutes`를 스케일링 없이 모든 과거 30분 슬롯에 그대로 대입하여 오전 슬롯 점수가 야간 자세에 의해 왜곡됨. |
| **MEDIUM** | `HomeTab.kt:116` | `remember { LocalDate.parse(sessionModel.today) }`에 `sessionModel.today` 키가 누락되어 자정을 넘겨 앱 유지 시 7일 차트·스트릭이 어제 날짜에 고정됨. |
| **MEDIUM** | `RestHistoryCard.kt:319, 367` | Report ID(`System.currentTimeMillis() % 100000`)가 `remember` 없이 리컴포지션마다 변경됨; 분포 시간(`mins / 60`) 정수 나눗셈 절삭으로 30분이 `0h`로 표시됨. |
| **LOW** | `WellnessHome.kt:190, 329` | `ic_ms_info` 아이콘이 클릭 불가; 휴식 타일 레이블이 `"home_rest_tile"` 대신 `"rest_completed"` 키를 잘못 참조. |
| **LOW** | `GuidedSessionViewModel.kt:250` / `BatteryTrendCard.kt` | `PoseMinutes.handheld`는 계산식에 있으나 미기록(항상 0); `BatteryTrendCard.kt`는 데드 코드(주간/월간 데이터 스텁 상태). |
