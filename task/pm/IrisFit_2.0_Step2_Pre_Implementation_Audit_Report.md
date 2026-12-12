# [PM 추가 보완 지시 이행] Step 2 실제 코드 결함 수정 설계 및 기술 분석 보고서 (v6.0 Final Audit)

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: `commit()` 실패 시 SP 캐시 오염 진단, `EyeBatterySnapshot` 날짜 스탬프 결함 설계 보완, 메인 스레드 잠금 락 조사 및 8대 테스트 계획 수립
- **기준 커밋**: `936756acda79fda26b39378653aad22f34061f13` (HEAD of master)
- **모드**: **100% READ ONLY 준수 (소스, 데이터, 빌드, 리소스 추가 수정 0건 보류)**
- **문서 위치**: `task/pm/IrisFit_2.0_Step2_Pre_Implementation_Audit_Report.md`

---

## 1. `commit()` 실패 시 동일 프로세스 재조회 오염 방지 (비파괴적 설계안)

### ① 결함 인정
- `saveSnapshotAtomic()`에서 3회 `commit()`이 실패했을 때, 상위 `StateFlow`를 갱신하지 않고 넘어가더라도, 이어지는 `readToday()`가 **SharedPreferences(`prefs.getInt()`)를 직접 열어보게 되므로 오염된 인메모리 `mMap` 수치가 그대로 튀어나올 수 있는 심각한 결함**을 명확히 인정합니다.

### ② 수정 설계안 (In-Memory Discard Flag & Reload)
- `EyeBatteryRepository`에 `private var isDiskDesynced = false` 플래그를 도입합니다.
- `commit()`이 3회 모두 실패하여 `false`를 반환하면 `isDiskDesynced = true`로 세팅합니다.
- `readToday()`나 `isConfirmed()` 등 모든 조회(Read) 함수 진입 시, **`isDiskDesynced == true`인 경우 SharedPreferences 조회를 전면 차단**합니다.
- 조회가 차단된 경우, 오염된 캐시를 읽지 않고 `EyeBatterySnapshot(score = -1, screenTimeMinutes = 0, isConfirmed = false, snapshotDate = "")` 형태의 **'데이터 미확인 상태(Unverified)'**를 명시적으로 반환합니다. (절대 실제 점수 100%로 위장 반환하지 않음).
- 이후 프로세스 재시작(Cold Start) 시에만 플래그가 `false`로 리셋되어 온전한 디스크 실제 저장본을 새로 읽어옵니다.

---

## 2. 날짜 스탬프 (Date-Stamped) 결함 수정 설계안

### ① 결함 인정
- 기존 `EyeBatterySnapshot` 데이터 모델에 날짜(`snapshotDate`) 필드가 없어, `tryLock()` 실패 시 반환되는 `_currentSnapshotFlow.value`가 어제 데이터인지 오늘 데이터인지 구별 불가능한 논리적 공백을 인정합니다.

### ② 수정 설계안 (Date Validity Guard)
1. **모델 확장**:
   ```kotlin
   data class EyeBatterySnapshot(
       val score: Int,
       val screenTimeMinutes: Int,
       val isConfirmed: Boolean = false,
       val snapshotDate: String // "2026-12-08" (LocalDate)
   )
   ```
2. **`tryLock` 실패 시 판별 로직 추가 (`readToday`)**:
   ```kotlin
   } else { // tryLock 실패 (백그라운드 저장 중)
       val cached = _currentSnapshotFlow.value
       val todayStr = LocalDate.now().toString()
       if (cached != null && cached.snapshotDate == todayStr) {
           return cached
       } else {
           // 어제 데이터이거나 미확인 상태일 경우 100% 0분으로 위장하지 않음
           return EyeBatterySnapshot(score = -1, screenTimeMinutes = 0, isConfirmed = false, snapshotDate = todayStr)
       }
   }
   ```

---

## 3. 메인 스레드 락(Lock) 대기 및 `withLock` 호출 경로 전수 조사

### ① `UserPreferencesRepository` 및 기타 조회 연산 스레드 조사
| Repository 함수 | 실제 호출자 (Caller) | 호출 스레드 (Thread) | 락 대기 시 응답성 (Responsiveness) 위험도 |
|---|---|---|---|
| `init()` | `MainActivity.onCreate` (추정) | Main Thread | 초기화 시점 1회성 판독. `apply()` 없음. (낮음) |
| `getSelectedLanguage()` | `LanguageManager.wrapContext()` | Main / UI | `Activity.attachBaseContext`에서 호출됨. 설정 갱신 직후 락 대기 발생 가능. (중간) |
| `isHealthConnectEnabled()` | `GuidedSessionViewModel` | Main / IO | `refreshBattery` 코루틴 진입점. (낮음) |
| `getLastFatigueStatus()` | `GuidedSessionViewModel` | Main / IO | 피로도 계산 완료 후 상태 대조 시 호출. (낮음) |

### ② 응답성 보장 및 락 대기 최소화 설계
- `UserPreferencesRepository`의 언어/알림 설정 등은 잦은 비동기 I/O를 수반하지 않으며, `commit()` 자체도 메모리에서 즉결되므로 메인 스레드 락 대기 시간이 UI에 지장을 줄 만큼 길지 않다고 판단됩니다.
- "ANR 0%, 0ms 보장"과 같이 오해를 부를 수 있는 절대적 과장 표현을 전면 폐기하고, **"메인 스레드에서 락을 대기하되 I/O 블로킹이 없는 인메모리 연산으로 응답 지연을 방어한다"**로 기술적 입장을 조정합니다.

---

## 4. 8대 결함 검출 전용 유닛 테스트 설계

1. **`commit` 실패 후 동일 프로세스 재조회 방어**:
   - 검증 대상: `saveSnapshotAtomic` 및 `readToday`.
   - 검증 목표: 모킹된 SP에서 `commit` 실패 반환 시 `inMemoryDesyncFlag`가 켜져 `readToday`가 캐시된 80점 대신 -1(미확인)을 반환하는가?
2. **`commit` 실패 후 프로세스 재시작(Cold Start) 복원**:
   - 검증 대상: `EyeBatterySnapshotStore.readSnapshot`.
   - 검증 목표: SP 락 해제 후 새로 인스턴스화 시 이전의 디스크 영속 상태를 정상 반환하는가?
3. **`tryLock` 실패 시 메인 스레드 락 대기 방지**:
   - 검증 대상: `readToday`.
   - 검증 목표: 별도 스레드에서 `lock()`을 잡은 상태일 때, 메인 스레드의 `readToday()`가 대기 시간 없이 즉시 반환하는가?
4. **`tryLock` 실패 시 오래된 날짜 데이터 반환 차단**:
   - 검증 대상: `readToday`.
   - 검증 목표: Flow에 어제 날짜가 캐싱되어 있을 때 `tryLock` 실패 시, 어제 데이터 대신 `score = -1` 미확인 상태를 반환하는가?
5. **자정 날짜 전환과 저장 원자성**:
   - 검증 대상: `saveSnapshotAtomic`.
   - 검증 목표: 단일 `Editor` 안에 이전 날짜 `confirmed`와 신규 스냅샷이 동시에 담겨 저장되는가?
6. **동시 저장 충돌 방어**:
   - 검증 대상: `saveSnapshotAtomic`.
   - 검증 목표: 10개 코루틴 스레드 동시 진입 시 `@Synchronized` 락에 의해 순차적으로 커밋되는가?
7. **레거시 마이그레이션 호환성**:
   - 검증 대상: `migrateLegacyIfNeeded`.
   - 검증 목표: `snapshot_score` 등 단일 키 존재 시 날짜 키로 이관 후 삭제되며, 재호출 시 스킵되는가?
8. **`UserPreferences` 기존 키/타입/데이터 호환성**:
   - 검증 대상: `UserPreferencesRepository`.
   - 검증 목표: `iris_fit_language_pref` 키 명칭, 자료형, 기본값 변경 0건 여부 대조.

---

## 5. 작업 제한 및 READ ONLY 선언

지시하신 대로, 본 보고서는 **문제 원인 분석 및 수정 설계만을 위한 100% READ ONLY 문서**입니다. 소스 코드 추가 수정, 테스트 신규 작성, Git commit 및 push는 일절 진행하지 않고 보류(Hold) 상태를 철저히 지키고 있습니다. PM님의 독립 검증 및 별도 승인을 대기하겠습니다.
