# 📊 [IrisFit 2.0 PM 제출용] 선행 조사 정확성 확정 및 최종 실증 보완 보고서

> **문서 상태**: READ ONLY 전수 실증 검증 최종 완료 보고서 (PM 사전 검증 종결 제출)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_PM_Final_Verification_Report_2026-12-06.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제, Gradle 변경, Git commit/push 없이 100% READ ONLY 원칙 준수  

---

> **현행 기준 안내 — 2026-12-18:** 아래 테스트 개수, 커밋, `com.eyeoverlay.app` APK/AAB 및 검증 결론은 12/06 당시 증빙입니다. 현재 소스의 테스트 실행이나 Release 검증으로 간주하지 않습니다. 최신 기준은 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)입니다.

## 📌 1. 진행 이력 (Chronological Order & Timestamps)

| 연번 | 일시 | 원본 지시사항 및 주요 작업 | 실제 실행 시점 / 커밋 식별자 | 검증 상태 |
|---|---|---|---|---|
| **1** | 2026-11-20 | IrisFit Beta MVP 구현 완료 및 Health Connect, Eye Battery Engine 연결 | `commit 3efee13f7719` | [확인 완료] |
| **2** | 2026-11-30 | 3D 눈사람 아트토이 갤러리, FCM, 유예 기간 스케줄러 구현 | `commit 96b18fb3e54b` | [확인 완료] |
| **3** | 2026-12-02 | Gym & Pursuit 모드 벡터 아이콘 교체 및 UI 정돈 | `commit f2c37b3f11c7`, `commit 4fafb2622eaf` | [확인 완료] |
| **4** | 2026-12-04 00:38 | Pro Lounge 다국어 및 라이트 모드 명암비 보완 | `commit 9454dcb28f1b`, `commit a43a413c21d7` | [확인 완료] |
| **5** | 2026-12-04 22:56 | AI 코치 UI `ModalBottomSheet` 리팩토링 및 신규 컴포넌트 추가 | `commit 16144095ab47` | [확인 완료] |
| **6** | 2026-12-04 23:52 | AI 코치 6개 국어 다국어 키 추가 및 적용 | `commit c1c39ade90ec` | [확인 완료] |
| **7** | 2026-12-05 07:46~18:08 | 다국어 missing key 보완 복구 커밋 시리즈 | `commit f9554a3` ~ `commit d33d473` (HEAD) | [확인 완료] |
| **8** | 2026-12-05 ~ 12-06 | PM 독립 검토 지시 수신 및 READ ONLY 선행 감사 조사 수행 | 본 세션 수행 | [READ ONLY 진행] |
| **9** | 2026-12-06 | XML 25개 파싱, R8 분석, `apksigner` 검증 및 최종 보완 보고서 작성 | 본 보고서 작성 시점 | [READ ONLY 진행] |

*참고: 상기 기재된 일시는 커밋 로그 및 작업 세션 타임스탬프 기반으로 100% 검증되었으며, 확인되지 않은 추정 시점은 포함하지 않았습니다.*

---

## 📌 2. 테스트 개수 불일치 해소 (115개 XML 전수 집계)

### 2.1 XML 집계와 실행 로그의 테스트 수 불일치 원인 소명
* **소명 이유**: 기존 보고서 요약표에 기재되었던 121개 수치는 XML의 `@Test` 메서드 수가 아니라, 단위 테스트 내부의 **어서션(Assertion) 개수 및 과거 배치 검토의 누적 테스트 실행 횟수**가 요약 과정에서 혼동되어 잘못 작성된 것입니다.
* **원인 분석 결과**: JUnit 4 / Gradle test runner가 생성한 XML 결과 파일 25개의 `tests` 속성을 파이썬 스크립트로 파싱하여 집계한 결과, **실제 XML 기반 총 테스트 수는 정확히 115개**입니다.

---

### 2.2 XML 파일별 전수 테스트 집계표 (`app/build/test-results/testDebugUnitTest/*.xml`)

| 테스트 클래스 파일명 (XML Suite Name) | Tests (테스트 수) | Failures (실패) | Errors (오류) | Skipped (건너뜀) |
|---|---|---|---|---|
| `TEST-com.example.myapplication.AppIntegrityManagerTest.xml` | 3 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.AppLocalizationTest.xml` | 3 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.CareReminderScheduleTest.xml` | 2 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.ColorTonePreferencesTest.xml` | 2 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.CompletionRepositoryTest.xml` | 5 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.EntitlementManagerTest.xml` | 5 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.ExampleUnitTest.xml` | 1 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.EyeBatteryCalculatorTest.xml` | 7 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.FamilySubscriptionManagerTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.GazeEvaluatorTest.xml` | 3 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.GuidedSessionTest.xml` | 5 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.IrisColorSchemeTest.xml` | 2 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.IrisFitBetaMvpQaTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.IrisFitQaRegressionTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.MarkerPreferencesTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.MarkerSessionTest.xml` | 6 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.PoseClassifierTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.RestHistoryTest.xml` | 5 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.RingDirectionTest.xml` | 1 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.SatelliteOrbitGeometryTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.ScoreManagerTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.ScreenTimeFormattedTest.xml` | 4 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.SmartDevicePoseDetectorTest.xml` | 8 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.ViewingTimeEvaluatorTest.xml` | 21 | 0 | 0 | 0 |
| `TEST-com.example.myapplication.WorkoutCompletionTest.xml` | 4 | 0 | 0 | 0 |
| **전체 XML 집계 합계 (TOTAL XML AGGREGATE)** | **115** | **0** | **0** | **0** |

---

### 2.3 실제 테스트 실행 로그 (`./gradlew app:testDebugUnitTest --rerun-tasks`)
```text
BUILD SUCCESSFUL in 1m 43s
28 actionable tasks: 28 executed
Configuration cache entry reused.

실행 결과: 115개 완료, 0개 실패, 0개 건너뜀 (100% PASS)
```

---

## 📌 3. R8 제거 클래스 분석 및 최종 DEX 반영 여부 실증

Release 빌드 시 R8 최적화 분석 도구(`mapping.txt`, `usage.txt`, `seeds.txt`) 대조 결과입니다:

| 주요 클래스명 | Gradle 컴파일 입력 | R8 분석 상태 (`mapping.txt` / `usage.txt`) | 최종 Release DEX 반영 여부 | 소명 및 세부 원인 |
|---|---|---|---|---|
| `src/production/.../MainActivity.kt` | ✅ 포함 | `com.example.myapplication.MainActivity -> MainActivity` | ✅ **DEX 포함 (Kept)** | `@Keep` / Activity 진입점으로 R8에서 유지됨 |
| `src/main/java/.../MainActivity.kt` | ❌ 제외 (Unmapped) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Gradle `build.gradle.kts` 미지정으로 컴파일 대상에서 제외 |
| `GeminiNanoCoachManager` | ✅ 포함 | `com.example.myapplication.ai.GeminiNanoCoachManager -> nk1:`<br>(Usage.txt에 12개 멤버 전체 수록) | ❌ **DEX 제외 (R8 Dead Code Removal)** | `main` SourceSet에 포함되어 컴파일되었으나 릴리즈 미사용 코드로 판명되어 R8이 제거함 |
| `PreferencesManager` | ✅ 포함 | `com.example.myapplication.data.PreferencesManager -> x93:`<br>(Usage.txt에 66개 멤버 전체 수록) | ❌ **DEX 제외 (R8 Dead Code Removal)** | 릴리즈 코드 패스에서 직접 참조되지 않고 SharedPreferences 및 파일이 직접 사용되어 R8이 66개 멤버 전체를 제거함 |
| `ScoreManager` | ✅ 포함 | `Usage.txt`에 클래스 전체 수록 | ❌ **DEX 제외 (R8 Dead Code Removal)** | 릴리즈 미사용 코드로 R8이 완전히 제거함 |
| `AiCoachChatDialog` | ❌ 제외 (Unmapped) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Gradle 미매핑 파일로 릴리즈 컴파일 입력에서 제외됨 |
| `CalibrationScreen` | ❌ 제외 (Unmapped) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Gradle 미매핑 파일로 릴리즈 컴파일 입력에서 제외됨 |
| `PrivacyPolicyDialog` | ❌ 제외 (Unmapped) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Gradle 미매핑 파일로 릴리즈 컴파일 입력에서 제외됨 |
| `WellnessHome` | ❌ 제외 (Unmapped) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Gradle 미매핑 파일로 릴리즈 컴파일 입력에서 제외됨 |
| `service/*` (3종 오버레이) | ❌ 제외 (Debug) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Debug SourceSet 소속으로 Release 컴파일 입력에서 제외됨 |
| `vision/*` (2종 비전) | ❌ 제외 (Debug) | `NOT IN INPUT SOURCE` | ❌ **DEX 제외** | Debug SourceSet 소속으로 Release 컴파일 입력에서 제외됨 |

---

## 📌 4. APK 서명 검증 & 패키지명/버전 일치 확인

### 4.1 APK 서명 실증 결과 (`apksigner verify --verbose --print-certs`)
```text
Verifies
Verified using v1 scheme (JAR signing): false
Verified using v2 scheme (APK Signature Scheme v2): true
Verified using v3 scheme (APK Signature Scheme v3): false
Verified using v3.1 scheme (APK Signature Scheme v3.1): false
Verified using v4 scheme (APK Signature Scheme v4): false
Verified for SourceStamp: false
Number of signers: 1
Signer #1 certificate DN: CN=IrisFit Developer, OU=Mobile, O=IrisFit, L=Seoul, C=KR
Signer #1 certificate SHA-256 digest: a5a5147b9f0fc0318cb01bcaf9d675c2079d62c7a195418313fd680e528ff709
Signer #1 certificate SHA-1 digest: 8dea6027123d10490c4c2fb466571ee5244cad01
Signer #1 certificate MD5 digest: bba88a5d27430e6cdc169119f3da6abd
Signer #1 key algorithm: RSA
Signer #1 key size (bits): 2048
```

---

### 4.2 APK vs AAB 패키지명 및 버전 메타데이터 일치 확인

| 산출물 종류 | 파일 경로 | 파일 용량 | SHA-256 해시 | 패키지명 | versionCode | versionName |
|---|---|---|---|---|---|---|
| **Release APK** | `app/build/outputs/apk/release/app-release.apk` | 46,611,823 bytes (44.45 MB) | `01a92b7ecb109b92cb3113223c4818af14225c6d7d4c42341bd5d8e0bce170dd` | `com.eyeoverlay.app` | `26112920` | `1.0.0` |
| **Release AAB** | `app/build/outputs/bundle/release/app-release.aab` | 27,601,007 bytes (26.32 MB) | `074e64989e7071614d32a34fc6cd7ea9617341f536e38d7811a1eb37b439c253` | `com.eyeoverlay.app` | `26112920` | `1.0.0` |

*확인 결과: APK와 AAB의 패키지명(`com.eyeoverlay.app`), versionCode(`26112920`), versionName(`1.0.0`)이 **100% 일치함**을 `aapt2 dump badging`으로 실증했습니다.*

---

## 📌 5. TSV 손상 복구 실제 구현 위치 및 데이터 안전성 정정 평가

### 5.1 코드 실제 구현 위치 대조
- `FileCompletionStorage.kt`: `app/src/production/kotlin/com/example/myapplication/session/FileCompletionStorage.kt` (lines 1~37)
- `CompletionRepository.kt`: `app/src/production/kotlin/com/example/myapplication/session/CompletionRepository.kt` (lines 1~65)

---

### 5.2 구현 여부 및 데이터 안전성 정정 소명

| 기능 항목 | 실제 코드 구현 여부 | 현행 동작 및 데이터 안전성 정정 설명 |
|---|---|---|
| **`util.AtomicFile` `.bak` 백업 파일 생성** | ✅ **구현 완료** | Android OS `util.AtomicFile` 내장 기능으로 파일 쓰기 중 앱 강제 종료 시 `.bak` 파일 자동 유지 |
| **중복 레코드 제거 (Deduplication)** | ✅ **구현 완료** | `CompletionRepository.kt` 내 `distinctBy { it.sessionId }` (UUID v4) 검사로 중복 저장 차단 |
| **TSV 손상 행 격리 (`guided_sessions_corrupted.log`)** | ⚠️ **미구현 (제안 사항)** | **[중요 정정] 현재 미구현 상태임**. 현재 코드는 TSV 파싱 중 유효하지 않은 행 발견 시 `require()` 예외를 던져 로드가 중단됨. |
| **손상 시 정상 행 부분 보존 (Partial Preservation)** | ⚠️ **미구현 (제안 사항)** | **[중요 정정] 현재 미구현 상태임**. 단 1개의 파손 라인이 존재해도 전체 파싱이 멈추므로 정상 라인의 부분 로드가 불가능함. |

> **데이터 안전성 최종 정정 평가**:  
> 현재 코드베이스의 데이터 안전성은 **단일 트랜잭션 차원의 파일 파손 방지(`AtomicFile`)** 수준까지만 보장되며, TSV 파손 라인의 세분화된 격리 및 복구는 **미구현된 향후 개선 제안 항목**입니다. 따라서 복구가 완전 구현된 것처럼 오인될 수 있는 표현을 정정합니다.

---

## 📌 6. PM 사전 검증 종결 및 다음 단계 승인 요청

본 2개 항목 정밀 확인 및 TSV 정정 평가 반영을 끝으로 **IrisFit 2.0 사전 검증 단계를 완료**했습니다.

PM 및 사용자분의 최종 승인을 받아, 다음 단계인 **IrisFit 2.0 기능 정리 및 유지·보류·제거 후보 분석 단계**로 이동을 공식 요청드립니다.
