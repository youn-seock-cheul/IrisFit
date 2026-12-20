# IrisFit 앱 아이콘 모음 (Sanctuary Icons) 상세 설계서

## 1. 개요 (Overview)
Pro 라운지 탭의 4번째 위치에 배치된 **IrisFit 앱 아이콘 모음** 카드는 사용자가 앱 내에서 달성한 휴식 및 훈련 기록(누적 횟수)에 따라 홈 화면의 앱 아이콘을 다채롭게 변경할 수 있는 커스텀 생츄어리(Sanctuary) 기능입니다.

---

## 2. 주요 기능 및 구성 (Key Features & Layout)
- **10종 다이내믹 앱 아이콘 테마**:
    - 오피셜 에메랄드, 미드나잇 문, 앰버 던, 로즈 쿼츠, 옵시디언 24K 골드, 사파이어 프리즘 등 총 10가지 프리미엄 런처 아이콘 테마 제공.
- **실시간 런처 아이콘 전환 (`DynamicIconManager`)**:
    - 테마 선택 시 즉시 앱 아이콘이 변경되며 토스트 메시지 안내.
- **수집/잠금 조건 (Tier & Requirements)**:
    - 누적 기록 횟수에 따라 순차적으로 해제되는 티어 시스템 (`Base`, `Warm`, `Chic`, `Calm`, `Rare`, `Epic`, `Master`).

---

## 3. 다국어 및 현지화 (Localization)
- 6개 국어 다국어 엔진(`AppLocalization`) 연동 완료.
