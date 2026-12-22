# [상세 설계서] Pro 라운지 탭 4단 레이아웃 종합 명세 (Pro Lounge Tab Comprehensive Spec)

- **문서 ID**: `DES-TAB-PRO-01`
- **관련 파일**: `ProLoungeTab.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `FamilySubscriptionManager.kt`, `PaywallScreen.kt`, `DynamicIconManager.kt`, `Snowman3DInteractiveCanvas.kt`
- **상태**: `[x]` 현행 스펙 반영 완료

---

## 1. 개요 (Overview)

Pro 라운지 탭은 IrisFit 유료 앱의 프리미엄 가치를 보여주는 전용 라운지 화면입니다. **4단 컴팩트 뷰 레이아웃**으로 구성되어 멤버십 구독 관리부터 온디바이스 AI 코치, 3D 조디악 컬렉션 갤러리, 10종 다이내믹 앱 아이콘 생츄어리까지 한눈에 감상하고 관리할 수 있습니다.

---

## 2. 4단 화면 구성 명세 (4-Tier Architecture)

```
┌────────────────────────────────────────────────────────┐
│  Pro 라운지 (Pro Lounge)                                │
├────────────────────────────────────────────────────────┤
│ [1단] 멤버십 구독 패스 배너 (Membership Status Banner)   │
│   ├─ 상태: 1회 구매 완료 (평생 소장 라이프타임 패스)   │
│   └─ [ 정식 멤버십 구독 / 패밀리 그룹 관리 ] 버튼      │
├────────────────────────────────────────────────────────┤
│ [2단] AI 코치 '루미' PRO VIP 프로모션 카드             │
│   ├─ 럭셔리 그라데이션 카운터 & EXCLUSIVE 뱃지          │
│   ├─ [ 눈먼지 외출 모드 ] | [ 루미 1:1 챗팅 ] 숏컷     │
│   └─ 상세 설계: docs/design/ai_coach_lumi_vip_card.md │
├────────────────────────────────────────────────────────┤
│ [3단] 루미 프렌즈 갤러리 3D 캐러셀                      │
│   ├─ 12종 3D 조디악 아트토이 Coverflow 슬라이더         │
│   ├─ 360도 인터랙티브 터치 회전 캔버스                 │
│   └─ 상세 설계: docs/design/lumi_friends_3d_gallery.md  │
├────────────────────────────────────────────────────────┤
│ [4단] IrisFit 앱 아이콘 모음 (Sanctuary Icons)          │
│   ├─ 10종 런처 다이내믹 앱 아이콘 동적 전환            │
│   └─ 상세 설계: docs/design/irisfit_app_icon_sanctuary.md│
└────────────────────────────────────────────────────────┘
```

---

## 3. 기능 및 백엔드 설계

1. **Google Play Billing API v7 & 라이프타임 패스 (`BillingManager.kt`, `EntitlementManager.kt`)**:
   - 단 한 번의 결제로 구독료 부담 없는 평생 소장 라이선스를 발급.
   - 앱 재설치 시 `queryPurchasesAsync`로 구매 내역 자동 복원.
2. **패밀리 공유 결제 파이프라인 (`FamilySubscriptionManager.kt`)**:
   - 주 구매자의 라이선스 키를 기반으로 가족/동반자 그룹 패스 연동.
3. **앱 아이콘 런처 스위칭 (`DynamicIconManager.kt`)**:
   - 10종의 `activity-alias` 컴포넌트를 사용해 홈 화면 앱 아이콘을 동적으로 스위칭.
