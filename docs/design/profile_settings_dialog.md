# [상세 설계서] 내 프로필 이름 설정 팝업 (Profile Settings Dialog)

- **문서 ID**: `DES-POPUP-PROFILE-01`
- **관련 파일**: `CheerTab.kt`, `FirebaseCheerRepository.kt`, `GlobalCheerManager.kt`, `GoogleAuthManager.kt`
- **앱 패키지명**: `com.irisfit.app` (IrisFit 브랜드 패키지)
- **상태**: `[x]` 구현 완료, SHA-1 지문 등록 및 실기기(Galaxy S24) 연동 검증 완료

---

## 1. 개요 (Overview)
눈송이 응원 탭에서 유저의 닉네임과 고유 태그(`#XXXX`)를 생성·수정하고, Firestore 서버 동기화 상태를 실시간 감지하며, AndroidX Credential Manager 기반 Google 소셜 로그인 연동을 통해 프로필 소유권을 안전하게 보관하는 모달 팝업(AlertDialog) 컴포넌트입니다.

---

## 2. 화면 상세 설명 (Screen Layout & UI Components)

팝업이 열릴 때부터 저장될 때까지의 시각적 컴포넌트 배치 및 인터랙션 순서입니다.

```
┌────────────────────────────────────────┐
│ [아이콘]  내 프로필 이름 설정             │  <-- 타이틀 (Badge Icon)
│  🟢/🟠/🔴 실시간 서버 동기화 인디케이터   │  <-- 실시간 백엔드 연결 상태 뱃지
├────────────────────────────────────────┤
│ 다른 폰의 친구가 나를 찾고 응원을 주고   │  <-- 안내 설명 텍스트
│ 받을 수 있도록 닉네임과 태그를 지정하세요. │
│                                        │
│ ┌────────────────────────────────────┐ │  <-- Google 계정 연동 버튼 (상단 위치, 옵션 A)
│ │ 🔵 Google 계정 연결하기            │ │      (연동 완료 시 "Google 계정 연동됨" 표출)
│ └────────────────────────────────────┘ │
│                                        │
│ ┌────────────────────────────────────┐ │  <-- 닉네임 입력 TextField (Google 연동 시 자동 완성)
│ │ 프로필 닉네임                       │ │
│ │ 제다이                             │ │
│ └────────────────────────────────────┘ │
│                                        │
│ ┌────────────────────────────────────┐ │  <-- 태그 입력 TextField (전화번호 뒷자리 기본값)
│ │ 고유 태그 (숫자 4자리)              │ │
│ │ # 8570                             │ │
│ └────────────────────────────────────┘ │
│ (※ 중복 시: "이미 사용 중인 조합입니다" 노출)│
│                                        │
│ ┌────────────────────────────────────┐ │
│ │ 🔗 다른 폰에 내 프로필·응원 링크 공유 │ │  <-- 공유 버튼
│ └────────────────────────────────────┘ │
│                                        │
│                [ 닫기 ]    [ 저장 ]    │  <-- 하단 액션 버튼
└────────────────────────────────────────┘
```

---

## 3. 데이터 및 인증 설계 (Data & Authentication Design)

### 3.1 브랜드 패키지명 및 보안 서명 (Package & SHA-1 Security)
*   **어플리케이션 ID:** `com.irisfit.app` (IrisFit 브랜드 전용 패키지)
*   **OAuth 2.0 보안 서명:** 디버그 키스토어 SHA-1 지문 (`38:99:92:40:CA:DE:6C:DE:AE:BC:6A:FD:C9:59:16:5C:4E:C4:14:87`)이 Firebase Console에 등록되어 있어 실기기 구글 소셜 인증이 정상 수행됩니다.

### 3.2 로컬 저장소 (`PreferencesManager`) - Local-First
*   `userNickname`: 유저가 지정한 닉네임 문자열 (기본값: `"IrisUser"`)
*   `userTagCode`: 4자리 고유 숫자 태그 문자열 (기본값: 전화번호 뒷자리 4자리 또는 랜덤 4자리)
*   *특이사항:* 네트워크 단절 및 서버 오류 시에도 유저의 사용 편의성을 위해 로컬 저장소(`PreferencesManager`)에 닉네임/태그가 즉시 수정 반영(Local-First Fallback)됩니다.

### 3.3 소셜 인증 및 프로필 소유권 연동 (`GoogleAuthManager`)
*   **인증 표준:** AndroidX `Credential Manager` + `GoogleIdTokenCredential` (`CredentialSelectorActivity` 바텀시트)
*   **계정 연동 (`linkWithCredential`):** 기존 익명 로그인 유저가 Google 계정을 연동할 때 `currentUser.linkWithCredential()`을 실행하여, 이전 익명 아이디에 생성되어 있던 데이터와 응원 히스토리를 손실 없이 Google 소셜 계정으로 승격/연동합니다.
*   **구글 이름 자동 완성:** Google 연동 성공 시, `user.displayName`을 닉네임 입력 필드(`nickInput`)에 자동으로 수집·입력해주어 수동 입력의 번거로움을 제거합니다 (필요 시 수정 가능).

### 3.4 Firestore 원격 저장소 스키마
프로필 저장 시 `FirebaseCheerRepository.registerProfileForUid`를 통해 원자적 트랜잭션(Transaction)으로 두 개의 컬렉션에 동시 기록됩니다.

1. **`users/{uid}` 문서 (유저 프로필 본문)**
   *   `uid` (String): Firebase Anonymous / Google Auth 고유 ID
   *   `nickname` (String): 정제된 닉네임 (최대 16자)
   *   `tagCode` (String): 4자리 숫자 태그
   *   `handle` (String): `닉네임#태그` 형태의 통합 핸들 (예: `제다이#8570`)
   *   `handleKey` (String): 핸들의 SHA-256 해시값 (문서 ID 키로 활용)
   *   `normalizedHandle` (String): 소문자 정규화된 핸들 (`lowercase`)
   *   `createdAt` (Timestamp): 최초 생성 시각
   *   `updatedAt` (Timestamp): 최종 수정 시각

2. **`handles/{handleKey}` 문서 (닉네임 중복 방지 인덱스)**
   *   `uid` (String): 해당 핸들을 점유한 유저의 UID
   *   `handle` (String): `닉네임#태그`
   *   `normalizedHandle` (String): 정규화된 핸들
   *   *특이사항:* 트랜잭션 내에서 `newHandleRef.exists() && newHandleRef.getString("uid") != uid` 조건을 검사하여, 다른 유저가 이미 선점한 핸들일 경우 `HandleAlreadyTakenException`(`handle_taken`)을 발생시켜 중복 등록을 원천 차단합니다.

---

## 4. 액션 흐름 및 이벤트 처리 (Action Flow)

### 4.1 팝업 최초 오픈 및 동적 서버 동기화 상태 검사 (Initialization & Health Check)
1. **상태 바인딩 (`myNick`, `myTag`):** 
   * `GlobalCheerManager`와 `PreferencesManager`에 저장된 유저의 기존 닉네임(`myNick`)과 태그(`myTag`)를 불러와 팝업 내부 상태 변수(`nickInput`, `tagInput`)의 초기값으로 바인딩합니다.
2. **전화번호 기반 기본 태그 생성 검사:**
   * 기존 태그가 비어 있거나 시스템 기본값(`"4821"`)인 경우, 기기의 `TelephonyManager.line1Number`를 조회하여 전화번호 뒷자리 4자리를 추출하여 태그 초기값으로 지정하며, 실패 시 랜덤 4자리 숫자로 안심 폴백 지정합니다.
3. **실시간 Firestore 동기화 인디케이터 렌더링:**
   * 팝업 오픈 시 `FirebaseCheerRepository.checkConnectionStatus()`를 호출하여 실제 백엔드 연결 상태를 실시간 측정합니다.
   * 🟠 **확인 중 (주황색 점)**: `"Firestore 서버 연결 상태 확인 중…"`
   * 🟢 **동기화 정상 (초록색 점)**: `"Firestore 서버 동기화 정상"` (인증 & 통신 성공 시)
   * 🔴 **연결 오류 (빨간색 점)**: `"Firestore 서버 연결 오류 (인증/네트워크 확인 필요)"` (익명 인증 실패, 규칙 차단, 네트워크 오류 발생 시)

### 4.2 Google 계정 연결 버튼 클릭 시 (`signInWithGoogle`)
1. `GoogleAuthManager.signInWithGoogle` 실행 ➔ AndroidX Credential Manager 연동.
2. `google-services.json`에서 생성된 `default_web_client_id` 리소스를 동적으로 로딩하여 OAuth 인증 진행.
3. 시스템 바텀시트(`CredentialSelectorActivity`)에서 구글 계정 선택 ➔ `linkWithCredential`로 계정 연동 ➔ 구글 이메일 표출 카드 전환 ➔ `user.displayName`을 닉네임 입력필드에 자동 입력.

### 4.3 중복 검사 버튼 클릭 시 (`checkAvailability`)
1. **입력값 1차 검증:** 닉네임 공백 여부 및 태그 4자리 완성 여부 확인.
2. **서버 조회 요청 (`FirebaseCheerRepository.resolveRegisteredHandle`):**
   * 현재 입력된 `닉네임#태그` 조합이 Firestore `handles` 컬렉션에 이미 존재하는지 조회.
   * 타인이 사용 중인 경우: `isHandleChecked = false`, 에러 메시지 노출 (`"이미 다른 사용자가 등록한 닉네임/태그 조합입니다"`).
   * 사용 가능한 경우: `isHandleChecked = true`, 성공 메시지 노출 (`"사용 가능한 닉네임 및 태그입니다!"`) 및 저장 버튼 활성화.

### 4.4 저장 버튼 클릭 시 (`saveProfile`) 동작 순서
1. **입력값 정제 (Sanitization):** 
   * 닉네임: 좌우 공백 제거(`trim()`), 최대 16자 제한.
   * 태그: 숫자만 필터링(`isDigit()`) 후 4자리 패딩(`padStart(4, '0').take(4)`).
2. **유효성 검사:** 
   * **[필수 조건]** `isHandleChecked`가 반드시 참(중복 검사 통과 상태)이어야만 저장 가능. 
   * 닉네임이나 태그가 변경되면 `isHandleChecked`가 자동으로 거짓으로 초기화되므로 재검사 필수.
3. **Local-First 저장 및 Firestore 트랜잭션 실행:** 
   * `GlobalCheerManager.updateMyProfile`: 로컬 메모리 및 `PreferencesManager`에 프로필 즉시 반영 ➔ Firestore `users`, `handles` 원자적 문서 갱신 시도.
4. **결과 처리:**
   * **성공 시:** 팝업 닫기(`showProfileDialog = false`), 성공 토스트 표출 및 공유 플로우 연동.
   * **실패 시 (`handle_taken` 등):** 에러 토스트 안내 (로컬 프로필은 유저 편의를 위해 수정 상태 유지).

---

## 5. 입력 제한 및 보안 정책 (Input Restrictions & Security Rules)

1. **닉네임 중복 규칙 (Composite Uniqueness):**
   * **`닉네임 + 고유 태그` 전체 조합(`nickname#tag`)**이 전 세계(Firestore)에서 단 하나만 존재하도록 유니크 키(SHA-256 Hash Key)로 관리합니다.
2. **입력값 살균 및 인젝션 방지 (`sanitizeHandlePart`):**
   * 닉네임은 최대 16자로 제한되며, 보안에 위협이 되는 개행문자 및 특수 기호(`\r`, `\n`, `\t`, `<`, `>`, `"`, `'`)는 입력 시 자동으로 제거됩니다.
   * 태그는 오직 숫자(`0~9`)만 입력 가능하도록 강제됩니다.
3. **Google 소셜 계정 연동을 통한 프로필 보호:**
   * 익명 계정의 유실 가능성을 차단하기 위해 Google 계정 연동을 전면에 배치하여 유저의 프로필 소유권을 완벽히 보호합니다.
