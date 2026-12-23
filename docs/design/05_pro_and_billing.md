# [상세 설계서 05] 전 기능 단일 구독(60일 체험), 페이월 게이트, Play Billing & 동적 아이콘 (Pro Lounge & Billing)

- **문서 ID**: `SPEC-05-PRO`
- **상위 정책서**: [billing.md](../../billing.md)
- **관련 파일**: `ProLoungeTab.kt`, `PaywallScreen.kt`, `PlanStatusBadge.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `FirebaseSubscriptionRepository.kt`, `SubscriptionState.kt`, `SubscriptionRenewalReminderScheduler.kt`, `DynamicIconManager.kt`, `Snowman3DInteractiveCanvas.kt`, `functions/index.js`, `firestore.rules`
- **데드 코드 / 스텁**: `MembershipStatusBadge.kt`, `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt` (동반자 공유는 초기 범위 제외), `AppIntegrityManager.kt`
- **상태**: `[x]` **무료/유료 기능 경계 폐지 · 신규 60일 무료 체험($2/월) · 기존 회원 연간 $12(`ReplacementMode.DEFERRED`) · 전면 구독 게이트 · RTDN/subscriptionsv2.get 검증 · D-30..D-1 연장 결제 알림 구현 완료**

---

## 1. 개요 & 비즈니스 모델 확정 기준

> [!NOTE]
> **[billing.md](../../billing.md) 최종 확정 기준**:
> - **무료/유료 기능 경계 폐지**: 유효 구독 상태(`TRIAL`, `ACTIVE`, 잔여 `CANCELED`, 유예 `BILLING_RETRY`)에서는 앱의 **모든 기능을 100% 제한 없이 사용**합니다.
> - **신규 가입**: Google 계정 연결(`GoogleAuthManager`) + Google Play 단일 구독(`irisfit_pro`)의 `monthly` Base Plan(**USD $2/월** · 신규 고객 전용 **60일 무료 체험 Offer `P60D`**).
> - **기존 회원 연간 변경**: `yearly` Base Plan(**USD $12/년**) 선택 시 `SubscriptionUpdateParams` + **`ReplacementMode.DEFERRED`** 적용(잔여 60일 체험·월간 기간 만료 후 자동 전환, 이중 결제 없음).
> - **미구독(`NONE`) / 만료(`EXPIRED`) / 환불(`REFUNDED`) / 계정 불일치**: `MainActivity` 루트에서 전면 구독 게이트(`PaywallScreen(isHardGate = true)`) 표시. 단, Google 계정 전환, 기존 구독 복원, Play 구독 관리, 개인정보처리방침, 계정 및 데이터 삭제는 항상 접근 가능하며, 기존 기록·Lumi Friends 소장 내역은 절대 삭제하지 않습니다.

---

## 2. 화면 설계: 전면 구독 게이트, 페이월 & Pro 라운지 4단

### 2.1 전면 구독 게이트 & 페이월 (`PaywallScreen.kt` — `520.dp` 중앙 정렬 + `Scaffold(bottomBar)`)
* **호스팅**:
  - 미구독/만료 시 `MainActivity.kt` 루트에서 `PaywallScreen(isHardGate = true)` 직접 렌더링(닫기 버튼 미노출).
  - 유효 구독 중 설정/Pro 라운지에서 오픈 시 `isHardGate = false`(닫기 가능, 연간 `DEFERRED` 전환 / Play 관리 화면).
* **구성**:
  1. **1단계 Google 계정 연결 카드**: `GoogleAuthManager.signInWithGoogle()` 연결/전환, 연결 성공 시 `FirebaseSubscriptionRepository.startObservingForCurrentUser()` + `billingManager.queryPurchases()` 자동 실행.
  2. **계정 불일치 경고 배너**: `hasAccountMismatch == true` 시 타 계정 구매 안내 및 계정 전환 유도.
  3. **신규/만료 플랜 카드**: `monthly` 기본 강조(Play가 60일 체험 Offer를 반환한 신규 계정에게만 `60일 무료 체험` 배지 및 자동 갱신 고지 표출; 재가입자는 월간 정기요금 고지; 만료자에게는 데이터 영구 보존 배너 표출).
  4. **기존 회원 연간 변경 카드**: `isActiveOrTrial && !isAlreadyYearly` 시 `yearly`($12/년) 카드 + `ReplacementMode.DEFERRED` 안내 + 스티키 하단 `[연간 플랜으로 변경 ($12/년)]` 버튼.
  5. **Gemini Nano 기기 호환성 사전 고지 카드**: `GeminiNanoCoachManager.checkAvailability()` 실측 결과를 페이월에서 사전 고지(지원 기기 vs 미지원 기기 스마트 로컬 코치 대체) + 익명 호환성 통계(`users/{uid}/meta/device_compat`) 기록.
  6. **Play 정책 필수 푸터**: `[기존 구독 복원]`, `[구독 관리]`, `[개인정보처리방침]`, `[계정 및 데이터 삭제]` 확인 다이얼로그. (Debug 빌드 한정 QA 7상태 시뮬레이터 숏컷 포함, Release 완전 제외)

### 2.2 Pro 라운지 탭 (`ProLoungeTab.kt` — `520.dp` 1열 + 스크롤 단서)
1. **[1단] 7상태 멤버십 배너**: `SubscriptionStatus`별 정확한 타이틀/설명 + 월간·체험 중 `[연간 플랜으로 변경 ($12/년)]` 1-Tap 진입.
2. **[2단] AI 코치 '루미' VIP 카드**: 외출 모드 프리뷰 다이얼로그(`outing_dialog_*`) & AI 코치 1:1 대화 숏컷.
3. **[3단] 루미 프렌즈 3D 캐러셀**: `HorizontalPager(12)` + `Snowman3DInteractiveCanvas` 360° 감상(만료 시 삭제 없이 영구 보존).
4. **[4단] IrisFit 앱 아이콘 모음 (`Sanctuary Icons`)**: 10종 동적 런처 아이콘(`MainActivityDefault..Galaxy`) 선택 카드.

---

## 3. 데이터 · 백엔드 검증 · 연장 결제 사전 알림 설계

### 3.1 Play Billing `9.2.1` & `EntitlementManager` (`irisfit_subscription_prefs`)
* **상품 상수 (`BillingManager.kt`)**: `PRODUCT_ID_PRO = "irisfit_pro"`, `BASE_PLAN_MONTHLY = "monthly"`, `BASE_PLAN_YEARLY = "yearly"` (기존 `irisfit_pro_monthly`/`irisfit_pro_yearly` 폴백 조회 병행).
* **Offer 선택**: `BASE_PLAN_MONTHLY` 조회 시 무료 체험 phase(`priceAmountMicros == 0L`)가 포함된 Offer를 우선 선택(Google Play가 신규 고객 자격 `"Never had any subscription in this app"` 기준으로 자동 판별).
* **계정 바인딩**: 결제 시 `BillingFlowParams.setObfuscatedAccountId(sha256(uid))` 전달.
* **7상태 권한 모델 (`SubscriptionStatus`)**:
  - 해금(`isUnlocked = true`): `TRIAL`, `ACTIVE`, 유효기간 내 `CANCELED`, 유예 중 `BILLING_RETRY` (`!isOfflineLocked && !hasAccountMismatch`).
  - 잠금(`isUnlocked = false`): `NONE`, `EXPIRED`, `REFUNDED`, `hasAccountMismatch`.
  - **로컬 90일 무료 체험 완전 제거**: 최초 설치 시 `NONE` 시작. 일시적 네트워크 오류 시 캐시된 유효 권한(`expiryTimeMillis > now`) 유지.

### 3.2 Cloud Functions (`functions/index.js`) & `firestore.rules`
* **`verifyPlaySubscription` (HTTPS)**: Firebase Auth ID Token 검증 → Google Play Developer API `purchases.subscriptionsv2.get` 조회 → `subscription_tokens/{sha256(purchaseToken)}` 1:1 소유권 및 `obfuscatedExternalAccountId` 일치 검증 → `users/{uid}/subscription/current` 기록(타 계정 시 `accountMismatch: true`).
* **`handlePlayRtdn` (Pub/Sub `play-billing-rtdn`)**: Play RTDN 수신 즉시 `purchases.subscriptionsv2.get` 재조회 후 `users/{ownerUid}/subscription/current` 실시간 갱신(갱신·취소·유예·보류·환불·만료 반영).
* **보안 규칙 (`firestore.rules`)**: `users/{uid}/subscription/{docId}`는 소유자 읽기 전용(클라이언트 쓰기 차단), `subscription_tokens/{tokenHash}`는 서버 전용, `users/{uid}/vault/lumi_friends`·`meta/device_compat`는 소유자 읽기/쓰기 허용.

### 3.3 연장 결제 사전 알림 (`SubscriptionRenewalReminderScheduler.kt`)
* **알림 시점**: `expiryTimeMillis` 기준 **D-30, D-15, D-7, D-6, D-5, D-4, D-3, D-2, D-1** (총 9회) 순차 체이닝 예약(`AlarmManager.setAndAllowWhileIdle`, 채널 `subscription_renewal_reminders`, ID `2020`).
* **자동 해제 & 복구**: `isAutoRenewing == false`(`CANCELED`/`EXPIRED`/`REFUNDED`/`NONE`) 시 즉시 전체 취소; `SubscriptionRenewalReminderReceiver` + `ProcessStartReminderRecovery`로 부팅/시간변경 시 자동 복구; 6개 국어(`renewal_notif_*`) 완전 지원.

### 3.4 10종 동적 앱 아이콘 매트릭스 (`DynamicIconManager.kt` + `AndroidManifest.xml`)
| # | `<activity-alias>` (`com.example.myapplication.*`) | 타이틀 | 티어 | 액센트 | 해금 조건 |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 1 | `MainActivityDefault` *(기본)* | 오피셜 에메랄드 | `BASE` | `0xFF286452` | 0회 |
| 2 | `MainActivityTired` | 미드나잇 문 | `CALM` | `0xFF38BDF8` | 0회 |
| 3 | `MainActivityFire` | 앰버 던 | `WARM` | `0xFFF59E0B` | 0회 |
| 4 | `MainActivityGold` | 로즈 쿼츠 | `CHIC` | `0xFFEC4899` | 0회 |
| 5 | `MainActivityCyber` | 옵시디언 24K 골드 | `PRO` | `0xFFEAB308` | 누적 1회 |
| 6 | `MainActivityBlink` | 사파이어 프리즘 | `RARE` | `0xFF2563EB` | 누적 2회 |
| 7 | `MainActivityEmerald` | 아메지스트 크리스탈 | `RARE` | `0xFF9333EA` | 누적 3회 |
| 8 | `MainActivityAmethyst` | 오로라 보레알리스 | `EPIC` | `0xFF14B8A6` | 누적 5회 |
| 9 | `MainActivityRuby` | 루비 소버린 | `EPIC` | `0xFFE11D48` | 누적 7회 |
| 10 | `MainActivityGalaxy` | 셀레스티얼 시리우스 | `MASTER` | `0xFFFACC15` | 누적 10회 |

---

## 4. 현행 코드 상태 & 운영 체크리스트

| 상태 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `EntitlementManager.kt` / `BillingManager.kt` | 로컬 90일 체험 제거, 단일 구독(`irisfit_pro` + `monthly`/`yearly`), 60일 Offer 우선 선택, `ReplacementMode.DEFERRED` 교체, `obfuscatedAccountId` 바인딩 완료. |
| **RESOLVED** | `MainActivity.kt` / `PaywallScreen.kt` | 전면 구독 게이트, Google 로그인, Gemini Nano 기기 호환성 사전 고지, 계정·데이터 삭제 경로 구현 완료. |
| **RESOLVED** | `functions/index.js` / `firestore.rules` | `verifyPlaySubscription` & `handlePlayRtdn`(`subscriptionsv2.get`) 구현 및 보안 규칙 반영 완료. |
| **RESOLVED** | `SubscriptionRenewalReminderScheduler.kt` | D-30, 15, 7, 6, 5, 4, 3, 2, 1 연장 결제 사전 알림 및 단위 테스트(`EntitlementManagerTest`) 완료. |
| **CONSOLE** | Google Play Console / Firebase Console | Play Console `irisfit_pro` (`monthly` $2 + `P60D` 신규 체험 / `yearly` $12) 등록, Pub/Sub 토픽 `play-billing-rtdn` 연결, `firebase deploy --only functions,firestore:rules` 배포 및 라이선스 테스터 실결제 검증 필요. |
