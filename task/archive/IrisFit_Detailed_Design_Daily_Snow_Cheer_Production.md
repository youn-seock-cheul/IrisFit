# [상용 상세 설계서] 오늘의 눈송이 응원 (Daily Snow Cheer - Firebase 서버리스 & 보안 규정 반영)

> **현행 구현 대조 — 2026-12-18:** 이 문서는 당시 제안된 Firebase schema/접근 방식의 설계 이력입니다. 현재 source contract는 익명 Auth UID, private `users`/`user_devices`, exact-handle mapping, FID 기반 Functions 전송을 사용하며 아래의 `userId/fcmToken/phoneHash` schema를 현재 구현으로 간주하지 않습니다. 현재 기준은 [Firebase Cheer 상세 설계](IrisFit_Detailed_Design_Firebase_Cheer_2026-12-18.md)와 [현행 소스 기준서](pm/IrisFit_Current_Source_Status_2026-12-18.md)입니다. 이 기록을 삭제하거나 기존 기능을 제거하지 않습니다.

- **문서 ID**: `DES-CHEER-PRODUCTION-01` (수정 2차 - CPO 최종 지침)
- **발신**: 앱개발 총괄 (AI Agent)
- **수신**: 기획총괄책임자 (CPO) 및 산하 4개 파트 (상세설계, 개발, 보안, QA)
- **대상 모듈**: `GlobalCheerCard.kt`, `GlobalCheerManager.kt`, `AppLocalization.kt`, `firestore.rules`, `AndroidManifest.xml`

---

## 1. 📐 [상세 설계 파트] Firebase 서버리스 아키텍처 & DB 설계

### 1.1 Cloud Firestore 컬렉션 구조

#### ① `users` 컬렉션 (문서 ID: `userId`)
```typescript
interface UserDocument {
  userId: string;          // 사용자 고유 식별자 (PK)
  nickname: string;        // 앱 내 이름 (온보딩 필수 입력)
  tagCode: string;         // 4자리 고유 구분을 위한 태그 코드 (예: "4821")
  phoneHash: string | null;// 주소록 단방향 암호화(SHA-256) 전화번호
  isBatteryLow: boolean;   // 눈 배터리 20% 이하 위험 상태 여부 (기본값: false)
  isSearchable: boolean;   // 타 유저 검색/추천 목록 노출 여부 (기본값: true)
  fcmToken: string;        // Firebase Cloud Messaging 푸시 토큰
  lastSentAt: number;      // 마지막 응원 발송 시각 epoch ms (10초 쿨타임 검증)
}
```

#### ② `cheer_messages` 컬렉션 (문서 ID: `messageId`)
```typescript
interface CheerMessageDocument {
  messageId: string;       // 메시지 고유 식별자
  senderId: string;        // 발신자 userId (FK)
  receiverId: string;      // 수신자 userId (FK)
  contentCode: number;     // 선택한 고정 응원 문구 코드 (1~4번)
  status: 'UNREAD' | 'REPLIED'; // UNREAD(슬롯 대기 중), REPLIED(감사 답장 완료 및 슬롯 비움)
  createdAt: number;       // 발송 시각 epoch ms (동일 수신자 24시간 중복 발송 차단 검증)
}
```

### 1.2 2단계 UI 상태 전환 (State Machine)
- **상단 고정 바**: 수신 슬롯 2개 (`[✉️1 미개봉]`, `[⚪ 빈 슬롯]` / 2개 충족 시 `FULL 🔴` 뱃지 & Shake 애니메이션).
- **[상태 A] 기본 발송 화면**: 닉네임 검색(`nickname#tagCode`) + 원탭 추천 칩 (연락처 친구 및 `🔋 배터리 위험` 유저 우선 노출) + 4종 응원 문구 칩 + `[🚀 따뜻한 눈송이 날리기]` + 언어별 공유 버튼.
- **[상태 B] 10초 대기 화면**: 10초 프로그레스 바 & 카운트다운 타이머 노출 후 상태 A로 자동 복귀.

---

## 2. 🛡️ [보안 파트] Firestore Security Rules & Google Play 정책 수호

### 2.1 Cloud Firestore 보안 규칙 (`firestore.rules`)
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // users 컬렉션: 본인 프로필만 수정 가능, 타인 읽기는 searchable=true 조건
    match /users/{userId} {
      allow read: if request.auth != null && resource.data.isSearchable == true;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    
    // cheer_messages 컬렉션: 수신자 본인만 status='REPLIED' 수정 가능
    match /cheer_messages/{messageId} {
      allow create: if request.auth != null 
                    && request.time.toMillis() - get(/databases/$(database)/documents/users/$(request.auth.uid)).data.lastSentAt >= 10000;
      allow read: if request.auth != null 
                  && (resource.data.receiverId == request.auth.uid || resource.data.senderId == request.auth.uid);
      allow update: if request.auth != null 
                    && resource.data.receiverId == request.auth.uid 
                    && request.resource.data.status == 'REPLIED';
    }
  }
}
```

### 2.2 Google Play 권한 정책 준수 (In-App Disclosure)
- **원칙**: 앱 최초 구동 시 `READ_CONTACTS` 권한을 절대 강제 요청하지 않음.
- **사전 고지 팝업 (In-App Disclosure)**: 사용자가 `[친구 찾기]` 버튼을 명시적으로 클릭했을 때만 **"주소록 연결은 기기 내 전화번호를 단방향 암호화(SHA-256)하여 앱을 사용하는 친구를 찾는 용도로만 사용되며, 서버에 평문 저장되지 않습니다."** 안내 다이얼로그를 선행 노출한 후 OS 권한 요청 진행.

---

## 3. 💻 [개발자 파트] 비파괴 구현 및 언어별 외부 공유 분기

### 3.1 언어 및 메신저 공유 자동 분기 (Sharing Branch)
- **한국어 (`ko`)**: `[💬 카카오톡으로 친구에게 응원 보내기]` (카카오 공유 SDK 우선 호출, 미설치 시 Android Native Share Sheet로 자동 폴백).
- **글로벌 (`en`, `ja`, `es`)**: `[📤 메신저로 친구에게 응원 보내기]` (Android Native Share Sheet + OG 태그 딥링크 URL `https://[앱도메인]/cheer?code=1` 호출).
- **공통**: 외부 공유 실행 시에도 10초 쿨타임 및 동일인 24시간 중복 제한 로직 동일 적용.

### 3.2 포그라운드 안구 배터리 위험(<=20%) 상태 업데이트
- 백그라운드 배터리 마임 방지를 위해 앱 포그라운드 진입 시 및 배터리 점수 연산 시점에 배터리가 20% 이하일 경우 `isBatteryLow = true`로 Firestore 업데이트.

---

## 4. 🔍 [QA 검수 파트] 통합 시나리오 & 실기기 검증 계획

1. **10초 쿨타임 & 24시간 중복 발송 차단 검증**: 동일 수신자에게 24시간 내 연속 발송 시 차단 토스트 및 10초 쿨타임 정확도 검증.
2. **2슬롯 FULL & 원터치 감사 답장 검증**: 수신 슬롯 2개가 찼을 때 신규 발송 차단 및 팝업 감사 답장 클릭 시 `REPLIED` 전환 및 슬롯 비움 검증.
3. **단말기 분기 테스트**: 한국어 단말기(카카오 SDK 및 폴백)와 영문/일문/스페인어 단말기(Native Share Sheet) 실기기 동작 검증 통과.
