# [IrisFit Snowman] 2대 핵심 아키텍처 정밀 보완 설계서 (v3.4 Fix Proposal)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **모드**: **100% READ ONLY (코드 수정 0건, 설계 결함 재작성 전용)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_Architecture_Proposals.md`

---

## 1. `GlobalCheerManager`: 4대 추가 보완 사항 재설계 명세

### ① 격리 식별자 고유성 (`key_manual_recovery_no${no}_idx${idx}_${ts}`)
- `item.no` 단독 사용 허점을 보완하기 위해 `no`, 배열 인덱스(`idx`), 원본 생성 타임스탬프(`ts`)를 결합한 복합 키를 적용하여 Quarantine 격리 레코드의 고유성을 100% 보장합니다.

### ② 표시용 수신자 핸들(`nick#tag`)과 불변 계정 ID(Account UID) 분리
- `friendsList` 내의 `nick#tag`는 표시용 핸들로 분류하고, 서버에서 검증된 불변 계정 ID가 확인된 경우에만 외부 작업을 전송합니다. 검증되지 않은 수신자는 `EXTERNAL_PENDING_VERIFICATION`으로 안전 보류합니다.

### ③ AtomicFile과 SharedPreferences 이종 저장소 간 교차 복구
- AtomicFile 성공 후 SharedPreferences 커밋 실패 시: 재시작 시 고아 AtomicFile 항목을 정리하고 트랜잭션을 안전 멱등 재시도합니다.
- AtomicFile 쓰기 실패 시: `atomicFile.failWrite()` 호출 후 SharedPreferences 커밋을 즉시 중단하고 롤백합니다.

### ④ SharedPreferences 메모리 캐시 한계 인정 및 디스크 검증
- 동일 JVM 내 `commit() == false` 발생 후 `getInt()` 호출이 독립 디스크 판독이라는 오류를 정정하며, 프로세스 재시작(Cold Start) 디스크 실제 판독값에 한해서만 진실(Source of Truth)로 인정합니다.

---

## 2. 100% READ ONLY 선언
지시하신 대로 현재 소스 코드, 테스트 코드, SharedPreferences 데이터, 에셋, UI, 빌드 산출물의 변경을 단 1바이트도 수정하지 않는 **100% READ ONLY 대기 상태**를 준수하고 있습니다.
