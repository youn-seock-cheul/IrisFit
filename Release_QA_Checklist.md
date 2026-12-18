# IrisFit 출시 검증 및 QA 체크리스트 (Release & QA Checklist)

본 문서는 스토어 배포 직전 및 주요 기능 머지 시 확인해야 할 수동/자동 테스트 항목을 하나로 통합한 기준서입니다. 여러 곳에 흩어져 있던 `P0_RELEASE_REVIEW`, `MANUAL_TEST_MATRIX`, `MARKER` 가이드라인을 하나로 병합했습니다.

---

## 1. 자동화 테스트 (Automated Testing)

CI/CD 또는 로컬 배포 전에 반드시 통과해야 하는 명령어입니다.

### 1.1 단위 테스트 (Unit Tests)
```bash
./gradlew app:testDebugUnitTest
```
*   **목적:** 배터리 감쇄 수식(`EyeBatteryCalculator`), 번역 맵핑, 센서 가중치 계산 등이 정확히 수행되는지 확인.

### 1.2 정적 분석 (Lint)
```bash
./gradlew app:lintRelease
```
*   **목적:** 사용되지 않는 리소스 발견, Android SDK 버전 호환성 체크, 잠재적 크래시 원인 제거.

---

## 2. 수동 QA 체크리스트 (Manual QA Matrix)

실 기기(Physical Device)에서 직접 구동하며 확인해야 하는 항목입니다.

### 2.1 권한 및 진입 로직 (Permissions & Onboarding)
- [ ] **초기 진입:** 앱 최초 실행 시 `POST_NOTIFICATIONS`, `USAGE_STATS` 등 필수/선택 권한 요청 팝업이 순서대로 뜨는가?
- [ ] **Health Connect:** 설정 메뉴에서 '건강 데이터 연동'을 눌렀을 때, `READ_SLEEP`, `READ_STEPS` 권한 요청 창이 정상 호출되는가?
- [ ] **거부 시나리오:** 특정 권한을 거부해도 앱이 크래시 없이 적절한 폴백(기본 UI)을 보여주는가?

### 2.2 센서 및 배터리 산출 (Sensors & Battery Engine)
- [ ] **자세 감지 변경:** 기기를 책상 위에 엎어두거나(`FACE_DOWN`), 누워서(`LYING_DOWN_VIEWING`) 볼 때, 500ms~3.5초 이내에 UI에 실시간 자세 아이콘이 반영되는가?
- [ ] **배터리 차감 속도:** 화면을 켜둔 상태로 방치했을 때 설정된 감쇄율(15분당 -1.0%)에 맞춰 실시간으로 배터리 잔량이 줄어드는가?
- [ ] **배터리 상/하한선:** 배터리 점수가 100%를 초과하거나 20%(또는 0%) 미만으로 떨어지지 않는지 확인(Clamp 로직 검증).

### 2.3 Firebase 소셜 기능 (Cheer)
- [ ] **익명 로그인:** 앱 실행 시 Firebase Auth에 익명 유저가 생성되는가? (Firebase Console 확인)
- [ ] **응원 발송/수신:** 다른 유저에게 응원 전송 시 Firestore에 데이터가 정상 저장되고, 푸시 알림(FCM)이 도착하는가?

### 2.4 UI / UX / 기타 컴포넌트
- [ ] **다국어 대응:** OS 언어를 변경했을 때(영어, 한국어, 불어, 중국어 등), 정적 맵과 자동 번역(AICore/Fallback)이 어색함 없이 바로 UI에 반영되는가?
- [ ] **다이나믹 런처 아이콘:** 앱 내부에서 아이콘 테마를 변경했을 때, 홈 화면의 앱 아이콘이 (최대 수 초 이내에) 정상적으로 바뀌는가?
- [ ] **위젯 1 동작:** 홈 화면에 위젯(4x2)을 꺼내두고 인앱에서 휴식을 완료했을 때, 위젯의 수치도 갱신되는가?

---

## 3. Play Console 출시 제출 전 점검 (Release Final Check)
- [ ] `build.gradle.kts`의 `versionCode`, `versionName`이 이전 버전보다 높게 설정되었는가?
- [ ] `keystore.properties`를 이용한 릴리즈 빌드 서명(`app:assembleRelease` 또는 `app:bundleRelease`)이 성공하는가?
- [ ] (필수) 스토어 정책에 위배되는 "의학적/치료 목적"이라는 단어가 앱 UI나 스토어 등록 정보(`STORE_LISTING_DRAFT.ko.md`)에 없는지 최종 확인.
- [ ] (필수) 수집하는 데이터(Firebase Auth, Usage Stats, Health) 내역이 `PRIVACY_POLICY.md` 및 Google Play 데이터 보안 양식에 일치하게 기입되었는가?
