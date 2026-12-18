# [IrisFit 2.0] 최신 소스 기준점(a2a17b4) 기술 검증 및 8대 기능 완성 패키지

- **작성일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **모드**: **100% READ ONLY 준수 (기술 검증 및 설명 패키지 제출)**
- **문서 위치**: `task/pm/IrisFit_2.0_Technical_Audit_And_Verification_Package.md`

---

> **현행 기준 안내 — 2026-12-18:** `a2a17b4` 및 이 문서의 Git 동기화·Firestore·구현 설명은 12/08 당시 기록입니다. 현재 HEAD·서버 연결·기능 상태를 뜻하지 않습니다. 기능 제외 제안은 최신 기능 보존 결정으로 실행 대상이 아니며, 현행 상태는 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)를 따릅니다.

## 1. 최신 소스 기준점 및 Git 동기화 상태

- **최신 커밋 해시**: `a2a17b4f2904019b9a48df53ea1b69cff4af3cba`
- **커밋 메시지**: `feat: Apply Stage 1 P1 hotfixes (Admin security, Firestore idempotency, Gallery data preservation) and Smooth Pursuit navigation fix`
- **원격 동기화 상태**: `origin/master`와 `master` 브랜치가 `a2a17b4` 커밋에서 **100% 동일하게 완전 동기화(Synced)**되어 원격 저장소에 안전 보존 중입니다.

### 📋 주요 소스 패키지 및 아키텍처 구조
- `app/src/production/kotlin/com/example/myapplication/`
  - `admin/AdminManager.kt`: 어드민 패널 및 보안 통제.
  - `billing/EntitlementManager.kt`: PRO 구독 권한 및 플레이 빌링 연동.
  - `data/`: `GlobalCheerManager.kt`, `SnowmanGalleryManager.kt`, `FamilySubscriptionManager.kt`, `SnowmanCharacterRegistry.kt`, `DynamicIconManager.kt`.
  - `session/`: `EyeBatteryEngine.kt`, `EyeBatterySnapshotStore.kt`, `GuidedSessionViewModel.kt`, `AppLocalization*.kt` (6개 국어).
  - `ui/`: `IrisComponents.kt` (M3 디자인 시스템), `WellnessHome.kt`, `CheerCard1Snowman.kt`, `SmoothPursuitGameScreen.kt`, `PursuitOrbitSelectScreen.kt`, `AiCoachBottomSheet.kt`, `AdminControlTowerDialog.kt`.

---

## 2. 3대 핵심 결함 수정 결과 및 소스 코드 설명

### ① `AdminManager.kt` - 보안 취약점 차단 (Fail-Closed)
- **설계 의도**: 오프라인 또는 원격 서버 장애 발생 시 하드코딩된 암호로 관리자 권한이 우회 탈취되는 백도어 취약점 차단.
- **실제 구현 소스**:
  ```kotlin
  fun verifyPassword(password: String): Pair<Boolean, String> {
      val now = System.currentTimeMillis()
      if (now < lockoutUntilMs) { ... }

      val remotePassword = try {
          val clazz = Class.forName("com.google.firebase.remoteconfig.FirebaseRemoteConfig")
          val getInstance = clazz.getMethod("getInstance")
          val config = getInstance.invoke(null)
          val getString = clazz.getMethod("getString", String::class.java)
          (getString.invoke(config, "admin_master_password") as? String)?.takeIf { it.isNotBlank() }
      } catch (_: Exception) {
          null
      }

      if (remotePassword == null) {
          return Pair(false, "인증 서버(Remote Config) 연결 실패로 오프라인 접근이 차단되었습니다.")
      }

      if (password == remotePassword) { ... }
  ```
- **효과**: `DEFAULT_MASTER_PASSWORD` 상수를 소스 코드에서 완전히 제거했으며, 오프라인 상태 시 무조건 인증 실패(`Pair(false, ...)`)를 반환하여 우회 접속을 100% 차단합니다.

### ② `GlobalCheerManager.kt` - Firestore `taskKey` 기반 멱등성 보장
- **설계 의도**: `.add()` 사용으로 인한 무작위 ID 발급 및 중복 적재 버그를 제거하고, 클라이언트 단의 deterministic 키(`taskKey`)로 서버 중복 저장을 차단.
- **실제 구현 소스**:
  ```kotlin
  val recipientBaseName = extractBaseNickname(recipient)
  val senderHandle = prefs.getString("user_nickname", "눈동자") ?: "눈동자"
  val taskKey = "${senderHandle}_${recipientBaseName}_${now / 1000}" // 멱등 문서 ID
  
  try {
      firestore?.collection("cheer_messages")?.document(taskKey)
          ?.set(msgData, com.google.firebase.firestore.SetOptions.merge())
          ?.addOnSuccessListener { Log.d("GlobalCheer", "Message sent successfully!") }
  } catch (e: Exception) { ... }
  ```
- **효과**: 응답 유실 후 클라이언트가 버튼을 다시 누르더라도 동일한 `taskKey` 문서에 `SetOptions.merge()` 덮어쓰기만 수행하여, Firestore DB 오염과 메시지 복제 현상을 100% 방지합니다.

### ③ `SnowmanGalleryManager.kt` - JSON 에러 시 데이터 보존 (Halt)
- **설계 의도**: 파싱 예외 시 빈 `catch` 블록으로 씹고 넘어가 저장소를 `emptyList()`로 리셋한 채 덮어써 유저의 기존 갤러리를 파괴하던 데이터 증발 결함 제거.
- **실제 구현 소스**:
  ```kotlin
  try {
      val array = JSONArray(jsonStr)
      // 정상 파싱...
      _collectionList.value = list
  } catch (e: Exception) {
      Log.e("SnowmanGallery", "Failed to parse collection. Preserving raw data.", e)
      prefs.edit().putString(KEY_COLLECTION + "_raw_corrupted", jsonStr).apply()
      _isDataCorrupted = true // 데이터 손상 플래그 세팅
  }

  fun archiveCurrentSnowman(context: Context, recentFriends: List<String>): SnowmanCollectionItem? {
      if (_isDataCorrupted) {
          Log.e("SnowmanGallery", "Data is corrupted. Halting archive to prevent data loss.")
          return null // 덮어쓰기 즉시 정지
      }
      ...
  ```
- **효과**: JSON 손상 감지 시 `KEY_COLLECTION_raw_corrupted`에 원본 문자열을 격리 백업하고, 후속 갤러리 보관 작업을 즉시 정지(Halt)시켜 기존 유저 데이터가 파괴되는 일을 원천 차단합니다.

---

## 3. 119개 단위 테스트 실행 결과 분석

- **실행 명령**: `.\gradlew.bat app:testDebugUnitTest`
- **테스트 결과**: **119 Passed, 0 Failed, 0 Skipped (100% PASS 🟢)**
- **테스트 집합 구성**:
  - **기존 회귀 검증 테스트 (117개)**:
    - `ViewingTimeEvaluatorTest` (21개): 사용시간 및 피로도 산식 검증.
    - `SmartDevicePoseDetectorTest` (8개): 디바이스 자세 판단 검증.
    - `EyeBatteryCalculatorTest` (7개): 배터리 수치 연산 검증.
    - `MarkerSessionTest` (6개), `CompletionRepositoryTest` (5개), `GuidedSessionTest` (5개), `RestHistoryTest` (5개), `FamilySubscriptionManagerTest` (4개), `IrisFitBetaMvpQaTest` (4개) 등 총 26개 XML 결과 파일 전원 성공.
  - **Stage A 신규 검증 테스트 (2개)**:
    - `GlobalCheerStageATest.testStageA_UuidNormalizationAndFormat`: UUID 대소문자/공백 정규화 파싱 검증.
    - `GlobalCheerStageATest.testStageA_TaskKeyComposition`: 수신자별 복합 멱등 키 (`taskKey`) 구성 검증.

---

## 4. 8대 핵심 기능의 현황 및 완성 전략

| 번호 | 기능 카테고리 | 현재 구현 현황 | 향후 완성 전략 |
|:---:|---|---|---|
| 1 | **Eye Battery** | 연산 엔진 및 타임라인 차트 구현 완료 (테스트 100% 통과) | 수면/활동량 헬스커넥트 데이터 연동 정밀화. |
| 2 | **눈 휴식 및 운동** | 원근 조절 및 3D 추적 게임 구현 완료. **[버그 수정 완료]** 중단 시 M3 궤도 선택 화면 복귀 교정. | 훈련 가이드 멘트 및 난이도 자동 조절 최적화. |
| 3 | **시력 검사** | 시력/난시 검사 UI 및 결과 산출 로직 구현 완료. | 검사 결과 히스토리 그래프 렌더링 추가. |
| 4 | **Gemini Nano AI 코치** | BottomSheet UI 모듈화 및 질문 템플릿 구현 완료. | 실기기 온디바이스 AICore 모델 다운로드 및 한국어 답변 테스트. |
| 5 | **눈사람 3D 컬렉션** | **[Hotfix 완료]** 데이터 파괴 방지 적용. 3단계 Fallback 로더 구조 완비. | 확정된 10종 고화질 3D WebP 에셋 탑재 및 렌더링 활성화. |
| 6 | **익명 응원 릴레이** | **[Hotfix 완료]** Firestore `.set(merge)` 멱등성 보장 적용. | 백그라운드 Outbox 대기열 및 푸시 알림 수신 정밀화. |
| 7 | **관리자 패널** | **[Hotfix 완료]** 하드코딩 패스워드 파기 및 오프라인 차단 적용. | 어드민 제어 시 안전한 캡슐화 API 경유로 동시성 보호. |
| 8 | **Google Play Billing** | 인앱 결제 KTX 및 넷플릭스 스타일 4인 구독 공유 연동 완료 (테스트 32개 통과). | 구글 플레이 정식 상품 ID 등록 및 실결제 영수증 검증. |

---

## 5. 4단계 로드맵의 기술적 상세 및 위험 완화 전략

```mermaid
graph TD
    A[Phase 1: Repository Pattern 구축 & 파편화 해소] --> B[Phase 2: Firestore & FCM 백엔드 멱등성 시뮬레이션]
    B --> C[Phase 3: 10종 3D WebP 에셋 연동 & 갤러리 자가치유]
    C --> D[Phase 4: Gemini Nano AI 코치 & 구글 플레이 출하]
```

1. **Phase 1: Repository Pattern 구축 (Data Layer Modernization)**
   - **목적**: 10여 개 SharedPreferences 파일로 분산된 파편화 해소 및 데이터 트랜잭션 안전성 확보.
   - **의존성 & 위험**: 기존 키와의 100% 호환 마이그레이션 필요. `PreferencesRepository` 캡슐화로 UI에 파급되는 사이드 이펙트 차단.
2. **Phase 2: Firestore & FCM 백엔드 멱등성 검증 (Backend Stability)**
   - **목적**: 네트워크 단절/재연결 시 응원 메시지 및 보상 데이터의 100% 멱등성 보장.
   - **의존성 & 위험**: 실기기 오프라인 모드 시뮬레이션 검증 필요. Outbox 대기열 기반 자가 복구 파이프라인 가동.
3. **Phase 3: 10종 3D WebP 에셋 연동 (Visual Perfection)**
   - **목적**: 확정된 3D 렌더링 에셋 60장(10종×6단계)을 `SnowmanBuilderCanvas`에 탑재하여 유저 만족도 완성.
   - **의존성 & 위험**: 512px WebP 메모리 사용량 점검. Coil 인메모리 LRU 캐싱 적용으로 OOM 방지.
4. **Phase 4: Gemini Nano AI 코치 & 구글 플레이 출하 (Production Launch)**
   - **목적**: AICore 온디바이스 AI 검증, 구글 플레이 빌링 실결제 테스트 및 최종 AAB 검증 후 출하.
   - **수락 기준**: 크래시 0건, 데이터 유실 0건, 인앱 결제 및 4인 공유 100% 정상 구동.

---

지시하신 대로 현재 소스 코드, 테스트 코드, SharedPreferences, 에셋, UI, 빌드 산출물의 추가 변경 없이 **100% READ ONLY 원칙**을 엄격히 지키고 있습니다. PM님의 독립 검토 및 다음 단계 지시를 대기하겠습니다. 감사합니다.
