# [상세 설계서 02] 홈 탭 대시보드 & 눈 건강 배터리 엔진 (Home Tab & Eye Battery)

- **문서 ID**: `SPEC-02-HOME`
- **관련 파일**: `HomeTab.kt`, `WellnessHome.kt`, `RestHistoryCard.kt`, `GuidedSessionCard.kt`, `EyeBatteryEngine.kt`, `EyeBatteryCalculator.kt`, `EyeBatteryDrainRate.kt` (`EyeBatteryDrainRate`, `EyeBatteryDrainPause`), `EyeBatterySnapshotStore.kt`, `EyeBatteryRepository.kt`, `EyePedometerCalculator.kt`, `HealthBatterySummaryFormatter.kt`, `ScreenTimeManager.kt`, `ScreenUseWeighting.kt`, `SmartDevicePoseDetector.kt`, `PoseClassifier.kt`, `HealthConnectManager.kt`, `HealthConnectRationaleActivity.kt`, `GuidedSessionViewModel.kt`
- **미사용(Dead Code) 참조 파일**: `BatteryTrendCard.kt` (인라인 `rhythmCard`로 대체)
- **상태**: `[~]` 프로덕션 핵심 기능 & 유료앱 표준 UX 다국어 정화 완료 (`handheld` 자세 분 단위 미기록만 잔존) · 2027-01-01 갱신: 오늘의 사용 시간 ⓘ 계산 기준 안내(#61·#62·#66), 배터리 소모 속도 배지 & 1탭 일시정지(#70)

---

## 1. 개요 (Overview)

홈 탭(`WellnessHomeTab`)은 화면 사용량(`UsageStatsManager`), 앱 카테고리/야간 배율, 4축 기기 자세 센서(`SmartDevicePoseDetector`), 선택형 Health Connect 수면·걸음 데이터를 종합하여 **실시간 눈 건강 배터리(0~100%)**를 계산하고, **24시간 48슬롯 타임라인**, **24시간 AI 심층 리포트 팝업**, **최근 7일 회복 리듬**, **피로 경고 시작 팝업(스티키 CTA 푸터) / 30초 가이드 휴식 모달**을 제공하는 메인 대시보드입니다.

---

## 2. 화면 설계 (Screen, Cards & Popups)

* **레이아웃 정책**: [01_core_and_design_system.md](01_core_and_design_system.md)에 따라 전 폼팩터 **1열 `520.dp` 가운데 정렬** + 하단 스크롤 단서(`IrisScrollMoreOverlay`)를 적용합니다.

```
┌────────────────────────────────────────────────────────┐
│  눈 건강 홈   [Health Connect 연동됨]  [배지] [아바타]   │  <-- PlanStatusBadge + IrisProfileAvatarButton
│  오늘 화면 사용: 2시간 15분                             │  <-- ScreenTimeManager.formatScreenTime()
├────────────────────────────────────────────────────────┤
│ [1] EyePedometerCard (WellnessHome.kt — Aurora Dark/Light) │
│  ├─ 실크 오로라 웨이브 배경 (Dark `#0A1413` / Light `#F3FBF7`) │
│  ├─ 헤더: 맥동 로고 + 제목 + ⓘ(클릭형 툴팁) + 배터리 소모 속도 배지(1탭 일시정지) │
│  ├─ 중앙 원형 오로라 링 게이지(`196.dp`) + 브랜드 눈 심볼 + 대형 점수("--%" / "82%") │
│  ├─ 링 하단 오버랩 상태 필 (`쾌적`/`초기 피로`/`피로 누적`/`휴식 시급`/`미측정`) │
│  ├─ 2행 프로스트 글래스 요약 카드: [오늘의 사용 시간 + ⓘ 계산 기준 다이얼로그] + [권장 휴식 상태 & descKey] │
│  ├─ 3액션 타일: [눈 자가점검] [원근 조절] [시선 추적]   │  <-- min 12sp, 확대 글꼴 비축소, shortText
│  ├─ Usage Access 미허용 배너 (`!hasUsageStatsPermission`)│  <-- [권한 안내] → UsageAccessDisclosureDialog (삭제 금지)
│  ├─ 인라인 Health Connect 섹션: [새로고침] [관리] + 요약│  <-- 다국어 폴백 (health_empty_summary / health_sleep_only_fmt)
│  └─ [ sns_share ] TextButton                           │
├────────────────────────────────────────────────────────┤
│ [2] RestHistoryCard (RestHistoryCard.kt)               │
│  ├─ 48슬롯(30분 단위) 수평 세그먼트 바 + 4색 범례       │
│  ├─ 인사이트 콜아웃 + 3요약 필(오늘 휴식/월 활동일/훈련)│
│  └─ [ AI 24시간 심층 리포트 보기 ] (Pro 게이트)         │  ──▶ 인라인 AlertDialog + 이메일 전송
├────────────────────────────────────────────────────────┤
│ [3] 최근 7일 회복 리듬 카드 (HomeTab.kt 인라인)         │
│  └─ 일별 (휴식+훈련) 막대 차트 + 연속 스트릭 필 (🔥 N일) │  <-- RestHistory.currentCareStreak + streak_days_short_fmt
└────────────────────────────────────────────────────────┘
```

* **호스팅 팝업 3종**:
  1. **AI 24시간 심층 리포트 팝업 (`RestHistoryCard.kt`)**: Pro 해금 시 오픈. `report_badge_24h`, 고정 Report ID, `report_distribution_title`, 4색 분포(`duration_hours_minutes`), 2종 KPI(`coerceAtLeast(0)`), AI 요약 영역, `[report_send_email_btn]`(`mailto:`, `report_email_*` 6개국어).
  2. **피로 경고 시작 팝업 (`HomeTab.kt`)**: 세션당 1회 `WARNING`/`DANGER` 시 자동 노출. 스크롤 본문과 분리된 **스티키 CTA 푸터** 3버튼(`[home_exam_tile]`, `[fatigue_btn_gym]`, `[fatigue_btn_pursuit]`, `RoundedCornerShape(14.dp)`) + `[btn_cancel]`.
  3. **30초 가이드 휴식 모달 (`HomeTab.kt` → `GuidedSessionCard.kt`)**: `phase != HOME` 시 닫기 불가 `Dialog` (`160.dp` 원형 타이머 `seconds_short_fmt` · `heightIn(min=46.dp)` 중단 버튼 → 완료 저장 확인).

---

## 3. 데이터 설계 & 코어 수식 (`EyeBatteryEngine.kt` & Sensors)

1. **미측정 방어**: `!screenTimeMeasured` 및 신규 설치/미측정 상태 시 `null` 대신 `EyeBatterySnapshot(-1, 0, false)` 반환 (`eyeHealthScore = -1`, `fatigueStatus = UNMEASURED`).
2. **아침 배터리 (`morningBattery`)**: 수면 없음 `100%`; 수면만 존재 시 $\text{round}(60 + 40 \times \frac{\text{clamp}(\text{sleepMin},0,480)}{480})$; 깊은 수면(`deepSleepRatio`) 포함 시 $\text{round}(60 + 32 \times \frac{\text{sleepMin}}{480} + 8 \times \min(1, \frac{\text{deepRatio}}{0.20}))$ (범위 `60~100%`).
3. **활동 보너스 (`activityBonus`)**: `floor(steps / 2,000) + (outdoorMinutes / 30)` (최대 `+10%`, `outdoorMinutes`는 현행 항상 `0`). 시작 용량 `min(100, initialBattery + activityRecovery)`.
4. **가중 화면 사용량 (`ScreenTimeManager` + `ScreenUseWeighting`)**: `[startOfDay - 24h, now]` `UsageEvents` 조회 후 당일 클리핑(자사 제외).
   - 앱 카테고리 배율: 게임/비디오 **`1.25x`**, 소셜 **`1.10x`**, 기타 **`1.00x`**.
   - 야간 배율(`22:00~04:59`): **`1.25x`** (곱연산 → 야간 영상/게임 `1.5625x`).
   - 기본 화면 감쇄: 가중 **15분당 -1.0%**.
5. **자세별 가감 델타 (`PoseMinutes`, 가산)**: `faceDown` **`+0.25%/분`**, `flatOnDesk` **`+0.15%/분`**(영상/게임 포그라운드 시 `0`), `handheld` **`-0.25%/분`**(⚠️ 미기록), `lyingDown`(`DEVICE_TILTED`) **`-0.50%/분`**. 수동 일시정지(`drainPaused`) 중에는 가중 화면 사용 시간이 시작 시점 스냅샷으로 고정되고 자세 분 누적이 멈춘다(§6).
6. **시간순 회복 시뮬레이션**: 완료 기록을 `minuteOfDay` 순으로 정렬해 구간별 감쇄(`>= 0f`) → 회복 가산(`<= 100f`). 30초 휴식 **`+12%`**, 안구 훈련 **`+20%`**.
7. **4단계 임계치 (`EyeFatigueStatus.fromScore`)**: `OPTIMAL` **`85~100`**, `CAUTION` **`65~84`**, `WARNING` **`45~64`**, `DANGER` **`0~44`**, `UNMEASURED` **`< 0`**. (다크 `#00E676/#FFC107/#FF9800/#FF5252/#A0A0A0`)
8. **자세 센서 (`SmartDevicePoseDetector` + `PoseClassifier`)**: `ACCELEROMETER`, `GYROSCOPE`, `PROXIMITY`, `LIGHT`(미사용). 비유효/비단조 샘플 즉시 리셋, 센서별 `3s` / 전체 `5s` 신선도. `stationary`(자이로 $\le 0.08\text{ rad/s}$ 2.5초 유지) 기반 4자세 분류.
9. **Health Connect (`HealthConnectManager` + `HealthConnectRationaleActivity`)**: `READ_SLEEP`(48h 조회, 깨어남 제외, 다중 소스 인터벌 병합), `READ_STEPS`(당일 합산).
10. **저장소 키**: `eye_battery_measurement_v1` (`health_connect_enabled`, `manual_sleep_minutes`, `last_fatigue_status`, `last_observed_day`, `snapshot_<date>_*`, `pose_<date>_*`), `guided_sessions_v1.txt`, `appearance_v1.txt`.

---

## 4. 기능 설계 (주기 갱신 & 연동)

* **60초 주기 갱신 (`WellnessHome.kt`)**: `recordPoseMinuteIfFresh()` → `refreshDate()` → `refreshBattery()`.
* **스냅샷 & 위젯**: 갱신/완료 시 `EyeBatteryRepository.saveSnapshotAtomic()` + `BitmapWidgetProvider.updateWidget1()`.
* **눈 만보기 (`EyePedometerCalculator`)**: `smooth_pursuit`(250보/120pt), `eye_gym`(200보/100pt), `screen_rest`(100보/50pt), 야간(`22:00~05:59`) `1.5x`.

---

## 5. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `WellnessHome.kt` | `(i)` 클릭형 `battery_info` 툴팁 다이얼로그, `health_empty_summary`/`health_sleep_only_fmt`/`sns_share` 다국어, Health Connect 권한 런처·`UsageAccessDisclosureDialog` 복구 완료. |
| **RESOLVED** | `RestHistoryCard.kt` & `HomeTab.kt` | 24h 리포트 `report_*` 6개국어 정화, Report ID 고정, `todayDate` 자정 갱신, 피로 팝업 스티키 푸터 분리 완료. |
| **RESOLVED** | `GuidedSessionViewModel.kt` | 48슬롯 타임라인 자세 시간 비율 스케일링(`PoseMinutes`) 적용 완료. |
| **RESOLVED** | `WellnessHome.kt` / `GuidedSessionViewModel.kt` | 2027-01-01: 헤더 자세 배지 → 배터리 소모 속도 배지 + 1탭 `운전·거치 중` 일시정지(#70), 오늘의 사용 시간 ⓘ 계산 기준 다이얼로그 및 하단 캡션 제거(#61·#62·#66) 반영 완료. |
| **LOW** | `WellnessHome.kt` / `BatteryTrendCard.kt` | `handheld` 자세 분 단위 미기록 잔존; `BatteryTrendCard.kt` 데드 코드 정리 대상. |

---

## 6. 2027-01-01 갱신 내역 (PR #61·#62·#66·#70)

* **오늘의 사용 시간 ⓘ 계산 기준 안내 (`WellnessHome.kt`)** — PR #61 (`ac62874`), #62 (`fefb1f2`), #66 (`5f7c4bb`)
  - 요약 카드의 `오늘의 사용 시간` 행(`testTag("home_usage_basis_row")`)에 `ic_ms_info` ⓘ 아이콘을 두고, 행 탭 시 `AlertDialog`(`home_usage_basis_title` / `home_usage_basis_body`)로 계산 기준을 안내한다.
  - 기준 문구(6개 언어): 오늘 00:00~현재 화면이 켜진 채 IrisFit을 제외한 다른 앱이 전경에 있던 시간 합산, 이벤트를 읽을 수 없으면 같은 기간 앱별 전경 통계로 대체, 표시값은 실제 화면 사용 시간이며 배터리 감소에는 야간(22:00~05:00)·영상·게임 `1.25배`, 소셜 `1.1배` 가중치 적용, 사용 정보 접근 권한이 없으면 `미측정`.
  - #62에서 `UsageStatsManager`·`Android 사용 정보 접근 권한` 같은 개발 용어를 제거하고 쉬운 문구로 교체. #66에서 행 아래 한 줄 캡션(`home_usage_basis_short`, 10.5sp)과 6개 언어 키를 삭제하고 라벨 + ⓘ 아이콘 1행 세로 중앙 정렬로 정리.
* **배터리 소모 속도 배지 & 1탭 `운전·거치 중` 일시정지 (`EyeBatteryDrainRate.kt`, `GuidedSessionViewModel.kt`, `WellnessHome.kt`)** — PR #70 (`b8d9438`)
  - 헤더 우측의 기기 자세 배지를 `EyeBatteryDrainRate` 라벨 배지(`testTag("home_drain_rate_badge")`)로 교체. 5상태: `PAUSED`(`drain_rate_paused` = 운전·거치 중), `RESTING`(`drain_rate_resting` = 휴식 중), `SAVING`(`drain_rate_saving` = 절약 중), `NORMAL`(`drain_rate_normal` = 보통 소모), `FAST`(`drain_rate_fast` = 빠른 소모).
  - 상태 판정 `EyeBatteryDrainRate.resolve(pose, screenTimeResult, hourOfDay, drainPaused)`: 일시정지 시 항상 `PAUSED`; `DEVICE_FACE_DOWN` → `RESTING`(+0.25%/분 회복); `DEVICE_FLAT` → 영상·게임 전경이면 `FAST`, 아니면 `SAVING`(+0.15%/분 회복); `DEVICE_TILTED` → `FAST`(-0.50%/분); `HAND_HELD_ACTIVE` → 영상·게임 전경 또는 야간(22:00~05:00)이면 `FAST`, 아니면 `NORMAL`(기본 1.0%/15분).
  - 배지 1탭으로 `GuidedSessionViewModel.toggleDrainPause()` 호출: 시작 시점의 가중 사용 분(`start_weighted`)·누적 자세(`start_facedown/flat/lying`)·시각(`start_minute`)을 `eye_battery_measurement_v1`의 `drain_pause_<date>_*` 키에 스냅샷 저장하고, 일시정지 중에는 `EyeBatteryDrainPause.effectiveWeightedMinutes()`로 가중 화면 사용 시간을 시작 시점에 고정하며 `recordPoseMinuteIfFresh()`의 자세 분 기록도 건너뛴다. 해제 시 그 사이 누적분을 `excluded_weighted`/`excluded_screen`에 누적 제외하고 스냅샷·위젯을 갱신한다. 상태는 날짜별 키로 저장되어 자정에 새 날짜 값을 다시 읽는다.
  - 배터리 `(i)` 안내 다이얼로그 본문 끝에 `battery_info_drain_hint`(배지 1탭 일시정지 안내)를 추가하고, 6개국어에 `drain_rate_*` 5키 + `battery_info_drain_hint`를 추가해 6개 언어 각 1,661키 정합을 유지한다. `EyeBatteryDrainRateTest` 4개 테스트로 상태 매핑·일시정지 우선·제외 구간 계산을 검증.
* **진행 중(미머지, 참고)**: 보행(`Sensor.TYPE_STEP_DETECTOR`) 감지 시 먼지 루미 오버레이를 반투명 레드 톤으로 물들이는 경고는 2027-01-01 기준 PR 진행 중이며 `master`에 머지되지 않았다. 상세는 [08_widgets_and_system.md](08_widgets_and_system.md) 참조.
