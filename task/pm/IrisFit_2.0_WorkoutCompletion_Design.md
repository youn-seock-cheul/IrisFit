# [Step 3 설계 보완 보고서] WorkoutCompletion 및 GuidedSessionViewModel 장애 주입 논리 정정서

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: Mock Storage 장애 주입 논리 오류 정정, 기대 결과표 재작성, `confirm()` vs `completeWorkout()` 저장 경로 정밀 대조
- **기준 커밋**: `4c8e406fb3a46165d56518fb9e25c4a823994eec` (READ ONLY 100% 보존)
- **문서 위치**: `task/pm/IrisFit_2.0_WorkoutCompletion_Design.md`

---

## 1. Mock Storage 장애 주입 논리 정정 및 TestStorage 설계

### ① 이전 설계의 논리적 모순 자인 (PM 지적 전면 수용)
- **이전 오류**: 기존 `TestCompletionStorage`는 `failWrite = true`만 제공하여 쓰기 실패 시 예외를 던졌으나, `read()`는 항상 정상 문자열을 반환하였습니다.
- **모순 지적**: `clearAll()`의 실패 분기에서 `read()`가 정상 성공하게 되면, `markerReadResult.isSuccess == true` 및 `repoRecordsResult.isSuccess == true`가 되어 `preferencesLoaded = true`, `recordsReady = true`가 덮어씌워지게 됩니다. 그럼에도 불구하고 이전 보고서에서 `preferencesLoaded = false`, `recordsReady = false`를 기대값으로 적었던 것은 **장애 주입 코드와 기대 결과가 정면 충돌하는 명백한 논리 오류**였습니다.

### ② 정정된 `TestCompletionStorage` 설계 (읽기/쓰기 장애 독립 제어)
```kotlin
class TestCompletionStorage(
    var text: String = "",
    var failWrite: Boolean = false,
    var failRead: Boolean = false
) : CompletionStorage {
    override fun read(): String {
        if (failRead) throw IllegalStateException("Simulated Disk Read Failure")
        return text
    }

    override fun write(value: String): Boolean {
        if (failWrite) throw IllegalStateException("Simulated Disk Write Failure")
        text = value
        return true
    }
}
```

---

## 2. 프로덕션 생성자 및 저장소 주입 구조 실측 조사 (READ ONLY)

### ① 현재 `GuidedSessionViewModel` 생성자 선언 원문 (`GuidedSessionViewModel.kt` 30~38행)
```kotlin
class GuidedSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val session = GuidedSession(SystemClock::elapsedRealtime) { UUID.randomUUID().toString() }
    private val repository = FileCompletionStorage.repository(application)
    private val markerPreferences = MarkerPreferences(FileCompletionStorage(application, "marker_preferences_v1.txt"))
```
- **실측 결과**: 현재 프로덕션 소스는 `application: Application` 단일 생성자만 갖고 있으며, `repository`와 `markerPreferences`를 내부에서 직접 생성을 전담하는 강한 결합(Hard Dependency) 구조입니다.

### ② 테스트 주입을 위한 보조 생성자 설계 (프로덕션 호환)
```kotlin
class GuidedSessionViewModel internal constructor(
    application: Application,
    private val repositoryOverride: CompletionRepository?,
    private val markerPreferencesOverride: MarkerPreferences?
) : AndroidViewModel(application) {

    // 기존 프로덕션 호출부 100% 호환 보존
    constructor(application: Application) : this(application, null, null)

    private val repository = repositoryOverride ?: FileCompletionStorage.repository(application)
    private val markerPreferences = markerPreferencesOverride ?: MarkerPreferences(FileCompletionStorage(application, "marker_preferences_v1.txt"))
}
```

---

## 3. 정정된 장애 시나리오 기대 결과표 (Actual Code Tracing)

### ① 시나리오 A: Repository 삭제 성공 (`failWrite=false`) + Marker 삭제 실패 (`failWrite=true`, 재조회 `failRead=true`)

| 항목 | 호출 전 | 장애 조건 | 실제 코드 흐름 기준 호출 후 기대값 |
|---|---|---|---|
| `records` | `[Record1]` | Repository 삭제 성공 및 재조회 성공 | `emptyList()` |
| `savedMarker` | `Marker(3,3)` | Marker 삭제 실패 및 재조회 `failRead=true` 예외 | `Marker(3,3)` (기존 디스크 원본 보존) |
| `recordsReady` | `true` | Repository 재조회 `isSuccess == true` | `true` |
| `preferencesLoaded` | `true` | Marker 재조회 `isFailure == true` | **`false`** (I/O 실패로 미확인 상태 명시) |
| `error` | `null` | 삭제 작업 처리 실패 | `"records_delete_failed"` |
| `busy` | `false` ➔ `true` | `finally` 블록 통과 | **`false`** |

---

### ② 시나리오 B: Repository 삭제 실패 (`failWrite=true`, 재조회 `failRead=true`) + Marker 삭제 성공 (`failWrite=false`)

| 항목 | 호출 전 | 장애 조건 | 실제 코드 흐름 기준 호출 후 기대값 |
|---|---|---|---|
| `records` | `[Record1]` | Repository 삭제 실패 및 재조회 `failRead=true` 예외 | `[Record1]` (기존 디스크 레코드 원본 보존) |
| `savedMarker` | `Marker(3,3)` | Marker 삭제 성공 및 재조회 `mark == null` | `null` |
| `recordsReady` | `true` | Repository 재조회 `isFailure == true` | **`false`** (I/O 실패로 미확인 상태 명시) |
| `preferencesLoaded` | `true` | Marker 재조회 `isSuccess == true` & `mark == null` | **`true`** |
| `markerSpeedStep` | `3` | Marker 삭제 입증 | **`4`** (기본값 복원) |
| `markerRangeStep` | `3` | Marker 삭제 입증 | **`4`** (기본값 복원) |
| `error` | `null` | 삭제 작업 처리 실패 | `"records_delete_failed"` |
| `busy` | `false` ➔ `true` | `finally` 블록 통과 | **`false`** |

---

## 4. 운동 완료 저장 경로 정밀 대조 (`confirm` vs `completeWorkout`)

실제 프로덕션 소스 `GuidedSessionViewModel.kt` 내에는 운동/휴식 저장을 다루는 2가지 호출 경로가 존재하며, 후속 예외 처리 방식에 차이가 있음을 실측하여 대조 보고합니다.

| 분류 | 경로 1: `confirm()` (휴식 세션 저장) | 경로 2: `completeWorkout()` (훈련 세션 저장) |
|---|---|---|
| **저장 대상** | `routineId = "screen_rest"` | `routineId = "eye_gym"` 또는 `"smooth_pursuit"` |
| **저장 로직** | `repository.save(record)` 직접 호출 | `workoutCompletion.save(...)` 경유 |
| **위젯 예외 격리 여부** | **미격리 (위험 🔴)**<br>`updateWidget1()`이 `try` 블록 내부에 보호 없이 노출됨. 위젯 실패 시 `catch`로 전파되어 `workout_save_failed` 세팅됨. | **격리 완비 (안전 🟢)**<br>`updateWidget1()` 및 `onSuccess()` 콜백이 내부 별도 `try-catch`로 포착되므로 위젯 예외 시에도 저장 성공(`workoutSaved=true`) 유지됨. |
| **수선 필요성** | `confirm()` 내의 `updateWidget1()` 호출부도 내부 `try-catch`로 격리 보호하는 수선 필요. | 현재 상태로 안전함. |

---

## 5. 작업 보존 선언

- **기준 커밋**: `4c8e406fb3a46165d56518fb9e25c4a823994eec` (보존 🟢)
- **소스 변경**: 프로덕션 및 테스트 소스 코드 수정 0건 (Zero Diff 보존).
- **대기 상태**: 본 보고서 제출 후, PM 검토 및 대표님의 명시적 구현 착수 승인이 내릴 때까지 소스 코드 수정을 일절 진행하지 않고 대기하겠습니다. 감사드립니다.
