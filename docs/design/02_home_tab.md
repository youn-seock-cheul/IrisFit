# [상세 설계서 02] 홈 탭 대시보드 & 눈 건강 배터리 엔진 (Home Tab & Eye Battery)

- **문서 ID**: `SPEC-02-HOME`
- **관련 파일**: `HomeTab.kt`, `WellnessHome.kt`, `RestHistoryCard.kt`, `GuidedSessionCard.kt`, `EyeBatteryEngine.kt`, `EyeBatteryCalculator.kt`, `EyeBatterySnapshotStore.kt`, `EyeBatteryRepository.kt`, `EyePedometerCalculator.kt`, `HealthBatterySummaryFormatter.kt`, `ScreenTimeManager.kt`, `ScreenUseWeighting.kt`, `SmartDevicePoseDetector.kt`, `PoseClassifier.kt`, `HealthConnectManager.kt`, `HealthConnectRationaleActivity.kt`, `GuidedSessionViewModel.kt`
- **미사용(Dead Code) 참조 파일**: `BatteryTrendCard.kt` (인라인 `rhythmCard`로 대체), `UsageAccessDisclosureDialog.kt` (미호출)
- **상태**: `[~]` 프로덕션 핵심 기능 구현 완료 (Health Connect 홈 팝업 미연결, 한국어 하드코딩, 자정/48슬롯 결함 식별)

---

## 1. 개요 (Overview)

홈 탭(`WellnessHomeTab`)은 화면 사용량(`UsageStatsManager`), 앱 카테고리/야간 배율, 4축 기기 자세 센서(`SmartDevicePoseDetector`), 선택형 Health Connect 수면·걸음 데이터를 종합하여 **실시간 눈 건강 배터리(0~100%)**를 계산하고, **24시간 48슬롯 타임라인**, **Gemini Nano 24시간 AI 심층 리포트 팝업**, **최근 7일 회복 리듬**, **피로 경고 시작 팝업 / 30초 가이드 휴식 모달**을 제공하는 메인 대시보드입니다.

---

## 2. 화면 설계 (Screen, Cards & Popups)

* **레이아웃 정책**: [01_core_and_design_system.md](01_core_and_design_system.md)에 따라 전 폼팩터 **1열 `520.dp` 가운데 정렬** + 하단 스크롤 단서(`IrisScrollMoreOverlay`)를 적용합니다.

```
┌────────────────────────────────────────────────────────┐
│  눈 건강 홈   [Health Connect 연동됨]  [배지] [아바타]   │  <-- PlanStatusBadge + IrisProfileAvatarButton
│  오늘 화면 사용: 2시간 15분                             │  <-- ScreenTimeManager.formatScreenTime()
├────────────────────────────────────────────────────────┤
│ [1] EyePedometerCard (WellnessHome.kt)                 │
│  ├─ 맥동 로고 + 제목 + ⓘ(비클릭) + 실시간 자세 배지      │
│  ├─ 대형 점수("--%" / "84%") + 상태 도트 + 14dp 수평 바 │  <-- LinearProgressIndicator (원형 아님)
│  ├─ 상태별 설명 콜아웃 (fatigueStatus.descKey)          │
│  ├─ 3액션 타일: [30초 휴식] [원근 조절] [시선 추적]      │  <-- min 12sp, 확대 글꼴 비축소, shortText
│  ├─ 인라인 Health Connect 섹션: [새로고침] [관리] + 요약│
│  └─ [ 나의 눈 건강 배터리 공유하기 ] TextButton         │
├────────────────────────────────────────────────────────┤
│ [2] RestHistoryCard (RestHistoryCard.kt)               │
│  ├─ 48슬롯(30분 단위) 수평 세그먼트 바 + 4색 범례       │
│  ├─ 인사이트 콜아웃 + 3요약 필(오늘 휴식/월 활동일/훈련)│
│  └─ [ ✨ AI 24시간 심층 리포트 보기 ] (Pro 게이트)     │  ──▶ 인라인 AlertDialog + 이메일 전송
├────────────────────────────────────────────────────────┤
│ [3] 최근 7일 회복 리듬 카드 (HomeTab.kt 인라인)         │
│  └─ 일별 (휴식+훈련) 막대 차트 + 연속 스트릭 필 (🔥 Nd) │
└────────────────────────────────────────────────────────┘
```

* **호스팅 팝업 3종**:
  1. **AI 24시간 심층 리포트 팝업 (`RestHistoryCard.kt:275-471`)**: Pro 해금 시 오픈. Report ID, 4색 컨디션 분포 바, 2종 KPI, Gemini Nano 응답 영역, `[이메일로 전송]`(`mailto:`).
  2. **피로 경고 시작 팝업 (`HomeTab.kt:130-254`)**: 세션당 1회 `WARNING`/`DANGER` 시 자동 노출. 3버튼(`[30초 휴식]`, `[원근 조절]`, `[시선 추적]`) + `[취소]`.
  3. **30초 가이드 휴식 모달 (`HomeTab.kt:424-438` → `GuidedSessionCard.kt`)**: `phase != HOME` 시 닫기 불가 `Dialog` (`160.dp` 원형 타이머 → 완료 저장 확인).

---

## 3. 데이터 설계 & 코어 수식 (`EyeBatteryEngine.kt` & Sensors)

1. **미측정 방어**: `!screenTimeMeasured` → `eyeHealthScore = -1`, `fatigueStatus = UNMEASURED`.
2. **아침 배터리 (`morningBattery`)**: 수면 없음 `100%`; 수면만 존재 시 $\text{round}(60 + 40 \times \frac{\text{clamp}(\text{sleepMin},0,480)}{480})$; 깊은 수면(`deepSleepRatio`) 포함 시 $\text{round}(60 + 32 \times \frac{\text{sleepMin}}{480} + 8 \times \min(1, \frac{\text{deepRatio}}{0.20}))$ (범위 `60~100%`).
3. **활동 보너스 (`activityBonus`)**: `floor(steps / 2,000) + (outdoorMinutes / 30)` (최대 `+10%`, `outdoorMinutes`는 현행 항상 `0`). 시작 용량 `min(100, initialBattery + activityRecovery)`.
4. **가중 화면 사용량 (`ScreenTimeManager` + `ScreenUseWeighting`)**: `[startOfDay - 24h, now]` `UsageEvents` 조회 후 당일 클리핑(자사 제외).
   - 앱 카테고리 배율: 게임/비디오 **`1.25x`**, 소셜 **`1.10x`**, 기타 **`1.00x`**.
   - 야간 배율(`22:00~04:59`): **`1.25x`** (곱연산 → 야간 영상/게임 `1.5625x`).
   - 기본 화면 감쇄: 가중 **15분당 -1.0%**.
5. **자세별 가감 델타 (`PoseMinutes`, 가산)**: `faceDown` **`+0.25%/분`**, `flatOnDesk` **`+0.15%/분`**(영상/게임 포그라운드 시 `0`), `handheld` **`-0.25%/분`**(⚠️ 미기록), `lyingDown`(`DEVICE_TILTED`) **`-0.50%/분`**.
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
| **HIGH** | `WellnessHome.kt:395, 512-550` | `showHealthDisclosureDialog`가 `true`로 설정되는 곳이 없어 홈 Health Connect 권한 런처/거부 팝업이 Dead Code. |
| **HIGH** | `UsageAccessDisclosureDialog.kt` / `WellnessHome.kt` | Usage Access 미허용 시 홈에 안내 CTA가 없고 사전 고지 다이얼로그가 미호출됨. |
| **HIGH** | `RestHistoryCard.kt` & `WellnessHome.kt` | AI 리포트 팝업(`CLINICAL GRADE`, `이메일 전송` 등)과 공유/폴백 문구가 한국어 하드코딩. |
| **MEDIUM** | `GuidedSessionViewModel.kt:429` | `computeTodaySlotBreakdown()`이 당일 누적 `currentPoseMinutes`를 비례 스케일링 없이 모든 과거 30분 슬롯에 대입. |
| **MEDIUM** | `HomeTab.kt:116` | `remember { LocalDate.parse(sessionModel.today) }`에 키가 없어 자정 경과 시 7일 차트/스트릭 고착. |
| **MEDIUM** | `RestHistoryCard.kt:319, 367` | Report ID 리컴포지션마다 변경; `mins / 60` 정수 절삭으로 30분이 `0h` 표시. |
| **LOW** | `WellnessHome.kt:190, 329` | `ic_ms_info` 비클릭; 휴식 타일 키 오용(`rest_completed` → `home_rest_tile`). `handheld` 자세 미기록; `BatteryTrendCard.kt` 데드 코드. |
