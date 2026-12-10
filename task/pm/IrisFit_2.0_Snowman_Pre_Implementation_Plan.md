# [IrisFit Snowman v3.3] 구현 전 소스 구조 분석 및 작업 계획서

- **작성일**: 2026-12-08
- **수신**: 대표님 & PM (Product Manager)
- **발신**: 시니어 Android 개발자 & 아키텍트 (Arttoy Transition Task Force)
- **승인 상태**: **대표 구현 착수 승인 완료 (Approved for Implementation)**

---

## 1. 구현 전 소스 구조 분석 (Source Code Gap Analysis)

- **현재 렌더링 구조 (`SnowmanBuilderCanvas.kt`)**:
  - 현재 코드는 2D Compose `Canvas` 프로시저럴 드로잉(`draw3DClaySphere` 등)으로 눈사람을 그리고 있습니다.
  - 승인된 v3.3 설계에 따라, 이를 3D 렌더링 WebP 이미지 에셋(Coil 기반 `AsyncImage` 및 Fallback Canvas)으로 전환할 준비가 되어 있습니다.
- **갤러리 및 저장소 구조 (`SnowmanGalleryManager.kt`)**:
  - 현재 `iris_snowman_gallery_prefs`를 사용하여 `snowman_cycle_count`와 `snowman_collection_json`을 관리합니다.
  - 방어적 파싱(`KEY_COLLECTION_RAW_BACKUP`), 부분 복구(Salvage), 그리고 `characterId` 매핑 로직을 추가할 준비가 완료되어 있습니다.
- **글로벌 응원 및 저널링 구조 (`GlobalCheerManager.kt`)**:
  - 현재 `iris_global_cheer_prefs`를 사용하며, v3.3 설계에 따른 `commit()` 기반 순차적 저널링(`KEY_REWARD_APPLIED_$uuid`, `KEY_PROCESSED_UUIDS`)을 통합할 준비가 되어 있습니다.

---

## 2. 변경 대상 파일 및 작업 순서 (Task Sequence)

1. **Phase 1: 캐릭터 레지스트리 및 모델 정의 (신규 및 확장)**
   - `SnowmanCharacterRegistry.kt` (신규): 10종 3D 캐릭터 메타데이터 및 에셋 경로 정의.
   - `SnowmanGalleryManager.kt` (수정): 방어적 파싱(`KEY_COLLECTION_RAW_BACKUP`), 부분 복구, `characterId` 마이그레이션 적용.
2. **Phase 2: 저널링 및 멱등성 보장 (글로벌 응원 매니저)**
   - `GlobalCheerManager.kt` (수정): `commit()` 기반 글로벌 응원 카운터와 `KEY_REWARD_APPLIED_$uuid` 동시 커밋 및 시나리오별 복구 체계 적용.
3. **Phase 3: UI 렌더링 에셋 전환 (`SnowmanBuilderCanvas` 또는 3D 에셋 래퍼)**
   - `SnowmanBuilderCanvas.kt` (수정): 3D WebP 이미지 에셋 로딩(Coil) + 3단계 Fallback(이미지 로딩 실패 시 2D Canvas 드로잉) 적용.
4. **Phase 4: 단위 테스트 및 통합 검증**
   - 10대 검증 시나리오별 Unit Test 작성 및 실행 (`app:testDebugUnitTest`).

---

## 3. 리스크 분석 및 안전장치 (Risk Analysis & Safeguards)

- **데이터 유실 리스크**:
  - 기존 SharedPreferences 키(`iris_snowman_gallery_prefs`, `iris_global_cheer_prefs`) 및 JSON 스키마 필드명을 절대 변경하지 않으며, 방어적 파싱을 통해 구버전 데이터를 100% 보존합니다.
- **메모리 및 크래시 리스크**:
  - Coil 이미지 캐싱 및 다운샘플링 적용, 에셋 누락 시 2D Canvas Fallback 보장으로 OOM 및 앱 크래시 원천 차단.
- **롤백 계획**:
  - 구현 중 예상치 못한 결함 발생 시 Git 레포지토리 기준 즉시 백업 브랜치(`working_tree_backup_20261206`) 또는 직전 커밋으로 롤백 가능.
