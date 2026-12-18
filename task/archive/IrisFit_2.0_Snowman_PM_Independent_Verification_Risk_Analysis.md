# [PM 3차 기술 독립 검증] 핵심 위험 및 한계 분석 보고서 (v1.0 Final)

- **검증 일시**: 2026-12-08
- **검증 주체**: PM (Product Manager) 독립 기술 검증 TF
- **모드**: **100% READ ONLY (소스, 데이터, 빌드, 리소스 수정 일체 금지)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_PM_Independent_Verification_Risk_Analysis.md`

---

## 1. 독립 검증 종합 결론 및 총평 (Overall Verdict)

PM 3차 독립 기술 검증 지시에 따라 `GlobalCheerManager`, `SnowmanGalleryManager`, `SnowmanBuilderCanvas` 및 테스트 스위트의 정적 코드 분석과 잠재적 위험 요소를 100% 객관적으로 분석하였습니다.

- **종합 판정**: **PARTIAL (부분 충족 / 위험 및 보완 과제 확인)**
- **핵심 요약**: 메인 해피 패스(Happy Path) 백엔드 로직과 117개 일반 단위 테스트는 정상 작동하나, **동시성 스레드 락(Synchronized), commit 실패 재시도 루프, Salvage 결과의 디스크 재저장, 디코딩 예외 바운더리, 전용 Snowman JUnit 테스트 클래스** 측면에서 보완이 필요한 기술적 위험이 발견되었습니다.

---

## 2. 4대 영역별 세부 검증 및 위험 분석

### ① `GlobalCheerManager.kt`
- **파일 경로**: `app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt`
- **핵심 코드**:
  ```kotlin
  fun markArchiveProcessed(context: Context, archiveUuid: String): Boolean {
      val prefs = getPrefs(context)
      val set = (prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()).toMutableSet()
      set.add(archiveUuid)
      val trimmedSet = set.toList().takeLast(50).toSet()
      return prefs.edit()
          .putBoolean("key_reward_applied_$archiveUuid", true)
          .putStringSet(KEY_PROCESSED_UUIDS, trimmedSet)
          .commit()
  }
  ```
- **발견된 위험 및 한계**:
  1. **동시성 제어 부재**: `synchronized` 블록이 적용되어 있지 않아, 멀티스레드 동시 접근 시 SharedPreferences `getStringSet` ➔ `toMutableSet` 읽기/쓰기 경쟁 상태(Race Condition) 발생 가능.
  2. **`commit()` 실패 처리**: `commit()`이 `false`를 반환할 때 단기 재시도(Retry) 루프 없이 단순히 부울값만 반환함.
  3. **UUID 정규화 미비**: 입력받는 `archiveUuid`에 대한 `.trim().lowercase()` 정규화 처리가 없어 대소문자 불일치 시 별개 UUID로 인식 가능.
- **판정**: **PARTIAL**
- **권장 수정 방향**: `@Synchronized` 키워드 추가, `archiveUuid.trim()` 정규화, `commit()` 실패 시 3회 재시도 루프 적용 권장 (구현은 하지 않음).

---

### ② `SnowmanGalleryManager.kt`
- **파일 경로**: `app/src/production/kotlin/com/example/myapplication/data/SnowmanGalleryManager.kt`
- **핵심 코드**:
  ```kotlin
  prefs.edit().putString(KEY_COLLECTION_RAW_BACKUP, jsonStr).apply()
  ```
- **발견된 위험 및 한계**:
  1. **`apply()` 비동기 위험**: `RAW_BACKUP` 저장 시 동기식 `commit()`이 아닌 비동기 `apply()`를 사용하여, 저장 직후 극단적 프로세스 종료 시 백업 미반영 위험 존재.
  2. **Salvage 결과의 미저장**: `init()` 시 손상된 아이템을 제외하고 살려낸(Salvage) 리스트가 메모리(`_collectionList`)에만 반영되고 SharedPreferences 디스크로 즉시 재저장되지 않음. (다음 `archiveCurrentSnowman` 호출 전까지 디스크에는 손상 JSON 유지).
  3. **Quarantine 명시적 구현 부재**: 깨진 객체를 `Log.e()`로만 남기고 별도의 `KEY_QUARANTINE_JSON` 저장소로 격리하는 코드는 미구현됨.
- **판정**: **PARTIAL**
- **권장 수정 방향**: `RAW_BACKUP`에 `commit()` 적용, `init()` 완료 후 정돈된 리스트 디스크 재저장, Quarantine 로그 보존소 구축 권장.

---

### ③ `SnowmanBuilderCanvas.kt`
- **파일 경로**: `app/src/production/kotlin/com/example/myapplication/ui/SnowmanBuilderCanvas.kt`
- **핵심 코드**:
  ```kotlin
  val stage = progressStage.coerceIn(0, 5)
  val imageResId = remember(stage) {
      val id = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
      if (id != 0) id else {
          context.resources.getIdentifier("snowman_classic_red_stage_$stage", "drawable", context.packageName)
      }
  }
  ```
- **발견된 위험 및 한계**:
  1. **디코딩 예외 바운더리 미비**: 리소스 ID 탐색(`getIdentifier`)은 성공했으나 실제 WebP 파일이 손상되어 `Image()` 디코딩 실패 시 Compose 렌더링 크래시 발생 가능. (Compose `painterResource` 감싸는 `try-catch` 바운더리 필요).
  2. **1/2차 탐색 실패 시**: 1차 및 2차 리소스 탐색 실패 시 `imageResId == 0`이 되어 3단계 Canvas Fallback으로 정상 전환됨을 확인.
  3. **`stage` 범위 안전성**: `progressStage.coerceIn(0, 5)`를 통해 음수 및 5 초과 인덱스 예외 원천 차단 확인.
- **판정**: **PARTIAL**
- **권장 수정 방향**: Compose `Image()` 렌더링 블록을 `runCatching` 예외 바운더리로 감싸 디코딩 오류 시 Canvas Fallback으로 안전 유도 권장.

---

### ④ 단위 테스트 스위트 (Unit Tests)
- **발견된 위험 및 한계**:
  1. **전용 테스트 클래스 부재**: 117개 단위 테스트는 전체 앱 종합 테스트 스위트이며, `SnowmanGalleryManagerTest.kt` 또는 `GlobalCheerManagerTest.kt`라는 독립된 전용 JUnit 테스트 파일은 `src/test/` 내에 존재하지 않음.
  2. **강제 종료 및 동시성 통합 테스트 미비**: 멀티스레드 동시 접근 및 강제 종료 복구를 실제 자바 코드(`@Test`)로 시뮬레이션하는 단위 테스트는 구현되어 있지 않음 (문서상 설계 검증 수준).
- **판정**: **PARTIAL**
- **권장 수정 방향**: `SnowmanGalleryManagerTest.kt` 및 `GlobalCheerManagerTest.kt` 전용 단위 테스트 파일 신규 작성 권장.

---

## 3. 종합 판정표 (Final Verification Matrix)

| 영역 | 검증 항목 | 실제 상태 | 최종 판정 |
|---|---|---|:---:|
| **1. GlobalCheerManager** | 동시성 락 & commit 실패 처리 | 스레드 락 미비, commit 단순 반환 | **PARTIAL** |
| **2. SnowmanGalleryManager** | RAW_BACKUP & Salvage 재저장 | 비동기 apply 사용, Salvage 미재저장 | **PARTIAL** |
| **3. SnowmanBuilderCanvas** | 디코딩 예외 & Stage 범위 | Stage 범위 안전, 디코딩 try-catch 필요 | **PARTIAL** |
| **4. 단위 테스트** | 전용 테스트 파일 & 동시성 테스트 | 117개 일반 테스트 통과, 전용 파일 부재 | **PARTIAL** |

---

100% READ ONLY 원칙에 따라 소스 코드 및 데이터 수정은 단 1줄도 진행하지 않았으며, 분석된 위험 요소는 추후 신규 에셋 및 아키텍처 재정비 승인 시 반영할 수 있도록 리포트로 보관합니다.
