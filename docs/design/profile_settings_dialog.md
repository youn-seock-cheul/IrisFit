# [상세 설계서] 내 프로필 이름 설정 팝업 (Profile Settings Dialog)

- **문서 ID**: `DES-POPUP-PROFILE-01`
- **관련 파일**: `CheerTab.kt`, `FirebaseCheerRepository.kt`, `GlobalCheerManager.kt`
- **상태**: `[x]` 구현 완료 및 검증 완료

---

## 1. 개요 (Overview)
눈송이 응원 탭에서 유저의 닉네임과 고유 태그(`#XXXX`)를 생성·수정하고, Firestore 서버와의 동기화 상태를 관리하는 모달 팝업(AlertDialog) 컴포넌트입니다.

---

## 2. 화면 상세 설명 (Screen Layout & UI Components)

팝업이 열릴 때부터 저장될 때까지의 시각적 컴포넌트 배치 및 인터랙션 순서입니다.

```
┌────────────────────────────────────────┐
│ [아이콘]  내 프로필 이름 설정             │  <-- 타이틀 (Badge Icon)
│  🟢 Firestore 서버 동기화 정상         │  <-- 은은한 서버 동기화 상태 뱃지
├────────────────────────────────────────┤
│ 다른 폰의 친구가 나를 찾고 응원을 주고   │  <-- 안내 설명 텍스트
│ 받을 수 있도록 닉네임과 태그를 지정하세요. │
│                                        │
│ ┌────────────────────────────────────┐ │
│ │ 프로필 닉네임                       │ │  <-- 닉네임 입력 TextField (최대 16자)
│ │ 제다이                             │ │
│ └────────────────────────────────────┘ │
│                                        │
│ ┌────────────────────────────────────┐ │
│ │ 고유 태그 (숫자 4자리)              │ │  <-- 태그 입력 TextField (전화번호 뒷자리 기본값)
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

## 3. 데이터 설계 및 Firestore 스키마 (Data Design & Schema)

### 3.1 로컬 저장소 (`PreferencesManager`)
*   `userNickname`: 유저가 지정한 닉네임 문자열 (기본값: `"IrisUser"`)
*   `userTagCode`: 4자리 고유 숫자 태그 문자열 (기본값: 전화번호 뒷자리 4자리 또는 랜덤 4자리)

### 3.2 Firestore 원격 저장소 스키마
프로필 저장 시 `FirebaseCheerRepository.registerProfileForUid`를 통해 원자적 트랜잭션(Transaction)으로 두 개의 컬렉션에 동시 기록됩니다.

1. **`users/{uid}` 문서 (유저 프로필 본문)**
   *   `uid` (String): Firebase Anonymous Auth 고유 ID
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

### 4.1 팝업 최초 오픈 시 초기화 동작 (Initialization Flow)
1. **상태 바인딩 (`myNick`, `myTag`):** 
   * `GlobalCheerManager`와 `PreferencesManager`에 저장된 유저의 기존 닉네임(`myNick`)과 태그(`myTag`)를 불러와 팝업 내부 상태 변수(`nickInput`, `tagInput`)의 초기값으로 바인딩합니다.
2. **전화번호 기반 기본 태그 생성 검사:**
   * 기존 태그가 비어 있거나 시스템 기본값(`"4821"`)인 경우, 기기의 `TelephonyManager.line1Number`를 조회하여 전화번호 뒷자리 4자리를 추출하여 태그 초기값으로 지정합니다.
   * 전화번호를 가져올 수 없는 경우 랜덤 4자리 숫자로 안전하게 폴백(Fallback) 지정합니다.
3. **서버 동기화 상태 뱃지 렌더링:**
   * 팝업 오픈과 동시에 초록색 인디케이터 점과 `"Firestore 서버 동기화 정상"` 문구를 타이틀 하단에 렌더링하여 현재 백엔드 연동 상태를 은은하게 안내합니다.

### 4.2 중복 검사 버튼 클릭 시 (`checkAvailability`)
1. **입력값 1차 검증:** 닉네임 공백 여부 및 태그 4자리 완성 여부 확인.
2. **서버 조회 요청 (`FirebaseCheerRepository.resolveRegisteredHandle`):**
   * 현재 입력된 `닉네임#태그` 조합이 Firestore `handles` 컬렉션에 이미 존재하는지 조회.
   * 타인이 사용 중인 경우: `isHandleChecked = false`, 에러 메시지 노출 (`"이미 다른 사용자가 등록한 닉네임/태그 조합입니다"`).
   * 사용 가능한 경우: `isHandleChecked = true`, 성공 메시지 노출 (`"사용 가능한 닉네임 및 태그입니다!"`) 및 저장 버튼 활성화.

### 4.3 저장 버튼 클릭 시 (`saveProfile`) 동작 순서
1. **입력값 정제 (Sanitization):** 
   * 닉네임: 좌우 공백 제거(`trim()`), 최대 16자 제한.
   * 태그: 숫자만 필터링(`isDigit()`) 후 4자리 패딩(`padStart(4, '0').take(4)`).
2. **유효성 검사:** 
   * **[필수 조건]** `isHandleChecked`가 반드시 참(중복 검사 통과 상태)이어야만 저장 가능. 
   * 닉네임이나 태그가 변경되면 `isHandleChecked`가 자동으로 거짓으로 초기화되므로 재검사 필수.
3. **로딩 상태 진입:** 
   * `isSavingProfile = true`로 전환하여 저장 중 상태 표시 (버튼 비활성화로 중복 클릭 방지).
4. **Firestore 트랜잭션 실행 (`GlobalCheerManager.updateMyProfile` ➔ `FirebaseCheerRepository.registerProfile`):**
   * 서버 측에서 동일한 핸들(`nickname#tag`)이 타인에 의해 이미 점유되었는지 원자적으로 재검증.
   * 점유된 경우 `handle_taken` 에러 반환.
   * 정상인 경우 로컬 `PreferencesManager` 갱신 및 Firestore `users`, `handles` 문서 갱신 완료.
5. **결과 처리:**
   * **성공 시:** 팝업 닫기(`showProfileDialog = false`), 성공 토스트 팝업 표출 (`"프로필이 성공적으로 저장되었습니다"` 또는 공유 링크 플로우 연계).
   * **실패 시 (`handle_taken` 등):** `isSavingProfile = false` 복원 후 에러 토스트 안내.

---

## 5. 입력 제한 및 보안 정책 (Input Restrictions & Security Rules)

1. **닉네임 중복 규칙 (Composite Uniqueness):**
   * 닉네임 단독으로는 중복이 허용되나, **`닉네임 + 고유 태그` 전체 조합(`nickname#tag`)**이 전 세계(Firestore)에서 단 하나만 존재하도록 유니크 키(SHA-256 Hash Key)로 관리합니다.
2. **입력값 살균 및 인젝션 방지 (`sanitizeHandlePart`):**
   * 닉네임은 최대 16자로 제한되며, 보안에 위협이 되는 개행문자 및 특수 기호(`\r`, `\n`, `\t`, `<`, `>`, `"`, `'`)는 입력 시 자동으로 제거됩니다.
   * 태그는 오직 숫자(`0~9`)만 입력 가능하도록 강제되어 NoSQL 인젝션이나 비정상적인 문자열 주입을 원천 차단합니다.
