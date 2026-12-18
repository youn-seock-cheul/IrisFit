# QA Report — Firebase Cheer

- **요구사항:** `IRIS-REQ-CHEER-001`
- **상세 설계:** `IRIS-DD-IRIS-REQ-CHEER-001-R1`
- **개발 작업:** `IRIS-DEV-IRIS-REQ-CHEER-001-01`
- **테스트 묶음:** `IRIS-TC-IRIS-REQ-CHEER-001-*`
- **기준일:** 2026-12-18
- **QA 역할 판정:** **BLOCKED / NOT RUN** — QA PASS 아님
- **테스트 실행:** 없음. 현재 응답에서 테스트 또는 빌드를 실행하지 않았다.

## 차단 근거

- Firestore 데이터베이스 조회가 Firestore API 비활성화 HTTP 403으로 막혔다.
- 앱의 `applicationId=com.irisfit.app`와 `app/google-services.json` client package `com.eyeoverlay.app`가 일치하지 않는다.
- Anonymous Auth provider 활성 여부와 실제 `(default)` database 존재/위치는 미확인이다.
- Functions/Rules가 Firebase Emulator 또는 프로젝트에 연결되지 않았다.

## Acceptance Criteria 추적

| 테스트 ID | 검증 기준 | 결과 | 차단/증거 |
|---|---|---|---|
| `IRIS-TC-IRIS-REQ-CHEER-001-01` | 두 설치에서 익명 UID 생성 및 프로필/핸들 등록, 중복 핸들 거부 | BLOCKED | 앱 설정 package mismatch 및 Firestore API 상태 때문에 서버 연결을 실행하지 않음 |
| `IRIS-TC-IRIS-REQ-CHEER-001-02` | 정확 전체 핸들 조회, 미등록·자기 자신·잘못된 입력 처리 | BLOCKED | Firestore 연결/인증 검증 미실시 |
| `IRIS-TC-IRIS-REQ-CHEER-001-03` | 응원 문서 생성과 `pending → sending → sent/failed` 상태, cooldown/duplicate/FID 오류 | BLOCKED | Functions Emulator/배포 및 FCM recipient 미검증 |
| `IRIS-TC-IRIS-REQ-CHEER-001-04` | 수신 지속성, 활성 2개, FIFO 10개, 7일 만료 및 리필 | NOT RUN | 앱 통합 테스트 및 두 설치 실행 미실시 |
| `IRIS-TC-IRIS-REQ-CHEER-001-05` | 감사 응답 1회 저장/푸시, 핑퐁 없음 | NOT RUN | Firestore transaction 및 Functions 실행 미실시 |
| `IRIS-TC-IRIS-REQ-CHEER-001-06` | 비로그인, 타인 UID/FID, 타인 메시지/응답 수정, 목록 열거 거부 | NOT RUN | Rules Emulator/Playground 미실시 |
| `IRIS-TC-IRIS-REQ-CHEER-001-07` | 기존 공유 시트·딥링크·눈사람 성장 회귀 없음 | NOT RUN | 기능 코드는 유지됐으나 회귀 테스트 미실시 |

## 정적 검토 결과

- 앱의 Firebase repository/manager/UI 호출 경로, Functions trigger, default-deny Rules 및 쿼리 인덱스가 소스에 존재한다.
- Functions는 메시지 트리거에서 sender/recipient canonical handle key를 SHA-256으로 재검산하고, 반응 트리거에서 원 메시지 및 발신/수신 UID 관계를 확인한다.
- Android Studio `studio_analyze_file`은 `functions/index.js`에서 오류/경고를 반환하지 않았다. 이는 실행 또는 Firebase emulator 검증을 대체하지 않는다.
- 원격 2-slot/10-item queue와 Firestore TTL은 구현되지 않았다. 현재 해당 정책은 앱 측 queue와 acknowledgement로 수행한다.

## 미해결 위험과 다음 QA 실행 전 조건

1. Firestore API를 활성화하고 `(default)` Standard DB가 사용 가능하며 위치가 승인된 설정인지 확인한다.
2. Firebase Console에서 Anonymous Auth provider 활성 상태를 확인한다.
3. Firebase Android app `com.irisfit.app`을 등록하고 일치하는 `google-services.json`을 Gradle 모듈에 둔다. 기존 파일 값을 편집해 패키지를 맞추지 않는다.
4. Rules/Functions Emulator에서 허용·거부 사례 및 동시성/중복 처리를 검증한다.
5. 두 개의 별도 설치에서 프로필, 응원, 상태, FID, 받은함, 감사 반응, 공유/딥링크 회귀를 확인한다.
6. 알림 권한 허용·거부 상태에서 UI 결과와 FCM `sent` 의미를 확인한다.
7. 배포 전에 handle get 열거 위험, Rules의 등록 키 해시 검증 한계, 익명 UID 재생성에 의한 rate-limit 우회를 재평가한다.

## 보안 규칙 주의

현재 Security Rules 초안은 기본 거부, UID 소유권, 메시지 당사자 접근, 필드 allowlist와 서버 전용 rate document로 작성됐다. 규칙은 아직 컴파일/Emulator/Playground 검증되지 않았고 배포되지 않았다. 정확 핸들 해시 조회는 열거될 수 있으며, Rules는 등록시 SHA-256을 확인하지 못한다. Functions는 전송 전에 canonical hash를 확인하지만, 이 상태를 출시 승인으로 보지 않는다.
