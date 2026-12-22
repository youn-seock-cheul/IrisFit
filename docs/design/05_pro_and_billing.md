# [상세 설계서 05] Pro 라운지 4단, 페이월, Play Billing & 동적 아이콘 (Pro Lounge & Billing)

- **문서 ID**: `SPEC-05-PRO`
- **관련 파일**: `ProLoungeTab.kt`, `PaywallScreen.kt`, `PlanStatusBadge.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `SubscriptionState.kt`, `DynamicIconManager.kt`, `Snowman3DInteractiveCanvas.kt`
- **데드 코드 / 스텁**: `MembershipStatusBadge.kt`, `FamilySubscriptionManager.kt` (`data.model.PlanType` 중복 enum), `CompanionGroupManager.kt` (No-op 스텁), `AppIntegrityManager.kt` (Fail-Open 데드 코드)
- **상태**: `[x]` 1~4단 Pro 라운지 `PlanType` 분기·Pro 게이트·6개국어 정화 및 페이월 하단 고정 CTA(`bottomBar`) 반영 완료 (`EntitlementManager` 오프라인 클럭 가드·패밀리 스텁은 후속 대상)

---

## 1. 개요 & 비즈니스 모델 현행 기준

> [!WARNING]
> `.ai-roles/role-aso.md`·`role-policy.md`는 **"선결제 유료 앱(1회 결제 평생 소장, 구독 0원)"**을 전제하나, **실제 프로덕션 코드와 `PRIVACY_POLICY.md`**는 **「프리미엄 + 90일 카드 없는 웰컴 체험 + Google Play 월간/연간 자동갱신 개인 정기구독(PBL `9.2.1`)」**으로 구현되어 있습니다. 출시 전 단일 수익 모델 확정 및 문서/코드 동기화가 필요합니다.

---

## 2. 화면 설계: Pro 라운지 4단 & 페이월

### 2.1 Pro 라운지 탭 (`ProLoungeTab.kt` — `520.dp` 1열 + 스크롤 단서)
1. **[1단] 멤버십 상태 배너**: `PlanType`별 분기 및 헤더 `weight(1f)` + `TextAlign.End` 정렬, 6개국어 `AppLocalization` 적용 (`onOpenPaywall`).
2. **[2단] AI 코치 '루미' PRO VIP 카드**: 딥 나이트 그라데이션 + `[PRO VIP]` 배지 + 정제된 혜택 불릿(`서버 비용 0원` 제거) + `isUnlocked` Pro 게이트 + `[눈먼지 외출 모드]`(`outing_dialog_*` 6개국어 프리뷰 다이얼로그 → `IrisBuddyOverlayService.start`) | `[AI 코치 1:1 대화]`(`onOpenAiCoach`).
3. **[3단] 루미 프렌즈 갤러리 3D 캐러셀**: `HorizontalPager(12)` Coverflow + `190.dp` `Snowman3DInteractiveCanvas` + `pro_gallery_count_fmt`/`pro_star_level_fmt`/Material `Lock` 아이콘/Pro 동결 게이트.
4. **[4단] IrisFit 앱 아이콘 모음 (`Sanctuary Icons`)**: 적응형 그리드 10종 동적 아이콘 + `pro_sanctuary_count_fmt` 카운터 배지.

### 2.2 구독 페이월 (`PaywallScreen.kt` — `520.dp` 중앙 정렬 + `Scaffold(bottomBar)`)
* `MainScreen`에서 `Dialog(usePlatformDefaultWidth = false)`로 전체화면 호스팅.
* 구성: TopAppBar 닫기 → 헤드라인 → 90일 웰컴 체험 분리 고지 배너 → 3대 가치 → 통일된 세로 레이아웃의 연간(`irisfit_pro_yearly`, `18.sp`) / 월간(`irisfit_pro_monthly`, `18.sp`) 카드 → **`Scaffold(bottomBar)` 고정 구독/관리 CTA(`FAMILY_MEMBER` 포함)** & `paywall_reassurance` → `[구매 복원]` → 관리/개인정보처리방침 링크.

---

## 3. 데이터 설계: Billing SKUs, 권한 게이트 & 10종 동적 아이콘

### 3.1 Play Billing `9.2.1` & `EntitlementManager` (`irisfit_subscription_prefs`)
* **SKU (`BillingManager.kt:299-302`)**: `irisfit_pro_monthly`, `irisfit_pro_yearly` (`ProductType.SUBS`). `PRODUCT_ID_FAMILY_*`는 위 2개 SKU의 단순 별칭(v1.0 개인 전용, 라이프타임 SKU 없음).
* **90일 체험**: `PackageManager.firstInstallTime` 기준 `TRIAL_DURATION_DAYS = 90`.
* **해금 공식**: `isUnlocked = ((FAMILY_HOST || FAMILY_MEMBER || (FREE_TRIAL && trialDaysRemaining > 0)) || isInGracePeriod) && !isOfflineLocked`.
* **Pro 잠금 대상**: 원근 조절 1~3, 시선 추적 1~3, Health Connect, 컬러톤 1~5, 아이콘 2~10, 24시간 AI 리포트, 3D 눈사람 영구 보관(만료 시 7일 유예 후 초기화).
* **결제 흐름**: `enablePendingPurchases` + `enableAutoServiceReconnection` → `queryProductDetailsAsync` → `launchBillingFlow` → `acknowledgePurchase` → `onResume()` `queryPurchasesAsync` 복원.

### 3.2 10종 동적 앱 아이콘 매트릭스 (`DynamicIconManager.kt` + `AndroidManifest.xml`)
| # | `<activity-alias>` (`com.example.myapplication.*`) | 타이틀 | 티어 | 액센트 | 해금 조건 |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 1 | `MainActivityDefault` *(기본)* | 오피셜 에메랄드 | `BASE` | `0xFF286452` | 무료 · 0회 |
| 2 | `MainActivityTired` | 미드나잇 문 | `CALM` | `0xFF38BDF8` | Pro · 0회 |
| 3 | `MainActivityFire` | 앰버 던 | `WARM` | `0xFFF59E0B` | Pro · 0회 |
| 4 | `MainActivityGold` | 로즈 쿼츠 | `CHIC` | `0xFFEC4899` | Pro · 0회 |
| 5 | `MainActivityCyber` | 옵시디언 24K 골드 | `PRO` | `0xFFEAB308` | Pro · 1회 |
| 6 | `MainActivityBlink` | 사파이어 프리즘 | `RARE` | `0xFF2563EB` | Pro · 2회 |
| 7 | `MainActivityEmerald` | 아메지스트 크리스탈 | `RARE` | `0xFF9333EA` | Pro · 3회 |
| 8 | `MainActivityAmethyst` | 오로라 보레알리스 | `EPIC` | `0xFF14B8A6` | Pro · 5회 |
| 9 | `MainActivityRuby` | 루비 소버린 | `EPIC` | `0xFFE11D48` | Pro · 7회 |
| 10 | `MainActivityGalaxy` | 셀레스티얼 시리우스 | `MASTER` | `0xFFFACC15` | Pro · 10회 |

* 2단계 안전 스위칭: 대상 별칭 먼저 `ENABLED` → 비대상 활성 별칭만 `DISABLED` (`DONT_KILL_APP`, `try-catch`). 저장 키: `eye_exercise_prefs` / `selected_app_icon_index`.

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `ProLoungeTab.kt` | 1단 멤버십 배너 `PlanType` 분기 & 헤더 정렬, 2단 VIP `"챗팅"`/`"서버 비용 0원"` 제거·`isUnlocked` 게이트, 3/4단 `pro_*`/`outing_dialog_*` 6개국어 및 Material `Lock` 아이콘 적용 완료. |
| **RESOLVED** | `PaywallScreen.kt` | `Scaffold(bottomBar)` 고정 CTA, `FAMILY_MEMBER` 포함 `isAlreadyPaid`, 연간/월간 카드 레이아웃·폰트 크기(`18.sp`) 통일 완료. |
| **MEDIUM** | `EntitlementManager.kt` | `KEY_LAST_ONLINE_TIME`이 어디서도 기록되지 않아 72시간 오프라인/시간 역행 방어 후속 보강 필요. |
| **LOW** | `FamilySubscriptionManager`, `CompanionGroupManager`, `AppIntegrityManager`, `MembershipStatusBadge` | 데드/스텁 코드 (특히 `AppIntegrityManager`는 Fail-Open); `PaywallScreen.onOpenCompanionGroupClicked` 미사용. |
