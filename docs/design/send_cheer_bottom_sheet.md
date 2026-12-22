# [상세 설계서] 응원 보내기 · 받은 응원 수신함 & Firebase 백엔드 파이프라인 (Send Cheer & Inbox Spec)

- **문서 ID**: `DES-SHEET-SEND-CHEER-01`
- **관련 파일**: `CheerTab.kt` (`L656-1114`), `GlobalCheerManager.kt`, `FirebaseCheerRepository.kt`, `IrisFitFirebaseMessagingService.kt`, `CheerNotificationDeleteReceiver.kt`, `firestore.rules`, `functions/index.js`
- **상태**: `[!]` **백엔드 계약(Rules / Cloud Functions) 중대 불일치 6건 확인** (운영 규칙 배포 시 모든 Firestore 쓰기 및 FCM 푸시 차단 상태)

---

## 1. 개요 (Overview)

응원 탭의 두 핵심 모달 바텀시트(**따뜻한 응원 보내기**, **받은 응원 수신함**)와 로컬-퍼스트 큐/쿨다운 엔진(`GlobalCheerManager`), 그리고 Firebase Firestore / FCM / Cloud Functions(`functions/index.js`) 기반 크로스폰 전달 파이프라인의 화면·데이터·기능 설계 및 계약 감사 결과를 정의합니다.

---

## 2. 화면 설계 (ModalBottomSheets)

### 2.1 따뜻한 응원 보내기 바텀시트 (`CheerTab.kt:656-983`)
```
┌────────────────────────────────────────────────────────┐
│  따뜻한 응원 보내기 (cheer_card3_title)                  │
├────────────────────────────────────────────────────────┤
│ ┌───────────────────────────────────┬────────────────┐ │
│ │ 🔍  수신자 닉네임 입력 (ImeSearch) │   [ 검색 / ⏳ ] │ │  <-- 입력 중 로컬 검증 + [검색] 시 Firestore 조회
│ └───────────────────────────────────┴────────────────┘ │
│ [최근 연결 친구 FilterChip 가로 목록] (검증 완료 시 숨김) │
│ ┌────────────────────────────────────────────────────┐ │  <-- 상태 배너 (상호 배타적 단일 표출)
│ │ 🟢 ✓ 수신자 확인됨: {nickname}                      │ │      (자기 자신 / 확인 중 / 확인됨 / 미발견 / 미연결)
│ └────────────────────────────────────────────────────┘ │
│  보낼 응원 문구 선택 (4종 고정 프리셋 라디오 카드)        │
│   ✔  cheer_msg_1  [선택됨]  /  ○ cheer_msg_2..4        │
│ ┌────────────────────────────────────────────────────┐ │
│ │ ➢  응원 보내고 눈사람 키우기 (isVerified && cd==0)   │ │  <-- Firestore 전송 + 눈사람 성장 (+1)
│ └────────────────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────────────────┐ │
│ │ 📱 다른 폰으로 응원 링크 보내기 (항상 활성)          │ │  <-- ACTION_SEND (irisfit://cheer?from=...&msg=...)
│ └────────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────┘
```

### 2.2 받은 응원 수신함 바텀시트 (`CheerTab.kt:986-1114`)
* **빈 상태**: 안내 문구(`cheer_inbox_empty`) + 1번 프리셋으로 응원 링크 공유 버튼.
* **수신 목록 (최대 2슬롯 `MAX_INBOX_SLOTS = 2`)**:
  - 카드당 표시: 발신자(`maskedUserId`), 상대 시각(`timeAgo`), 응원 메시지(`message`).
  - 버튼 2종:
    1. `[❤️ 감사 답장 (+1)]` (`cheer_reply_thanks_btn`) → `GlobalCheerManager.sendThankReplyAndClearSlot(context, item.id)` (슬롯 비우기 + 답장 성장 `+1` + 리액션 전송).
    2. `[링크로 답장하기]` (`cheer_reply_link_btn`) → `shareCrossPhoneCheer(message = tr("cheer_reply_thanks_msg"), targetName = item.maskedUserId)`.

---

## 3. 데이터 설계 (Local Queue & Firestore Schema)

### 3.1 로컬 정책 상수 (`GlobalCheerManager.kt`)
* **쿨다운**: `COOLDOWN_MS = 10_000L` (10초)
* **수신함 슬롯**: `MAX_INBOX_SLOTS = 2` (초과분은 Pending Queue로 대기)
* **대기 큐**: `MAX_PENDING_QUEUE = 10`, 만료 기간 `QUEUE_TTL_MS = 7일`
* **일일 성장 캡**: 보내기 `+1` + 답장 `+1` = 최대 `+2/일`
* **알림 채널**: `irisfit_cheer_channel_v2` (헤드업 배너, 스와이프 삭제 시 `setDeleteIntent` → `CheerNotificationDeleteReceiver`)

### 3.2 Cloud Functions 서버 스펙 (`functions/index.js`)
* **`sendCheerPushNotification`** (`onDocumentCreated("cheer_messages/{messageId}")`):
  - `status === "pending"`인 문서만 트랜잭션으로 선점(`status = "sending"`).
  - 서버측 남용 방지: 발신자 10초 쿨다운(`cheer_rate_limits/{senderUid}`) + 동일 수신자 24시간 중복 발송 차단(`DUPLICATE_WINDOW_MS`).
  - `user_devices/{recipientUid}.installationId`를 **`getMessaging().send({ fid: installationId, ... })`**로 FCM 푸시 발송 후 `status = "sent"` 갱신.
* **`sendCheerReactionNotification`** (`onDocumentCreated("cheer_reactions/{messageId}")`):
  - `reaction.status === "pending"`, `reaction.messageId === messageId`, 원본 `cheer_messages/{messageId}` 존재 및 `recipientAcknowledged === true` 검증 후 원 발신자에게 1회성 감사 푸시 발송.

---

## 4. 현행 코드 감사: CRITICAL 백엔드 계약 불일치 6건 (`FirebaseCheerRepository.kt` vs `firestore.rules` & `functions/index.js`)

| # | 작업 | `FirebaseCheerRepository.kt` 실제 동작 | `firestore.rules` / `functions/index.js` 요구 계약 | 영향 |
| :-: | :--- | :--- | :--- | :--- |
| **1** | **프로필 등록** (`L135-190`) | `tagCode = ""`, `handle = cleanNickname` 저장 | `firestore.rules:41-43`: `tagCode`는 4자리 숫자(`^[0-9]{4}$`), `handle == nickname + '#' + tagCode` 필수 | **100% `PERMISSION_DENIED`** |
| **2** | **응원 전송** (`L260-355`) | `cheer_messages`에 **`status = "sent"`** 로 직접 생성 | `firestore.rules:114` & `functions/index.js:75`: 생성 시 **`status == "pending"`** 필수 | **규칙 차단 + Cloud Function 푸시 미발송** |
| **3** | **감사 답장** (`L362-411`) | `cheer_reactions` 랜덤 문서 ID + `fromHandle` 추가 + `status` 누락 + `cheer_messages` **delete** 호출 | `firestore.rules:183,190-212` & `functions`: 문서 ID=`messageId`, `status=="pending"`, `fromHandle` 금지, `cheer_messages`는 delete 금지(`recipientAcknowledged=true` update 필수) | **3중 `PERMISSION_DENIED` + 답장 푸시 불능** |
| **4** | **알림 스와이프/탭 삭제** (`L413-429`) | `CheerNotificationDeleteReceiver` 및 `MainActivity:130`이 `cheer_messages` 문서 `.delete()` 호출 | `firestore.rules:183`: `allow delete: if false;` | **100% `PERMISSION_DENIED`** + 알림 탭 시 답장 전 삭제 시도 버그 |
| **5** | **리액션 리스너 정리** (`L505-545`) | 수신 후 `cheer_reactions/{docId}.delete()` 호출 | `firestore.rules:213`: `allow update, delete: if false;` | **삭제 실패로 앱 재시작마다 동일 감사 알림 무한 재발송** |
| **6** | **FCM 토큰 / FID 불일치** (`L75, L195`) | ~150자 **FCM Registration Token**을 **`take(128)`로 잘라** `user_devices.installationId`에 저장 | `functions/index.js:325`: `getMessaging().send({ fid: installationId })` (Firebase Installation ID 기대) | **토큰 손상 + 잘못된 식별자 필드로 FCM 발송 실패** |

### 추가 클라이언트 결함
* **공유 딥링크 스킴 (`CheerTab.kt:119`)**: 기존 설계서는 `https://irisfit-c05e5.web.app/cheer?...`라 기술했으나 실제 코드는 `irisfit://cheer?from=...&msg=...` 커스텀 스킴을 공유하여 카카오톡/SMS 등에서 클릭 가능한 링크로 인식되지 않는 기기가 많음.
* **동명이인 차단 (`GlobalCheerManager.isSelfHandle`, `L154-168`)**: `#tag`를 제거하고 닉네임 문자열만 비교하여 동일 닉네임의 타인에게 응원 발송이 차단됨.
