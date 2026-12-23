# IrisFit 유료화 및 운영 구조 통합 개발 기획안

**문서 상태:** PM 검토 및 개발자 기술 검토 요청  
**개발 승인:** 최종 검토 후 별도 승인  
**대상:** IrisFit Android 앱

## 1. Why — 개발 목적

IrisFit을 기본적인 눈 건강 관리 기능은 누구나 사용할 수 있고, 프리미엄 경험은 구독으로 제공하는 웰니스 앱으로 운영한다.

운영 구조는 가능한 한 단순하게 유지한다.

- Google Play 정기 구독 활용
- 클라우드 AI 사용 금지 (비용문제)
- 기기 내 Gemini Nano 활용
- 기존 Firebase 및 앱 구조 최대한 재사용
- 불필요한 서버와 자체 결제 시스템 개발 금지
- 기존 사용자 데이터 보존

## 2. 회원 및 구독 정책

### 2-1. 기본 구독 구조

| 항목 | 정책 |
|---|---|
| 최초 가입 상품 | 월간 구독 |
| 월간 가격 | USD $2 |
| 무료 체험 | 60일 |
| 체험 종료 후 | 월 $2 자동 결제 및 갱신 |
| 연간 구독 | USD $12 |
| 연간 변경 | 기존 회원이 선택적으로 변경 |
| 결제 시스템 | Google Play Billing |

최초 가입은 월간 구독으로 진행한다.

무료 체험은 Google Play 구독 상품의 무료 체험 Offer를 이용한다. 무료 체험을 신청할 때 결제수단 등록과 자동 갱신 조건에 동의해야 한다.  
체험 기간 중 취소하면 체험 종료 후 요금이 청구되지 않는다. 취소하더라도 남은 체험 기간까지 프리미엄 기능을 사용할 수 있도록 한다.  
연간 구독은 기존 회원이 원할 때 변경할 수 있도록 한다. 변경 시점과 실제 청구 금액은 Google Play의 구독 변경 및 정산 정책을 따른다.

### 2-2. 무료 체험 중복 방지

무료 체험 자격은 Google Play Console의 신규 고객 자격 설정을 우선 사용한다.

- 신규 고객에게만 60일 무료 체험 제공
- 동일 구독 또는 다른 구독을 이용한 이력이 있는 사용자의 체험 자격은 Google Play 설정 기준으로 제한
- 재설치나 기기 변경으로 체험 기간이 초기화되지 않도록 Google Play 구독 상태를 확인
- 자체적인 별도 중복 체험 판별 시스템은 추가 개발하지 않음

개발자는 Google Play Console에서 설정 가능한 신규 고객 자격 조건과 실제 적용 결과를 확인한다.

### 2-3. 무료 및 유료 기능 정책

- IrisFit의 기본 눈 건강 관리와 기본 훈련 기능은 무료로 계속 제공한다.
- 60일 체험 기간에는 모든 프리미엄 기능을 사용할 수 있다.
- 체험 종료 후 유효한 구독이 없으면 프리미엄 기능만 잠근다.
- 프리미엄 기능은 다음 세 가지로 한정한다.
  1. Lumi AI Coach 및 채팅
  2. Lumi Friends 프리미엄 소장 기능
  3. 앱 아이콘 선택 기능
- 구독 취소나 만료로 기존 사용자 데이터 및 소장 내역을 삭제하지 않는다.

## 3. AI 및 이메일 운영

### 3-1. AI 운영 정책

클라우드 AI API는 사용하지 않는다.

- Android 기기 내 Gemini Nano 활용
- 클라우드 AI 자동 전환 및 API 호출 금지
- Gemini Nano 지원 여부는 기기별로 확인
- 지원하지 않는 기기에서는 미지원 상태를 명확하게 안내
- AI 기능의 기기 호환성 및 실행 가능 범위를 확인
- AI 미지원이 기본 눈 건강 관리 및 훈련 기능에 영향을 주지 않도록 한다.

기기 내 AI 사용을 전제로 하므로 클라우드 AI API 사용료는 발생하지 않는 구조를 목표로 한다.

### 3-2. 24시간 눈 피로 분석 리포트

24시간 눈 피로 분석 리포트는 무료 기능으로 유지한다.

- 기존 분석 기능 최대한 재사용
- 사용자가 요청할 때 리포트 이메일 발송
- 이메일 발송이 실패해도 앱 내부에서 리포트를 확인할 수 있도록 유지
- 이메일 발송을 위해 별도 유료 AI 서비스를 도입하지 않는다.

### 3-3. 이메일 발송

개인 Gmail 계정을 이용하는 방안을 우선 검토한다.

개발자는 다음 사항을 확인한다.

- Gmail API 또는 적절한 인증 방식 사용 가능 여부
- 개인 Gmail 계정의 발송 한도와 자동 발송 정책
- OAuth 인증 및 토큰 보관 방식
- 발송 실패 및 재시도 처리
- 앱 소스와 Git 저장소에 Gmail 비밀번호 및 인증정보를 저장하지 않을 것

개인 Gmail 사용이 서비스 운영에 적합하지 않다면 대안을 먼저 제시하고 별도 승인을 받는다.

## 4. 회원 및 구독 권한 관리

Google Play Billing의 구매 및 구독 상태를 기준으로 앱의 프리미엄 권한을 관리한다.

필요한 상태는 다음과 같다.

- `TRIAL`: 무료 체험 중
- `ACTIVE`: 정상 구독 중
- `CANCELED`: 취소했으나 이용 기간이 남아 있음
- `EXPIRED`: 구독 및 이용 기간 종료
- `BILLING_RETRY`: 결제 재시도 또는 유예 처리 중
- `REFUNDED`: 환불 처리

각 상태의 프리미엄 접근 권한은 Google Play의 실제 구독 유효 기간과 결제 상태에 맞춰 처리한다.

- 체험 중 취소해도 체험 종료일까지 이용 가능
- 유료 구독 취소 시 이미 결제한 이용 기간까지 이용 가능
- 구독 만료 후 프리미엄 기능만 제한
- 재가입 시 기존 사용자 데이터 복원
- 앱 재설치 및 기기 변경 시 구매 상태 복원
- 구독 종료만으로 회원 데이터 삭제 금지

기존 회원 인증 및 Firebase 구조를 우선 조사하고, 필요한 범위에서만 수정한다.

## 5. 예외 처리

다음 상황을 고려한다.

- Google Play 결제 취소
- 결제 실패 및 재시도
- 결제 유예 기간
- 환불 및 구독 취소
- 네트워크 연결 실패
- 앱 재설치
- 기기 변경
- Google Play 계정 변경
- 기존 IrisFit 회원 계정과 구매 계정의 불일치
- Gemini Nano 미지원 기기
- 이메일 발송 실패

특히 Google Play 구매 계정과 IrisFit 회원 계정이 반드시 동일한 계정이라고 가정하지 않는다.

구매 복원 및 회원 연결 정책을 검토하고, 다른 계정의 구독 권한이 잘못 적용되지 않도록 한다.

## 6. Google Play 정책 준수

다음 사항을 확인한다.

- 60일 무료 체험 Offer 설정 가능 여부
- 신규 고객 자격 제한 옵션
- 무료 체험 신청 시 결제수단 및 자동 갱신 동의
- 체험 종료 후 실제 청구 금액과 결제 주기 표시
- 구독 취소 방법 안내
- 월간에서 연간으로 변경할 때의 청구 및 혜택 전환 정책
- 국가별 가격 및 현지 통화 적용
- Google Play Billing 관련 최신 정책 준수

가입 화면에는 무료 체험 기간, 체험 종료 후 청구 금액, 자동 갱신, 취소 방법을 사용자가 명확하게 이해할 수 있도록 표시한다.

## 7. 완료 조건

다음 항목을 확인해야 개발 완료로 판단한다.

1. Google Play Console에서 60일 무료 체험 설정이 가능한지 확인
2. 신규 고객 자격 제한이 실제로 작동하는지 테스트
3. 최초 월간 구독 및 체험 신청 정상 작동
4. 체험 중 취소 시 체험 종료일까지 이용 가능
5. 체험 종료 후 정상 결제 및 자동 갱신 확인
6. 유료 구독 취소 및 만료 시 권한 정상 변경
7. 월간에서 연간으로 변경할 때 청구 및 권한 처리 확인
8. 재설치 및 기기 변경 시 구독 상태 복원
9. 기존 사용자 데이터 보존 확인
10. 프리미엄 기능과 무료 기능의 접근 권한 확인
11. Gemini Nano 지원 기기와 미지원 기기 동작 확인
12. Gmail 발송 가능 여부와 보안 검토
13. `:app:assembleDebug` 빌드 성공
14. 실제 기기에서 주요 구독 흐름 테스트 및 증거 확보

완료 보고에는 실제 수정 파일, 핵심 코드, 테스트 결과, 빌드 결과, 실기기 확인 자료를 포함한다.

## 8. 개발자 기술 검토 요청

개발 착수 전에 다음 사항을 검토하고 결과를 보고한다.

1. 현재 앱의 회원 인증 및 Firebase 구조
2. Google Play Billing 기존 구현 여부와 재사용 가능 범위
3. 60일 무료 체험 및 신규 고객 자격 제한 설정 가능 여부
4. 월간에서 연간으로 변경할 때의 실제 결제 처리 방식
5. Gemini Nano의 지원 기기 및 현재 앱 적용 가능성
6. 개인 Gmail 계정의 자동 발송 가능 여부와 운영상 제한
7. 추가 서버나 유지비가 필요한 항목

각 항목은 다음 기준으로 보고한다.

- 확인된 사실
- 확인되지 않은 사항
- 기술적 위험
- 기존 구조 재사용 가능 여부
- 권장 구현 방법

## 9. 개발 범위 제한 및 승인 원칙

- 기존 앱 구조를 최대한 유지한다.
- 불필요한 전체 리팩터링을 하지 않는다.
- 자체 결제 시스템을 개발하지 않는다.
- 별도의 무료 체험 중복 판별 시스템을 추가하지 않는다.
- 클라우드 AI API를 도입하지 않는다.
- 사용자 데이터 삭제 및 임의 초기화를 하지 않는다.
- 승인되지 않은 기능 변경을 하지 않는다.
- 새로운 유료 서비스나 운영비가 필요한 경우 사전 보고한다.

**현재 단계는 개발자 기술 검토 단계다.**

개발자는 먼저 기존 코드와 Google Play 설정 가능 여부를 확인하고 기술 검토 결과를 제출한다. PM의 최종 승인 전에는 실제 구현에 착수하지 않는다.

---

## 10. 개발자 기술 검토 결과 (2026-12-23 · 코드 및 공식 정책 기반)

> 본 섹션은 실제 프로덕션 소스코드(`app/src/production`, `app/src/main`, `functions/`, `app/google-services.json`)와 Google Play Billing / ML Kit GenAI / Gmail API / Firebase 공식 정책을 근거로 작성한 **구현 전 기술 검토 보고서**입니다. PM 최종 승인 전까지 프로덕션 코드는 변경하지 않았습니다.

### 검토 1. 현재 앱의 회원 인증 및 Firebase 구조

- **확인된 사실**:
  - `app/google-services.json`(`project_id: "irisfit-c05e5"`)에 Web OAuth Client(`client_type: 3`)가 이미 포함되어 있습니다.
  - `GoogleAuthManager.kt`에 AndroidX `CredentialManager` + `GoogleIdTokenCredential` + `FirebaseAuth` 연동(익명 계정을 Google 계정으로 `linkWithCredential` 승격, 실패 시 `signInWithCredential` 폴백)이 구현되어 있으나, 현재 UI에서 호출되는 경로가 없습니다.
  - `FirebaseCheerRepository.kt`는 현재 `FirebaseAuth` 익명 인증으로 `users`, `handles`, `user_devices`, `cheer_messages`, `cheer_reactions` 컬렉션 및 `functions/index.js`(Node 22, `firebase-admin ^14.7.0`, `firebase-functions ^7.4.1`) FCM 푸시만 운영 중입니다.
  - 운동 완료 기록(`guided_sessions_v1.txt`), 눈 배터리 스냅샷, Lumi Friends 3D 도감(`iris_snowman_gallery_prefs`)은 현재 기기 로컬 저장소에만 존재하며 Firestore 백업이 없습니다.
  - **중요 충돌 발견**: `SnowmanGalleryManager.kt:247-281`의 `enforceProCollectionPolicy()`는 Pro 만료 후 7일 유예가 지나면 `clearCollection()`을 호출해 **Lumi Friends 소장 데이터를 삭제**하고 있습니다. 이는 본 기획안 §2-3·§4("구독 만료로 소장 내역 삭제 금지")와 직접 충돌합니다.
- **확인되지 않은 사항**:
  - Firebase Console의 Authentication > Sign-in method에서 Google 제공업체가 실제 활성화되어 있는지 및 릴리스 키스토어 SHA-1/SHA-256 등록 여부.
  - Google Play 계정 삭제 정책 대응용 웹/인앱 계정 삭제 경로 구축 여부.
- **기술적 위험**:
  - Google Play 스토어 구매 계정과 앱 내 Google 로그인 계정이 다를 수 있으며, 단순 로컬 복원만 사용하면 타 계정의 구독 권한이 잘못 적용될 수 있습니다.
  - 기기 변경/재설치 시 구독 권한은 Play Billing으로 복원되지만, Lumi Friends 소장 목록은 Firestore 동기화가 없으면 로컬 삭제와 함께 유실됩니다.
- **기존 구조 재사용 가능 여부**: **높음 (약 80%)** — `GoogleAuthManager.kt`, `FirebaseAuth`, `Firestore`, `functions/`를 그대로 확장 가능합니다.
- **권장 구현 방법**:
  1. `GoogleAuthManager.signInWithGoogle()`을 설정/가입 흐름에 연결하여 익명 `uid`를 Google 계정으로 안전하게 승격(`linkWithCredential`).
  2. 결제 시 `BillingFlowParams.setObfuscatedAccountId(sha256(uid))`를 전달하고, 백엔드에서 `purchaseToken` ↔ `uid`를 1:1 매핑해 타 계정 오적용 차단.
  3. `SnowmanGalleryManager.enforceProCollectionPolicy()`의 `clearCollection()` 호출을 즉시 제거하고, 만료 시 데이터 보존 + 잠금 UI만 표시하며, Lumi Friends 소장 메타데이터를 `users/{uid}` 하위에 경량 백업.

### 검토 2. Google Play Billing 기존 구현 여부와 재사용 가능 범위

- **확인된 사실**:
  - `BillingManager.kt`에 Google Play Billing Library **`9.2.1`**(`com.android.billingclient:billing-ktx:9.2.1`) 기반 연결, `enableAutoServiceReconnection()`, `enablePendingPurchases()`, 상품 조회, 결제 시작, `acknowledgePurchase`(3회 재시도), `restorePurchases()`, Play 구독 관리 딥링크가 이미 구현되어 있으며 `MainActivity.onResume()`에서 `queryPurchases()`를 호출합니다.
  - **신규 기획안 대비 수정이 필수인 5개 지점**:
    1. `EntitlementManager.kt`가 현재 Google Play Offer가 아닌 **앱 최초 설치일(`firstInstallTime`) 기준 90일 인앱 무료 체험**으로 작동 중 → 전면 제거 후 Play 60일 Offer 기준으로 전환 필요.
    2. `BillingManager.selectPreferredOffer()`가 `offerId == null`(기본 요금제)만 우선 선택 → **60일 무료 체험 Offer를 우선 선택**하도록 변경 필수.
    3. `PaywallScreen.kt`가 **연간 구독을 기본 선택(`selectedPlanIsAnnual = true`)**하고 신규/기존 구분 없이 월·연 동시 표시 → 신규는 **월간 기본**, 기존 활성 회원만 **연간 전환** 노출로 분기 필요.
    4. 클라이언트 `queryPurchasesAsync()`는 활성 `PURCHASED` 여부와 `isAutoRenewing`만 제공하며, 기획안 §4의 6대 상태(`TRIAL`, `ACTIVE`, `CANCELED`, `EXPIRED`, `BILLING_RETRY`, `REFUNDED`) 및 정확한 만료 시각(`expiryTimeMillis`)은 클라이언트 단독으로 판별 불가.
    5. 기존 Pro 게이트가 원근 조절(1~3), 시선 추적(1~3), Health Connect, 24시간 AI 리포트, 컬러톤(1~5)에 걸려 있고, 반대로 플로팅 독 AI 코치와 설정 외출 모드에는 Pro 게이트가 누락되어 있음 → 기획안 §2-3(프리미엄 3종 한정)에 맞춰 전면 정렬 필요.
- **확인되지 않은 사항**:
  - Google Play Console에 실제 등록할 상품 구조가 **단일 Subscription ID 하위 2개 Base Plan(`monthly`/`yearly`)**인지, 기존 상수(`irisfit_pro_monthly`, `irisfit_pro_yearly`)처럼 **2개의 별도 Subscription ID**인지 여부.
- **기술적 위험**:
  - 클라이언트 `queryPurchasesAsync()`만으로는 환불(`REFUNDED`), 결제 재시도/보류(`BILLING_RETRY`/`ON_HOLD`), 무료 체험 vs 유료 결제(`TRIAL` vs `ACTIVE`) 구분이 지연되거나 누락됩니다.
- **기존 구조 재사용 가능 여부**: **중상 (약 70%)** — `BillingManager.kt` 통신 골격과 `PaywallScreen.kt`/`ProLoungeTab.kt` UI는 재사용하고, Offer 선택·플랜 교체(`SubscriptionUpdateParams`)·`EntitlementManager` 6상태 모델·RTDN 검증 함수만 보강하면 됩니다.
- **권장 구현 방법**:
  - 기존 `functions/`에 **Play RTDN(Pub/Sub) + Google Play Developer API `purchases.subscriptionsv2.get`** 검증 함수를 추가해 Firestore에 6대 상태와 만료 시각을 기록하고, 앱은 `queryPurchasesAsync`와 Firestore 상태를 동기화.

### 검토 3. 60일 무료 체험 및 신규 고객 자격 제한 설정 가능 여부

- **확인된 사실 (Google Play 공식 정책 기준)**:
  - Google Play Console의 구독 **Offer(혜택)**에서 60일 무료 체험(`P60D` 또는 `P2M`)을 월간 기본 요금제에 연결하여 설정할 수 있습니다.
  - Offer 자격 조건으로 Play 자동 판정 **신규 고객 확보(New customer acquisition)**를 선택할 수 있으며, **"이 앱의 구독을 구매한 적 없음(Never had any subscription in this app)"**으로 설정하면 동일 Google 계정으로 재설치·재가입해도 Play가 자동으로 무료 체험 Offer를 제외해 반환합니다.
- **확인되지 않은 사항**:
  - 실제 IrisFit Play Console 계정에 월간 Base Plan + 60일 무료 체험 Offer 생성 및 라이선스 테스터 실기기 검증 결과(콘솔 설정 후 테스트 필수).
- **기술적 위험**:
  - `BillingManager.selectPreferredOffer()`를 수정하지 않은 채 콘솔에 60일 Offer만 추가하면, 앱이 `offerId == null` 기본 요금제를 선택해 **무료 체험 없이 즉시 $2가 청구**되는 사고가 발생합니다.
  - 1차 초안에 언급된 만료 전 알림(30/15/7~1일 전)을 앱에서도 발송하려면 `subscriptionsv2.get`의 정확한 `expiryTimeMillis`가 필요합니다.
- **기존 구조 재사용 가능 여부**: **높음** — `BillingManager.kt`의 Offer 선택 로직과 `PaywallScreen.kt`의 체험/청구/갱신 고지 문구만 수정하면 됩니다.
- **권장 구현 방법**:
  - Play Console에 **신규 고객(앱 내 구독 이력 없음)** 조건의 60일 무료 체험 Offer 생성.
  - 앱은 `ProductDetails.subscriptionOfferDetails`에서 무료 phase(`priceAmountMicros == 0L`)가 포함된 Offer가 내려오면 "60일 무료 체험 후 월 $2 자동 결제", 내려오지 않으면(재가입자) "월 $2 정기구독"으로 자동 분기 표시.

### 검토 4. 월간에서 연간으로 변경할 때의 실제 결제 처리 방식

- **확인된 사실 (Google Play Billing 공식 정책 기준)**:
  - 기존 구독자의 월간 → 연간 변경은 `BillingFlowParams.SubscriptionUpdateParams`에 `oldPurchaseToken`과 **`ReplacementMode`**를 지정해 호출해야 합니다(현행 `BillingManager.kt`에는 미구현).
  - 주요 교체 모드:
    - **`DEFERRED`**: 현재 월간(또는 60일 무료 체험) 유효 기간이 끝난 시점에 자동으로 연 $12 결제 및 연간 플랜 전환. 체험 중 변경해도 60일 무료 기간을 온전히 유지.
    - **`CHARGE_FULL_PRICE`**: 즉시 연 $12 청구 후 기존 잔여 기간 가치를 반영해 만료일 연장(단, 체험 중 즉시 과금 발생).
    - **`WITHOUT_PRORATION`**: 즉시 연간 전환, 다음 결제일에 $12 청구.
- **확인되지 않은 사항**:
  - PM이 선호하는 교체 모드 확정 여부(체험 중/월간 중 연간 변경 시 `DEFERRED` 고정 적용 여부).
- **기술적 위험**:
  - `oldPurchaseToken` 없이 별도 연간 SKU를 신규 결제하면 **월간과 연간이 동시에 청구되는 이중 구독 사고**가 발생합니다.
- **기존 구조 재사용 가능 여부**: **보완 필요** — `BillingManager.kt`에 `launchPlanChangeFlow(activity, newProductId, oldPurchaseToken, replacementMode)` 추가 필요.
- **권장 구현 방법**:
  - Play Console에서 **단일 Subscription ID(예: `irisfit_pro`) 아래 `monthly` / `yearly` Base Plan**으로 구성하여 이중 구독을 원천 차단.
  - 월간(또는 60일 체험 중) → 연간 변경 시 **`ReplacementMode.DEFERRED`**를 적용해 60일 무료 혜택 및 이미 결제한 월간 기간을 손실 없이 보장.

### 검토 5. Gemini Nano의 지원 기기 및 현재 앱 적용 가능성

- **확인된 사실**:
  - `app/src/main/java/com/example/myapplication/ai/GeminiNanoCoachManager.kt`에 `com.google.mlkit:genai-prompt` 기반 `Generation.getClient()` → `checkStatus()` → `download()` → `generateContent()`가 **클라우드 AI 호출 없이** 이미 구현되어 있습니다.
  - 미지원 기기/오류 시 6개 국어 **로컬 페르소나 엔진(Smart Local Persona Engine)**으로 안전하게 폴백하며, 모든 예외가 격리되어 눈 훈련을 방해하지 않습니다.
  - **공식 지원 기기 범위**: AICore 시스템 서비스 + 플래그십 NPU/고용량 RAM이 필요해 **Pixel 8/9/10+, Galaxy S24/S25/S26, Z Fold 6 / Flip 6+ 및 일부 최신 플래그십**에 한정됩니다. 중저가폰(Galaxy A 시리즈 등), 구형 기기, 언락 부트로더, 일반 에뮬레이터는 `UNAVAILABLE`입니다.
- **확인되지 않은 사항**:
  - 출시 대상 사용자 기기군에서의 실제 `AVAILABLE` vs `UNAVAILABLE` 비율(실기기 통계 수집 필요).
- **기술적 위험**:
  - 프리미엄 3대 핵심 기능 중 1번이 `Lumi AI Coach`인데, **중저가/구형 기기 구매자가 결제 후 Gemini Nano 미지원을 뒤늦게 알게 되면 환불 및 저평점 클레임**으로 직결됩니다.
- **기존 구조 재사용 가능 여부**: **매우 높음 (약 95%)** — 기존 `GeminiNanoCoachManager.kt`와 로컬 엔진을 그대로 활용 가능.
- **권장 구현 방법**:
  - 페이월 및 AI 코치 상단에서 `checkStatus()` 결과를 사전 표시: 지원 기기는 "온디바이스 생성형 AI(Gemini Nano) 지원", 미지원 기기는 **"온디바이스 생성형 AI 미지원 기기(스마트 로컬 눈 코치 & 음성 제어 지원)"**으로 투명하게 사전 고지.
  - 기기 모델명과 `ModelState` 익명 통계를 Firebase Analytics로 수집해 호환성 지표 확보.

### 검토 6. 개인 Gmail 계정의 자동 발송 가능 여부와 운영상 제한

- **확인된 사실**:
  - **현재 코드(`RestHistoryCard.kt:491-515`)는 서버 발송이 아니라 `Intent.ACTION_SENDTO("mailto:")`로 사용자 기기의 이메일 앱을 열어 직접 전송하는 방식**입니다(서버 비용·비밀번호·한도 문제 없음).
  - 운영자 개인 `@gmail.com` 계정으로 서버(Cloud Functions)에서 자동 발송할 경우:
    - 일일 수신자 한도 **24시간당 500명** 제한 및 연속 발송 시 `403`/`429` 차단·계정 정지 위험.
    - Gmail API `gmail.send` 스코프는 **Sensitive Scope**(Restricted가 아니므로 유료 CASA 심사는 면제되나, 프로덕션 공개 시 Google OAuth 브랜드 심사 필요). Testing Mode로 두면 **Refresh Token이 7일마다 만료**되어 발송이 중단됨.
    - 커스텀 도메인 SPF/DKIM/DMARC 설정이 불가능해 자동 발송 메일이 스팸함으로 분류될 확률이 높음.
- **확인되지 않은 사항**:
  - 사용자가 원하는 이메일 발송 UX가 **(A) 현행 `mailto:`(사용자 기기 메일 앱에서 직접 발송)** 유지인지, **(B) IrisFit 서버에서 사용자 주소로 자동 발송**인지 여부.
- **기술적 위험**:
  - 개인 `@gmail.com`을 서비스 자동 발송 백엔드로 사용하면 **7일 토큰 만료 / 일 500건 초과 / 스팸 판정에 의한 계정 영구 정지** 위험이 매우 큽니다.
- **기존 구조 재사용 가능 여부**:
  - (A) 현행 `mailto:` 방식 유지 시 **100% 재사용 가능**(비용 $0, 인증정보 저장 0).
  - (B) 서버 자동 발송 전환 시 신규 Cloud Function + 외부 메일 API 키(Secret Manager) 연동 필요.
- **권장 구현 방법**:
  - **1순위 권장(비용 $0 · 보안 리스크 0)**: 현행 `RestHistoryCard.kt`의 **`mailto:` 기기 메일 앱 발송 + 공유 시트** 방식 유지(발송 실패 시에도 앱 내부 리포트 상시 열람 가능).
  - **2순위 대안(서버 자동 발송이 꼭 필요한 경우)**: 개인 Gmail 대신 무료 티어를 제공하는 정식 트랜잭셔널 메일 API(**Resend 무료 월 3,000건/일 100건** 또는 **Brevo 무료 일 300건**) + Firebase Secret Manager 도입(별도 승인 필요).

### 검토 7. 추가 서버나 유지비가 필요한 항목

- **확인된 사실**:
  - 프로젝트에 이미 `functions/index.js`(Cloud Functions)가 존재하므로 **Firebase Blaze(종량제)** 플랜이 전제됩니다.
  - **Blaze Always-Free 무료 할당량**:
    - Cloud Functions: 월 **200만 호출**, 40만 GB-초, 20만 CPU-초, 아웃바운드 5GB 무료
    - Firestore: 일 **5만 읽기 / 2만 쓰기 / 2만 삭제**, 1GiB 저장 무료
    - Cloud Pub/Sub (Play RTDN): 월 **10 GiB** 무료
    - Firebase Auth (Google 로그인) & FCM 푸시: 무료
    - 클라우드 AI API: 미사용(**$0**)
    - Google Play 수수료: 매출의 **15%** (구독 기준)
- **확인되지 않은 사항**:
  - Firebase 프로젝트(`irisfit-c05e5`)의 현재 Blaze 전환 여부, Google Cloud 월간 예산 알림 설정 여부, Artifact Registry 정리 정책 설정 여부.
- **기술적 위험**:
  - Blaze 종량제에서 비정상 트래픽(무한 쓰기/호출) 또는 Cloud Functions 배포 이미지 누적(Artifact Registry $0.10/GB)으로 소액 과금이 발생할 수 있습니다.
- **기존 구조 재사용 가능 여부**: **매우 높음** — 별도 백엔드 서버 없이 기존 Firebase(`irisfit-c05e5`)만으로 회원·구독 RTDN 검증·통계·응원 푸시를 모두 운영 가능합니다.
- **권장 구현 방법**:
  - 초기 예상 월 유지비 **$0 ~ $5 미만**(무료 할당량 내 소화). Google Cloud Console에 **$5 / $10 예산 알림**과 Artifact Registry 오래된 이미지 자동 삭제 정책을 함께 설정 권장.

---

### PM 최종 승인 전 확정 요청 사항 (Decision Checklist)

구현 착수 전 아래 5가지를 확정해 주시면 승인 즉시 착수하겠습니다.

1. **Play Console 구독 상품 구조 & 교체 모드**: 단일 Subscription ID(`irisfit_pro`) 아래 `monthly`($2 + 60일 무료 체험) / `yearly`($12) Base Plan으로 통합하고, 월간→연간 변경 시 **`ReplacementMode.DEFERRED`**(남은 무료 60일/월간 기간 종료 후 자동 연 $12 전환)를 적용할까요?
2. **연장 결제 사전 알림 포함 여부**: 1차 초안에 있던 `만료 30/15/7/6/5/4/3/2/1일 전 연장 결제 알림`을 이번 구현 범위에 포함할까요? (포함 시 서버 `subscriptionsv2.get`의 만료 시각 기반 알림 스케줄링 구현)
3. **기존 Pro 잠금 항목 중 경계 기능 2종 정리**: 프리미엄 3종(`Lumi AI Coach 및 채팅`, `Lumi Friends 프리미엄 소장`, `앱 아이콘 선택`) 외에 **원근 조절(1~3)·시선 추적(1~3)·Health Connect·24시간 리포트**는 무료 전환이 명확한데, **① 화면 컬러톤 5종**과 **② 눈먼지 외출 모드(오버레이)**는 무료로 전환할지, 아니면 유료(예: 앱 테마 / Lumi AI Coach 하위)로 유지할까요?
4. **리포트 이메일 발송 방식**: 비용과 계정 정지 리스크가 없는 **현행 `mailto:`(사용자 기기 메일 앱 열기)**를 유지할까요, 아니면 **Resend/Brevo 무료 티어 기반 서버 자동 발송**으로 전환할까요?
5. **구독 상태 검증 백엔드 추가 승인**: §4의 6대 상태(`TRIAL/ACTIVE/CANCELED/EXPIRED/BILLING_RETRY/REFUNDED`)와 타 계정 권한 오적용 방지를 위해 기존 `functions/`에 **Play RTDN + `subscriptionsv2.get` 검증 함수**를 추가하는 방안을 승인하실까요?
