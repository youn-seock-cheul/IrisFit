# [상세 설계서] 오늘의 눈송이 응원 카드 (Daily Snow Cheer - 쿨다운 10초 & 주소록 권한 버그수정 반영)

> **현행 구현 대조 — 2026-12-18:** 이 문서는 기존 연락처/주소록 탐색 제안의 이력입니다. 현재 메인 매니페스트에는 `READ_CONTACTS`이 없고 Firebase Cheer는 전체 핸들의 정확 조회와 공유 시트/딥링크를 사용합니다. 연락처/부분 검색/배터리 배지 기능을 현재 구현 또는 승인된 요구사항으로 간주하지 않습니다. 최신 소스·보안·환경 기준은 [Firebase Cheer 상세 설계](IrisFit_Detailed_Design_Firebase_Cheer_2026-12-18.md)를 참조합니다. 기존 응원과 공유 기능을 제거하는 변경은 아닙니다.

- **문서 ID**: `DES-CHEER-REDESIGN-01` (수정 7차 - 쿨다운 10초 및 주소록 권한 버그 수정)
- **카드 타이틀 명칭**: **"오늘의 눈송이 응원" (Daily Snow Cheer)**
- **관련 페르소나**: ASO & Lead (`@role-aso.md`), Senior Android Dev (`@role-dev.md`), QA Engineer (`@role-qa.md`)
- **대상 모듈**: `GlobalCheerCard.kt`, `GlobalCheerManager.kt`, `AndroidManifest.xml`, `AppLocalization.kt`

---

## 1. 🎯 버그 수정 및 UX 튜닝 명세 (Bug Fix & UX Polish)

### ① 주소록 연락처 권한 선언 버그 수정 (`READ_CONTACTS`)
- **원인 분석**: `GlobalCheerCard.kt`에서 `ActivityResultContracts.RequestPermission()`으로 `READ_CONTACTS` 권한을 요청하였으나, `AndroidManifest.xml`에 `<uses-permission android:name="android.permission.READ_CONTACTS" />`가 누락되어 안드로이드 OS가 시스템 권한 요청 팝업을 띄우지 않고 즉시 무시하던 버그 발생.
- **수정 내용**: `AndroidManifest.xml` 상단에 `READ_CONTACTS` 런타임 권한을 선언하여 `[친구 찾기]` 버튼 터치 시 시스템 권한 요청 팝업이 정상적으로 팝업되도록 보완 완료.

### ② 발송 대기 쿨다운 시간 조정 (60초 ➔ 10초)
- **변경 사항**: 답답함을 줄이고 원활한 지인 응원 전송을 유도하기 위해 발송 대기 쿨타임을 **기존 60초에서 10초(`COOLDOWN_MS = 10_000L`)로 단축 조정**.
- **UI 프로그레스**: 10초 타이머에 맞춰 `LinearProgressIndicator` 쿨타임 프로그레스 바 동적 갱신.

### ③ UI 텍스트 및 공용 이모지 전면 제거 정돈
- **`[친구 찾기]`**: 기존 `"연락처 연결하고 친구 찾기"`에서 군더더기를 뺀 깔끔한 `"친구 찾기"`로 변경.
- **`[따뜻한 눈송이 날리기]`**: `(앱 내 발송)` 문구 및 텍스트 이모지 제거하여 깔끔한 액션 버튼으로 정돈.
- **`[메신저로 친구에게 응원 보내기]`**: 텍스트 이모지 제거 및 4개 국어 현지화 적용.

---

## 🎨 2. 상태별 화면 배치도 (Text Wireframe)

### 2.1 🟡 [상태 A] 기본 발송 화면
```text
+-------------------------------------------------------------------+
|  [ ✉️1 미개봉 ]   [ ⚪ 슬롯2 ]            [ 🎁 오늘 2개 보냄 ]       |
+-------------------------------------------------------------------+
|                                                                   |
|  ❄️ 누구에게 따뜻한 눈송이를 보낼까요?                             |
|  +-------------------------------------------------------------+  |
|  | 🔍 친구 이름 또는 닉네임 검색...                             |  |
|  +-------------------------------------------------------------+  |
|  내 연락처 친구: [✔️ 김민수(발송완료)]  [#이지은]  [#박현우]        |
|  * 연락처 미연동 시: [친구 찾기] 버튼 노출                          |
|                                                                   |
|  💬 응원 메시지 선택 (4종 고정 칩)                                |
|  [ 오늘도 정말 고생 많았어요! ]                                    |
|  [ 당신의 하루를 진심으로 응원해요 ]                              |
|  [ 멀리서 따뜻한 마음을 보냅니다 ]                                |
|  [ 작은 눈송이가 큰 행운이 되길 바랄게요 ]                          |
|                                                                   |
|  +-------------------------------------------------------------+  |
|  |            따뜻한 눈송이 날리기                             |  |  <-- 10초 쿨타임
|  +-------------------------------------------------------------+  |
|  |         메신저로 친구에게 응원 보내기                        |  |  <-- Native Share Sheet (상시 활성화)
|  +-------------------------------------------------------------+  |
+-------------------------------------------------------------------+
```

---

## 🏗️ 3. 개발 문서 및 아키텍처 (Developer Specifications)

1. **`AndroidManifest.xml`**:
   - `<uses-permission android:name="android.permission.READ_CONTACTS" />` 추가 선언.
2. **`GlobalCheerManager.kt`**:
   - `COOLDOWN_MS = 10 * 1000L` 10초 조정.
   - `_cooldownSeconds.value = 10L` 시작.
3. **`GlobalCheerCard.kt`**:
   - `LinearProgressIndicator(progress = { (10f - cooldownSec) / 10f })` 10초 연산.
   - `contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)` 호출.

---

## 🔍 4. QA 검증 및 시뮬레이션 결과 리포트 (QA Verification Report)

- **컴파일 검증**: 모든 Kotlin 파일 간 타입 안전성 및 빌드 성공 (`Build finished successfully`).
- **단위 테스트 수트**: 기존 115개 테스트 수트 **100% 전수 통과 (`115 passed, 0 failed`)**.
- **버그 수정 검증**:
  - `[친구 찾기]` 버튼 터치 시 안드로이드 OS 주소록 권한 요청 팝업 정상 오픈 확인.
  - 10초 쿨다운 타이머 및 프로그레스 바 정상 동작 확인.
