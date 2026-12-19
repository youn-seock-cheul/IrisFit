# [PM 최종 보완 지시 이행] Stage A 핵심 아키텍처 정밀 설계 명세서 (v3.10 Final Specification)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **모드**: **100% READ ONLY 준수 (소스, 데이터, 빌드, 리소스 수정 0건)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_Stage_A_Redesign_Package.md`

---

## 1. Quarantine 원본 바이트 검증 및 해시 충돌 검색 구조

### ① 원본 출처 및 바이트 추출 방법
- **바이트 추출 범위**: SharedPreferences `getString()`으로 반환된 JSON 문자열을 JSON 객체로 파싱/재직렬화하기 **전(Before Parsing)**에 `toByteArray(Charsets.UTF_8)`로 변환한 정확한 바이트 배열을 원본으로 취급합니다.
- **저장 필드 명세**:
  - `sourceVersion`: "v3.3"
  - `originalIndex`: 최초 판독 시의 배열 인덱스
  - `rawByteLength`: 추출된 원본 바이트 배열의 길이
  - `rawBase64`: 원본 바이트 배열을 Base64로 인코딩한 문자열
  - `rawSha256`: 원본 바이트 배열의 SHA-256 헥스 문자열
  - `quarantineKey`: `rawSha256_originalIndex_sourceVersion_collisionSlot` (격리 레코드 식별자)

### ② 해시 충돌 검색 및 멱등성 알고리즘
1. **후보 검색**: 신규 불량 데이터의 `rawSha256`을 기준으로 기존 격리 저장소를 검색합니다.
2. **복원 및 검증**: 일치하는 후보 레코드들의 `rawBase64`를 디코딩하여 바이트 배열을 복원한 뒤, 복원된 바이트의 크기가 `rawByteLength`와 일치하는지 확인하고 다시 SHA-256을 계산해 `rawSha256`과 대조(무결성 1차 검증)합니다.
3. **바이트 직접 비교**: 무결성이 확인된 복원 바이트 배열과 현재 신규 불량 데이터의 바이트 배열을 `Arrays.equals()`로 직접 대조합니다.
4. **결과 처리**:
   - **완전 일치**: 동일한 원본 레코드가 재처리된 것으로 판정하여 기존 격리 항목(`quarantineKey`)을 100% 재사용합니다 (덮어쓰기 없음, 중복 생성 없음).
   - **해시 충돌 (불일치)**: 바이트가 다르면 충돌 슬롯을 `_collision_1`, `_collision_2`로 증가시키며 새 `quarantineKey`를 발급하여 **두 원본을 모두 보존**합니다.

---

## 2. AtomicFile 실제 API 명세 및 교차 복구

### ① API 규격 및 잠금(Lock) 범위
- **대상 API**: `androidx.core.util.AtomicFile` (하위 호환성 및 AndroidX 표준 준수).
- **잠금 범위**: AtomicFile 인스턴스에 대한 `startWrite` ➔ 파일 쓰기 ➔ `finishWrite` ➔ `SP 커밋` 전체 과정을 클래스 레벨의 `@Synchronized` (또는 `Mutex`) 임계 구역으로 묶어 다중 스레드의 동시 파일 I/O를 원천 차단합니다.

### ② 예외 처리 파이프라인
1. `startWrite()`: 기존 파일을 `.bak`으로 이름 변경. `IOException` 발생 시 즉시 `false` 반환 및 종료.
2. `write()`: 파일 출력 스트림에 기록. 실패 시 `atomicFile.failWrite(stream)` 호출 ➔ `.tmp` 파기 및 `.bak` 복원 ➔ `false` 반환.
3. `finishWrite()`: 성공 시 `.tmp`를 정식 파일로 변경. 
4. **무결성 재검증**: `finishWrite()` 반환 후, 기록된 정식 파일을 다시 읽어들여(`readFully()`) JSON 파싱이 정상인지 검증. 실패 시 `MANUAL_RECOVERY_REQUIRED` 전환.

### ③ 고아 항목 교차 대조 및 복구
- SP 커밋 실패 시 발생하는 AtomicFile의 고아 항목은 **`archiveUuid`**를 공통 식별자로 사용하여 신규 이벤트 원장(`iris_events_ledger_prefs`)과 대조합니다.
- 대조 후 이벤트 원장에 존재하지 않거나 무결성이 의심되는 항목은 절대 임의 자동 삭제하지 않으며, 상태가 검증된 후에만 정리(Prune)합니다.

---

## 3. 이벤트 원장 강제 종료 복구 모순 해결 (CREATED ➔ REWARD_APPLIED)

- **문제 해결 (모순점 교정)**: 이벤트 원장 `CREATED` 상태에서 강제 종료 시, 보상 원장 플래그(`key_reward_applied_$uuid`)가 이미 `true`인 경우 무조건 보상을 재실행하는 오류를 시정합니다.
- **안전 복구 알고리즘 (Safe Resume)**:
  1. 재시작 시 이벤트 원장 상태가 `CREATED` 임을 확인.
  2. 보상 원장(`key_reward_applied_$uuid`) 플래그 상태 확인.
  3. **플래그가 `true`인 경우**:
     - 기존 보상 기록의 신뢰성 검증 (글로벌 카운터, 타임스탬프 대조).
     - 검증 성공 시 ➔ **보상 지급 루틴을 건너뛰고(중복 지급 차단) 이벤트 원장을 `REWARD_APPLIED`로 갱신** 후 다음 단계(Outbox)로 안전 재개.
     - 검증 실패/불명확 시 ➔ 자동 복구를 즉각 중단하고 `MANUAL_RECOVERY_REQUIRED`로 격리 전환.
  4. **플래그가 `false`인 경우**: 보상 지급 루틴부터 정상 재개.

- **Tombstone 보존 및 Prune 규칙**:
  - `COMPLETED` 상태에 도달한 이벤트 원장 데이터는 즉시 삭제하지 않고 **Tombstone(묘비) 레코드로 최소 30일간 보존**하여, 기기 오프라인 및 과거 이벤트 재전송 시 중복 처리를 방지합니다.

---

## 4. 서버 eventKey/taskKey 정책 및 트랜잭션 구체화

### ① 수신자 UID 권한 검증 (Auth & Authz)
- **인증 (Authentication)**: 클라이언트는 Firebase Auth/OIDC 토큰을 제출하며, 서버는 발신자의 실제 UID를 특정합니다.
- **인가 (Authorization)**: 발신자가 요청 페이로드에 명시한 `recipientUid`에 대해 메시지를 전송할 권한(예: 친구 관계, 차단 여부)이 있는지 **서버 보안 규칙 및 백엔드 로직에서 직접 검증**합니다. 검증되지 않은 수신자 작업은 거부(`403 Forbidden`)됩니다.

### ② 이벤트 카운터(eventKey)와 작업(taskKey) 멱등성 분리
- **`eventKey` (이벤트 멱등성)**: 글로벌 카운터(눈사람 보상)는 1개의 이벤트(`archiveUuid`) 당 **수신자가 N명이어도 단 1회만 증가**합니다.
- **목록 불변성**: 동일 `eventKey`로 수신자 목록이 변경된 악의적/오류 요청이 재수신될 경우, 서버는 이를 이벤트 위조로 간주하여 **전체 요청을 거부(Reject)**합니다.
- **`taskKey` (수신자별 작업)**: `archiveUuid:recipientUid`를 키로 사용하여 수신자별 푸시 및 인박스 데이터 생성 여부를 개별 관리합니다.
- **동일 요청 재수신 (응답 유실 복구)**: 이미 처리된 `eventKey` / `taskKey` 트랜잭션이 재요청될 경우, 서버는 트랜잭션을 재실행(오염)하지 않고 **기존의 처리 성공 결과(Status 200)만 클라이언트에 재반환**하여 안전하게 상태를 동기화합니다.

### ③ 외부 알림 (FCM) 분리 트랜잭션
- DB 트랜잭션 성공 후 FCM 발송은 **별도의 Pub/Sub 큐 또는 Cloud Functions 트리거**로 비동기 실행됩니다.
- FCM 발송이 실패하더라도 로컬/서버 DB 상태는 오염되지 않으며, 서버 측 큐 멱등성에 의해 알림 재시도가 이루어집니다.
  irisfit_entitlements_v1
---

## 5. Cold Start 7대 정밀 복구 매트릭스 (v3.9 Update)

| 장애 발생 지점 | 권위 데이터 (Authoritative Source) | 복구 동작 및 중복 방지 대책 | 원본 보존 여부 | 수동 복구(복구 불가) 전환 조건 |
|---|---|---|---|---|
| **SP XML 파싱 실패** | `snowman_raw_backup_v1` (Gallery 전용 백업) | Gallery 영역만 롤백 재구성. 타 영역(보상, 원장)은 각 SP 파일 독자 파싱 의존 | 백업 원문 보존 | 백업 데이터 자체 파싱 불가 시 |
| **SP 파일 손상 (물리적)** | 클라우드 또는 별도 파일 백업 | 로컬 물리 파일 손상 시 무리한 자동 복구 포기, 외부 동기화로 복구 유도 | 원본 훼손 파일 덤프 유지 | 로컬/클라우드 동기화 모두 실패 시 |
| **AtomicFile 쓰기 중 종료** | OS `.bak` 롤백 파일 | 임의 `.tmp` 삭제 금지. `startWrite/finishWrite` OS 롤백 기제 신뢰 | 기존 원본 자동 보존 | OS 수준 파일 시스템 손상 발생 시 |
| **AtomicFile 완료 후 SP 커밋 전 종료** | 고아 AtomicFile 항목 + 이벤트 원장 | 고아 항목의 `archiveUuid`를 이벤트 원장과 대조. `REWARD_APPLIED` 이상인 경우만 복원 수용 | 불확실 항목 `MANUAL_RECOVERY`로 보존 | 원장과 대조 결과 상태 불일치 시 |
| **SP 이벤트 원장 `CREATED` ➔ 보상 지급 성공 ➔ 상태 갱신 전 종료** | 이벤트 원장 + 보상 원장(`key_reward_applied`) | 재시작 시 `CREATED` 상태라도 보상 원장이 `true`면 중복 지급 생략 ➔ 갱신 후 다음 단계로 안전 재개 | 보상 기록 유지 | 보상 기록 신뢰성(타임스탬프 등) 미흡 시 |
| **SP 커밋 후 외부 전송 전 종료** | Outbox 및 이벤트 원장 (`OUTBOX_PENDING`) | 대기열 스캔 후 비동기 전송 재개 | 대기열 보존 | 대기열 JSON 파싱 불가능 시 |
| **외부 전송 성공 후 완료 기록 전 종료** | 서버 측 `taskKey` 멱등 트랜잭션 | 클라이언트 재전송 ➔ 서버 중복 감지 ➔ 카운터 이중 증가 없이 성공 응답 반환 | 서버 DB 상태 유지 | 서버 단독 트랜잭션 장애 시 |

---

## 6. 작업 제한 및 100% READ ONLY 선언

지시하신 대로 현재 소스 코드, 테스트 코드, SharedPreferences 데이터, 에셋, UI, 빌드 산출물의 변경을 단 1바이트도 수정하지 않는 **100% READ ONLY 대기 상태**를 철저히 지키고 있습니다. PM 독립 검토 결과 및 대표님의 설계 승인을 조용히 대기하겠습니다.
