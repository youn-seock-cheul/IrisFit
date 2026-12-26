# IrisFit 유료화 및 운영 구조 통합 개발 기획안 (최종 확정본)

**문서 상태:** 구현 및 자동 검증 완료 · Google Play Console 설정 및 실결제 테스트 대기  
**최종 수정일:** 2026-12-25  
**대상:** IrisFit Android 앱 (`com.irisfit.app`)

---

## 1. Why — 개발 목적 및 핵심 운영 원칙

IrisFit은 **무료/유료 기능 경계를 두지 않는 전 기능 단일 구독(Full-Access Trial → Subscription)** 웰니스 앱으로 운영한다.  
신규 회원은 최초 설치·가입 시 **60일간 앱의 모든 기능을 무료로 체험**하며, 60일 이후에는 유효한 구독을 유지하는 동안 **모든 기능을 제한 없이 사용**한다.

운영 구조는 단순성과 비용 안정성을 최우선으로 유지한다.

- **Google Play 정기 구독 단일화** (단일 Subscription ID 하위 월간/연간 Base Plan)
- **무료/유료 기능 경계 폐지** (체험·구독 중 전 기능 100% 개방, 미구독·만료 시 구독 게이트)
- **클라우드 AI 사용 금지** (비용 $0, 기기 내 Gemini Nano + 로컬 폴백)
- **리포트 이메일은 현행 `mailto:` 유지** (비용 $0, 개인 Gmail 자동발송 리스크 제거)
- **기존 Firebase(`irisfit-c05e5`) 및 `functions/` 구조 재사용** (Play RTDN + `subscriptionsv2.get` 검증 추가)
- **기존 사용자 데이터 및 Lumi Friends 소장 기록 영구 보존** (만료 시 삭제 금지)

---

## 2. 회원 및 구독 정책

### 2-1. 기본 구독 구조 (확정)

| 항목 | 확정 정책 |
|---|---|
| 결제 플랫폼 | Google Play Billing Library `9.2.1` |
| Play Console 상품 구조 | 단일 Subscription ID (`irisfit_pro`) 하위 2개 Base Plan (`monthly`, `yearly`) |
| 최초 가입 상품 | 월간 구독 (`monthly`, **USD $3.99 / 월**, 현지 통화 자동 환산) |
| 무료 체험 | **60일** (`monthly` Base Plan 하위 신규 고객 전용 Free Trial Offer, `P60D`) |
| 체험 종료 후 | 월 **$3.99** 자동 결제 및 매월 자동 갱신 |
| 연장 결제 사전 알림 | 만료일 기준 **30일, 15일, 7일, 6일, 5일, 4일, 3일, 2일, 1일 전** 사전 알림 발송 |
| 연간 구독 | 연간 구독 (`yearly`, **USD $24.99 / 년**, 월간 대비 약 **48%** 절약) — 기존 회원이 원할 때 선택적 변경 |
| 월간 → 연간 교체 방식 | `SubscriptionUpdateParams` + **`ReplacementMode.DEFERRED`** (기존 60일 체험·월간 잔여 기간 종료 후 자동으로 연 $24.99 전환, 이중 결제 없음) |
| 동반자 공유 | 초기 유료화 범위에서 제외 (개인 구독 전용) |

- 최초 가입은 **6단계 시작 안내(`문제 공감 → 눈 배터리 → 6단계·16종 케어 소개 → 루미 코치 → 구독 안내 → 프로필 설정`)** 흐름으로 진행한다. (`건너뛰기`는 신규/유효 사용자 기준 **프로필 설정(6단계)**으로, 만료/환불 사용자는 **구독 안내(5단계)**로 이동)
- 구독 안내(5단계) 카드에는 **월간 $3.99 플랜만 단독 강조**하고, 연간 $24.99 옵션은 카드 하단 우측 보조 문구로 절제되게 안내한다.
- 무료 체험 신청 시 결제수단 등록과 자동 갱신 조건에 동의해야 하며, 체험 기간 중 취소하면 체험 종료 시 요금이 청구되지 않는다(취소하더라도 남은 체험 기간까지 전체 기능 이용 가능).
- 기존 회원이 연간 구독($24.99)으로 변경하면 **`ReplacementMode.DEFERRED`**가 적용되어, 남은 60일 체험 기간 또는 현재 월간 결제 주기가 끝난 시점에 자동으로 연간 구독이 시작된다.

### 2-2. 무료 체험 중복 방지

무료 체험 자격은 **Google Play Console의 신규 고객 자격 제한**을 단일 기준으로 사용한다.

- Offer 자격 조건: **"이 앱의 구독을 구매한 적 없음(Never had any subscription in this app)"**
- 동일 Google 계정으로 앱을 삭제·재설치하거나 기기를 변경해 재가입해도 Google Play가 무료 체험 Offer를 자동으로 제외한다.
- 자체적인 별도 중복 체험 판별 서버는 개발하지 않는다.

### 2-3. 기능 접근 정책 (무료/유료 경계 폐지 — 확정)

- **앱 내 개별 기능 잠금(무료 vs Pro 경계)을 전면 폐지한다.**
- **유효 구독 상태**(`TRIAL`, `ACTIVE`, `CANCELED` 잔여 기간, `BILLING_RETRY` 유예 기간)에서는 아래를 포함한 **모든 기능을 100% 제한 없이 사용**한다:
  - 눈 건강 배터리 · 24시간 타임라인 · 24시간 AI 눈 피로 분석 리포트(`mailto:` 전송 포함) · Health Connect 연동
  - 6단계 눈 종합 케어 점검(루미 케어 메모리) · 원근·깜빡임 8종 · 시선 스트레칭 8종 · 40cm 명료도 점검
  - Lumi AI Coach 채팅 · 음성 제어 · 눈먼지 외출 모드(오버레이)
  - 눈송이 응원 · Lumi Friends 3D 도감 소장 · 화면 컬러톤 6종 · 동적 앱 아이콘 10종
- **미구독(`NONE`) 또는 만료/환불(`EXPIRED`, `REFUNDED`) 상태**에서는 앱 본 화면 진입 대신 **전면 구독 게이트(Paywall)**를 표시한다.
  - 단, Google Play 정책 준수를 위해 게이트 화면에서도 **Google 계정 로그인/전환, 기존 구독 복원, Google Play 구독 관리, 개인정보처리방침, 계정 및 데이터 삭제**는 항상 접근 가능해야 한다.
- **구독 취소나 만료만으로 기존 사용자 데이터 및 Lumi Friends 소장 내역을 절대 삭제하지 않는다.** (현행 `SnowmanGalleryManager.kt`의 7일 후 `clearCollection()` 삭제 로직 제거 필수)

---

## 3. AI 및 이메일 운영

### 3-1. AI 운영 정책 (온디바이스 전용 · 클라우드 AI 금지)

- Android 기기 내 **Gemini Nano**(`com.google.mlkit:genai-prompt`)를 활용한다.
- 클라우드 AI API 자동 전환 및 호출을 엄격히 금지한다(클라우드 AI 비용 **$0**).
- 기기별 지원 상태(`AVAILABLE` / `DOWNLOADABLE` / `DOWNLOADING` / `UNAVAILABLE`)를 런타임에 확인한다.
- **미지원 기기 사전 고지**: Gemini Nano 미지원 기기(중저가·구형 등)에서도 결제 후 오해가 없도록 가입/페이월 및 AI 코치 화면에서 미지원 상태와 **스마트 로컬 눈 코치·음성 명령 대체 동작**을 명확히 안내한다.
- AI 또는 TTS 오류가 눈 건강 측정·기본 훈련 흐름을 방해하지 않도록 예외를 완전 격리한다.

### 3-2. 24시간 눈 피로 분석 리포트 & 이메일 발송 (확정)

- 리포트 분석은 기존 온디바이스/로컬 엔진을 그대로 재사용한다.
- 이메일 발송은 **현행 `RestHistoryCard.kt`의 `Intent.ACTION_SENDTO("mailto:")` 방식을 유지**한다.
  - 사용자 기기의 메일 앱을 열어 본인이 직접 발송하므로 **추가 발송 비용 $0 · 개인 Gmail 계정 정지 및 OAuth 심사 리스크 0 · 앱/Git 인증정보 저장 0**을 보장한다.
  - 메일 앱 미설치 또는 발송 실패 시에도 앱 내부 리포트 화면에서 전체 분석 내용을 상시 확인할 수 있다.

---

## 4. 회원 · 구독 상태 검증 · 연장 결제 사전 알림

### 4-1. 회원 식별 및 계정 불일치 방어

- `GoogleAuthManager.kt`(AndroidX `CredentialManager` + `FirebaseAuth`)를 연결하여 Google 계정 기반 회원 식별을 수행한다(기존 익명 `uid`는 `linkWithCredential`로 안전하게 승격).
- 결제 요청 시 `BillingFlowParams.setObfuscatedAccountId(sha256(uid))`를 전달해 **Google Play 구매와 IrisFit 회원을 명시적으로 연결**한다.
- Google Play 스토어 구매 계정과 앱 내 Google 로그인 계정이 다를 수 있음을 전제로, 백엔드에서 `purchaseToken` ↔ `uid` 소유권 검증을 수행하여 타 계정의 구독 권한이 잘못 적용되지 않도록 차단한다.

### 4-2. 6대 구독 상태 관리 (Play RTDN + `subscriptionsv2.get` 승인)

기존 `functions/`(Firebase Cloud Functions)에 **Google Play Real-Time Developer Notifications(Pub/Sub) 수신 + Google Play Developer API `purchases.subscriptionsv2.get` 검증 함수**를 추가하여 Firestore(`users/{uid}/subscription`)에 권위 있는 구독 상태와 `expiryTimeMillis`를 기록한다.

| 상태 | 의미 | 앱 기능 접근 권한 |
|---|---|---|
| `NONE` | 최초 설치 후 미가입 | 구독 게이트 (월간 $3.99 · 60일 무료 체험 시작) |
| `TRIAL` | 60일 무료 체험 중 | **전체 기능 100% 허용** |
| `ACTIVE` | 유료 구독(월간/연간) 정상 이용 중 | **전체 기능 100% 허용** |
| `CANCELED` | 구독 취소했으나 유효 기간(`expiryTimeMillis`) 잔존 | **만료 시각까지 전체 기능 100% 허용** |
| `BILLING_RETRY` | 결제 실패 후 Play 유예 기간(Grace Period) 중 | 유예 기간 내 허용 / Account Hold 전환 시 제한 |
| `EXPIRED` | 체험 또는 유료 구독 기간 만료 | 구독 게이트 (재가입 · 복원 · 데이터 보존) |
| `REFUNDED` | 환불/취소 회수 처리 | 즉시 구독 게이트 (데이터 보존) |

- 네트워크 일시 오류만으로 로컬에 캐시된 유효 권한을 임의 박탈하지 않는다.
- 앱 재설치 및 기기 변경 시 `queryPurchasesAsync(SUBS)` + Firestore 검증 동기화로 즉시 권한을 복원한다.

### 4-3. 연장 결제 사전 알림 (확정 포함)

- 대상 상태: 자동 갱신이 켜진 `TRIAL` 및 `ACTIVE` 구독(`isAutoRenewing == true`, 취소된 `CANCELED` 상태에서는 과금 예정 알림 미발송).
- 알림 시점: 서버 검증으로 확보한 `expiryTimeMillis` 기준 **D-30, D-15, D-7, D-6, D-5, D-4, D-3, D-2, D-1** (총 9회) 로컬 알림 스케줄링(`AlarmManager` / 부팅·시간변경 복구 포함).
- 알림 내용: 남은 기간, 예정 결제 금액/주기, 원치 않을 경우 Google Play 구독 관리에서 언제든 해지 가능하다는 안내.

---

## 5. 예외 처리

- **체험 중 취소**: 60일 종료 시 청구 없음, 종료일까지 전 기능 이용 가능, 연장 결제 예정 알림 자동 해제.
- **유료 구독 취소**: 기결제 기간 종료일까지 전 기능 이용 가능.
- **결제 실패 / 유예 / 보류 / 환불**: RTDN + `subscriptionsv2.get` 상태에 따라 정확히 반영.
- **네트워크 오류**: 캐시된 유효 만료 시각(`expiryTimeMillis`) 내에서는 권한을 임의로 변경하지 않음.
- **앱 재설치 / 기기 변경 / 계정 불일치**: Google 로그인 + `queryPurchasesAsync` + 서버 토큰 소유권 확인으로 복원 및 오적용 방지.
- **Gemini Nano 미지원 기기**: 클라우드 AI 호출 금지, 스마트 로컬 눈 코치 자동 폴백 및 상태 안내.
- **이메일 발송 실패**: 안내 토스트 표시 후 앱 내부 리포트 상시 열람 유지.

---

## 6. Google Play 정책 준수

- Google Play Billing(`9.2.1`) 필수 사용 및 `acknowledgePurchase` 처리.
- 가입 화면에 **60일 무료 체험 기간, 체험 종료 후 실제 청구 금액(Play 현지 통화 실시간 조회) 및 월간/연간 갱신 주기, 자동 갱신 사실, 언제든 Google Play에서 해지 가능함**을 명확히 고지.
- 신규 고객 전용 60일 Offer 자격 조건(`Never had any subscription in this app`) 준수.
- 월간 → 연간 변경 시 `SubscriptionUpdateParams` + `ReplacementMode.DEFERRED` 적용 및 변경 시점 안내.
- 개인정보처리방침 및 **회원 계정/데이터 삭제 경로** 상시 제공.

---

## 7. 구현 단계별 작업 계획 (PM 승인 후 착수)

> **구현 착수 원칙**: 기존 앱 구조를 유지하며 불필요한 리팩터링을 하지 않고, 아래 4단계(기능별 분할 커밋, `feature/` 브랜치)로 순차 진행한다.

1. **Phase 1 — 인증 · 데이터 보존 · 경계 정리**
   - `GoogleAuthManager.kt`를 가입/설정/게이트 UI에 연결 (`linkWithCredential` + 계정 전환/삭제 경로).
   - `SnowmanGalleryManager.kt` 7일 후 `clearCollection()` 삭제 로직 제거 → 만료 시 영구 보존(선택적 Firestore 소장 메타 백업).
   - 앱 내부 개별 기능의 Pro 잠금 분기(`isFocusShiftUnlocked`, `isSmoothPursuitUnlocked`, `isHealthConnectUnlocked`, `isColorToneUnlocked`, `RestHistoryCard`, `ProLoungeTab`, `CheerTab`)를 **전 기능 통합 구독 정책**에 맞게 정리.
2. **Phase 2 — Google Play Billing 60일 Offer · 월→연 `DEFERRED` · 전면 구독 게이트**
   - `EntitlementManager.kt`에서 로컬 90일 무료 체험 제거 및 7상태(`NONE/TRIAL/ACTIVE/CANCELED/BILLING_RETRY/EXPIRED/REFUNDED`) + `expiryTimeMillis` 모델 전환.
   - `BillingManager.kt`를 단일 Subscription ID(`irisfit_pro`) + `monthly`/`yearly` Base Plan 구조로 업데이트: 60일 무료 체험 Offer 우선 선택, `setObfuscatedAccountId(sha256(uid))`, `launchPlanChangeFlow(..., ReplacementMode.DEFERRED)` 구현.
   - `PaywallScreen.kt` 개편: 신규 가입(월간 $3.99 + 60일 무료 체험 중심 + Gemini Nano 기기 지원 상태 사전 고지) / 기존 구독자(연간 $24.99 전환 + `DEFERRED` 안내) / 만료자(재가입·복원·데이터 보존·계정 삭제) 분기 및 루트 구독 게이트 연동.
3. **Phase 3 — Firebase Cloud Functions (Play RTDN + `subscriptionsv2.get`) & 연장 결제 사전 알림**
   - `functions/`에 Play RTDN(Pub/Sub) 수신 + `purchases.subscriptionsv2.get` 검증 + `purchaseToken`↔`uid` 소유권 바인딩 함수 추가 및 `firestore.rules` 업데이트.
   - `expiryTimeMillis` 기반 **D-30, D-15, D-7, D-6, D-5, D-4, D-3, D-2, D-1** 연장 결제 사전 알림 스케줄러(6개 국어, 부팅 복구, 취소 시 자동 해제) 구현.
   - 운영 통계(회원/구독 상태, Gemini Nano 기기 호환성) 집계 연동.
4. **Phase 4 — 검증 · 문서 동기화 · 실기기 테스트**
   - 단위 테스트(`:app:testDebugUnitTest`), 릴리스 경계(`:app:verifyReleaseBoundary`), 릴리스 컴파일(`:app:compileReleaseKotlin`), 디버그 빌드(`:app:assembleDebug`) 검증.
   - 고정 설계서(`05_pro_and_billing.md`, `06_settings_and_admin.md`, `Product_Requirements_Status.md`) 현행화 및 실기기(S24) 구독 흐름 검증.

---

## 8. 완료 조건 (Acceptance Criteria)

1. Google Play Console에 단일 구독(`irisfit_pro`) 하위 `monthly`($3.99 + 60일 신규 고객 무료 체험) / `yearly`($24.99) 설정 확인
2. 신규 고객 자격 제한(재가입 시 60일 체험 미제공) 실기기 테스트 확인
3. 최초 Google 로그인 + 월간 구독 및 60일 무료 체험 신청 정상 작동
4. 체험 중 취소 시 만료일까지 전 기능 이용 가능 & 연장 결제 알림 자동 해제 확인
5. 만료일 기준 D-30, 15, 7, 6, 5, 4, 3, 2, 1 연장 결제 사전 알림 스케줄링 검증
6. 월간(또는 체험 중) → 연간($24.99) 변경 시 `ReplacementMode.DEFERRED` 적용 및 이중 결제 없음 확인
7. 취소·만료·결제재시도·환불 상태(RTDN + `subscriptionsv2.get`) 반영 확인
8. 재설치 및 기기 변경 시 구매 권한 복원 & 타 계정 오적용 방어 확인
9. 구독 만료 시 사용자 데이터 및 Lumi Friends 소장 기록 삭제되지 않음 확인
10. 유효 구독 중 앱 전 기능 제한 없음 / 미구독·만료 시 전면 구독 게이트 동작 확인
11. Gemini Nano 지원·미지원 기기 사전 고지 및 로컬 폴백 동작(클라우드 AI 호출 0건) 확인
12. `mailto:` 리포트 발송 및 실패 시 앱 내 리포트 접근 유지 확인
13. `:app:testDebugUnitTest`, `:app:verifyReleaseBoundary`, `:app:compileReleaseKotlin`, `:app:assembleDebug` 통과
14. 실제 기기(S24) 주요 구독 흐름 확인 및 완료 보고

---

## 9. 개발 범위 제한 및 승인 원칙

- 기존 앱 구조를 최대한 유지하며 불필요한 전체 리팩터링을 하지 않는다.
- 자체 결제 시스템 및 자체 중복 체험 판별 시스템을 개발하지 않는다.
- 클라우드 AI API를 도입하지 않는다.
- 사용자 데이터 삭제 및 임의 초기화를 하지 않는다.
- 새로운 유료 서비스나 운영비가 필요한 경우 사전 보고한다.

---

## 10. 개발자 기술 검토 요약 & 확정 결정 로그 (2026-12-23)

| 검토 항목 | 코드·공식 정책 검증 핵심 | 확정 결정 |
|---|---|---|
| **1. 회원 인증 & Firebase** | `google-services.json` Web Client ID 및 `GoogleAuthManager.kt` 존재(UI 미연결). `SnowmanGalleryManager.kt` 7일 후 삭제 로직 충돌 발견. | `GoogleAuthManager` 연결 + 7일 삭제 로직 제거 및 데이터 영구 보존 |
| **2. Play Billing 구현** | PBL `9.2.1` 구축됨. 로컬 90일 체험 제거, `selectPreferredOffer()` 수정, 개별 Pro 경계 제거, 6상태 모델 전환 필요. | 전 기능 통합 구독(무료/유료 경계 폐지) + 7상태 모델 적용 |
| **3. 60일 체험 & 신규 제한** | Play Console `P60D` Offer + "이 앱의 구독 이력 없음"으로 중복 체험 자동 차단 가능. | Google Play 신규 고객 60일 Offer 전용 사용 |
| **4. 월간 → 연간 변경** | `SubscriptionUpdateParams` + `oldPurchaseToken` + `ReplacementMode.DEFERRED` 적용 시 이중 결제 없음. | 단일 구독(`irisfit_pro`) 하위 `monthly`/`yearly` + `DEFERRED` 확정 |
| **5. Gemini Nano 호환성** | 클라우드 호출 0건 + 로컬 폴백 구현됨. 최신 플래그십(Pixel 8+, S24+ 등) 한정 지원. | 페이월/채팅에 기기별 지원 여부 사전 고지 + 로컬 폴백 유지 |
| **6. 리포트 이메일 발송** | 개인 Gmail 서버 발송은 일 500건/7일 토큰 만료/스팸 정지 위험. 현행 `mailto:`는 비용 $0·리스크 0. | 현행 `mailto:` 유지 확정 |
| **7. 운영 서버 및 비용** | Firebase Blaze 무료 티어(Functions 월 200만, Firestore 일 5만/2만, Pub/Sub 10GiB) 내 초기 월 $0~$5 미만. | 기존 `functions/`에 Play RTDN + `subscriptionsv2.get` 검증 함수 추가 승인 |
| **8. 연장 결제 사전 알림** | `subscriptionsv2.get`의 `expiryTimeMillis` 기반 정확한 만료일 계산 가능. | 만료 D-30, 15, 7, 6, 5, 4, 3, 2, 1 알림 구현 포함 확정 |
