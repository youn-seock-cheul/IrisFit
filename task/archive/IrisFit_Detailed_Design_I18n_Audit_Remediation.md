# [상세 설계서] 앱 전체 다국어 하드코딩 전수 제거 및 6개 국어 키 완전 매핑 (DES-I18N-AUDIT-01)

- **문서 ID**: `DES-I18N-AUDIT-01`
- **발신**: 앱개발 총괄 (AI Agent)
- **수신**: 기획총괄책임자 (CPO / 수석 PM) 및 산하 4개 파트 (상세설계, 개발, 보안, QA)
- **대상 모듈**: `AppLocalization.kt`, `GoalSystemDialog.kt`, `GlobalCheerCard.kt`, `ProLoungeTab.kt`, `SettingsTab.kt`, `HomeTab.kt`, `EyeBatteryTimelineCard.kt`

---

## 1. 🔍 [감사 리포트] 6개 스크린샷 내 언어 누락 및 하드코딩 한국어 원인 분석

기획총괄책임자(CPO)님이 제출해주신 6개 스크린샷을 분석한 결과, 아래 **3가지 원인**으로 인해 중국어 설정 환경에서 한국어/일어/스페인어가 오노출되고 있었습니다.

```text
================================================================================
[🐛 언어 오노출 3대 핵심 원인]
================================================================================
1. [컴포저블 내 하드코딩 한국어 텍스트 잔재]
   - 목표 다이얼로그, Pro 라운지, 설정 탭, 응원 카드의 일부 UI 문구가 sessionModel.tr(...)을 거치지 않고 "오늘의 눈 건강 10대 난이도 목표", "진행 중", "닫기", "현재 나의 구독 상태" 등으로 직접 하드코딩되어 있었음.

2. [AppLocalization.kt 내 키 오매핑 및 미정의 키 노출]
   - cheer_card_title / cheer_card_sub 키에 중국어 대신 일어("本日の雪の結晶応援")/스페인어("Cálidos...")가 잘못 할당되어 있었음.
   - battery_card_sub_no_health 키가 AppLocalization.kt에 정의되지 않아 RAW 키 이름이 그대로 노출됨.

3. [타임라인 및 날짜/시간 포맷의 한국어 결합]
   - "00:00 ~ 현재 21:09 (경과 21시간 9분) 30분 단위 배터리 상태 추이" 및 "위험", "경고", "주의" 등의 문자열이 한국어 조합으로 결합되어 노출됨.
================================================================================
```

---

## 2. 📐 [설계 수정안] 화면별 하드코딩 한국어 ➔ 6개 국어 동적 키 전환 명세

### 2.1 스크린샷 1 & 6: 목표 다이얼로그 (`GoalSystemDialog.kt` / `HomeTab.kt`)
- `goal_modal_title`: `"오늘의 눈 건강 10대 난이도 목표"` ➔ KO: `"오늘의 눈 건강 10대 난이도 목표"`, EN: `"10 Daily Eye Health Goals"`, JA: `"本日の目の健康10大難易度目標"`, ES: `"10 Objetivos de Salud Ocular del Día"`, ZH: `"今日眼健康10大难度目标"`, FR: `"10 objectifs de santé oculaire du jour"`
- `goal_status_in_progress`: `"진행 중"` ➔ KO: `"진행 중"`, EN: `"In Progress"`, JA: `"進行中"`, ES: `"En progreso"`, ZH: `"进行中"`, FR: `"En cours"`
- `btn_close`: `"닫기"` ➔ `sessionModel.tr("btn_close")`
- `goal_view_all`: `"10개 목표 전체 보기 ➔"` ➔ `sessionModel.tr("goal_view_all")`

### 2.2 스크린샷 2: 응원 카드 (`GlobalCheerCard.kt`)
- `cheer_card_title` (ZH 오매핑 수정): `"오늘의 눈송이 응원"` ➔ ZH: `"今日雪花鼓励"`, FR: `"Encouragement de flocons du jour"`
- `cheer_card_sub` (ZH 오매핑 수정): `"지인 및 친구들과 주고받는 따뜻한 눈송이 응원"` ➔ ZH: `"与亲朋好友分享的温暖雪花鼓励"`, FR: `"Soutien chaleureux par flocons partagé avec vos proches"`
- `cheer_slot_1`: `"슬롯1"` ➔ `sessionModel.tr("cheer_slot_fmt").format(1)`
- `cheer_slot_2`: `"슬롯2"` ➔ `sessionModel.tr("cheer_slot_fmt").format(2)`
- `cheer_send_btn_label`: `"따뜻한 눈송이 날리기"` ➔ `sessionModel.tr("cheer_btn_send_snowflake")`

### 2.3 스크린샷 3 & 4: Pro 라운지 & 설정 탭 (`ProLoungeTab.kt` / `SettingsTab.kt`)
- `pro_status_header`: `"현재 나의 구독 상태"` ➔ KO: `"현재 나의 구독 상태"`, EN: `"My Current Subscription"`, JA: `"現在のサブスクリプション状態"`, ES: `"Mi estado de suscripción"`, ZH: `"当前我的订阅状态"`, FR: `"Mon statut d'abonnement"`
- `pro_features_title`: `"Pro 회원 전용 4대 핵심 혜택"` ➔ KO: `"Pro 회원 전용 4대 핵심 혜택"`, EN: `"4 Core Pro Member Benefits"`, JA: `"Pro会員専用4大核心特典"`, ES: `"4 Beneficios clave de Pro"`, ZH: `"Pro会员专属4大核心权益"`, FR: `"4 Avantages exclusifs Pro"`
- `pro_share_system_title`: `"1:4 동반자 공유 패스 시스템"` ➔ KO: `"1:4 동반자 공유 패스 시스템"`, EN: `"1:4 Companion Share Pass"`, JA: `"1:4 同伴共有パスシステム"`, ES: `"Sistema de pase compartido 1:4"`, ZH: `"1:4 同伴共享通行证系统"`, FR: `"Système de pass partagé 1:4"`

### 2.4 스크린샷 5: 홈 탭 & 배터리 타임라인 (`HomeTab.kt` / `EyeBatteryTimelineCard.kt`)
- `battery_card_sub_no_health`: (미정의 키 추가) ➔ KO: `"화면 사용시간과 기기 자세로 눈 피로도를 연산합니다."`, EN: `"Calculates eye fatigue based on screen time and device posture."`, JA: `"画面使用時間と posture で目の疲労度を計算します。"`, ES: `"Calcula la fatiga ocular según el tiempo de pantalla y la postura."`, ZH: `"基于屏幕使用时间和设备姿势计算用眼疲劳度。"`, FR: `"Calcule la fatigue oculaire selon le temps d'écran et la posture."`
- `history_card_sub` (포맷 스트링 하드코딩 제거): `"00:00 ~ %s (%s) 30분 단위 배터리 상태 추이"` 다국어 적용.

---

## 🔍 3. QA 검증 및 전수 테스트 수트 계획

1. **`AppLocalizationTest.kt` 전수 검증**: 6개 국어(KO, EN, JA, ES, ZH, FR) 436개 전체 키에 대해 하드코딩 한국어 포함 여부 자동 검색 테스트 연동.
2. **실기기 6개 국어 화면 스크린샷 검증**: Galaxy S23 단말기 언어를 중국어/프랑스어/일본어/스페인어로 전환하여 모든 다이얼로그, 카드, 탭 내 한국어 잔재 0% 확인.
