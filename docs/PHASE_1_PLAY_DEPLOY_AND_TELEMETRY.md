# Phase 1: GitHub Actions 자동 Play Console 업로드 및 Crashlytics / In-App Update 구축 명세서

## 1. 개요
IrisFit 애플리케이션의 자율 운영 파이프라인의 **Phase 1(자동 빌드·배포 & 관측 infrastructure)** 구축 명세서입니다.  
사용자 피드백 및 버그 수집 후 자동 검증·배포 및 재발 감시를 위한 기초 인프라를 포함합니다.

---

## 2. 연동 및 구현 컴포넌트

### ① Google Play In-App Update API (`InAppUpdateManager`)
- **위치**: [`app/src/production/kotlin/com/example/myapplication/ui/InAppUpdateManager.kt`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/ui/InAppUpdateManager.kt)
- **주요 기능**:
  - `checkForUpdate()`: 구글 플레이 스토어에서 신규 신규 버전 업로드가 감지되면 유연(Flexible) 또는 즉시(Immediate) 인앱 업데이트 팝업을 표시합니다.
  - `resumeUpdate()`: 앱이 백그라운드에서 포그라운드로 돌아왔을 때 다운로드 완료된 업데이트를 즉시 진행하거나 진행 중인 업데이트 상태를 복원합니다.
  - `completeUpdate()`: 유연 업데이트 다운로드가 완료되면 사용자가 앱 재시작 없이 업데이트를 적용하도록 조치합니다.

### ② Firebase Crashlytics 실시간 연동 (`AnalyticsManager`)
- **위치**: [`app/src/production/kotlin/com/example/myapplication/data/AnalyticsManager.kt`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/data/AnalyticsManager.kt)
- **주요 기능**:
  - `recordException(throwable)`: 비치명적 예외 및 크래시 이벤트를 Firebase Crashlytics 콘솔로 즉시 전송합니다.
  - `setCustomKey(key, value)` / `log(message)`: 문제 발생 당시의 사용자 맥락 및 진단 로그를 기록합니다.
  - `verifyReleaseBoundary` 규칙 업데이트: `firebase-crashlytics`가 프로덕션 릴리스 경계 내 정식 모듈로 허용되었습니다.

### ③ GitHub Actions CI/CD 워크플로 (`.github/workflows/deploy_internal.yml`)
- **위치**: [`.github/workflows/deploy_internal.yml`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.github/workflows/deploy_internal.yml)
- **주요 동작**:
  1. `main` 브랜치 `push` 또는 수동 실행(`workflow_dispatch`) 시 트리거
  2. JDK 17 환경 구성 및 Gradle 캐시 설정
  3. `KEYSTORE_BASE64` 시크릿 해독을 통한 `keystore.properties` 및 서명 파일 자동 생성
  4. `:app:testDebugUnitTest` (157개 단위 테스트) 및 `:app:verifyReleaseBoundary` 실행
  5. `:app:bundleRelease` 및 16KB ELF Native Alignment 검증
  6. `r0adkll/upload-google-play@v2` 액션을 통한 Google Play Console **내부 테스트(Internal) 트랙 자동 배포**

---

## 3. GitHub Repository Secrets 설정 가이드

GitHub 저장소의 `Settings > Secrets and variables > Actions`에 아래 시크릿을 등록하면 자동 배포가 활성화됩니다.

| Secret 이름 | 설명 | 필수 여부 |
|---|---|---|
| `SERVICE_ACCOUNT_JSON` | Google Play Developer API 서비스 계정 JSON 키 전문 | 선택 (미설정 시 배포 스킵) |
| `KEYSTORE_BASE64` | `release.keystore` 파일을 Base64로 인코딩한 문자열 | 선택 (미설정 시 로컬 keystore.properties 사용) |
| `STORE_PASSWORD` | Keystore 비밀번호 | 선택 |
| `KEY_ALIAS` | Key Alias 이름 | 선택 |
| `KEY_PASSWORD` | Key 비밀번호 | 선택 |

---

## 4. 검증 결과

1. **단위 테스트 & 릴리스 경계 검증**:
   - 명령: `./gradlew :app:testDebugUnitTest :app:verifyReleaseBoundary`
   - 결과: **157/157 테스트 통과**, `verifyReleaseBoundary` 통과.
2. **Release Kotlin 컴파일 검증**:
   - 명령: `./gradlew :app:compileReleaseKotlin`
   - 결과: **BUILD SUCCESSFUL** (Crashlytics & InAppUpdateManager 연동 정상 컴파일).
