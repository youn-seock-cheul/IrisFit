# [상세 설계서] 구독 페이월 & Google Play Billing 결제 파이프라인 (Paywall & Billing Spec)

- **문서 ID**: `DES-POPUP-PAYWALL-01`
- **관련 파일**: `PaywallScreen.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `SubscriptionState.kt`, `PlanStatusBadge.kt`, `CompanionGroupManager.kt` (No-op Stub), `FamilySubscriptionManager.kt` (Dead), `AppIntegrityManager.kt` (Dead)
- **결제 SDK**: `com.android.billingclient:billing-ktx:9.2.1` (`ProductType.SUBS`)
- **상태**: `[~]` 월간/연간 구독 페이월 및 90일 체험 로직 구현 완료 (오프라인 클럭 가드 미연결, 비즈니스 모델 정책 정합성 결정 필요)

---

## 1. 개요 (Overview)

IrisFit의 프리미엄 기능 잠금 해제 화면(`PaywallScreen`)과 90일 카드 없는 웰컴 체험 / Google Play 자동갱신 월간·연간 구독(`BillingManager`, `EntitlementManager`)의 화면·데이터·기능 규격을 정의합니다.

---

## 2. 화면 설계 (`PaywallScreen.kt`)

`MainScreen.kt:312-328`에서 `Dialog(usePlatformDefaultWidth = false)`로 전체 화면 호스팅됩니다.

```
┌────────────────────────────────────────────────────────┐
│  [ ✕ 닫기 ]                                            │  <-- TopAppBar
├────────────────────────────────────────────────────────┤
│  헤드라인 & 서브타이틀 (paywall_headline / sub)          │
│  ┌──────────────────────────────────────────────────┐  │
│  │ ℹ️ 90일 무료 웰컴 체험(카드 등록 불필요)과        │  │  <-- Google Play 정책 준수 안내 배너
│  │    Google Play 정기구독은 별도입니다.             │  │
│  └──────────────────────────────────────────────────┘  │
│  • 핵심 가치 1 (paywall_effect_1)                       │  <-- 3종 PaywallBioImpactRow
│  • 핵심 가치 2 (paywall_effect_2)                       │
│  • 핵심 가치 3 (paywall_effect_3)                       │
│                                                        │
│  ┌──────────────────────────────────────────────────┐  │
│  │ ★ 연간 Pro 구독 (기본 선택)  [Play 동적 가격]     │  │  <-- irisfit_pro_yearly
│  └──────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────┐  │
│  │   월간 Pro 구독              [Play 동적 가격]     │  │  <-- irisfit_pro_monthly
│  └──────────────────────────────────────────────────┘  │
│  (가격 미로드 시 [가격 다시 불러오기] Retry 버튼 표시)    │
│                                                        │
│  [   선택한 플랜 시작하기 / 구독 관리하기 (CTA)   ]     │
│  안심 문구 · [ 구매 복원 ]                              │
│  구독 관리 (Play) · 개인정보처리방침                     │
└────────────────────────────────────────────────────────┘
```

---

## 3. 데이터 설계 (Billing SKUs, State & SharedPreferences)

### 3.1 Google Play 상품 ID (`BillingManager.kt:299-302`)
| 상수 | SKU ID | 상품 유형 | 비고 |
| :--- | :--- | :---: | :--- |
| `PRODUCT_ID_PRO_MONTHLY` | `irisfit_pro_monthly` | `ProductType.SUBS` | 월간 개인 구독 |
| `PRODUCT_ID_PRO_YEARLY` | `irisfit_pro_yearly` | `ProductType.SUBS` | 연간 개인 구독 (기본 선택) |
| `PRODUCT_ID_FAMILY_MONTHLY` / `_YEARLY` | 위 2개 SKU의 단순 별칭(Alias) | `ProductType.SUBS` | 별도 패밀리 SKU 없음 (v1.0 개인 전용) |

* **라이프타임(1회성) IAP SKU 없음.**

### 3.2 구독 상태 모델 (`SubscriptionState.kt` & `EntitlementManager.kt`)
* **저장소**: `SharedPreferences("irisfit_subscription_prefs")`
  - 키: `first_install_time`, `is_family_host`, `is_family_member`, `is_revoked`, `host_email`, `invite_code`, `is_grace_period`, `is_offline_locked`, `expires_at_timestamp`, `last_known_server_time`, `last_online_time`, `debug_admin_override`.
* **90일 웰컴 체험 (`TRIAL_DURATION_DAYS = 90`)**: `PackageManager.firstInstallTime` 기준 최초 설치 시점 저장.
* **권한 판정 공식**:
  ```kotlin
  val isUnlocked: Boolean
      get() = ((planType == PlanType.FAMILY_HOST ||
          planType == PlanType.FAMILY_MEMBER ||
          (planType == PlanType.FREE_TRIAL && trialDaysRemaining > 0)) ||
          isInGracePeriod) && !isOfflineLocked
  ```
* **기능별 게이트 매트릭스 (`EntitlementManager.kt`)**:
  | 기능 | Free (만료 후) | 90일 웰컴 체험 / 유료 Pro |
  | :--- | :---: | :---: |
  | 30초 눈 휴식 & 눈 건강 배터리 기본 | 허용 | 허용 |
  | 원근 조절 모드 0 (펄스) / 시선 추적 모드 0 (무한대) | 허용 | 허용 |
  | 원근 조절 모드 1~3 / 시선 추적 모드 1~3 | 잠금 | 허용 |
  | Health Connect 수면·걸음 연동 | 잠금 | 허용 |
  | 화면 컬러톤 (0 화이트 / 1~5 프리미엄 톤) | 0만 허용 | 전체 허용 |
  | 10종 동적 앱 아이콘 (1번 / 2~10번) | 1번만 허용 | 전체 허용 (기록 수 조건 별도) |
  | 24시간 AI 심층 리포트 팝업 | 잠금 | 허용 |
  | 3D 눈사람 12종 영구 보관 (만료 시 7일 유예 후 초기화) | 7일 유예 후 삭제 | 영구 보관 |

---

## 4. 기능 설계 (`BillingManager.kt`)

1. **초기화**: `BillingClient.newBuilder` (`enablePendingPurchases(oneTime + prepaid)`, `enableAutoServiceReconnection()`).
2. **상품 조회**: `queryProductDetailsAsync`로 `irisfit_pro_monthly`, `irisfit_pro_yearly` 동적 현지화 가격(`formattedPrice`) 로드.
3. **구매 및 승인**: `launchBillingFlow` → `onPurchasesUpdated` → `PURCHASED` 상태 확인 → 미승인 구매에 대해 `acknowledgePurchase` 호출 → `EntitlementManager.updateFamilySubscriptionStatus(isHost = true, ...)` 반영.
4. **구매 복원**: `MainActivity.onResume()` 및 페이월 `[구매 복원]` 클릭 시 `queryPurchasesAsync(ProductType.SUBS)` 실행.
5. **구독 관리 딥링크**: 이미 `FAMILY_HOST`인 경우 CTA 및 하단 링크가 Google Play 구독 관리 URL(`https://play.google.com/store/account/subscriptions?package=com.irisfit.app`)을 오픈.

---

## 5. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | ASO/Policy 문서 vs 프로덕션 코드 | `.ai-roles/role-aso.md` 및 `role-policy.md`는 **"유료 앱 1회 결제 평생 소장(구독 0원)"**을 전제하나, 실제 코드와 `PRIVACY_POLICY.md`는 **Freemium + 90일 체험 + 월/연간 정기구독** 모델임. 출시 전 비즈니스 모델 확정 및 문서/코드 동기화 필수. |
| **MEDIUM** | `EntitlementManager.kt` (`checkOfflineAndExpirationStatus`) | `KEY_LAST_ONLINE_TIME`이 코드베이스 어디에서도 기록되지 않고 서버 시간 동기화도 호출되지 않아 72시간 오프라인/시간 역행 방어 로직이 실질적으로 비활성 상태. |
| **LOW** | `AppIntegrityManager.kt` | 프로덕션 호출부 0건이며, `onFailureListener`의 양쪽 분기 모두 `IntegrityStatus.Verified`를 반환(Fail-Open)함. |
| **LOW** | `PaywallScreen.kt` | `onOpenCompanionGroupClicked` 파라미터가 미사용 상태. |
