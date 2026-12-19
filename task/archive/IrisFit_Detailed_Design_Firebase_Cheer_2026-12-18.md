# 상세 설계: Firebase 기반 프로필·응원 전달

- 문서 ID: IRIS-DD-IRIS-REQ-CHEER-001-R1
- 요구사항 ID: IRIS-REQ-CHEER-001
- 개발 작업 ID: IRIS-DEV-IRIS-REQ-CHEER-001-01
- 상태: 소스 연동 초안 완료; Firebase 환경 연결·빌드·Emulator·실기기 검증 전
- 기준일: 2026-12-18
- 관련 기준: `IrisFit_Detailed_Design_Cheer_Receiving_System.md`, `IrisFit_Detailed_Design_Cheer_Viral.md`, `IrisFit_Detailed_Design_Daily_Snow_Cheer_Production.md`, `IrisFit_PM_Dev_QA_Requirements_Process.md`

## 1. 승인 범위와 기능 보존

사용자가 승인한 백엔드 선택은 Firebase 프로젝트 `irisfit-c05e5`, Firestore `(default)` Standard, Firebase Anonymous Auth다. 기존 응원 탭, 2개 활성 받은함 슬롯, 최대 10개 대기열, 대기열 7일 만료, 감사 응답, 눈사람 성장·쿨다운, 로컬 딥링크와 시스템 공유 시트를 유지한다. 기능 삭제나 제품 정책 변경은 이 설계에 포함되지 않는다.

## 2. 현재 소스 상태와 차이

- `FirebaseCheerRepository`는 익명 인증, 사용자 프로필 및 핸들 등록, FID 등록, 정확 핸들 조회, 응원 생성과 상태 관찰, 받은 응원 관찰, 확인 및 감사 반응 기록을 제공한다.
- `GlobalCheerManager`와 `CheerTab`은 이 저장소를 호출한다. 프로필 저장과 온보딩 완료는 Firestore 저장이 성공한 뒤 확정하고, 응원 전송 UI는 서버 상태를 기다린다.
- `functions/index.js`는 `cheer_messages` 생성 이벤트에서 입력을 다시 확인하고 UID별 10초 쿨다운 및 24시간 동일 수신자 제한을 적용한다. 수신자의 FID로 FCM을 요청하고 문서를 `pending → sending → sent|failed`로 갱신한다. 감사 반응은 별도 알림으로 전송하며 새 응원 문서를 만들지 않는다.
- `firestore.rules`는 기본 거부, 소유 UID 검사, 메시지 당사자 읽기, 허용된 수신 확인 필드만 갱신하는 규칙으로 교체됐다. 이 규칙은 아직 Emulator에서 컴파일·검증하거나 배포하지 않았다.
- 기존 공유 시트와 외부 딥링크 수신 경로, 로컬 성장/쿨다운 동작은 유지한다. Firebase 전송이 연결됐다는 이유로 기존 경로를 제거하거나 비활성화하지 않는다.
- Android 앱의 Gradle `applicationId`는 `com.irisfit.app`이고 현재 `app/google-services.json`의 client package는 `com.eyeoverlay.app`이다. 이 파일은 현재 앱 ID에 사용할 수 없다. 앱 ID나 JSON의 package 값을 임의로 바꾸지 않는다.

## 3. 데이터 계약

앱 사용자 식별자는 Firebase Anonymous Auth UID다. 공개 프로필 목록을 제공하지 않고, 사용자 입력 핸들 전체에 대한 정확 일치 검색만 지원한다.

| 경로 | 현재 데이터 및 용도 |
|---|---|
| `users/{uid}` | 소유자 프로필: UID, 닉네임, 태그, 표시 핸들, 정규화 핸들 및 키, 생성/갱신 시각 |
| `handles/{handleKey}` | 핸들 키, 소유 UID, 표시/정규화 핸들; 단건 조회만 허용하고 목록 조회는 거부 |
| `user_devices/{uid}` | 소유 UID와 Firebase Installation ID(FID); 다른 사용자의 FID는 공개하지 않음 |
| `cheer_messages/{messageId}` | 발신/수신 UID와 핸들, 수신 핸들 키, 1~120자 메시지, 상태, 생성 시각, 수신 확인 상태; 서버가 전송 결과 필드를 추가 |
| `cheer_reactions/{messageId}` | 메시지당 1회 감사 반응, 원 발신자 알림 상태; 별도 받은 응원 슬롯을 만들지 않음 |
| `cheer_rate_limits/{uid}` | Functions 전용 마지막 요청 및 최근 수신자 기록; 클라이언트 읽기/쓰기 금지 |

정확 핸들 키는 앱에서 정규화 문자열의 SHA-256으로 계산한다. Firestore Rules는 SHA-256을 계산할 수 없지만, 응원 생성 Functions는 발신자와 수신자 키를 다시 계산하고 프로필/매핑 문서와 비교한 뒤 전송한다. 따라서 잘못된 키의 응원 전송은 서버에서 거부한다. 다만 프로필·매핑 등록 자체는 클라이언트 트랜잭션이므로, 잘못된 매핑이 저장되는 경우까지 Rules가 막지는 못한다. 등록을 신뢰 경계로 옮길지 Emulator에서 확인해야 한다.

## 4. 받은함, 만료와 감사 응답

- 앱은 Firestore에서 확인되지 않은 응원 중 오래된 순 최대 12개를 구독한다.
- `GlobalCheerManager`가 기존 UX에 맞춰 활성 슬롯은 최대 2개, 로컬에 보존하는 FIFO 대기열은 최대 10개로 관리한다.
- 대기열의 7일 만료와 용량 초과 처리는 현재 앱에서 수행한다. 해당 항목은 Firestore 문서에 수신 확인 및 `expired` 또는 `overflow` 상태를 기록한다.
- 따라서 현재 2+10 슬롯 및 7일 정책은 서버의 원자적 대기열이나 Firestore TTL이 아니다. 원격 쿼리 최대치는 12개이며, 앱이 수신/확인 이벤트를 처리한다.
- 감사 응답은 원 메시지 확인과 `cheer_reactions/{messageId}` 생성을 Firestore 트랜잭션으로 처리한다. 리필은 받은함 구독과 로컬 매니저가 이어서 처리한다. 감사 알림은 새 응원 문서를 만들지 않아 핑퐁을 만들지 않는다.

## 5. 보안 및 악용 제한

- 인증되지 않은 접근은 거부한다. 사용자 프로필과 FID는 본인 UID만 읽거나 갱신할 수 있다.
- 핸들은 인증된 사용자의 단건 get만 허용하고 목록은 거부한다. deterministic SHA-256 키도 추측 조회가 가능하므로 완전한 열거 방지는 아니다. Functions는 메시지 전송 전에 발신·수신 키를 재계산해 검증한다. App Check 또는 속도 제한된 서버 조회를 검토한다.
- 발신자와 수신자만 메시지를 읽는다. 클라이언트는 본인 UID로 등록된 상대에게 `pending` 메시지만 만들며, 발송 상태는 Functions가 갱신한다.
- 수신자는 본인 메시지의 확인/만료 필드만 바꿀 수 있다. 메시지 본문, 대상, 발신자, 전송 상태와 서버 제한 문서는 클라이언트가 바꿀 수 없다.
- Functions Admin SDK는 Firestore Rules를 우회하므로 트리거가 클라이언트 문서를 다시 검증한다. FID는 로그에 기록하지 않는다.
- 쿨다운과 24시간 중복 제한은 익명 UID 단위다. 앱 데이터 삭제 후 새 익명 UID를 만들면 이를 우회할 수 있으므로 악용 방지 보장은 아니다.
- `sent`는 FCM이 전송 요청을 수락한 상태다. Android 알림 권한, 기기 상태, 앱/OS 설정에 따라 실제 표시되지 않을 수 있다.

## 6. 앱 및 서버 흐름

1. 앱 초기화 시 익명 Auth 세션을 확보한다.
2. 기존 로컬 프로필을 Firebase에 등록하고, 성공한 뒤에만 프로필/온보딩 완료를 확정한다.
3. FCM 등록 결과 FID를 `user_devices/{uid}`에 저장한다.
4. 전체 핸들의 정확 일치 조회로 상대를 확인한다. 검색 결과가 없어도 기존 시스템 공유 시트와 딥링크를 사용할 수 있다.
5. 발신 응원을 Firestore에 `pending`으로 저장하고 앱은 상태를 관찰한다.
6. Functions가 문서와 등록된 상대 핸들을 확인하고 UID별 제한을 적용한 뒤 FID 대상으로 FCM을 요청하고 `sent` 또는 `failed` 결과를 기록한다.
7. 수신 앱은 Firestore 받은함 구독으로 응원을 보존한다. FCM 알림 탭은 Cheer 탭으로 연결된다.
8. 감사 응답은 원 메시지 확인과 1회 반응 문서를 기록하고, Functions가 원 발신자에게 알림을 보낸다.

## 7. 완료 기준과 현재 검증 상태

아래는 구현 완료 선언이 아니라 이후 검증 기준이다.

| 기준 | 현재 상태 |
|---|---|
| 두 설치의 익명 UID 및 고유 프로필 등록, 중복 핸들 거부 | 소스 경로 작성; Firebase 연결/실기기 검증 미실시 |
| 등록 상대의 정확 조회, 응원 저장 및 상태 전이 | 소스 경로 작성; 빌드/서버 검증 미실시 |
| FID 전송, 메시지 핸들 키 재검증, FID 없음·수신자 변경·FCM 오류 처리 | Function 경로 작성; 에뮬레이터/배포 검증 미실시 |
| 2 슬롯·10 대기열·FIFO·7일 만료·리필 | 앱 경로 작성; 원격 동기화 회귀 검증 미실시 |
| 감사 반응의 원 메시지 당사자 확인, 1회 전송 및 무슬롯 처리 | 저장소/Function 경로 작성; 두 설치 검증 미실시 |
| 규칙상 비로그인·타인 UID/FID·타인 메시지 변경 거부 | 정적 초안만 확인; Rules Emulator/Playground 검증 미실시 |
| 공유 시트·딥링크 기존 경로 유지 | 소스에 유지; 회귀 검증 미실시 |

이번 문서 갱신에서 Gradle 빌드/동기화, 테스트, Emulator, Firebase 배포를 실행하지 않았다.

## 8. 환경 차단과 다음 선행 조건

- 사용자가 터미널에서 제공한 출력으로 Node.js 26.15.1, npm/npx 11.21.3 실행을 확인했다. Firebase CLI 16.0.1 인증 및 프로젝트 목록에서 `irisfit-c05e5`를 확인한 이전 결과가 있다.
- Cloud Functions 배포 패키지의 엔진은 Node 22로 설정되어 있다. 로컬 CLI 실행 버전과 Functions 런타임은 별도 설정이다.
- Firestore 데이터베이스 조회는 API 비활성화 HTTP 403으로 중단됐다. 기존 `(default)` DB 존재 여부와 위치, Anonymous Auth 제공자 활성 여부는 아직 확인되지 않았다. 위치를 추측해 DB를 새로 만들지 않는다.
- 현재 `google-services.json`은 `com.eyeoverlay.app`을 가리키므로 Firebase Console에서 `com.irisfit.app` Android 앱을 등록하고 해당 설정 파일을 받아야 한다.
- 프로젝트 Firestore API/기본 DB 활성화 및 Anonymous Auth 제공자 활성화를 확인해야 한다. Functions 배포에는 프로젝트 결제 플랜 조건도 확인해야 한다.
- 널리 배포하기 전에 Security Rules와 Functions 입력 검증을 Emulator에서 검토한다. 현재 정적 보안 검토는 보안 승인이나 배포 승인이 아니다.

이 문서는 기능 삭제를 승인하지 않는다. 사용자가 선택한 Firebase 설정과 현재 소스 초안을 정확히 추적하기 위한 설계/인계 기준이다.
