# 📊 IrisFit 2.0 Feature Cleanup Matrix (기능 분류 및 전수 감사 보완 매트릭스)

> **문서 상태**: READ ONLY 전수 감사 2차 보완 완료  
> **기준 일자**: 2026-12-05  
> **분류 기준**:  
> - **KEEP**: 핵심 유지 (프로덕션 필수)  
> - **REBUILD**: 구조 개선·경량화  
> - **REMOVE**: 제거 (Google Play 리스크 또는 불필요한 네트워크/레거시)  
> - **DEFER**: 기능 보류 (향후 단순 리워드로 재설계)  

---

## 📌 [코드 확인 사실 & 개발자 판단] 1. 종합 기능 분류 매트릭스

| 분류 | 기능명 | 구현 상태 | 관련 파일 / 클래스 | 컴파일 SourceSet | 데이터 영향 | 유지 비용 | 제거 시 부작용 | [개발자 판단 & PM 권고안] |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **KEEP** | **20-20-20 눈 휴식 타이머** | 구현 완료 | `GuidedSessionViewModel.kt`<br>`GuidedSession.kt` | `src/production/kotlin` | 휴식 완주 로그 보존 | 낮음 | 핵심 기능 손실 | **KEEP**: 30초 눈 휴식 핵심 기능으로 완전 유지 |
| **KEEP** | **알림 스케줄러** | 구현 완료 | `BreakReminderScheduler.kt`<br>`CareReminderScheduler.kt` | `src/main/java/reminder` | 사용자 설정 시각 | 낮음 | 알림 미작동 | **KEEP**: 20-20-20 정시 휴식 및 케어 알림 유지 |
| **KEEP** | **완주 기록 저장소** | 구현 완료 | `CompletionRepository.kt`<br>`FileCompletionStorage.kt` | `src/production/kotlin` | **기록 전체 소실** | 낮음 | 사용 기록 리셋 | **KEEP**: TSV 원장 파일(`guided_sessions_v1.txt`) 100% 하위호환 유지 |
| **KEEP** | **환경설정 저장소** | 구현 완료 | `PreferencesManager.kt` | `src/main/java/data` | **사용자 설정 소실** | 낮음 | 앱 초기화 현상 | **KEEP**: 닉네임, 루미 좌표, 스트릭, 웰컴 체크 보존 |
| **REBUILD** | **AI 눈 배터리 계산 엔진** | 구현 완료 | `EyeBatteryEngine.kt`<br>`EyeBatteryCalculator.kt`<br>`EyeBatterySnapshotStore.kt` | `src/production/kotlin` | 일일 스냅샷 점수 | 중간 | 배터리 점수 미표시 | **REBUILD**: UsageStats 기반 계산 경량화 및 `UNMEASURED` 상태 안전 처리 |
| **REBUILD** | **3D 행성 궤도 시선 운동** | 구현 완료 | `SmoothPursuitGameScreen.kt`<br>`SatelliteOrbitCanvas.kt`<br>`PursuitOrbitSelectScreen.kt` | `src/production/kotlin` | 운동 완주 로그 | 중간 | 눈 운동 기능 축소 | **REBUILD**: 지구/목성/토성/금성 4대 궤도 단일 통합 캔버스로 정돈 |
| **REBUILD** | **루미 AI 눈 코치 아바타** | 구현 완료 | `LumiAvatarCanvas.kt`<br>`IrisBuddyFloatingView.kt` | `src/production/kotlin` | 루미 위치/친밀도 | 중간 | 아바타 미표시 | **REBUILD**: 3D 슬라임 Canvas 아바타 및 위치 영속성 유지 |
| **REBUILD** | **안구 근육 스트레칭** | 구현 완료 | `EyeGymGameScreen.kt`<br>`SharedGymComponents.kt` | `src/production/kotlin` | 운동 완주 로그 | 중간 | 운동 선택지 감소 | **REBUILD**: 상하좌우/원근 스트레칭 4대 핵심 훈련에 통합 |
| **REBUILD** | **Health Connect 연동** | 구현 완료 | `HealthConnectManager.kt`<br>`HealthConnectRationaleActivity.kt` | `src/production/kotlin` | 수면/활동 데이터 | 중간 | 헬스 연동 불가 | **REBUILD**: 수면/활동 읽기 옵트인 구조 유지, 예외 처리 강화 |
| **REBUILD** | **Play Billing 구독 결제** | 구현 완료 | `BillingManager.kt`<br>`EntitlementManager.kt` | `src/production/kotlin` | Pro 구독 상태 | 중간 | 결제 진행 불가 | **REBUILD**: 단순 2단계 (Free vs Pro) 단권화 및 구글 플레이 무결성 검증 |
| **REMOVE** | **글로벌 소셜 응원 시스템** | 구현 완료 | `GlobalCheerManager.kt`<br>`CheerTab.kt`<br>`CommunityCheerCard.kt` | `src/production/kotlin` | Firestore 응원글 | **매우 높음** | 없음 (독립 기능) | **REMOVE (PM 승인 후)**: 700라인 비대 코드, 네트워크 트래픽 및 DB 비용 제거 |
| **REMOVE** | **1:4 패밀리 공유 서버 관리** | 구현 완료 | `FamilySubscriptionManager.kt`<br>`CompanionGroupManager.kt` | `src/production/kotlin` | Firestore 그룹 데이터 | **높음** | 없음 | **REMOVE (PM 승인 후)**: Firestore 동기화 오류 및 백엔드 복잡성 차단 |
| **REMOVE** | **쇼츠 리믹스 바이럴 공유** | 구현 완료 | `ShortsRemixShareManager.kt` | `src/production/kotlin` | 없음 | 중간 | 없음 | **REMOVE (PM 승인 후)**: 사용률 저하 및 불필요한 퍼미션 의존 제거 |
| **REMOVE** | **`READ_CONTACTS` 권한** | 등록됨 | `app/src/main/AndroidManifest.xml` | Manifest | 없음 | 낮음 | 없음 | **REMOVE (PM 승인 후)**: Google Play 거부 위험 차단 (`tools:node="remove"`) |
| **REMOVE** | **연구/디버그 오버레이 & 접근성** | 구현 완료 | `BlueLightFilterService.kt`<br>`EyeExerciseOverlayService.kt`<br>`YouTubeDetectionAccessibilityService.kt` | `src/debug` (main 미포함) | 없음 | 높음 | Release 영향 없음 | **REMOVE (PM 승인 후)**: debug SourceSet 내 레거시 코드 정리 |
| **DEFER** | **3D 눈사람 아트토이 갤러리** | 구현 완료 | `SnowmanGalleryManager.kt`<br>`SnowmanGalleryDialog.kt`<br>`SnowmanSoundManager.kt` | `src/production/kotlin` | 컬렉션 해금 상태 | 중간 | 수집 미표시 | **DEFER**: 오디오 PCM 파형 합성 연산 배터리 소모 방지를 위해 단순 리워드로 재설계 |
| **DEFER** | **CameraX/ML Kit 카메라 안구 검사** | 구현 완료 | `CameraEyeExamDialog.kt`<br>`GazeTracker.kt` | `src/debug` & `production` | 없음 | 높음 | 카메라 검사 불가 | **DEFER**: 발열 및 카메라 권한 부담 최소화를 위해 보류 |
| **DEFER** | **온디바이스 Gemini Nano 대화** | 구현 완료 | `GeminiNanoCoachManager.kt`<br>`AiCoachBottomSheet.kt` | `src/main/java/ai` & `production` | 대화 기록 | 높음 | AI 대화 미지원 | **DEFER**: AICore 패키지 용량 및 기기 호환성 문제로 로컬 코칭 문구로 보류 |

---

## 📌 [코드 확인 사실] 2. 미매핑 레거시 파일 정리 대상 (Unmapped Code Cleanup Candidates)

Gradle `app/build.gradle.kts` 설정상 컴파일에 포함되지 않는 `src/main/java` 아래 unmapped 파일 목록:
1. `src/main/java/com/example/myapplication/MainActivity.kt` (실제 로드 파일: `src/production/kotlin/.../MainActivity.kt`)
2. `src/main/java/com/example/myapplication/ui/AiCoachChatDialog.kt` (실제 로드 파일: `src/production/kotlin/.../ui/AiCoachChatDialog.kt`)
3. `src/main/java/com/example/myapplication/ui/CalibrationScreen.kt`
4. `src/main/java/com/example/myapplication/ui/DynamicIconSelectorDialog.kt`
5. `src/main/java/com/example/myapplication/ui/PrivacyPolicyDialog.kt` (실제 로드 파일: `src/production/kotlin/.../ui/PrivacyPolicyDialog.kt`)
6. `src/main/java/com/example/myapplication/ui/WellnessHome.kt` (실제 로드 파일: `src/production/kotlin/.../ui/WellnessHome.kt`)
7. `src/main/java/com/example/myapplication/ui/YouTubeAccessibilityGuideDialog.kt`

*상기 파일들은 현재 빌드 시 컴파일되지 않는 레거시 잔재이며, PM의 최종 독립 승인 후 안전하게 제거할 것을 제안합니다.*
