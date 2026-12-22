# [상세 설계서] Pro 라운지 탭 4단 레이아웃 종합 명세 (Pro Lounge Tab Comprehensive Spec)

- **문서 ID**: `DES-TAB-PRO-01`
- **관련 파일**: `ProLoungeTab.kt` (`ProSubscriptionTab`), `PaywallScreen.kt`, `PlanStatusBadge.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `SubscriptionState.kt`, `DynamicIconManager.kt`, `Snowman3DInteractiveCanvas.kt`
- **하위 카드/팝업 상세 설계서**:
  - [paywall_and_billing_spec.md](paywall_and_billing_spec.md) (페이월 & Google Play Billing 9.2.1 정기구독)
  - [ai_coach_lumi_vip_card.md](ai_coach_lumi_vip_card.md) (2단 AI 코치 루미 PRO VIP 카드 & 외출 모드 프리뷰)
  - [lumi_friends_3d_gallery.md](lumi_friends_3d_gallery.md) (3단 루미 프렌즈 3D 캐러셀)
  - [irisfit_app_icon_sanctuary.md](irisfit_app_icon_sanctuary.md) (4단 10종 다이내믹 앱 아이콘 생츄어리)
- **미사용(Dead Code) 참조 파일**: `MembershipStatusBadge.kt`, `FamilySubscriptionManager.kt`, `FamilySubscriptionModels.kt`, `CompanionGroupManager.kt` (No-op 스텁), `AppIntegrityManager.kt`
- **상태**: `[~]` 4단 레이아웃 프로덕션 가동 중 (**1단 멤버십 배너 하드코딩/상태 무시 버그, 2단/3단 Pro 잠금 누락 및 한국어 하드코딩, 비즈니스 모델 문서 불일치 확인**)

---

## 1. 개요 & 비즈니스 모델 현행 기준 (Code Truth)

> [!WARNING]
> **비즈니스 모델 문서 불일치 주의**: 기존 `.ai-roles/role-aso.md`, `role-policy.md` 및 구 `pro_lounge_tab_comprehensive_spec.md`에는 **"선결제 유료 앱 / 1회 결제 평생 소장(Lifetime) / 패밀리 공유"**로 기재되어 있으나, **실제 프로덕션 코드(`BillingManager.kt`, `PaywallScreen.kt`, `EntitlementManager.kt`) 및 `PRIVACY_POLICY.md`**는 **「프리미엄(Freemium) + 90일 카드 없는 웰컴 체험 + Google Play 월간/연간 자동갱신 개인 정기구독(PBL 9.2.1)」**으로 구현되어 있습니다. 출시 전 최종 수익화 모델 의사결정 및 코드/스토어 문구 일치가 반드시 필요합니다.

---

## 2. 화면 설계: 4단 컴팩트 레이아웃 (`ProLoungeTab.kt`)

```
┌────────────────────────────────────────────────────────┐
│  Pro 라운지 (pro_tab_title)      [아바타 ──▶ QuickProfile]│
│  서브타이틀: planType별 동적 문구 (Trial / Pro / Expired) │
├────────────────────────────────────────────────────────┤
│ [1단] 멤버십 상태 배너 (ProLoungeTab.kt:67-118)         │
│   ├─ ⚠️ 현재 코드 버그: planType 무시, 항상 "웰컴 체험 중"│
│   │     "WELCOME PRO · D-N 남음" 한국어 하드코딩 노출!   │
│   └─ [ 정식 멤버십 구독 ] 버튼 ──▶ PaywallScreen 오픈   │
├────────────────────────────────────────────────────────┤
│ [2단] AI 코치 '루미' PRO VIP 프로모션 카드 (L120-231)   │
│   ├─ 딥 나이트 그라데이션 + 골드/스카이/퍼플 보더        │
│   ├─ [EXCLUSIVE] 배지 + 3대 혜택 불릿                   │
│   ├─ [ 눈먼지 외출 모드 ] ──▶ showOutingPreviewDialog   │
│   └─ [ 루미 1:1 챗팅 ]   ──▶ AiCoachBottomSheet        │
├────────────────────────────────────────────────────────┤
│ [3단] 루미 프렌즈 갤러리 3D 캐러셀 (L233-372)           │
│   ├─ HorizontalPager(12) Coverflow + 360° 3D 회전       │
│   └─ 하단 12개 페이징 도트 인디케이터                    │
├────────────────────────────────────────────────────────┤
│ [4단] IrisFit 앱 아이콘 모음 (Sanctuary Icons, L396-590)│
│   ├─ 적응형 그리드 (metrics.iconGridColumns) 10종 아이콘 │
│   └─ 1번 무료 / 2~10번 Pro + 누적 완료 기록(0~10회) 조건 │
└────────────────────────────────────────────────────────┘
```

---

## 3. 데이터 및 기능 연계 요약

* **권한 단일 진실 공급원 (`EntitlementManager.kt`)**:
  - `subscriptionState.isUnlocked = ((FAMILY_HOST || FAMILY_MEMBER || (FREE_TRIAL && trialDaysRemaining > 0)) || isInGracePeriod) && !isOfflineLocked`
  - **Pro 게이트 기능**: 원근 조절 모드 1~3, 시선 추적 모드 1~3, Health Connect 연동, 화면 컬러톤 1~5, 생츄어리 아이콘 2~10, 24시간 AI 심층 리포트 팝업, 3D 눈사람 12종 영구 보관.
* **배지 컴포넌트 (`PlanStatusBadge.kt`)**: 홈 탭(`HomeTab.kt:370`)과 설정 탭(`SettingsTab.kt:299`)에서 사용 중 (`FAMILY_HOST` 골드 / `FAMILY_MEMBER` 시안 / `FREE_TRIAL` 그린 + 잔여일 / `EXPIRED|FREE` 그레이).

---

## 4. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **CRITICAL** | `ProLoungeTab.kt:67-118` | 1단 멤버십 배너가 `subscriptionState.planType`을 전혀 분기하지 않고 **유료 구독자(`FAMILY_HOST`)와 만료자(`EXPIRED`/`FREE`) 모두에게 `"웰컴 체험 중 · WELCOME PRO · D-1 남음"` 한국어 하드코딩 문자열**을 노출함. |
| **HIGH** | `ProLoungeTab.kt:205-225, 233-372` | 2단 AI 코치 VIP 버튼 2종(`외출 모드`, `1:1 챗팅`)과 3단 3D 캐러셀 모두 `isUnlocked` 검사를 누락하여 체험 만료 후에도 페이월 게이트가 작동하지 않음. |
| **HIGH** | `ProLoungeTab.kt:67-118, 241-344, 593-654` | 1단 배너, 3단 갤러리 상태 문구, 외출 모드 미리보기 팝업(`showOutingPreviewDialog`)에 한국어 문자열이 대거 하드코딩되어 6개 국어 번역 깨짐. |
| **MEDIUM** | `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt`, `AppIntegrityManager.kt`, `MembershipStatusBadge.kt` | 프로덕션 호출부 0건의 데드/스텁 코드 (특히 `PlanType` enum이 `data.model.PlanType`과 `model.PlanType`으로 이중 정의됨). |
