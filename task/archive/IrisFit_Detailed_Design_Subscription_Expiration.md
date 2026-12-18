# [상세 설계서] 구독 만료 수명주기, 실시간 락 & D-Day 알림 시스템

- **문서 ID**: `DES-SUB-EXPIRATION-01`
- **관련 탭/카드**: [TAB-04] 설정 ➔ [CARD-04.4] 구독 수명주기 & 알림 스케줄러 / [TAB-03] Pro 라운지
- **작성자**: 총괄 PM
- **상태**: 최종 승인 완료 (CPO 체크포인트 반영)

---

## 1. 개요 (Overview)
본 설계서는 IrisFit 유료 플랜(월간/연간)의 **만료 사전 알림(D-Day Notification), 결제 유예 기간(Grace Period), 실시간 락(Lock) 처리 및 오프라인 어뷰징 방지**에 관한 정밀 시스템 규격을 정의합니다. 호스트(결제자)와 동반자(멤버 3명) 모두에게 일관되고 무결한 UX와 보안을 제공합니다.

---

## 2. 기본 비즈니스 규칙 & 정밀 산식 (Core Rules & Math Formula)

### 2.1 연간/월간 D-Day 산식 고정 (CPO 체크포인트 1 반영)
개발자 간 모호함 및 해석 차이를 차단하기 위해 **정확한 밀리초 기반 D-Day 산식을 고정**합니다.
- **기준일 산식**: `remainingDays = Math.floor((expiresAtTimestamp - currentTimestamp) / (24 * 60 * 60 * 1000))`
- **월간 구독 (Monthly Plan)**:
  - `1 <= remainingDays <= 10`: 매일 오전 **10:00** 푸시 알림 발송 (호스트 + 동반자 전체).
- **연간 구독 (Annual Plan)**:
  - **정확한 60일(D-60) 기준 고정**: `11 <= remainingDays <= 60` 달력 2달이 아닌 **정확한 60일(D-60)**을 기준으로 판단합니다.
  - `11 <= remainingDays <= 60`: **주 1회(매주 월요일 오전 10:00)** 푸시 알림 발송.
  - `1 <= remainingDays <= 10`: **매일 오전 10:00** 푸시 알림 발송 (호스트 + 동반자 전체).

### 2.2 알림 동적 계산 배치 엔진
- 사전 예약 취소/갱신 이벤트 추적 방식 대신, **매일 오전 10시 Cloud Functions 배치 작업**이 실행됩니다.
- 호스트가 결제를 갱신하면 `expiresAtTimestamp`가 연장되므로, 배치 작업 시 `remainingDays > 10` (또는 `remainingDays > 60`)이 되어 **추가 로직 없이 알림이 즉시 자동 중단**됩니다.

### 2.3 개발자 전달용 정밀 경계값 명세 (D-0 로컬 날짜 검증 보완)
- **만료 시각 (`expiresAtTimestamp`)**: 구글 플레이 결제 완료의 **정확한 시분초 밀리초 타임스탬프(Exact Payment Timestamp, 예: `2026-11-30 14:32:11.450`)**를 원본 고정 수치로 사용함.
- **D-0 (당일 만료) 누락 방지 로직 (CPO 정밀 보완)**:
  - 오전 10시 배치 실행 시점이 결제 시각(예: 09:00 AM)보다 뒤에 위치할 경우 `Math.floor` 결과가 `-1`이 되어 D-0 알림이 누락되는 예외를 차단합니다.
  - **D-0 판정 공식**: `isSameDay(expiresAtLocalDate, currentLocalDate)` (로컬 YYYY-MM-DD 날짜 일치 여부 검증)
- **오전 10:00 KST/로컬 배치 실행 시 경계값(Boundary) 처리 조건**:
  - `remainingDays = Math.floor((expiresAtTimestamp - currentTimestamp) / 86_400_000)`
  - `11 <= remainingDays <= 60` AND `DayOfWeek == MONDAY` ➔ **연간 플랜 주 1회 알림 발송**
  - `1 <= remainingDays <= 10` ➔ **연간/월간 플랜 매일 오전 10:00 알림 발송**
  - `remainingDays == 0` OR (`isSameDay(expiresAtLocalDate, currentLocalDate)` AND `now < expiresAtTimestamp`) ➔ **D-0 "오늘 만료 예정" 알림 발송**
  - `now >= expiresAtTimestamp` (만료 시각 초과) ➔ **구독 즉시 만료 (`EXPIRED` / FREE) & 실시간 락(Lock) 트레이스**

---

## 3. 정책 및 엣지케이스 처리 (Policy & Edge Cases)

### 3.1 구글 플레이 콘솔 유예 기간 연동 & QA 시나리오 (CPO 체크포인트 2 반영)
- **Google Play Console 설정 값**: **14일 유예 기간 (`IN_GRACE_PERIOD`)**으로 고정합니다.
- 카드 결제 실패 시 즉시 FREE로 전환하지 않고, Google Play RTDN(Real-Time Developer Notifications)의 `SUBSCRIPTION_IN_GRACE_PERIOD` 수신 시 **14일간 Pro 기능을 정상 유지**합니다.
- **차별화 알림**: 동반자에게는 만료 알림을 보내지 않고, **호스트에게만 `"결제 수단 업데이트 필요"` 긴급 푸시**를 발송합니다.
- **QA 필수 검증 시나리오**: Google Play Billing License Testing 샌드박스 환경에서 `IN_GRACE_PERIOD` 진입 ➔ `RENEWED` (성공 복구) / `CANCELED` (만료 회귀) 2가지 E2E 시나리오를 QA 수용 테스트에 필수 포함합니다.

### 3.2 앱 구동 중 실시간 만료 처리 (In-Session Lock UX)
- 유저가 앱을 켜놓은 상태에서 자정 또는 만료 시각이 도달한 경우:
  - **일반 화면**: 즉시 Pro 기능 락(Lock) 및 안내 다이얼로그 노출.
  - **훈련 진행 중 (20초 안구 운동 등)**: **현재 진행 중인 20초 세션은 정상 완료되도록 보장** 후, 세션 종료 직후 `"Pro 구독 기간이 만료되었습니다"` 다이얼로그와 함께 홈 화면으로 이동.

### 3.3 오프라인 시간 조작 방어 (Anti-Time Fraud)
- **Max Known Timestamp**: 기기가 마지막으로 확인한 서버/네트워크 타임스탬프를 로컬 DB에 보존합니다. 기기 시계가 과거로 조작되어 있으면 앱 실행을 차단합니다.
- **오프라인 72시간 캡 (Offline 72h Grace)**: 오프라인 상태 지속 시간이 **72시간을 초과**하면, 인터넷 연결을 통한 구독 검증 전까지 Pro 기능을 일시 잠금 처리합니다.

### 3.4 동반자 강퇴/탈퇴 및 만료 후 UI
- 호스트가 동반자를 그룹에서 해제하면 해당 동반자는 즉시 FREE로 전환되고 D-Day 알림 대상에서 제외됩니다.
- 만료 후 동반자가 앱 진입 시: `"호스트(OOO)님의 Pro 구독이 만료되었습니다"` 안내 배너 노출.

---

## 4. 추적성 검증 매트릭스 (4-Step Traceability)
- **설계서 ID**: `DES-SUB-EXPIRATION-01`
- **마스터 대장 등록**: `IrisFit_Master_Requirements_Index.md` #26 항목 등록
- **상태**: 개발 착수 최종 확정
