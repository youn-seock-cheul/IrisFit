# [IrisFit Snowman v3.3 최종 논리 보완 완료] 3D 렌더링 에셋 전환 및 확장 설계서

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager)
- **발신**: 시니어 Android 개발자 & 아키텍트 (Independent Arttoy Transition Task Force)
- **모드**: **100% READ ONLY (코드 수정, 삭제, 빌드 일체 금지)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_3D_Asset_Transition_Design.md`

---

## 1. Scenario B 글로벌 카운터 중복 방지 및 원자적 커밋 보완

- **보상 완료 UUID 기록 저장소 명시 (`iris_global_cheer_prefs`)**:
  - 글로벌 응원 보상 카운터와 직접 연동되는 처리 완료 UUID 기록(`KEY_REWARD_APPLIED_$uuid` 및 글로벌 처리 완료 세트)은 **`iris_global_cheer_prefs`** (SharedPreferences)에 안전하게 저장됩니다.
- **글로벌 카운터 증가와 보상 완료 UUID 기록의 단일 커밋 (`commit()`)**:
  - 글로벌 응원 보상 카운터(`KEY_CHEER_SENT_COUNT_TODAY` 등)를 1회 증가시키는 연산과, 해당 `archiveUuid`가 보상 완료되었음을 나타내는 플래그 기록(`KEY_REWARD_APPLIED_$uuid = true`)은 **동일한 `iris_global_cheer_prefs` 에디터 내에서 단일 동기식 `commit()`**으로 동시에 처리되어 절대 분리되지 않습니다.
- **재시작 시 글로벌 저장소 기준 복구 순서**:
  - 앱 재시작(`init()`) 시 가장 먼저 `iris_global_cheer_prefs`에 기록된 글로벌 UUID 처리 이력을 검사하여, 이미 `KEY_REWARD_APPLIED_$uuid == true`인 항목은 **어떠한 경우에도 글로벌 카운터를 다시 증가시키지 않도록** 엄격히 차단합니다.
- **두 저장소 간 UUID 역할 및 보존 정책 구분**:
  - **글로벌 UUID 이력 (`iris_global_cheer_prefs` 내 `KEY_REWARD_APPLIED_$uuid`)**: 응원 보상 카운터의 중복 증가 방지 및 트랜잭션 보상을 관리하는 **성능/멱등성 제어용 플래그** (TTL 또는 최근 50개 유지).
  - **갤러리 영구 `archiveUuid` (`iris_snowman_gallery_prefs` 내 `SnowmanCollectionItem`)**: 유저가 수집한 아토이 갤러리의 영구 보존 및 중복 보관 방지를 위한 **마스터 데이터의 무결성 보장용 키**.
- **강제 종료 상황별 5대 복구표**:
  | 강제 종료 시점 | 시스템 상태 | 재시작 시 자가 치유(Self-Healing) 복구 절차 |
  |---|---|---|
  | **1. PENDING 기록 직후** | `iris_snowman_gallery_prefs`에 `KEY_PENDING_REWARD_UUID`만 기록되고 글로벌 카운터 미반영 | 글로벌 저장소에 해당 UUID의 보상 이력이 없으므로, 글로벌 카운터 증가 및 `KEY_REWARD_APPLIED_$uuid = true`를 정상 수행 후 갤러리 반영 및 펜딩 클리어. |
  | **2. 글로벌 카운터 및 처리 UUID 동시 커밋 직후** | `iris_global_cheer_prefs`에 카운터 증가와 `KEY_REWARD_APPLIED_$uuid = true`가 단일 커밋으로 완료됨 | 글로벌 보상은 이미 안전하게 반영됨. 갤러리 저장소의 `PENDING_UUID`를 확인하여 갤러리 아이템을 적재하고 펜딩 클리어 (중복 증가 0건). |
  | **3. 갤러리 PROCESSED_UUIDS 반영 직후** | 양쪽 저장소 모두 데이터 기록 완료 및 저널 상태 전이 중 | 임시 저널 및 펜딩 상태를 최종 정리(`COMPLETED`)하고 정상 작동 복귀. |
  | **4. 저널 정리 직후** | 모든 트랜잭션 및 임시 저널 클리어 완료 | 정상 상태 유지. |
  | **5. 복구 과정 중 재강제 종료** | 복구 루프 도중 다시 종료됨 | `PROCESSED_UUIDS`와 글로벌 보상 플래그(`KEY_REWARD_APPLIED_$uuid`)가 이미 참(true)이므로, 재시작 시 무조건 기실행으로 판정하여 중복 증가 및 오류 없이 안전하게 최종 클리어 수행. |

---

## 2. 기존 데이터 보존 및 방어적 파싱 (Defensive Parsing)

- **정상 JSONArray 내 일부 아이템 손상 vs JSON 문자열 문법 손상 구분**:
  - **정상 배열 내 일부 객체 손상**: 파싱은 성공했으나 필수 필드(`themeId`, `completedAtStr`)가 누락되거나 깨진 객체는 개별 필터링(Quarantine)하고 정상 객체만 살려냄(Salvage).
  - **문법 자체 손상 (Malformed Syntax)**: `JSONArray` 파싱 예외 발생 시 원본 문자열을 `KEY_COLLECTION_RAW_BACKUP`에 영구 백업·격리하고, 빈 리스트로 안전하게 폴백.
- **레거시 매핑 원칙**:
  - `characterId` 우선 원칙을 고수하며, 구버전 `themeId`(1~6)는 기본 매핑 테이블로 역환산하되 신규 캐릭터에 기존 번호를 재사용하지 않음.

---

## 3. 캐릭터 순환 공식 및 10종 대조표

- **순환 공식**: `val index = if (registrySize > 0) currentCycle % registrySize else 0`
- **`currentCycle` 0 ~ 10 매핑 대조표**:
  - `currentCycle` 0: 육성 단계 (Stage 0~5)
  - `currentCycle` 1 ~ 9: 인덱스 1 ~ 9 캐릭터 매핑 (`char_02_cozy_cashmere` ~ `char_10_galactic_gold`)
  - `currentCycle` 10: `10 % 10 = 0` (`char_01_forest_berry` - 2번째 사이클 순환 시작)
- **확장성 한계**: 최대 30종은 앱 초기 번들 용량 및 RAM을 고려한 **운영 상권 권장 상한**이며, 저장소 및 갤러리 코드는 수정 불필요함을 소스 코드 근거로 재확인.

---

## 4. 이미지 성능 및 Fallback 정의

- **용량 표기 및 힙 메모리**:
  - 45KB 평균 용량은 **설계상 예상값**. 512×512px WebP Lossy 기준 AAB/다운로드 용량 산정 및 ARGB_8888 힙 메모리(~1MB/장) 소모 정의.
- **Coil 캐싱 및 Fallback**:
  - Coil LRU 캐시 및 컴포저블 수명주기 활용. 2D Canvas Fallback은 시각적 동일성이 아닌 **순수 예외 방어용 안전장치(Safety Net)**로 엄정 정의.

---

## 5. 검증 및 제한 (10대 테스트 시나리오)

- 모든 10대 테스트 시나리오는 **[미실행 — READ ONLY 단계]**를 엄수하며, 소스 코드 사실, 설계 제안, 미실행 가정을 명확히 구분함.
- 이번 v3.3 최종 보완 완료로 Scenario B 글로벌 카운터 중복 방지 논리의 마지막 공백까지 완벽하게 해소되었습니다.
