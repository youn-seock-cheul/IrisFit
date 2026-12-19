# [상세 설계서] 내 프로필 이름 설정 팝업 (Profile Settings Dialog)

- **문서 ID**: `DES-POPUP-PROFILE-01`
- **관련 파일**: `CheerTab.kt`, `FirebaseCheerRepository.kt`, `GlobalCheerManager.kt`
- **상태**: `[x]` 구현 완료 및 검증 완료

---

## 1. 개요 (Overview)
눈송이 응원 탭에서 유저의 닉네임과 고유 태그(`#XXXX`)를 생성·수정하고, Firestore 서버와의 동기화 상태를 관리하는 모달 팝업(AlertDialog) 컴포넌트입니다.

---

## 2. 상세 기능 명세 (Detailed Specifications)

### 2.1 Firestore 닉네임/태그 중복 실시간 검증
*   **동작 방식:** 유저가 닉네임(`nickInput`) 또는 태그(`tagInput`)를 수정할 때마다 `LaunchedEffect` 내에서 0.4초 디바운스(Debounce)를 거쳐 `FirebaseCheerRepository.resolveRegisteredHandle`을 호출합니다.
*   **유효성 검사:** 이미 Firestore의 `HANDLES` 컬렉션에 다른 유저가 선점한 핸들(`nickname#tag`)인 경우, 입력창 하단에 에러 문구(`"이미 사용 중인 닉네임과 태그 조합입니다."`)를 노출하고 저장 버튼(`confirmButton`, 공유 버튼)을 비활성화하여 중복 등록을 방지합니다.

### 2.2 전화번호 기반 고유 태그 기본값 자동 생성
*   **동작 방식:** 팝업 최초 진입 시 기존 저장된 태그가 없거나 기본값(`"4821"`)인 경우, 기기의 `TelephonyManager.line1Number`를 조회하여 전화번호 뒷자리 4자리를 추출합니다.
*   **폴백(Fallback):** 전화번호를 가져올 수 없는 환경(권한 제한 또는 에뮬레이터)이거나 정보가 없을 경우 기존과 같이 `(1000..9999).random().toString()`을 통해 랜덤 4자리 숫자로 안전하게 자동 생성합니다.

### 2.3 Firestore 서버 동기화 상태 인디케이터
*   **동작 방식:** 팝업창 상단(설명 문구 바로 위)에 유저의 시선을 크게 방해하지 않도록 아주 은은하게(Subtle) 초록색 상태 점(`CircleShape`)과 함께 `"Firestore 서버 동기화 정상"` 텍스트 뱃지를 렌더링합니다.

---

## 3. 사용 기술 및 모듈
*   **UI Framework:** Jetpack Compose (`AlertDialog`, `OutlinedTextField`, `Column`, `Row`)
*   **Backend & Network:** Firebase Firestore (`HANDLES`, `USERS` 컬렉션), `TelephonyManager`
*   **State Management:** Jetpack Compose `remember`, `mutableStateOf`, `LaunchedEffect`, `GlobalCheerManager` StateFlow
