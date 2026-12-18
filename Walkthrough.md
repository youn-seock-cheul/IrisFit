# IrisFit 프로젝트 중앙 가이드 (Central Walkthrough)

이 문서는 IrisFit 프로젝트의 전체 현황을 파악하고 주요 문서로 연결해 주는 허브(Hub)입니다.
수많은 과거 기획안과 검증 로그들은 기능 개발이 완료되거나 파편화됨에 따라 `task/archive/`에 안전하게 격리 보관되었으며, 현재는 **단일 진실 공급원(SSOT)** 역할을 하는 통합 문서들로 재편되었습니다.

## 🧭 빠른 탐색 링크 (Quick Links)

프로젝트에 새로 투입되거나 작업의 기준이 필요할 때 아래 문서들을 먼저 확인하세요.

### 1. 개발 및 기획의 기준
*   **[제품 요구사항 및 기능 상태](Product_Requirements_Status.md):** 
    *   현재 소스 코드에 실제로 구현된 핵심 기능들의 명세와 현황(배터리 수식, Health Connect, 위젯 1개, 다국어 등).
*   **[아키텍처 및 데이터 흐름](Architecture_Data_Flow.md):** 
    *   MVVM 모듈화 구조와 Firebase, Health Connect 등의 데이터가 로컬 및 클라우드에서 어떻게 이동하는지에 대한 기술서.
*   **[출시 및 QA 체크리스트](Release_QA_Checklist.md):** 
    *   PR 머지 전 또는 스토어 배포 전에 확인해야 하는 자동화 테스트 및 수동 검증 매트릭스.

### 2. 정책 및 플레이북
*   **[개발자 & AI 에이전트 가이드 (Playbook)](IRIS_FIT_PLAYBOOK.md):** 
    *   UI 컴포넌트(`IrisCard` 등) 사용 규칙, 렌더링 성능 최적화 방법, 다국어 처리(6개국어) 원칙이 적혀 있는 필수 지침서.
*   **[개인정보처리방침 (Privacy Policy)](PRIVACY_POLICY.md):** 
    *   로컬 처리 원칙과 Firebase 소셜 기능 사용에 따른 정책 명시.
*   **[스토어 및 콘솔 제출 양식 초안](docs/STORE_LISTING_DRAFT.md):** 
    *   출시 시 사용할 앱 소개와 콘솔 설정 가이드. (`docs/` 폴더 내 위치)

### 3. 진행 중인 기능 명세 (Work In Progress)
복합적인 설계와 기획이 활발히 진행 중인 문서들은 통합되지 않고 별도로 유지됩니다.
*   [Firebase Cheer 상세 설계 (예시)](task/IrisFit_Detailed_Design_Firebase_Cheer_2026-12-18.md)

---

## 📦 과거 기록 보관소 (Archives)
이전 Phase의 개발 보고서, 의사결정 로그, 눈사람(Snowman) 에셋 기획, 수많은 P0 기기 검증 QA 로그 등은 버리지 않고 아래 폴더에 아카이빙(Archive)해 두었습니다.

*   `task/archive/`: PM 지시서, 기능 리뷰 로그, 개발 증빙 패키지 등
*   `docs/archive/`: 구버전 QA 리포트, 기기 진단 마커 등

필요한 히스토리를 찾을 때는 위 디렉터리를 탐색하십시오.