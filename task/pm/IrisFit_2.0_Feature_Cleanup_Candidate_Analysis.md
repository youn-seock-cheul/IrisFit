# 📊 IrisFit 2.0 기능 후보 분석 — 2026-12-06 이력 및 2026-12-18 범위 갱신

> **문서 상태**: **2026-12-06 후보 분석 이력** (실행 범위는 2026-12-18 사용자 결정 적용)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Feature_Cleanup_Candidate_Analysis.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **현행 상태 (2026-12-18)**: 본 문서는 12/06자 후보 분석 이력이며, 사용자는 현재 소스에서 삭제할 기능이 없다고 결정했습니다. 아래 REMOVE/제외 제안은 실행 승인이 아니며 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)가 우선합니다.
> **현재 소스 정정**: 현재 빌드는 Firebase 런타임 모듈을 차단하고, 12/18 매니페스트에는 `READ_CONTACTS`가 없습니다. Cheer는 로컬 상태와 사용자 선택 링크 공유 흐름입니다. 가족 관리 코드는 로컬 `SharedPreferences`를 사용하며 서버 동기화는 확인되지 않았습니다. 이 보고서의 Firestore/FCM/주소록 설명은 12/06 조사 당시 자료입니다.
> **원래 작성 원칙**: 소스 코드 수정/이동/삭제, Gradle 변경, Git commit/push 없이 100% READ ONLY 원칙 준수  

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

### 2.2 과거(2026-12-06) FamilySubscriptionManager 참조 관계 및 전환 영향 분석 — 현재 구현 설명으로 사용 금지

> 당시 조사 내용은 Firestore 가족 동기화를 전제로 작성되었습니다. 현재 소스 기준에서는 Firebase 런타임 모듈이 차단되어 있고 관련 가족 상태는 로컬 저장 기준입니다. 가족 관리 기능은 보존하며, 실제 지원 범위와 불완전한 흐름을 별도로 보완합니다.
* **참조 관계 조사**:
  - `FamilySubscriptionManager.kt`: 6자리 난수 코드, 4명 정원 제한, Firestore `family_subscriptions` 연동, `iris_app_entitlements` 관리.
  - `FamilySubscriptionDialog.kt`: 패밀리 코드 입력 다이얼로그.
  - `BillingManager.kt` & `EntitlementManager.kt`: Google Play Billing 구매 영수증 검증 및 로컬 Pro 권한 관리.
* **제거/전환 시 기존 구매자 권한 및 데이터 영향**:
  - **직접 유료 결제자 (Host)**: Google Play Billing (`BillingManager`)을 통해 결제 및 영수증 검증이 이뤄지므로 영향을 받지 않고 Pro 권한이 보존됨.
  - **1:4 초대 받은 동반자 (Companion)**: 결제 없이 Firestore 동기화로 Pro 혜택을 받던 사용자는 Firestore 연동 중단 시 동반자 Pro 혜택이 상실됨.
* **단일 Free/Pro 구조 전환 시 필요 작업 및 위험**:
  - **필요 작업**: `BillingManager` 및 `EntitlementManager` 기반 Google Play 정기구독 및 구매 복원('Restore Purchases') UI 유지, `FamilySubscriptionDialog` 비활성화.
  - **위험 요소**: 1:4 동반자 공유 사용자의 반발 가능성 ➔ 사전 안내 유예 기간 부여 필요.
* **[중요 PM 승인 지침 반영]**: **이번 단계에서는 FamilySubscriptionManager 제거 결정을 내리지 않고 미결정 검토 중 항목으로 보존함**.

---

### 1.3 과거(2026-12-06) GlobalCheerManager·READ_CONTACTS 조사 — 현재 구현 설명으로 사용 금지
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

### 2.2 [2026-12-06 분류 이력] 당시 보류 후보 기능 (현재는 보존·보완 대상)

> 아래 CameraX/ML Kit 및 AI 관련 보류 표기는 12/06 당시 제품 판단입니다. 12/18 기능 보존 결정 이후 현재 범위에서는 기능 삭제·숨김·Release 제외 지시가 아닙니다.

| 기능명 | 관련 소스 파일 | 보류 판단 근거 | 데이터 및 사용자 영향 | 예상 부작용 및 대응책 |
| :--- | :--- | :--- | :--- | :--- |
| **3D 눈사람 아트토이 갤러리** | `SnowmanGalleryManager.kt`<br>`SnowmanGalleryDialog.kt`<br>`SnowmanSoundManager.kt` | AudioTrack PCM 오디오 파형 합성 및 아트토이 렌더링 스펙 | `prefs_snowman_gallery` 수집 데이터 보존 | **참고**: 실측 전력 데이터 미존재. 보류 시 향후 단순 리워드 컬렉션으로 경량화 재설계 |
| **CameraX / ML Kit 시력 검사** | `CameraEyeExamDialog.kt`<br>`GazeTracker.kt` | 실시간 카메라 프레임 분석에 따른 기기 발열 및 카메라 권한 부담 | 없음 | **예상 부작용**: 카메라 검사 불가 ➔ **대응**: 수동 자가 시력 체크 다이얼로그로 대체 제공 |
| **온디바이스 Gemini Nano 대화** | `GeminiNanoCoachManager.kt`<br>`AiCoachBottomSheet.kt` | AICore 모듈 용량, 기기 파편화 호환성 및 대화 대기시간 존재 | `chat_history` 키 보존 | **예상 부작용**: AI 대화 미지원 ➔ **대응**: 100% 온디바이스 로컬 텍스트 코칭 문구 칩으로 대체 제공 |

---

### 2.3 과거 제거 후보 — 2026-12-18 결정으로 실행 중지

| 기능명 | 관련 소스 파일 | 판단 근거 및 통제 상태 | 데이터 및 사용자 영향 | 예상 부작용 및 대응책 |
| :--- | :--- | :--- | :--- | :--- |
| **Cheer 응원·친구 흐름** | `GlobalCheerManager.kt`<br>`CheerTab.kt` | **보존·보완**: 현재 로컬 친구/받은 응원 상태와 사용자가 선택하는 교차 기기 공유 링크 흐름이 있습니다. 현재 빌드 경계에는 Firebase 런타임이 없습니다. | 로컬 Cheer 데이터와 사용자가 외부 공유 앱에 전달하는 링크 | 서버 전역 검색·푸시 동기화와 혼동하지 않도록 표시하고, 공유·수신 오류와 개인정보 안내를 보완합니다. 삭제하지 않습니다. |
| **가족/동반자 관리** | `FamilySubscriptionManager.kt`<br>`CompanionGroupManager.kt` | **보존·완성도 확인**: 관련 클래스와 로컬 상태는 남아 있으나 현재 서버 동기화 동작은 확인되지 않았습니다. | 로컬 초대·구독 상태 | 교차 기기 초대와 권한 검증의 실제 지원 범위를 밝혀 미완성 경로를 보완합니다. 기능은 삭제하지 않습니다. |
| **`READ_CONTACTS` 권한 상태** | `app/src/main/AndroidManifest.xml` | 현재 매니페스트에서 선언을 확인하지 못했습니다. 새 주소록 권한을 임의로 추가하지 않습니다. | 없음 | 링크 공유 기능은 유지합니다. 향후 권한 변경은 실제 기능 요구와 사용자 확인을 기준으로 검토합니다. |
| **오버레이·빠른 설정·연구/카메라 경로** | `IrisBuddyOverlayService.kt`<br>`LumiOutingTileService.kt`<br>Debug 연구 소스 | **보존**: 현재 메인 매니페스트에는 IrisBuddy 오버레이와 Lumi QS 타일이 선언되어 있습니다. 일부 CameraX/비전 연구 경로는 Debug 전용입니다. | 사용자 설정·권한 상태 | 권한 생애주기와 실제 Release 병합 결과를 확인합니다. Release 비활성화나 소스 제거는 하지 않습니다. |

---

## 📌 3. 역사적 분석 결론 및 현재 적용 범위

1. 본 문서는 2026-12-06에 작성된 역사적 후보 분석이며, 원래의 분석 승인도 기능 삭제 실행 승인을 뜻하지 않았습니다.
2. 2026-12-18 사용자의 기능 보존 결정에 따라 REMOVE/Release 제외 제안은 실행하지 않습니다. 기능 완성도·정책·빌드 경계를 재분석하고 보존형 개선 계획을 세웁니다.
