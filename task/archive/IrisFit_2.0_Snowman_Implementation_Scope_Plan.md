# [PM Stage 3 최종 제출] IrisFit Snowman 3단계 분리 승인 절차 및 구현 계획서 (v3.2 Final)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **아키텍처 승인 상태**: **v2.2 최종 아키텍처 설계 방향 승인 완료 (v2.2 Approved)**
- **현재 단계**: **Stage 3: PM 구현 사전 검토 최종 완전 검증 제출 (Implementation Plan v3.2)**
- **모드**: **100% READ ONLY (코드 수정 0건, 구현 착수 승인 대기)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_Implementation_Scope_Plan.md`

---

## 1. 엄격한 5단계 구현 승인 및 검증 프로토콜 (Approval Protocol)

```mermaid
graph TD
    A[1. Stage A 구현 계획 PM 사전 검토] --> B[2. 대표님 Stage A 명시적 구현 승인]
    B --> C[3. Stage A 독립 구현 및 검증]
    C -->|PM 독립 검증 & 통과| D[4. 대표님 Stage B 진행 명시적 승인]
    D --> E[5. Stage B/C 동일 프로토콜 반복 진행]
```

---

## 2. Gallery 메타데이터 완전성 규격 (Authoritative Payload Schema)

### ① `SnowmanCollectionItem` 외부 작업 복원 정본 필드 명세
`SnowmanCollectionItem`은 외부 작업 복원에 필요한 모든 불변 메타데이터를 완벽히 포괄하도록 확장/정의됩니다:
- `no`: Int (회차 카운트)
- `themeId`: Int (테마 ID)
- `characterId`: String (고유 캐릭터 식별자, e.g. `char_01_forest_berry`)
- `archiveUuid`: String (이벤트 멱등 고유 UUID)
- `eventType`: String (고정값 `EVENT_TYPE_SNOWMAN_ARCHIVE_CHEER`)
- `completedAtStr`: String (사람이 읽을 수 있는 표기용 날짜 `2026.12.08 15:30`)
- `completedAtMillis`: Long (타임존 포함 UTC 밀리초 타임스탬프 `1773068400000L`)
- `friendsList`: List<String> (변경 불가능한 고유 수신자 계정 ID / 태그 코드 목록, e.g. `["user_1029#1029", "user_4821#4821"]`)

### ② 복수 수신자(Multiple Recipients) 1:N 작업 식별 구조
- 하나의 `archiveUuid`에 N명의 수신자가 포함되는 경우, 각 개별 작업은 복합 키 **`taskKey = "$archiveUuid:$recipientId"`**로 독립 식별됩니다.
- N개 서브 작업은 Firestore 저장 및 알림 노출 시 각 수신자별 `taskKey` 단 단위로 독립 멱등 처리됩니다.

### ③ 메타데이터 손상/부재 시 `MANUAL_RECOVERY_REQUIRED` 처리
- `archiveUuid`, `friendsList`, `completedAtMillis` 중 1개라도 누락되거나 파싱 불가능하게 손상된 경우, 임의로 왜곡된 닉네임이나 타임스탬프를 가공 생성하지 않고 **`MANUAL_RECOVERY_REQUIRED` (수동 확인 대상)**로 분류하여 `key_unresolved_outbox_quarantine` 레저에 안전하게 이관 격리합니다.

---

## 3. 3중 저장 실패 복구 경계 및 4-Tier 멱등성 체계

### ① 5가지 저장소 상태 독립성 및 복구 매트릭스

| 보상 원장 (`key_reward_applied`) | Outbox Queue (`key_outbox_queue`) | Emergency Queue (`key_emergency_dead_letter`) | AtomicFile (`snowman_overflow_log.json`) | Desync Flag (`KEY_OUTBOX_DESYNC_PENDING`) | 재시작 시 복구 처리 경로 |
|:---:|:---:|:---:|:---:|:---:|---|
| **성공** | **성공** | 대기 | 대기 | false | 정상 처리 완료 상태. 복구 필요 없음. |
| **성공** | **실패** | **성공** | 대기 | true | Emergency Queue 스캔 후 비동기 외부 전송 재개. |
| **성공** | **실패** | **실패** | **성공** | true | `snowman_overflow_log.json` AtomicFile 판독 후 대기열 복원. |
| **성공** | **실패** | **실패** | **실패** | **실패** | `performOutboxCrossAudit()` 구동 ➔ `KEY_COLLECTION` 정본 메타데이터 판독 ➔ 수신자 ID 및 타임스탬프 복원 ➔ 외부 작업 자가 재구성. |
| **성공** | **실패** | **실패** | **실패** | **실패** (메타데이터 손상) | `KEY_COLLECTION` 메타데이터 파싱 불가능 ➔ **`MANUAL_RECOVERY_REQUIRED` 격리** (임의 가공 금지). |

### ② 외부 전송 4-Tier 멱등성 책임 분리

1. **서버 측 멱등성 (Firestore)**:
   - 문서 ID를 복합 멱등 키 `doc("$archiveUuid:$recipientId")`로 지정하고 `set(..., SetOptions.merge())`를 실행하여, 동일 요청이 수십 번 재전송되어도 카운터 중복 증가 없이 문서 덮어쓰기만 수행합니다.
2. **수신자별 작업 식별자**:
   - 복합 키 `taskKey = "$archiveUuid:$recipientId"`로 단일 이벤트 내 N명의 친구 개별 전송 여부를 명확히 독립 관리합니다.
3. **앱 내부 중복 방지**:
   - 클라이언트 알림 노출 시 `notificationTag = "$archiveUuid:$recipientId"` 및 fixed `id = 2002`를 결합하여 동일 UUID의 알림 덮어쓰기를 차단합니다.
4. **외부 전송 성공 후 응답 유실 / 강제 종료 대응**:
   - 서버가 작업을 수신하고 DB를 업데이트했으나 응답 전송 중 네트워크가 끊기고 앱이 종료된 경우: 재시작 시 클라이언트는 동일 `doc("$archiveUuid:$recipientId")`로 재전송하며, 서버는 멱등 키에 의해 기존 문서를 안전 덮어쓰기하고 정상 성공 응답을 반환합니다.

---

## 4. 14대 시나리오별 정밀 장애 테스트 계획 (Test Plan)

| 번호 | 시나리오 구분 | 입력 조건 | 예상 결과 | 데이터 보존 기준 | 실제 실행 상태 |
|:---:|---|---|---|---|:---:|
| **1** | UUID 동시 보상 요청 | 5개 스레드에서 동일 `archiveUuid` 동시 진입 | `@Synchronized`에 의해 1회만 보상 커밋 | 카운터 1회만 증가 | **[계획 / 미실행]** |
| **2** | 보상 저장 commit() 실패 | `commit()` 1회차 `false` 반환 시뮬레이션 | 동일 목표 상태(`targetCount`)로 3회 멱등 재시도 | 카운터 이중 증가 0건 | **[계획 / 미실행]** |
| **3** | Outbox 용량 초과 | Outbox 30개 미처리 상태에서 31번째 발생 | Emergency Queue 스필오버 저장 | 로컬 보상 및 외부 작업 유실 0건 | **[계획 / 미실행]** |
| **4** | Emergency Queue 저장 실패 | Emergency Queue 커밋 `false` 반환 | `KEY_OUTBOX_DESYNC_PENDING = true` 세팅 | 로컬 보상 보존 | **[계획 / 미실행]** |
| **5** | Cross Audit 강제 종료 | 감사 파이프라인 수행 중 프로세스 종료 | 재시작 시 `KEY_OUTBOX_DESYNC_PENDING` 재감지 후 안전 재수행 | 중복 생성 0건 | **[계획 / 미실행]** |
| **6** | 외부 전송 성공 후 종료 | Firestore 전송 성공 후 Outbox 완료 커밋 전 종료 | 재시작 시 `doc(uuid)` 및 `notificationTag`로 중복 노출 차단 | 외부 중복 노출 방지 | **[계획 / 미실행]** |
| **7** | 최초 백업 중 강제 종료 | `snowman_raw_backup_v1` 쓰기 중 프로세스 종료 | `BACKUP_CORRUPTED` 판정, SharedPreferences 원본 온전함 | 원본 데이터 100% 보존 | **[계획 / 미실행]** |
| **8** | AtomicFile 이관 중 종료 | `AtomicFile` 성공 후 `MIGRATED_VERSION` 체결 전 종료 | 재시작 시 `MIGRATED_VERSION` 미체결 감지, 원본 보존 후 안전 재이관 | 이관 중복/유실 0건 | **[계획 / 미실행]** |
| **9** | Clean JSON 해시 불일치 | `HASH_WRITTEN != key_hash_clean` 불일치 발생 | 디스크 불완전 저장 판정 ➔ `snowman_raw_backup_v1` 기준 재복구 | 불완전 데이터 저장 차단 | **[계획 / 미실행]** |
| **10** | 원본 백업 파일 손상 | `snowman_raw_backup_v1` 파싱 불가능한 손상 | `BACKUP_CORRUPTED` 판정 ➔ `DATA_PRESERVATION_HALT` 데이터 보존 전환 | 원본 임의 삭제 금지 | **[계획 / 미실행]** |
| **11** | 이미지 디코딩 예외 | 비동기 이미지 디코딩 실패 발생 | `painter` 에러 콜백 감지 ➔ 2D Canvas Fallback 렌더링 | 앱 크래시 0건 | **[계획 / 미실행]** |
| **12** | Emergency & Overflow 동시 저장 실패 | Emergency Q 및 `snowman_overflow_log.json` 동시 쓰기 실패 | 로컬 보상 커밋 보존 후 `KEY_OUTBOX_DESYNC_PENDING = true` 세팅 | `SnowmanCollectionItem` 정본 메타데이터로 자가 재구성 | **[계획 / 미실행]** |
| **13** | Overflow Log 용량 초과 | `snowman_overflow_log.json` 한계 도달 | Emergency 스필오버 및 플래그 감지 | 갤러리 정본 스캔 연동 | **[계획 / 미실행]** |
| **14** | Cross Audit 원본 메타데이터 손상/부재 | 갤러리 메타데이터 수신자/타임스탬프 유실/손상 | 임의 복구 차단 ➔ `MANUAL_RECOVERY_REQUIRED` 수동 격리 이관 | 엉뚱한 작업 가공 생성 금지 | **[계획 / 미실행]** |

---

## 5. 승인 준수 선언

지시하신 승인 프로토콜에 따라, **PM 사전 검토 ➔ 대표님의 Stage A 명시적 구현 착수 승인**이 떨어지기 전에는 단 1줄의 Kotlin 소스 코드, 테스트 코드, SharedPreferences 데이터, 에셋, UI, 빌드 산출물의 변경 없이 **100% READ ONLY 대기 상태**를 철저히 준수하겠습니다.
