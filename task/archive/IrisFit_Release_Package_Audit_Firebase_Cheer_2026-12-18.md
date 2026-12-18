# Release Package Audit — Firebase Cheer

- **요구사항:** `IRIS-REQ-CHEER-001`
- **감사 작업:** `IRIS-DEV-IRIS-REQ-CHEER-001-02`
- **기준일:** 2026-12-18
- **판정:** **BLOCKED — source/config audit only**
- **감사 범위:** Gradle, Google Services JSON, Firebase/Functions 설정과 현재 메타데이터 정적 대조
- **산출물 범위:** 이번 검토에서 APK/AAB를 만들거나 서명/병합 manifest를 생성하지 않았다. 따라서 산출물 검사 결과는 없다.

## Package identity

| 항목 | 현재 값 | 결과 |
|---|---|---|
| Android Gradle `applicationId` | `com.irisfit.app` | 현재 앱 설치 ID |
| Android Gradle `namespace` | `com.example.myapplication` | package ID와 다르며 Gradle상 별도 개념 |
| `app/google-services.json` project | `irisfit-c05e5` | 사용자가 선택한 Firebase project와 일치 |
| JSON Android client package | `com.eyeoverlay.app` | `applicationId`와 불일치 — 사용 불가 |
| Cloud Functions runtime | Node 22 | package engines setting |
| Local Node/npm/npx | Node 26.15.1 / 11.21.3 / 11.21.3 | CLI 실행 환경 정상 |

앱 ID를 `com.eyeoverlay.app`으로 바꾸거나 JSON의 package 필드를 수동 편집하지 않는다. Firebase Console에 `com.irisfit.app` Android app을 등록하고 생성된 JSON을 받아야 한다.

## Release boundary and services

- Gradle에 Google Services plugin 및 Firebase Auth, Firestore, Messaging, Functions가 선언돼 있다.
- INTERNET 및 ACCESS_NETWORK_STATE 권한과 FCM 서비스가 소스 매니페스트에 구성돼 있다.
- Release boundary는 Firebase 전체를 금지하지 않고 analytics, crashlytics, Realtime Database, legacy IID/core 및 Debug camera/vision 모듈 등을 검사한다.
- Boundary 검사에서 legacy `MyFirebaseMessagingService` 이름을 검색하지만 현재 등록된 서비스명은 `IrisFitFirebaseMessagingService`다. 현재 Release merged manifest를 생성하지 않았으므로 서비스가 기대대로 포함되는지는 확인하지 않았다.
- Android notification permission은 시스템/user state에 따라 알림 표시를 막을 수 있으며, FCM `sent` 상태는 단말 표시 증명이 아니다.

## Firebase environment blockers

- Firebase CLI의 Firestore database listing이 API disabled HTTP 403을 반환했다. `(default)` database의 생성/위치/활성 상태는 확인되지 않았다.
- Anonymous Auth provider 활성 상태는 확인되지 않았다.
- Functions 배포 상태는 확인되지 않았다. Functions 배포의 결제 플랜 조건도 Console에서 점검해야 한다.
- FCM/Functions secrets 또는 개인 식별 값은 이 문서에 기록하지 않는다.

## Required closure sequence

1. Firebase Console에서 Firestore API 및 사용자가 선택한 `(default)` Standard database 상태/위치를 확인한다. 위치를 임의로 고르지 않는다.
2. Anonymous Auth provider 상태를 확인한다.
3. `com.irisfit.app` Android Firebase app 등록 후 올바른 `google-services.json` 제공.
4. Gradle sync/build 이후 Release merged manifest, dependency graph 및 boundary task 결과를 검토한다.
5. Emulator Rules/Functions, 두 설치 end-to-end QA를 완료한다.
6. APK/AAB 서명·package identity·manifest·Firebase inclusion을 실제 산출물에서 검사한 뒤 별도 Release 승인 절차로 전달한다.

이 정적 감사는 내부 테스트 업로드, Firebase 배포, Play 제출 또는 Release 승인으로 해석하지 않는다.
