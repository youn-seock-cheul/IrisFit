# 📖 [IrisFit 2.0 PM 제출용] 2단계: 소셜 기능 정비를 위한 사전 영향 분석 보고서

> **문서 상태**: READ ONLY 2단계 사전 영향 분석 완료 보고서 (PM 최종 검토 및 정비 착수 승인 대기)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Phase_2_Social_Impact_Analysis_Report_2026-12-06.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제/파일명 변경 금지, Gradle 변경, Git commit/push/stash/reset 금지, Firestore Security Rules 및 데이터 변경 금지 (100% READ ONLY)  

---

> **현행 기준 안내 — 2026-12-18:** 아래 소셜 탭 비활성화, `READ_CONTACTS` 제거, 4개 탭 재배치 및 테스트 계획은 12/06 제안 이력입니다. 사용자는 현재 기능 삭제가 없다고 결정했으므로 실행하지 않습니다. 현재 매니페스트·Cheer 흐름은 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)에서 확인하십시오.

## 📌 1. PM 8대 사전 조사 항목별 정밀 영향 분석

### 1. MainScreen.kt 소셜 탭 및 네비게이션 진입 경로
* **현행 탭 진입 경로**: `MainScreen.kt` 내 `NavigationBar` 5개 탭 항목
  - `selectedTab == 0`: `WellnessHomeTab` (홈)
  - `selectedTab == 1`: `GymAndExamTab` (안구 운동 및 시력 검사)
  - `selectedTab == 2`: `CheerTab` (소셜 응원 탭 - `nav_cheer`)
  - `selectedTab == 3`: `ProLoungeTab` (Pro 라운지)
  - `selectedTab == 4`: `SettingsTab` (설정)
* **정비 시 진입 경로 변경 (비활성화 안)**:
  - `selectedTab == 2`인 `CheerTab` 탭 항목을 `NavigationBar`에서 비활성화/숨김 처리하고, 오프라인 4개 탭 구조(홈 ➔ 안구 운동 ➔ Pro 라운지 ➔ 설정)로 재배치함.
* **영향 분석**: `HomeTab`, `GymAndExamTab`, `ProLoungeTab`, `SettingsTab`의 내부 컴포저블 렌더링 및 기능 동작에는 **직접적인 코드 의존성이 없어 회귀 영향 최소화**.

---

### 2. GlobalCheerCard.kt 및 READ_CONTACTS 권한 대조 실증
* **Manifest 선언**: `app/src/main/AndroidManifest.xml` line 10 (`<uses-permission android:name="android.permission.READ_CONTACTS" />`)
* **실제 코드 요청 경로 조사**:
  - `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt` 및 프로덕션 UI 전체 소스 코드 대조 결과, **현재 활성 프로덕션 코드 내에는 `READ_CONTACTS` 런타임 권한 요청 핸들러가 존재하지 않음** (과거 레거시 코드에만 존재했던 잔재임).
* **Release Merged Manifest 결과**: `verifyReleaseBoundary` 실행 결과, Release Manifest에 `READ_CONTACTS` 선언이 그대로 남아있음을 확인.
* **Google Play 정책 위험성**: 실제 코드가 사용하지 않는 민감한 주소록 권한(`READ_CONTACTS`)이 Manifest에 잔류하면 구글 플레이 심사 도구에 의해 **불필요 권한 선언 위반(Unused Permission Policy Violation)**으로 지적받을 위험이 매우 높음. 소셜 기능 정비 승인 시 `<uses-permission android:name="android.permission.READ_CONTACTS" tools:node="remove" />`로 반드시 차단 제거해야 함.

---

### 3. GlobalCheerManager 및 소셜 기능 참조 관계
* **참조 모듈 분석**:
  - **UI 컴포넌트**: `CheerTab.kt`, `CommunityCheerCard.kt`, `GlobalCheerCard.kt`, `CheerSendModalDialog.kt`, `CheerInboxReplyDialog.kt`, `CheerAddFriendDialog.kt`, `AdminControlTowerDialog.kt` 등 12개 UI 뷰에서 참조.
  - **알림 서비스**: `MyFirebaseMessagingService.kt`에서 응원 알림 수신 시 푸시 알림 채널 호출.
  - **SharedPreferences**: `iris_global_cheer_prefs` (`last_cheer_send_timestamp`).
  - **Firestore 컬렉션**: `users`, `cheer_cards`, `community_relays`, `global_stats`.
* **독립성 검증**: 눈 배터리 연산(`EyeBatteryEngine`), 20-20-20 휴식 타이머, 3D 위성 안구 운동, TSV 완주 원장 기록은 `GlobalCheerManager`와 **100% 코드가 분리**되어 있음.

---

### 4. MyFirebaseMessagingService.kt 및 FCM 알림 경로
* **FCM 토큰 수신**: `onNewToken(token)` ➔ `GlobalCheerManager`를 통해 Firestore `users` 컬렉션에 토큰 업데이트.
* **메시지 수신**: `onMessageReceived(message)` ➔ 응원 카드 페이로드(`type == "cheer"`) 수신 시 `showCheerNotification()` 푸시 출력.
* **소셜 정비 시 영향**: 소셜 응원 푸시만 중단되며, FCM 기본 서비스 구조는 유지되어 향후 일반 알림 메시지용으로 활용 가능.

---

### 5. Firestore 소셜 컬렉션별 읽기·쓰기 경로 및 보존 방안
* **`users`**: 유저 닉네임, 프로필, FCM 토큰 저장 ➔ **기존 데이터 영구 보존, 클라이언트 신규 쓰기 차단**.
* **`cheer_cards`**: 응원 메시지 및 방명록 ➔ **기존 응원 카드 영구 보존, 클라이언트 신규 쓰기 차단**.
* **`community_relays`**: 글로벌 릴레이 챌린지 ➔ **기존 릴레이 기록 보존**.
* **`global_stats`**: 누적 운동 횟수 집계 ➔ **익명 통계 보존**.
* **보존 방침**: **PM 지침에 따라 Firestore Security Rules를 변경하지 않으며**, 클라이언트 UI 진입점 비활성화를 통해 신규 트래픽만 제어하고 기존 서버 데이터는 100% 안전 보존함.

---

### 6. `users` 컬렉션의 다른 기능 의존성 대조
* **대조 결과**: `GuidedSessionViewModel`, `EyeBatteryEngine`, `ScreenTimeManager`, `CompletionRepository`, `EntitlementManager` 등 **앱의 모든 핵심 로직은 Firestore `users` 컬렉션에 전혀 의존하지 않음**.
* **결론**: `users` 컬렉션 신규 쓰기 정돈 시 핵심 앱 기능에 유실/오작동 위험 없음.

---

### 7. 패밀리 구독 기능과 소셜 기능의 완전 독립성 검증
* **[특별 보존 조건 검증]**:
  - `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt`, `FamilySubscriptionDialog.kt`
  - Firestore 컬렉션: `family_subscriptions`, `companion_groups`
* **독립성 검증 결과**:
  - 패밀리 구독 로직은 소셜 응원(`GlobalCheerManager`)과 완전히 분리된 독립된 1:4 동반자 구독 공유 모듈임.
  - 소셜 기능이 정비되더라도 패밀리 공유 기능 및 Firestore `family_subscriptions` 서버 읽기/쓰기 권한은 **100% 정상 작동하며 영향 받지 않음**.

---

### 8. 소셜 탭 비활성화 시 발생 가능한 UI 및 네비게이션 회귀 위험
* **위험 요소**: `MainScreen.kt` 하단 바에서 `CheerTab` (기존 인덱스 2) 비활성화 시 탭 인덱스 시프트 발생 (Pro Lounge: 3➔2, Settings: 4➔3).
* **대응 및 회귀 테스트 계획**: `MainScreen.kt` 내 `selectedTab` 바인딩을 4개 탭 인덱스로 재정의하고, `connectedDebugAndroidTest` / `UiFollowupTest.kt` UI 스모크 테스트를 수행하여 탭 이동 회귀를 100% 방지함.

---

## 📌 2. PM 주의 사항 확인: `AiCoachChatDialog.kt` 분류 소명

* **확인 결과**:
  - `src/main/java/com/example/myapplication/ui/AiCoachChatDialog.kt`는 현재 `MainScreen.kt` 및 프로덕션 UI 코드 어디에서도 런타임 대체 호출 경로로 연결되어 있지 않음 (런타임 호스트는 `AiCoachBottomSheet.kt`임).
* **분류 수정 반영**:
  - 당초 제안했던 '저사양 기기 백업 UI' 분류를 철회하고, **PM 지침에 따라 [구형 UI 참고 자료 (Legacy UI Reference Material)]로 정확히 수정 명시**합니다 (소스 파일 삭제 없이 `src/main/java/ui/`에 보존).

---

## 📌 3. 파일별 변경 제안 및 회귀 테스트 계획

### 3.1 파일별 정비 변경 제안 (PM 최종 승인 후 실행)
1. `app/src/main/AndroidManifest.xml`:
   - 변경 제안: `<uses-permission android:name="android.permission.READ_CONTACTS" tools:node="remove" />` 추가 (불필요 미사용 권한 구글 정책용 차단).
2. `app/src/production/kotlin/.../ui/MainScreen.kt`:
   - 변경 제안: 하단 `NavigationBar`에서 `CheerTab` (소셜 탭) 렌더링 항목 비활성화 (오프라인 4대 탭 구조 정돈).

---

### 3.2 예상 부작용 및 회귀 테스트 계획
* **예상 부작용**: 탭 인덱스 시프트로 인한 하단 바 선택 상태 오작동 가능성.
* **회귀 테스트 계획**:
  1. `./gradlew app:testDebugUnitTest --rerun-tasks` (115개 유닛 테스트 100% PASS 검증)
  2. `./gradlew app:verifyReleaseBoundary --rerun-tasks` (Release Manifest 상 `READ_CONTACTS` 제거 확인)
  3. `UiFollowupTest.kt` Compose UI 스모크 테스트 실행 (4개 탭 전환 및 데이터 표시 검증)

---

## 🛑 PM 최종 실행 승인 대기 고지

본 **'2단계 소셜 기능 정비를 위한 사전 영향 분석 보고서'**를 PM 제출용으로 제출합니다.

**현재 100% READ ONLY 상태를 철저히 준수하고 있으며, 소셜 탭 비활성화, READ_CONTACTS 삭제, Manifest 수정, 소스 코드 변경, 파일 삭제·이동, Firestore Security Rules 및 데이터 변경을 일절 실행하지 않고 PM의 최종 실행 승인 및 사용자 승인을 대기하겠습니다.**
