# [상세 설계서] IrisFit 앱 아이콘 모음 (App Icon Sanctuary Card)

- **문서 ID**: `DES-CARD-PRO-ICONS-01`
- **관련 파일**: `ProLoungeTab.kt` (`L396-590`), `DynamicIconManager.kt`, `AndroidManifest.xml` (`L149-314`)
- **상위 문서**: [pro_lounge_tab_comprehensive_spec.md](pro_lounge_tab_comprehensive_spec.md)
- **상태**: `[x]` 10종 동적 런처 아이콘 전환 구현 완료 (단, `sanctuary_card_title` 키 4개 언어 누락)

---

## 1. 개요 (Overview)

Pro 라운지 탭 4단에 배치된 **IrisFit 앱 아이콘 모음(Sanctuary Icons)** 카드는 사용자의 누적 완료 기록(휴식 + 안구 훈련 총합)과 Pro 권한에 따라 홈 화면 런처 아이콘을 10종의 프리미엄 테마로 실시간 교체하는 기능입니다.

---

## 2. 화면 설계 (`ProLoungeTab.kt:396-590`)

* **그리드 레이아웃**: `metrics.iconGridColumns` 기반 적응형 그리드 (`IrisCard` 내부).
* **아이템 구성**: `AdaptiveLauncherIconPreview(46.dp)` + 티어 배지 + 선택 체크/잠금 아이콘 + 테마명 + 설명/해금 조건 텍스트.
* **인터랙션**:
  - `index > 1 && !isUnlocked` → `PaywallScreen` 오픈.
  - `totalRecordsCount < requiredCount` → 필요 기록 수 안내 토스트.
  - 해금 충족 → `DynamicIconManager.switchAppIcon(context, theme.index)` 실행 및 선택 상태 저장.

---

## 3. 데이터 설계: 10종 아이콘 테마 & 해금 매트릭스 (`DynamicIconManager.kt` + `ProLoungeTab.kt:413-422`)

| # | `<activity-alias>` (`com.example.myapplication.*`) | 한국어 타이틀 | 티어 배지 | 액센트 Hex | 해금 조건 |
| :-: | :--- | :--- | :---: | :---: | :--- |
| **1** | `MainActivityDefault` *(기본 활성)* | 오피셜 에메랄드 | `BASE` | `0xFF286452` | 무료 · 0회 |
| **2** | `MainActivityTired` | 미드나잇 문 | `CALM` | `0xFF38BDF8` | Pro · 0회 |
| **3** | `MainActivityFire` | 앰버 던 | `WARM` | `0xFFF59E0B` | Pro · 0회 |
| **4** | `MainActivityGold` | 로즈 쿼츠 | `CHIC` | `0xFFEC4899` | Pro · 0회 |
| **5** | `MainActivityCyber` | 옵시디언 24K 골드 | `PRO` | `0xFFEAB308` | Pro · 누적 1회 |
| **6** | `MainActivityBlink` | 사파이어 프리즘 | `RARE` | `0xFF2563EB` | Pro · 누적 2회 |
| **7** | `MainActivityEmerald` | 아메지스트 크리스탈 | `RARE` | `0xFF9333EA` | Pro · 누적 3회 |
| **8** | `MainActivityAmethyst` | 오로라 보레알리스 | `EPIC` | `0xFF14B8A6` | Pro · 누적 5회 |
| **9** | `MainActivityRuby` | 루비 소버린 | `EPIC` | `0xFFE11D48` | Pro · 누적 7회 |
| **10** | `MainActivityGalaxy` | 셀레스티얼 시리우스 | `MASTER` | `0xFFFACC15` | Pro · 누적 10회 |

* **저장 키**: `eye_exercise_prefs` / `selected_app_icon_index` (`Int`, 기본값 `1`).

---

## 4. 기능 설계: 안전한 2단계 런처 스위칭 (`DynamicIconManager.switchAppIcon`)

1. **1단계 (Target Enable)**: 선택된 `<activity-alias>`를 `COMPONENT_ENABLED_STATE_ENABLED` + `DONT_KILL_APP`로 먼저 활성화.
2. **2단계 (Others Disable)**: 나머지 활성화된 별칭만 `COMPONENT_ENABLED_STATE_DISABLED` + `DONT_KILL_APP`로 비활성화 (항상 최소 1개의 런처 진입점 유지, `try-catch` 방어).

---

## 5. 현행 코드 감사

* `sanctuary_card_title` 키가 `AppLocalization{Ja,Es,Zh,Fr}.kt`에서 누락됨 (영어로 폴백).
* 딥링크 `intent-filter`는 `MainActivity` 자체와 `.MainActivityDefault`에 등록되어 있으므로 별칭 2~10 사용 시에도 딥링크 진입은 정상 작동함.
