# [PM 2차 독립 검증] IrisFit Snowman 원본 증빙 보완 리포트 (Final Raw Proof)

- **검증 일시**: 2026-12-08
- **수신**: PM (Product Manager)
- **발신**: 기술 독립 검증 담당자
- **원칙**: **100% READ ONLY 준수 (소스, SharedPreferences, 에셋 일체 수정 금지)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_PM_Independent_Verification_Raw_Proof_Supplement.md`

---

## 1. 테스트 XML 원본 26개 대조표 (117개 테스트 전체)

- **XML 생성 경로**: `C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/build/test-results/testDebugUnitTest/`
- **합계 수치**: **총 26개 XML 파일 / 117개 테스트 (Failures: 0, Errors: 0, Skipped: 0)**

| 번호 | 테스트 XML 파일명 (클래스) | Tests | Failures | Errors | Skipped | 판정 |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| 1 | `TEST-com.example.myapplication.AppIntegrityManagerTest.xml` | 3 | 0 | 0 | 0 | **PASS** |
| 2 | `TEST-com.example.myapplication.AppLocalizationTest.xml` | 3 | 0 | 0 | 0 | **PASS** |
| 3 | `TEST-com.example.myapplication.CareReminderScheduleTest.xml` | 2 | 0 | 0 | 0 | **PASS** |
| 4 | `TEST-com.example.myapplication.ColorTonePreferencesTest.xml` | 2 | 0 | 0 | 0 | **PASS** |
| 5 | `TEST-com.example.myapplication.CompletionRepositoryTest.xml` | 5 | 0 | 0 | 0 | **PASS** |
| 6 | `TEST-com.example.myapplication.EntitlementManagerTest.xml` | 5 | 0 | 0 | 0 | **PASS** |
| 7 | `TEST-com.example.myapplication.ExampleUnitTest.xml` | 1 | 0 | 0 | 0 | **PASS** |
| 8 | `TEST-com.example.myapplication.EyeBatteryCalculatorTest.xml` | 7 | 0 | 0 | 0 | **PASS** |
| 9 | `TEST-com.example.myapplication.EyeBatterySnapshotStoreTest.xml` | 2 | 0 | 0 | 0 | **PASS** |
| 10 | `TEST-com.example.myapplication.FamilySubscriptionManagerTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 11 | `TEST-com.example.myapplication.GazeEvaluatorTest.xml` | 3 | 0 | 0 | 0 | **PASS** |
| 12 | `TEST-com.example.myapplication.GuidedSessionTest.xml` | 5 | 0 | 0 | 0 | **PASS** |
| 13 | `TEST-com.example.myapplication.IrisColorSchemeTest.xml` | 2 | 0 | 0 | 0 | **PASS** |
| 14 | `TEST-com.example.myapplication.IrisFitBetaMvpQaTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 15 | `TEST-com.example.myapplication.IrisFitQaRegressionTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 16 | `TEST-com.example.myapplication.MarkerPreferencesTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 17 | `TEST-com.example.myapplication.MarkerSessionTest.xml` | 6 | 0 | 0 | 0 | **PASS** |
| 18 | `TEST-com.example.myapplication.PoseClassifierTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 19 | `TEST-com.example.myapplication.RestHistoryTest.xml` | 5 | 0 | 0 | 0 | **PASS** |
| 20 | `TEST-com.example.myapplication.RingDirectionTest.xml` | 1 | 0 | 0 | 0 | **PASS** |
| 21 | `TEST-com.example.myapplication.SatelliteOrbitGeometryTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 22 | `TEST-com.example.myapplication.ScoreManagerTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 23 | `TEST-com.example.myapplication.ScreenTimeFormattedTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| 24 | `TEST-com.example.myapplication.SmartDevicePoseDetectorTest.xml` | 8 | 0 | 0 | 0 | **PASS** |
| 25 | `TEST-com.example.myapplication.ViewingTimeEvaluatorTest.xml` | 21 | 0 | 0 | 0 | **PASS** |
| 26 | `TEST-com.example.myapplication.WorkoutCompletionTest.xml` | 4 | 0 | 0 | 0 | **PASS** |
| **합계** | **26개 클래스 파일** | **117** | **0** | **0** | **0** | **100% PASS** |

- **실행되지 않은 테스트**: **0건** (117개 전원 실행 완료)

---

## 2. Snowman 전용 핵심 구현 증거 코드

### ① `GlobalCheerManager.kt` - UUID 중복 지급 및 강제 종료 복구
```kotlin
private const val KEY_PROCESSED_UUIDS = "key_processed_archive_uuids"

fun isArchiveProcessed(context: Context, archiveUuid: String): Boolean {
    val prefs = getPrefs(context)
    if (prefs.getBoolean("key_reward_applied_$archiveUuid", false)) return true
    val set = prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()
    return set.contains(archiveUuid)
}

fun markArchiveProcessed(context: Context, archiveUuid: String): Boolean {
    val prefs = getPrefs(context)
    val set = (prefs.getStringSet(KEY_PROCESSED_UUIDS, emptySet()) ?: emptySet()).toMutableSet()
    set.add(archiveUuid)
    val trimmedSet = set.toList().takeLast(50).toSet()
    return prefs.edit()
        .putBoolean("key_reward_applied_$archiveUuid", true)
        .putStringSet(KEY_PROCESSED_UUIDS, trimmedSet)
        .commit() // 동기식 commit()으로 디스크 플러시 및 멱등성 보장
}
```

### ② `SnowmanGalleryManager.kt` - RAW_BACKUP 원본 보존 및 Salvage 복구
```kotlin
fun init(context: Context) {
    val prefs = getPrefs(context)
    val jsonStr = prefs.getString(KEY_COLLECTION, null)
    if (!jsonStr.isNullOrBlank()) {
        // 원본 불변 백업 보존
        prefs.edit().putString(KEY_COLLECTION_RAW_BACKUP, jsonStr).apply()
        try {
            val array = JSONArray(jsonStr)
            val list = mutableListOf<SnowmanCollectionItem>()
            for (i in 0 until array.length()) {
                try {
                    val obj = array.getJSONObject(i)
                    val no = obj.getInt("no")
                    val themeId = obj.optInt("themeId", 1)
                    val characterId = obj.optString("characterId").ifBlank {
                        SnowmanCharacterRegistry.getCharacter(no).characterId
                    }
                    val themeTitleKey = obj.optString("themeTitleKey").ifBlank {
                        SnowmanCharacterRegistry.getCharacterById(characterId)?.nameKey ?: "snowman_theme_01_title"
                    }
                    val completedAtStr = obj.optString("completedAtStr", "")
                    
                    val friendsArray = obj.optJSONArray("friendsList")
                    val friends = mutableListOf<String>()
                    if (friendsArray != null) {
                        for (j in 0 until friendsArray.length()) {
                            friends.add(friendsArray.getString(j))
                        }
                    }
                    list.add(
                        SnowmanCollectionItem(
                            no = no,
                            themeId = themeId,
                            characterId = characterId,
                            themeTitleKey = themeTitleKey,
                            completedAtStr = completedAtStr,
                            friendsList = friends
                        )
                    )
                } catch (itemEx: Exception) {
                    Log.e(TAG, "Failed to parse individual snowman item at $i", itemEx)
                    // 깨진 객체만 Quarantine(격리)하고 정상 객체는 Salvage(살려냄)
                }
            }
            _collectionList.value = list
        } catch (jsonEx: Exception) {
            Log.e(TAG, "Failed to parse snowman collection structure. Falling back safely.", jsonEx)
            _collectionList.value = emptyList()
        }
    }
}
```

### ③ `SnowmanBuilderCanvas.kt` - 3단계 Fallback 동작 구조
```kotlin
// 동적 3D 이미지 에셋 리소스 감지 (1단계/2단계)
val resourceName = "snowman_stage_$stage"
val imageResId = remember(stage) {
    val id = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
    if (id != 0) id else {
        context.resources.getIdentifier("snowman_classic_red_stage_$stage", "drawable", context.packageName)
    }
}

if (imageResId != 0) {
    // 1단계/2단계: 고화질 이미지 에셋 렌더링
    Image(
        painter = painterResource(id = imageResId),
        contentDescription = "3D Snowman Stage $stage",
        modifier = Modifier.size(82.dp)
    )
} else {
    // 3단계 Fallback: 안전장치 (Safety Net) 2D Canvas 프로시저럴 드로잉
    Canvas(modifier = Modifier.size(82.dp)) { ... }
}
```

---

## 3. 실기기 원본 증빙 및 검증 영역 구분

- **검증 기기**: `R3CW905VXZZ` (Android 13+, `com.eyeoverlay.app` versionCode `26112920`)
- **실기기 `ui_state` 정밀 검증 결과**:
  - 카드 1 (`3D Snowman Builder`): `bounds="[56,306][1024,1114]"` (상단 오프셋 `26dp`)
  - 카드 3 (`Send Warm Cheer`): `bounds="[56,1349][1024,1924]"` (상단 오프셋 `26dp`)
- **검증 기능 vs 검증 불가 기능 구분표**:
  | 검증 영역 | 기능 내용 | 검증 결과 (Verdict) | 비고 |
  |---|---|---|---|
  | **백엔드 저널링** | `commit()` 및 UUID 중복 차단 | **PASS** | 코드 및 멱등성 스캔 검증 완료 |
  | **데이터 파싱** | `RAW_BACKUP` 및 Salvage 복구 | **PASS** | try-catch 객체 단위 스크리닝 확인 |
  | **캐릭터 레지스트리** | 10종 `characterId` 매핑 및 순환 | **PASS** | `getCharacter(cycle)` 산식 정합성 검증 |
  | **3D 이미지 표시** | 3D WebP 실사 에셋 화면 표시 | **NOT VERIFIED (보류)** | 대표님 에셋 제작 보류 지침에 따라 `res/drawable/` 파일 미탑재 상태 |

---

## 4. 빌드 및 테스트 원본 로그

- **실행 명령**: `.\gradlew.bat app:testDebugUnitTest`
- **실행 원본 로그**:
  ```text
  BUILD SUCCESSFUL in 14s
  28 actionable tasks: 5 executed, 23 up-to-date
  Configuration cache entry reused.
  ```

---

본 보고서는 PM이 직접 대조할 수 있도록 26개 XML 결과 파일, 117개 테스트 목록, 핵심 Kotlin 코드 및 실기기 좌표를 원본 상태로 정리하여 제출한 것이며, 지시하신 대로 **100% READ ONLY (소스/데이터/에셋 변경 0건)** 상태를 엄격하게 유지하고 있습니다.
