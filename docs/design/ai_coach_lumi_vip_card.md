# [상세 설계서] AI 코치 '루미' PRO VIP 카드 & 외출 모드 프리뷰 팝업 (AI Coach Lumi VIP Card)

- **문서 ID**: `DES-CARD-PRO-VIP-01`
- **관련 파일**: `ProLoungeTab.kt` (`L120-231`, `L593-654`), `IrisBuddyOverlayService.kt`, `AiCoachBottomSheet.kt`
- **상위 문서**: [pro_lounge_tab_comprehensive_spec.md](pro_lounge_tab_comprehensive_spec.md)
- **상태**: `[~]` UI 구현 완료 (Pro 게이트 누락, 프리뷰 팝업 한국어 하드코딩 및 4개 언어 키 누락 확인)

---

## 1. 개요 (Overview)

Pro 라운지 탭 2단에 배치된 **AI 코치 '루미' PRO VIP 카드**와 `[눈먼지 외출 모드]` 버튼 클릭 시 열리는 **인앱 반딧불이 외출 모드 프리뷰 팝업(`showOutingPreviewDialog`)**의 화면·데이터·기능 규격을 정의합니다.

---

## 2. 화면 설계 (Card & Preview Dialog Layout)

### 2.1 AI 코치 '루미' PRO VIP 카드 (`ProLoungeTab.kt:120-231`)
* **배경/테두리**: 딥 나이트 선형 그라데이션(`#0F172A → #1E1B4B → #311042`) + 골드(`#FFD700`) → 스카이블루(`#38BDF8`) → 퍼플(`#A855F7`) 그라데이션 테두리.
* **구성 요소**:
  - 헤더: `AutoAwesome` 아이콘 + `pro_vip_card_title` / `pro_vip_card_sub` + 우측 퍼플 배지(`badge_exclusive`).
  - 혜택 불릿: `pro_vip_card_bullets` (실시간 맞춤 웰니스 챗봇, 눈먼지 외출 모드, 100% 온디바이스 처리).
  - 하단 원터치 2버튼:
    1. `[눈먼지 외출 모드]` (`pro_vip_btn_outing`, `#3B82F6`) → `showOutingPreviewDialog = true`.
    2. `[루미 1:1 챗팅]` (`pro_vip_btn_chat`, `#9333EA`) → `onOpenAiCoach()` (`AiCoachBottomSheet` 오픈).

### 2.2 루미 눈먼지 외출 모드 프리뷰 팝업 (`ProLoungeTab.kt:593-654`)
* **구성**: `InAppDustOrbPreview` (발광 반딧불이 애니메이션 캔버스) + 타이틀 `"루미 눈먼지 외출 모드 시작"` + 안내 설명 + `[오버레이 서비스 시작하기]` / `[닫기]`.

---

## 3. 데이터 및 기능 설계

* **`[오버레이 서비스 시작하기]` 동작**:
  - `Settings.canDrawOverlays(context) == true` → `IrisBuddyOverlayService.start(context)` 호출 (`isLumiOutingEnabled = true` 저장 및 포그라운드 오버레이 시작).
  - 권한 미보유 시 → `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` 시스템 설정 화면 이동 + 안내 토스트.

---

## 4. 현행 코드 감사 및 결함/개선 과제

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `ProLoungeTab.kt:205-225` | `[눈먼지 외출 모드]`와 `[루미 1:1 챗팅]` 버튼 모두 `subscriptionState.isUnlocked`를 확인하지 않아 Pro 만료 상태에서도 잠금 없이 실행됨. |
| **HIGH** | `ProLoungeTab.kt:593-654` & `AppLocalization{Ja,Es,Zh,Fr}.kt` | 프리뷰 팝업 문구가 100% 한국어 하드코딩이며, VIP 카드 키 6종(`pro_vip_card_title`, `pro_vip_card_sub`, `badge_exclusive`, `pro_vip_card_bullets`, `pro_vip_btn_outing`, `pro_vip_btn_chat`)이 `Ja/Es/Zh/Fr` 파일에서 누락되어 영어로 폴백됨. |
