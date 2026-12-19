# Developer Handoff — Firebase Cheer

- **요구사항:** `IRIS-REQ-CHEER-001`
- **상세 설계:** `IRIS-DD-IRIS-REQ-CHEER-001-R1`
- **개발 작업:** `IRIS-DEV-IRIS-REQ-CHEER-001-01`
- **기준일:** 2026-12-18
- **역할/상태:** Developer 인계 초안; 소스 연결 상태이며 Firebase QA BLOCKED
- **제품 범위:** 기존 기능 보존. 기능 삭제·숨김·Release 비활성화 없음

## 사용자 결정과 목표 흐름

- Firebase project: `irisfit-c05e5`
- Firestore: `(default)`, Standard
- Firebase Auth: 익명 로그인
- 목표: 프로필을 Firestore에 등록하고, 응원을 Firestore에 저장한 뒤 FCM 전송 요청을 수행하며 문서 상태를 기록한다. 수신 앱은 Firestore 받은함을 사용한다. 감사 응답은 저장하고 원 발신자에게 한 번 알리며 응원 핑퐁은 만들지 않는다.

## 구현 범위

### Android

- `FirebaseCheerRepository.kt`: 익명 Auth, UID 프로필/고유 핸들 매핑, FID 등록, 정확 핸들 조회, Firestore 메시지 작성 및 상태 관찰, 받은함 구독, 확인/감사 반응 트랜잭션.
- `GlobalCheerManager.kt`: 로컬 성장·쿨다운·공유 경로를 유지하면서 Firebase 프로필/응원 경로를 연결한다. 원격 받은함은 최대 12개 문서를 읽고 기존 UX의 활성 2개와 FIFO 대기열 최대 10개를 로컬 저장한다. 만료/초과 처리를 recipient acknowledgement로 반영한다.
- `CheerTab.kt`: 프로필 저장 뒤 공유, 전체 핸들의 정확 조회, 비동기 전송 상태/실패 안내, 기존 시스템 공유 시트.
- `OnboardingScreen.kt`: 프로필 Firebase 저장 성공 뒤 온보딩 완료.
- `MainActivity.kt`, `IrisFitFirebaseMessagingService.kt`, Android manifest: 앱 초기화, FCM 등록/수신 및 알림에서 Cheer 탭 진입.
- `app/build.gradle.kts`, `gradle/libs.versions.toml`: Google Services plugin 및 Firebase Auth/Firestore/Messaging/Functions dependencies.
- 기존 로컬 딥링크 수신과 눈사람 성장 로직은 유지한다.

### Cloud Functions 및 Firestore

- `functions/index.js`: cheer 생성 이벤트의 입력·프로필·핸들 키 검증, UID당 10초 쿨다운/24시간 수신자 중복 제한, FID FCM 전송, `pending → sending → sent|failed` 상태 기록.
- 핸들 키를 Node `crypto` SHA-256으로 서버에서 재계산하고 발신/수신의 profile 및 mapping 문서와 대조한다. Firestore Rules에서 해시를 검증할 수 없는 한계를 보완한다.
- 감사 반응 Function은 원 응원 문서가 존재하고 UIDs가 맞으며 수신 확인된 상태인지 재검사한 뒤 원 발신자에게 알림을 보낸다.
- `firestore.rules`: default deny, private UID records, message party access, constrained recipient acknowledgement, server-only rate documents.
- `firestore.indexes.json`: recipient acknowledgement/createdAt inbox query composite index.

## 구현 경계와 남은 차이

- 2-slot/10-queue/7-day 정책은 앱 처리다. 현재 서버 원자 큐나 Firestore TTL로 구현되지 않았다.
- deterministic exact-handle get은 인증 사용자에게 열려 있어 키 추측 열거 위험이 남는다. Rules는 등록시 SHA-256을 검증하지 못한다. 메시지 전송 Function은 canonical key mismatch를 거부하지만 profile registration endpoint는 신뢰 경계 밖에 있다.
- UID별 abuse limit은 새 익명 UID 발급으로 우회할 수 있다.
- FCM `sent`는 Firebase 전송 요청 수락을 의미하며 실제 Android 표시를 보장하지 않는다. 알림 권한 거부/비활성 상태에서 표시되지 않을 수 있다.
- Firebase project 설정값은 소스에 고정하지 않았다. `applicationId`와 제공된 `google-services.json`의 package 불일치를 임의 수정하지 않았다.

## 자체 점검 및 인계 상태

- Android Studio 정적 inspection에서 `functions/index.js` 오류/경고를 반환하지 않았다.
- 빌드, Gradle sync, 테스트, Rules Emulator, Functions Emulator, 실기기 QA와 Firebase 배포는 실행하지 않았다.
- Firestore API 비활성 403, 일치하는 Android Firebase 설정 부재, Anonymous Auth provider 상태 미확인 때문에 종단 간 인계 기준은 BLOCKED다.
- 다음 작업은 package identity를 맞춘 Firebase 설정 제공 및 API/Auth 상태 확인 뒤 Android/Functions/Rules Emulator 검증이다.

상세 데이터/흐름/완료 기준은 [Firebase Cheer 상세 설계](IrisFit_Detailed_Design_Firebase_Cheer_2026-12-18.md), 보안 정적 검토는 [Security Review](scratch/firestore_security_review_2026-12-18.md), 실행하지 않은 QA 기준은 [QA Report](IrisFit_QA_Firebase_Cheer_2026-12-18.md)를 참조한다.
