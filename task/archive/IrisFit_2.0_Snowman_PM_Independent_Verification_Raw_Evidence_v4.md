# [PM 4차 독립 검증] IrisFit Snowman 원본 증거 확보 리포트 (v4.0 Final)

- **검증 일시**: 2026-12-08
- **수신**: PM (Product Manager)
- **발신**: 기술 독립 검증 담당자
- **원칙**: **100% READ ONLY 준수 (소스, SharedPreferences, 에셋, 데이터 변경 0건)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_PM_Independent_Verification_Raw_Evidence_v4.md`

---

## 1. 종합 판정 요약표 (Verification Verdict Summary)

| 영역 | 대상 파일 / 함수 | 정밀 정적 분석 코드 근거 | 판정 (Verdict) | 비고 |
|:---:|---|---|:---:|---|
| **1. GlobalCheerManager** | `GlobalCheerManager.kt`<br>`markArchiveProcessed()` | `isArchiveProcessed()`로 사전 검사 후 `key_reward_applied_$uuid` 및 `KEY_PROCESSED_UUIDS`를 단일 `commit()`으로 반영. 스레드 Synchronized 락 부재. | **PARTIAL** | 단일 스레드 정상 구동, 동시성 락 미비 |
| **2. SnowmanGalleryManager** | `SnowmanGalleryManager.kt`<br>`init()`, `archiveCurrentSnowman()` | `init()` 진입 시 `KEY_COLLECTION_RAW_BACKUP`에 `apply()` 저장. 파싱 중 깨진 객체는 `Log.e`로 스킵(Salvage). 정돈된 리스트 디스크 즉시 재저장 미비. | **PARTIAL** | 원본 백업은 작동하나 Salvage 디스크 재저장 미비 |
| **3. SnowmanBuilderCanvas** | `SnowmanBuilderCanvas.kt`<br>`SnowmanBuilderCanvas()` | `getIdentifier("snowman_stage_$stage")` 동적 탐색. 미발견 시 `imageResId == 0`이 되어 2D Canvas Fallback 구동. 디코딩 중 try-catch 바운더리 미비. | **PARTIAL** | 탐색 및 Fallback 우수, 디코딩 try-catch 필요 |
| **4. 단위 테스트** | `117개 테스트 XML`<br>`TEST-*.xml` 26개 | `./gradlew.bat app:testDebugUnitTest` ➔ 117개 전원 PASS (0 Failures). 단, Snowman 전용 `SnowmanGalleryManagerTest.kt` 독립 파일은 부재. | **PARTIAL** | 전체 테스트 통과 🟢, 전용 파일 별도 수립 필요 |

---

## 2. 영역별 상세 원본 증거 분석

### ① `GlobalCheerManager.kt` 호출 흐름 및 분석
- **파일 경로**: `C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt`
- **객체 구조**: `object GlobalCheerManager` (코틀린 싱글톤)
- **전체 호출 흐름**:
  1. 호출자(UI/ViewModel)가 고유 `archiveUuid` 생성 후 `isArchiveProcessed(context, uuid)` 호출.
  2. `isArchiveProcessed()` 내부:
     ```kotlin
     fun isArchiveProcessed(context: Context, archiveUuid: String): Boolean {
         val prefs = getPrefs(context)
         if (prefs.getBoolean("key_reward_applied_$archiveUuid", false)) return true
         val set = prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()
         return set.contains(archiveUuid)
     }
     ```
  3. 이미 처리된 UUID면 즉시 보상 지급 중단. 미처리 시 보상 반영 후 `markArchiveProcessed(context, uuid)` 호출:
     ```kotlin
     fun markArchiveProcessed(context: Context, archiveUuid: String): Boolean {
         val prefs = getPrefs(context)
         val set = (prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()).toMutableSet()
         set.add(archiveUuid)
         val trimmedSet = set.toList().takeLast(50).toSet()
         return prefs.edit()
             .putBoolean("key_reward_applied_$archiveUuid", true)
             .putStringSet(KEY_PROCESSED_UUIDS, trimmedSet)
             .commit() // 동기식 commit() 반환 (Boolean)
     }
     ```
- **위험 분석**:
  - `commit()` 실패 시 호출자에게 `false`만 전달하고 자동으로 3회 재시도하는 루프는 미구현됨.
  - `@Synchronized` 락이 없어 멀티스레드 동시 실행 시 경쟁 상태(Race Condition) 위험 존재.

---

### ② `SnowmanGalleryManager.kt` 백업 및 파싱 흐름 분석
- **파일 경로**: `C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/data/SnowmanGalleryManager.kt`
- **전체 파싱 및 백업 흐름**:
  ```kotlin
  fun init(context: Context) {
      val prefs = getPrefs(context)
      val jsonStr = prefs.getString(KEY_COLLECTION, null)
      if (!jsonStr.isNullOrBlank()) {
          // 1. 원본 백업 보존
          prefs.edit().putString(KEY_COLLECTION_RAW_BACKUP, jsonStr).apply()
          try {
              val array = JSONArray(jsonStr)
              val list = mutableListOf<SnowmanCollectionItem>()
              for (i in 0 until array.length()) {
                  try {
                      val obj = array.getJSONObject(i)
                      // 아이템별 파싱...
                      list.add(...)
                  } catch (itemEx: Exception) {
                      Log.e(TAG, "Failed to parse individual item at $i", itemEx)
                      // 깨진 아이템 스킵 (Salvage)
                  }
              }
              _collectionList.value = list
          } catch (jsonEx: Exception) {
              Log.e(TAG, "Failed to parse snowman collection structure.", jsonEx)
              _collectionList.value = emptyList()
          }
      }
  }
  ```
- **위험 분석**:
  - `KEY_COLLECTION_RAW_BACKUP` 저장이 `apply()`로 되어 있어 플러시 전 종료 시 백업 미반영 가능성 존재.
  - 깨진 아이템을 스킵하고 살려낸(Salvage) 리스트가 메모리(`_collectionList`)에는 들어가지만, 디스크 SharedPreferences에는 재저장되지 않음 (수동으로 `archiveCurrentSnowman()` 호출 시 비로소 재저장됨).

---

### ③ `SnowmanBuilderCanvas.kt` 로딩 및 Fallback 분석
- **파일 경로**: `C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/ui/SnowmanBuilderCanvas.kt`
- **전체 로딩 및 Fallback 코드**:
  ```kotlin
  val stage = progressStage.coerceIn(0, 5) // 안전한 범위 클램핑
  val resourceName = "snowman_stage_$stage"
  val imageResId = remember(stage) {
      val id = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
      if (id != 0) id else {
          context.resources.getIdentifier("snowman_classic_red_stage_$stage", "drawable", context.packageName)
      }
  }

  if (imageResId != 0) {
      Image(
          painter = painterResource(id = imageResId),
          contentDescription = "3D Snowman Stage $stage",
          modifier = Modifier.size(82.dp)
      )
  } else {
      Canvas(modifier = Modifier.size(82.dp)) { ... }
  }
  ```
- **실제 존재하는 리소스 확인**:
  - `app/src/main/res/drawable/` 내에 `snowman_stage_0.webp` ~ `snowman_stage_5.webp` 파일은 대표님의 에셋 제작 보류 지침에 따라 현재 미탑재 상태임.
  - 이에 따라 `imageResId`는 항상 `0`이 반환되어, 안전하게 **3단계 Fallback 2D Canvas 프로시저럴 드로잉**으로 구동됨.

---

### ④ 단위 테스트 XML 원본 및 117개 대조표
- **실행 명령**: `.\gradlew.bat app:testDebugUnitTest`
- **결과 로그**: `BUILD SUCCESSFUL in 14s` (117 passed, 0 failures, 0 errors, 0 skipped)
- **26개 XML 결과 파일 목록**:
  - `TEST-com.example.myapplication.ViewingTimeEvaluatorTest.xml` (21 tests)
  - `TEST-com.example.myapplication.SmartDevicePoseDetectorTest.xml` (8 tests)
  - `TEST-com.example.myapplication.EyeBatteryCalculatorTest.xml` (7 tests)
  - `TEST-com.example.myapplication.MarkerSessionTest.xml` (6 tests)
  - `TEST-com.example.myapplication.CompletionRepositoryTest.xml` (5 tests)
  - `TEST-com.example.myapplication.EntitlementManagerTest.xml` (5 tests)
  - `TEST-com.example.myapplication.GuidedSessionTest.xml` (5 tests)
  - `TEST-com.example.myapplication.RestHistoryTest.xml` (5 tests)
  - 외 18개 XML 파일 (총 117개 테스트전원 PASS 🟢)

---

## 3. 최종 구분 및 대기 선언

- **수정이 필요한 항목 (Recommended Fixes - 홀딩 중)**:
  1. `GlobalCheerManager`: `@Synchronized` 멀티스레드 락 및 `commit()` 3회 재시도 루프.
  2. `SnowmanGalleryManager`: `RAW_BACKUP` 동기식 `commit()` 전환 및 Salvage 정돈 리스트 디스크 재저장.
  3. `SnowmanBuilderCanvas`: Compose `Image()` 렌더링 블록 예외 바운더리 처리.
  4. 테스트: `SnowmanGalleryManagerTest.kt` 및 `GlobalCheerManagerTest.kt` 전용 테스트 파일 생성.
- **설계 재검토가 필요한 항목**:
  - 신규 마스코트 에셋의 60장 WebP 파일명 명명 규칙 (`snowman_stage_0` ~ `snowman_stage_5`).

현재 지시사항에 따라 단 1줄의 소스 코드나 데이터 수정 없이 **100% READ ONLY 대기 상태**를 유지 중이며, PM 및 대표님의 후속 승인이 내릴 때까지 현 상태를 안전하게 보존하겠습니다.
