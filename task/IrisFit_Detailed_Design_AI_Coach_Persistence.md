# [상세 설계서] AI 눈 코치 ‘아이리(Iri)’ 상태 영속성(Persistence) 유지

- **문서 ID**: `DES-AI-COACH-03`
- **관련 트랙**: `DES-AI-COACH-02`의 후속 고도화
- **발신자**: 기획 PM 
- **작성자**: 총괄 PM (`@role-aso.md` 승인 완료)
- **상태**: 개발 지시 하달 (A/B 페어코딩 대기)

---

## 1. 개요 (Overview)
본 설계서는 유저가 앱을 업데이트하거나 재실행하더라도 AI 코치 아이리와의 유대감이 끊기지 않도록 **위치, 개인화 설정, 친밀도 기록을 로컬 스토리지에 영속적으로 보존(Persistence)**하는 정책과, 앱 업데이트 시 출력되는 웰컴 이벤트를 명세합니다.
*(참고: 기획 PM님 지시서의 '루미'는 본 앱 캐릭터 정책에 맞춰 6개 국어 기기반영된 '아이리(Iri)'로 통일하여 설계합니다.)*

---

## 2. 상태 영속성 (Persistence) 데이터 스키마

`SharedPreferences` (앱 전용 비공개 모드) 내에 아래의 항목을 저장 및 실시간 동기화합니다.

### 2.1 위치 및 설정 데이터
- `iri_last_pos_x` (Float) / `iri_last_pos_y` (Float): 유저가 드래그 앤 드롭으로 둔 아이리의 마지막 화면 XY 좌표 (앱 재기동 시 해당 좌표로 즉각 복원).
- `iri_tts_enabled` (Boolean): TTS 음성 출력 ON/OFF 유지 상태 (기본값: `false`).
- `iri_voice_wakeup_opt_in` (Boolean): 음성 호출 기상("아이리야") 허용 여부 (기본값: `false`).

### 2.2 상호작용 및 친밀도 기록
- `iri_first_met_timestamp` (Long): 아이리와 처음 상호작용한 날짜 (D-day 계산용).
- `iri_total_call_count` (Int): 유저가 아이리를 호출한 누적 횟수.
- `iri_joint_training_count` (Int): 아이리의 인라인 CTA 추천을 통해 20초 훈련을 완료한 누적 횟수.

---

## 3. 앱 업데이트 웰컴 이벤트 (Version Update Handshake)

- **버전 체크 로직**: 
  앱 기동 시 기기의 `versionCode`를 체크하여, 기존 저장된 `last_known_versionCode`보다 크면(업데이트 감지) **초기화 대신 '업데이트 환영 이벤트'를 트리거**합니다.
- **업데이트 이벤트 연출**:
  - 기존 위치에 재안착하며, 아이리(Iri)가 **"새로운 모습으로 업그레이드되었어요! ✨"**라는 1회성 환영 팝업(말풍선)을 띄우고, 3D 클레이 젤리 바운스(기분 좋음) 모션을 1회 실행합니다.
  - 신규 버전을 `last_known_versionCode`에 저장하여 1회만 노출되도록 방어합니다.

---

## 4. 추적성 매트릭스 (Traceability Matrix)
- **설계서 ID**: `DES-AI-COACH-03`
- **마스터 대장**: `IrisFit_Master_Requirements_Index.md` #30 항목 신규 등록 완료
- **상태**: A/B 페어코딩 개발 지시 하달
