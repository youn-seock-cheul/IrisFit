# [상세 설계서] 내 프로필 이름 설정 팝업 (Profile Settings Dialog)

- **문서 ID**: `DES-POPUP-PROFILE-01`
- **관련 파일**: `CheerTab.kt`, `FirebaseCheerRepository.kt`, `GlobalCheerManager.kt`, `GoogleAuthManager.kt`
- **앱 패키지명**: `com.irisfit.app` (IrisFit 브랜드 패키지)
- **설계 모델**: **Option 2 (Display Name Model - 동명이인 허용 & 간소화 UX)**
- **상태**: `[x]` 구현 완료, SHA-1 지문 등록, 옵션 2 리팩토링 및 런타임 검증 완료

---

## 1. 개요 (Overview)
눈송이 응원 탭에서 유저가 원하는 표시용 닉네임을 설정하고, Firestore 서버 동기화 상태를 실시간 감지하며, AndroidX Credential Manager 기반 Google 소셜 로그인 연동을 통해 복잡한 `#XXXX` 태그나 중복 검사 절차 없이 극도로 간소화된 프로필 설정(Display Name Model)을 제공하는 모달 팝업(AlertDialog) 컴포넌트입니다.

---

## 2. 화면 상세 설명 (Screen Layout & UI Components)

팝업이 열릴 때부터 저장될 때까지의 시각적 컴포넌트 배치 및 인터랙션 순서입니다.

```
┌────────────────────────────────────────┐
│ [아이콘]  내 프로필 이름 설정             │  <-- 타이틀 (Badge Icon)
│  🟢/🟠/🔴 실시간 서버 동기화 인디케이터   │  <-- 실시간 백엔드 연결 상태 뱃지
├────────────────────────────────────────┤
│ 친구들이 나를 알아볼 수 있도록 표시용   │  <-- 안내 설명 텍스트
│ 닉네임을 지정해 주세요.                 │
│                                        │
│ ┌────────────────────────────────────┐ │  <-- Google 계정 연동 버튼 (상단 위치)
│ │ 🔵 Google 계정 연결하기            │ │      (연동 완료 시 "Google 계정 연동됨" 표출)
│ └────────────────────────────────────┘ │
│                                        │
│ ┌────────────────────────────────────┐ │  <-- 닉네임 입력 TextField (Google 연동 시 자동 입력)
│ │ 프로필 닉네임                       │ │      (※ 번거로운 #XXXX 태그 입력 및 중복검사 삭제)
│ │ 제다이                             │ │
│ └────────────────────────────────────┘ │
│                                        │
│ ┌────────────────────────────────────┐ │
│ │ 🔗 다른 폰에 내 프로필·응원 링크 공유 │ │  <-- 공유 버튼
│ └────────────────────────────────────┘ │
│                                        │
│                [ 닫기 ]    [ 저장 ]    │  <-- 하단 액션 버튼 (즉시 저장 가능)
└────────────────────────────────────────┘
```

---

## 3. 데이터 및 인증 설계 (Data & Authentication Design)

### 3.1 브랜드 패키지명 및 보안 서명 (Package & SHA-1 Security)
*   **어플리케이션 ID:** `com.irisfit.app` (IrisFit 브랜드 전용 패키지)
*   **OAuth 2.0 보안 서명:** 디버그 키스토어 SHA-1 지문 (`38:99:92:40:CA:DE:6C:DE:AE:BC:6A:FD:C9:59:16:5C:4E:C4:14:87`)이 Firebase Console에 등록되어 있어 실기기 구글 소셜 인증이 정상 수행됩니다.

### 3.2 Display Name 모델 및 로컬 저장소 (`PreferencesManager`)
*   **동명이인 허용 (Display Name Model):** 유저가 복잡한 `#XXXX` 4자리 숫자를 기입하거나 '닉네임 중복 검사'를 누를 필요 없이 원하는 닉네임을 자유롭게 쓸 수 있습니다. 백엔드에서는 Firebase `UID`로 유저를 식별하므로 데이터 충돌이 발생하지 않습니다.
*   **Local-First 저장:** 네트워크 단절 및 서버 오류 시에도 유저의 사용 편의성을 위해 로컬 저장소(`PreferencesManager`)에 닉네임이 즉시 수정 반영(Local-First Fallback)됩니다.

### 3.3 소셜 인증 및 프로필 소유권 연동 (`GoogleAuthManager`)
*   **인증 표준:** AndroidX `Credential Manager` + `GoogleIdTokenCredential` (`CredentialSelectorActivity` 바텀시트)
*   **계정 연동 (`linkWithCredential`):** 기존 익명 로그인 유저가 Google 계정을 연동할 때 `currentUser.linkWithCredential()`을 실행하여, 이전 익명 아이디에 생성되어 있던 데이터와 응원 히스토리를 손실 없이 Google 소셜 계정으로 승격/연동합니다.
*   **구글 이름 자동 완성:** Google 연동 성공 시, `user.displayName`을 닉네임 입력 필드(`nickInput`)에 자동으로 수집·입력해주어 수동 입력의 번거로움을 제거합니다 (필요 시 수정 가능).

### 3.4 Firestore 원격 저장소 스키마
프로필 저장 시 `FirebaseCheerRepository.registerProfileForUid`를 통해 원자적 트랜잭션(Transaction)으로 두 개의 컬렉션에 동시 기록됩니다.

1. **`users/{uid}` 문서 (유저 프로필 본문)**
   *   `uid` (String): Firebase Anonymous / Google Auth 고유 ID
   *   `nickname` (String): 정제된 닉네임 (최대 16자)
   *   `tagCode` (String): 시스템 부여 4자리 숫자 태그 (자동 관리)
   *   `handle` (String): `닉네임#태그` 형태의 통합 핸들
   *   `handleKey` (String): 핸들의 SHA-256 해시값 (문서 ID 키로 활용)
   *   `normalizedHandle` (String): 소문자 정규화된 핸들 (`lowercase`)
   *   `createdAt` (Timestamp): 최초 생성 시각
   *   `updatedAt` (Timestamp): 최종 수정 시각

2. **`handles/{handleKey}` 문서 (닉네임 중복 방지 인덱스)**
   *   `uid` (String): 해당 핸들을 점유한 유저의 UID
   *   *특이사항:* 동일한 `닉네임#태그` 조합이 타인과 중복될 경우, 시스템이 자동으로 고유 태그를 할당하여 저장 실패 없이 100% 매끄럽게 등록을 완료합니다.

---

## 4. 액션 흐름 및 이벤트 처리 (Action Flow)

### 4.1 팝업 최초 오픈 및 동적 서버 동기화 상태 검사 (Initialization & Health Check)
1. **상태 바인딩 (`myNick`):** 
   * `GlobalCheerManager`와 `PreferencesManager`에 저장된 유저의 기존 닉네임(`myNick`)을 불러와 팝업 내부 상태 변수(`nickInput`)의 초기값으로 바인딩합니다.
2. **실시간 Firestore 동기화 인디케이터 렌더링:**
   * 팝업 오픈 시 `FirebaseCheerRepository.checkConnectionStatus()`를 호출하여 실제 백엔드 연결 상태를 실시간 측정합니다.
   * 🟠 **확인 중 (주황색 점)**: `"Firestore 서버 연결 상태 확인 중…"`
   * 🟢 **동기화 정상 (초록색 점)**: `"Firestore 서버 동기화 정상"` (인증 & 통신 성공 시)
   * 🔴 **연결 오류 (빨간색 점)**: `"Firestore 서버 연결 오류 (인증/네트워크 확인 필요)"` (익명 인증 실패, 규칙 차단, 네트워크 오류 발생 시)

### 4.2 Google 계정 연결 버튼 클릭 시 (`signInWithGoogle`)
1. `GoogleAuthManager.signInWithGoogle` 실행 ➔ AndroidX Credential Manager 연동.
2. `google-services.json`에서 생성된 `default_web_client_id` 리소스를 동적으로 로딩하여 OAuth 인증 진행.
3. 시스템 바텀시트(`CredentialSelectorActivity`)에서 구글 계정 선택 ➔ `linkWithCredential`로 계정 연동 ➔ 구글 이메일 표출 카드 전환 ➔ `user.displayName`을 닉네임 입력필드에 자동 입력.

### 4.3 저장 버튼 클릭 시 (`saveProfile`) 동작 순서
1. **입력값 정제 (Sanitization):** 
   * 닉네임: 좌우 공백 제거(`trim()`), 최대 16자 제한.
2. **Local-First 저장 및 Firestore 트랜잭션 실행:** 
   * `GlobalCheerManager.updateMyProfile`: 로컬 메모리 및 `PreferencesManager`에 프로필 즉시 반영 ➔ Firestore `users`, `handles` 원자적 문서 갱신 시도.
3. **결과 처리:**
   * **성공 시:** 팝업 닫기(`showProfileDialog = false`), 성공 토스트 표출 및 공유 플로우 연동.

---

## 5. 입력 제한 및 보안 정책 (Input Restrictions & Security Rules)

1. **간소화된 Display Name UX:**
   * 유저에게 번거로운 `#XXXX` 태그 수동 입력이나 '닉네임 중복 검사' 단계를 강제하지 않으며, 단 한번의 [저장] 클릭으로 즉시 설정이 완료됩니다.
2. **입력값 살균 및 인젝션 방지 (`sanitizeHandlePart`):**
   * 닉네임은 최대 16자로 제한되며, 보안에 위협이 되는 개행문자 및 특수 기호(`\r`, `\n`, `\t`, `<`, `>`, `"`, `'`)는 입력 시 자동으로 제거됩니다.
3. **Google 소셜 계정 연동을 통한 프로필 보호:**
   * 익명 계정의 유실 가능성을 차단하기 위해 Google 계정 연동을 전면에 배치하여 유저의 프로필 소유권을 완벽히 보호합니다.
