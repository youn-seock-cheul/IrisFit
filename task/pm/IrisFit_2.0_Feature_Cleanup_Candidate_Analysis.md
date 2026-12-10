# 📊 [IrisFit 2.0 PM 제출용] 기능 정리 및 후보 분석 보완 보고서 (최종 승인본)

> **문서 상태**: **PM 승인 완료본** (2026-12-06 PM 1차 검토 승인)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Feature_Cleanup_Candidate_Analysis.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제, Gradle 변경, Git commit/push 없이 100% READ ONLY 원칙 준수  

---

## 📌 1. PM 1차 검토 반영 및 정밀 조사 결과

### 1.1 PreferencesManager 및 사용자 데이터 인라인 저장 분석
* **R8 멤버 제거 이유 소명**:
  - R8 `mapping.txt` 상 `com.example.myapplication.data.PreferencesManager -> x93:` 매핑 클래스는 존재하나, `usage.txt`에 66개 멤버가 수록됨.
  - **원인 분석**: 릴리즈 빌드에서 `PreferencesManager` 내 단순 코틀린 getter/setter 프로퍼티(예: `var lumiPositionX: Float`)가 호출 지점(`IrisBuddyFloatingView.kt`, `ProfileEditDialog.kt` 등)에 **직접 인라인(Inlining) 처리**되어, 독립된 JVM 바이트코드 메서드 심볼이 불필요해짐에 따라 R8 최적화에 의해 멤버 심볼이 수거된 것임.
* **현재 Release 데이터 저장 및 복원 클래스/메서드 추적**:
  - **닉네임 (`user_nickname`)**: `ProfileEditDialog.kt`, `OnboardingScreen.kt` ➔ 인라인된 `PreferencesManager.userNickname` ➔ SharedPreferences `eye_exercise_prefs` 저장/복원.
  - **루미 좌표 (`lumi_pos_x`, `lumi_pos_y`)**: `IrisBuddyFloatingView.kt` 드래그 시 ➔ 인라인된 `PreferencesManager.lumiPositionX/Y` ➔ SharedPreferences `eye_exercise_prefs` 저장/복원.
  - **5종 색톤 (`selected_color_tone`)**: `GuidedSessionViewModel.kt` ➔ `ColorTonePreferences.kt` ➔ `files/appearance_v1.txt` / SharedPreferences 저장/복원.
* **마이그레이션 및 유실 위험 평가 (정정 소명)**:
  - **현재 확인된 저장 경로(SharedPreferences 및 filesDir)에서 직접적인 데이터 유실 위험은 확인되지 않음**.

---

### 2.2 FamilySubscriptionManager 참조 관계 및 전환 영향 분석
* **참조 관계 조사**:
  - `FamilySubscriptionManager.kt`: 6자리 난수 코드, 4명 정원 제한, Firestore `family_subscriptions` 연동, `iris_app_entitlements` 관리.
  - `FamilySubscriptionDialog.kt`: 패밀리 코드 입력 다이얼로그.
  - `BillingManager.kt` & `EntitlementManager.kt`: Google Play Billing 구매 영수증 검증 및 로컬 Pro 권한 관리.
* **제거/전환 시 기존 구매자 권한 및 데이터 영향**:
  - **직접 유료 결제자 (Host)**: Google Play Billing (`BillingManager`)을 통해 결제 및 영수증 검증이 이뤄지므로 영향을 받지 않고 Pro 권한이 보존됨.
  - **1:4 초대 받은 동반자 (Companion)**: 결제 없이 Firestore 동기화로 Pro 혜택을 받던 사용자는 Firestore 연동 중단 시 동반자 Pro 혜택이 상실됨.
* **단일 Free/Pro 구조 전환 시 필요 작업 및 위험**:
  - **필요 작업**: `BillingManager` 및 `EntitlementManager` 기반 1회 결제 및 구매 복원('Restore Purchases') UI 유지, `FamilySubscriptionDialog` 비활성화.
  - **위험 요소**: 1:4 동반자 공유 사용자의 반발 가능성 ➔ 사전 안내 유예 기간 부여 필요.
* **[중요 PM 승인 지침 반영]**: **이번 단계에서는 FamilySubscriptionManager 제거 결정을 내리지 않고 미결정 검토 중 항목으로 보존함**.

---

### 1.3 GlobalCheerManager 및 READ_CONTACTS 전수 대조
* **GlobalCheerManager 참조 관계**:
  - **화면 UI**: `CheerTab.kt`, `CommunityCheerCard.kt`, `GlobalCheerCard.kt`, `CheerSendModalDialog.kt`, `CheerInboxReplyDialog.kt`, `CheerAddFriendDialog.kt`, `AdminControlTowerDialog.kt` 등 12개 뷰.
  - **서비스/알림**: `MyFirebaseMessagingService.kt` (FCM 푸시 알림).
  - **저장소**: SharedPreferences `iris_global_cheer_prefs` (`last_cheer_send_timestamp`).
  - **Firebase**: Firestore `users`, `cheer_cards`, `community_relays`, `global_stats` 4개 컬렉션.
* **제거 시 기존 데이터 및 다른 기능 영향 (정정 소명)**:
  - **핵심 기능(EyeBatteryEngine, 20-20-20 Rest, 3D Orbits, TSV Ledger)과의 직접적인 코드 의존 관계는 확인되지 않았으나, 간접적인 UI/이벤트 회귀 위험은 실제 정비 단계에서 회귀 테스트를 통해 검증되어야 함**.
* **`READ_CONTACTS` 권한 종합 대조 (정정 소명)**:
  - **Manifest 선언**: `app/src/main/AndroidManifest.xml`에 `<uses-permission android:name="android.permission.READ_CONTACTS" />` 추가 선언됨.
  - **실제 권한 요청 코드**: `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt` 내 `contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)`
  - **최종 병합 Release Manifest**: Release Merged Manifest에 포함되어 제공됨.
  - **정책 위험성**: 소셜 응원 기능 제거 시, 실제 사용하지 않는 `READ_CONTACTS` 권한이 매니페스트에 잔류하게 되므로 Google Play 스토어 심사 거부 위험이 발생함. 소셜 기능 제거 확정 시 `tools:node="remove"`로 반드시 차단해야 함.

---

### 1.4 디버그 기능 및 성능 측정 수치 소명
* **Debug 전용 서비스와 소스 삭제 구분**:
  - `BlueLightFilterService`, `EyeExerciseOverlayService`, `YouTubeDetectionAccessibilityService`는 `debug` SourceSet에 위치하여 Release 빌드에서 제외된 디버그/연구용 서비스입니다.
  - **원칙**: Release 빌드에서 제외된다고 해서 소스 코드를 삭제하는 것이 아니며, 연구/테스트 목적으로 **`src/debug` SourceSet에 안전하게 유지 보존**합니다.
* **3D 행성 운동 및 눈사람 기능 성능 측정치 소명**:
  - **[정정 고지]**: 현재 저장소 내에 3D 행성 궤도 및 눈사람 기능에 대한 **정량적 CPU/배터리 사용량 실측 데이터(Perfetto 트레이스 등)는 존재하지 않습니다**.
  - 기존 보고서의 배터리/CPU 소모 관련 표현은 실측 수치가 아닌 **기술적 가상 추정치(Assumption)**이며, 실기기 전력 측정 수행 전까지 정량적 단정을 지양합니다.

---

## 📌 2. 기능별 유지·보류·제거 후보 분석 매트릭스

### 2.1 [KEEP] 유지 후보 기능 (Core Essential Features)

| 기능명 | 관련 소스 파일 | 판단 근거 | 데이터 및 사용자 영향 | 예상 부작용 및 대응책 |
| :--- | :--- | :--- | :--- | :--- |
| **20-20-20 눈 휴식 30초 타이머** | `GuidedSessionViewModel.kt`<br>`GuidedSession.kt` | 앱의 가장 근본적인 30초 눈 휴식 핵심 기능 | 기존 완주 스트릭 및 휴식 로그 지속 보존 | **부작용 없음**: 핵심 UI 및 타이머 로직 100% 보존 |
| **20-20-20 & 정시 케어 알림** | `BreakReminderScheduler.kt`<br>`CareReminderScheduler.kt` | 정시 눈 휴식 알림 및 아침/저녁 케어 알림 스케줄링 | `break_reminder`, `care_reminder` 설정 보존 | **예상 부작용**: Android 13+ 알림 권한 거부 시 알림 미작동 ➔ **대응**: 인앱 알림 설정 안내 다이얼로그 제공 |
| **TSV 완주 원장 저장소** | `CompletionRepository.kt`<br>`FileCompletionStorage.kt` | 사용자 완주 데이터의 단일 진실 원천 (`files/guided_sessions_v1.txt`) | **기존 사용자 완주 기록 100% 보존** (`v1` 헤더 TSV 하위호환) | **예상 부작용**: 파손 행 존재 시 파싱 예외 ➔ **대응**: `AtomicFile` `.bak` 자동 백업 및 예외 처리 강화 |
| **환경설정 및 닉네임 저장소** | `PreferencesManager.kt`<br>`ColorTonePreferences.kt` | 닉네임, 온보딩 여부, 루미 좌표, 5종 색톤 저장 | **사용자 맞춤 설정 및 닉네임 보존** (직접적인 유실 위험 미확인) | **부작용 없음**: SharedPreferences 및 커스텀 텍스트 파일 호환성 유지 |
| **UsageStats 기반 눈 배터리 연산** | `EyeBatteryEngine.kt`<br>`ScreenTimeManager.kt` | 오늘 전경 사용시간 기반 4단계(최상·주의·경고·위험) 눈 피로도 시각화 | 일일 스냅샷(`eye_battery_measurement_v1`) 보존 | **예상 부작용**: Usage Access 권한 미동의 시 점수 미측정 ➔ **대응**: `UNMEASURED` 전용 안전 UI 및 공개 다이얼로그 제공 |
| **3D 행성 궤도 시선 운동** | `SmoothPursuitGameScreen.kt`<br>`SatelliteOrbitCanvas.kt` | 지구, 목성, 토성, 금성 궤도 따라 눈동자 움직이는 3D 운동 | 운동 완주 기록 저장 | **참고**: 실측 전력 데이터는 미존재하며 추정치임. 4대 궤도 UX 유지 |

---

### 2.2 [DEFER] 보류 후보 기능 (Deferred & Secondary Features)

| 기능명 | 관련 소스 파일 | 보류 판단 근거 | 데이터 및 사용자 영향 | 예상 부작용 및 대응책 |
| :--- | :--- | :--- | :--- | :--- |
| **3D 눈사람 아트토이 갤러리** | `SnowmanGalleryManager.kt`<br>`SnowmanGalleryDialog.kt`<br>`SnowmanSoundManager.kt` | AudioTrack PCM 오디오 파형 합성 및 아트토이 렌더링 스펙 | `prefs_snowman_gallery` 수집 데이터 보존 | **참고**: 실측 전력 데이터 미존재. 보류 시 향후 단순 리워드 컬렉션으로 경량화 재설계 |
| **CameraX / ML Kit 시력 검사** | `CameraEyeExamDialog.kt`<br>`GazeTracker.kt` | 실시간 카메라 프레임 분석에 따른 기기 발열 및 카메라 권한 부담 | 없음 | **예상 부작용**: 카메라 검사 불가 ➔ **대응**: 수동 자가 시력 체크 다이얼로그로 대체 제공 |
| **온디바이스 Gemini Nano 대화** | `GeminiNanoCoachManager.kt`<br>`AiCoachBottomSheet.kt` | AICore 모듈 용량, 기기 파편화 호환성 및 대화 대기시간 존재 | `chat_history` 키 보존 | **예상 부작용**: AI 대화 미지원 ➔ **대응**: 100% 온디바이스 로컬 텍스트 코칭 문구 칩으로 대체 제공 |

---

### 2.3 [REMOVE & UNDER REVIEW] 제거 및 검토 중 후보 기능

| 기능명 | 관련 소스 파일 | 판단 근거 및 통제 상태 | 데이터 및 사용자 영향 | 예상 부작용 및 대응책 |
| :--- | :--- | :--- | :--- | :--- |
| **글로벌 소셜 응원 시스템** | `GlobalCheerManager.kt`<br>`CheerTab.kt`<br>`CommunityCheerCard.kt` | **[제거 제안]**: 700라인의 비대한 코드, 네트워크 트래픽 및 Firestore 백엔드 비용 유발 | Firestore `cheer_cards`, `users` 데이터 | **간접 회귀 위험**: 핵심 기능 코드 의존성은 없으나 UI/이벤트 간접 회귀 가능성 ➔ 정비 시 회귀 테스트 필수 |
| **1:4 패밀리 공유 서버 관리** | `FamilySubscriptionManager.kt`<br>`CompanionGroupManager.kt` | **[미결정 검토 중]**: **이번 단계에서 제거 결정을 내리지 않고 검토 중으로 보존함** | Firestore `family_subscriptions` 그룹 데이터 | **영향**: 1:4 동반자 공유 사용자의 권한 유지 방안 추가 검토 필요 |
| **`READ_CONTACTS` 권한** | `app/src/main/AndroidManifest.xml` | **[제거 제안]**: 소셜 응원 기능 제거 시 연락처 읽기 권한 불필요. 잔재 시 Google Play 스토어 심사 거부 위험 | 없음 | **예상 부작용**: 주소록 친구 찾기 불가 ➔ **대응**: 소셜 기능 제거 확정 시 불필요 권한 삭제(`tools:node="remove"`) |
| **연구/디버그 오버레이 & 접근성** | `BlueLightFilterService.kt`<br>`EyeExerciseOverlayService.kt`<br>`YouTubeDetectionAccessibilityService.kt` | **[Release 제외 유지]**: Release 빌드 미포함 유지하며, 소스 코드는 삭제하지 않고 **`src/debug`에 보존** | 없음 | **부작용 없음**: Release 빌드에서 제외되어 정책 위험성 없음 |

---

## 📌 3. 결론 및 PM 승인 완료

1. **[분석안 승인 완료]**: IrisFit 2.0 기능 정리 후보 분석안에 대한 PM 검토 승인이 완료되었습니다.
2. **[다음 단계 진행 지침]**: 본 승인은 분석안에 대한 승인이므로 실제 코드 변경이 아니며, 다음 단계로 **'IrisFit 2.0 정비 개발 계획 및 작업 범위 제안서'**를 작성하여 PM 검토를 받아야 합니다.
