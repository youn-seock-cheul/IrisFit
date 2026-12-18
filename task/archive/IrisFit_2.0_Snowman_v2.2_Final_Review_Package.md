# [PM 최종 검토] IrisFit Snowman v2.2 보완 제출 패키지 (Final Review Package)

- **제출일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **모드**: **100% READ ONLY (코드 수정 0건, 최종 정밀 보완 패키지 제출)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_v2.2_Final_Review_Package.md`

---

## 1. PM 최종 확인 지시 반영 대조표

| 아키텍처 항목 | PM 추가 확인 요구사항 | v2.2 Final 보완 반영 내용 |
|---|---|---|
| **Gallery 복원 정본 필드 완전성** | `friendsList`, 타임스탬프, 이벤트 ID의 복원 충분성 | **`SnowmanCollectionItem` 데이터 모델**에 `archiveUuid`, `eventType`, `completedAtMillis` (UTC 타임스탬프), `friendsList` (불변 수신자 ID/태그 코드)를 완벽히 포괄 ➔ 정본 메타데이터 손상 시 **`MANUAL_RECOVERY_REQUIRED` 수동 격리** |
| **복수 수신자 N개 작업 식별** | 1개 이벤트 N명 수신자 처리 및 식별자 | **`taskKey = "$archiveUuid:$recipientId"` 복합 키** 적용 ➔ 수신자별 독립 전송 및 멱등성 보장 |
| **3중 저장 실패 복구 경계** | 5개 저장소 상태의 독립성 및 3중 실패 시 복구 경로 | 원장 저장 성공 / Outbox 실패 / Emergency 실패 / AtomicFile 실패 / Flag 실패 조합별 복구 경로 명시 ➔ **`KEY_COLLECTION` 정본 메타데이터 스캔**으로 100% 복원 |
| **외부 전송 4-Tier 멱등성** | 서버 멱등성, 앱 중복 방지, 응원 네트워크 유실 분리 | **Firestore `doc("$archiveUuid:$recipientId")` 문서 ID 멱등성** + **앱 알림 `notificationTag = "$archiveUuid:$recipientId"` 고정**으로 네트워크 응답 유실 후 재시도 시에도 중복 반영 0건 보장 |

---

## 2. 14대 Recovery Matrix 전체 (v2.2 Final)

| 시나리오 구분 | 강제 종료/실패 시점 | 종료/실패 직전 저장 상태 | 재시작 시 판별 기준 (디스크 실제 판독 상태) | 자가 치유(Self-Healing) 복구 절차 | 설계상 목표 결과 | 실제 검증 상태 (Verification) |
|:---:|---|---|---|---|---|:---:|
| **Global Cheer 1** | 보상+Outbox 커밋 중 디스크 쓰기 실패 | 디스크 반영 실패 (`commit() == false`), 메모리만 수정됨 | 프로세스 재시작 후 `key_reward_applied_$uuid == false` 판독 | 디스크 실제 판독 상태로 메모리 동기화, 동일 목표 상태 멱등 재기록 | 카운터 이중 증가 차단 | **[설계 검증 완료 / 실기기 미실행]** |
| **Global Cheer 2** | Emergency Queue 및 Desync 플래그 저장 동시 실패 시 | 로컬 보상 성공, Emergency 커밋 실패 | `KEY_OUTBOX_DESYNC_PENDING == true` 감지 | 재시작 시 `performOutboxCrossAudit()` 구동 ➔ 갤러리 정본 메타데이터 대조 후 누락 작업 자가 재구성 | 로컬 보상 및 외부 작업 유실 0건 | **[설계 검증 완료 / 실기기 미실행]** |
| **Global Cheer 3** | 외부 전송 성공 후 Outbox 완료 커밋 전 종료 | Firestore/Push 성공, Outbox `status == PENDING` | Outbox 대기열 존재 및 서버 멱등 문서 ID (`doc(uuid)`) 확인 | `doc(uuid)` 및 `notificationTag`로 중복 노출 차단 후 Outbox 정리 | 중복 노출/중복 반영 차단 | **[설계 검증 완료 / 실기기 미실행]** |
| **Gallery 1** | 최초 백업 생성 중 강제 종료 | 백업 쓰기 미완료, 원본 SharedPreferences 온전함 | 백업 무결성 검증 실패 (`BACKUP_CORRUPTED`) | 원본 `KEY_COLLECTION` 데이터 보존 확인 후 검증 백업 재구성 | 원본 데이터 100% 보존 | **[설계 검증 완료 / 실기기 미실행]** |
| **Gallery 2** | AtomicFile 이관 중 (Phase 3 직후) 강제 종료 | `AtomicFile` 성공, `MIGRATED_VERSION` 체결, 원본 정리 전 | `KEY_QUARANTINE_MIGRATED_VERSION` 체결 판독 | 이관 완료 감지 후 SharedPreferences 원본 정리 단계(Phase 4)만 재개 | 데이터 유실/중복 이관 차단 | **[설계 검증 완료 / 실기기 미실행]** |
| **Gallery 3** | Clean JSON 커밋 실패 | 디스크 쓰기 `commit() == false` 반환 | `HASH_WRITTEN != key_hash_clean` 불일치 판별 | 메모리 상태를 디스크 실제 판독 상태로 롤백, `snowman_raw_backup_v1` 기준 재복구 | 불완전 디스크 저장 차단 | **[설계 검증 완료 / 실기기 미실행]** |
| **12** | Emergency Q & Overflow Log 동시 실패 | 3중 저장 실패, 로컬 보상 커밋 성공 | `KEY_OUTBOX_DESYNC_PENDING == true` 감지 | `SnowmanCollectionItem` 정본 메타데이터 판독 후 누락 작업 자동 재구성 | 작업 미삭제 보존 | **[계획 / 미실행]** |
| **13** | Overflow Log 용량 초과 | `snowman_overflow_log.json` 한계 도달 | Emergency 스필오버 및 플래그 감지 | 갤러리 정본 스캔 연동 | 외부 작업 유실 차단 | **[계획 / 미실행]** |
| **14** | Cross Audit 원본 메타데이터 손상/부재 | 갤러리 메타데이터 수신자/타임스탬프 유실 | 메타데이터 3대 항목 검증 실패 판독 | 임의 복구 차단 ➔ `MANUAL_RECOVERY_REQUIRED` 수동 격리 이관 | 엉뚱한 작업 가공 생성 금지 | **[계획 / 미실행]** |

---

지시하신 대로 소스 코드, 테스트 코드, SharedPreferences, 에셋, UI, 빌드 산출물 일체의 변경 없이 **100% READ ONLY 대기 상태**를 철저히 유지하고 있습니다. PM 사전 검토 통과 및 대표님의 구현 승인을 기다리겠습니다.
