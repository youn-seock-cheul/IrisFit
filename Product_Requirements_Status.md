# IrisFit 제품 요구사항 마스터 인덱스 (Product Requirements Master Index)

본 문서는 IrisFit 프로젝트의 모든 기능 요구사항과 구현 상태를 한눈에 파악할 수 있는 **고수준 마스터 인덱스(SSOT Index)**입니다. 세부적인 UI 카드 단위 및 팝업 단위 설계는 개별 상세 설계서 링크를 참조하십시오.

---

## 1. 탭별 기능 구현 현황 (Tab & Feature Summary)

| 탭 / 영역 | 카드명 / 팝업명 | 주요 기능명 | 구현 상태 | 핵심 사용 기술 | 특이사항 및 제약사항 | 상세 설계 문서 링크 |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- |
| **홈 탭** | 상단 대시보드 카드 | 눈 건강 배터리 & 자세 센서 | `[x]` 완료 | `UsageStatsManager`, Gyro/Accel Sensor | 15분당 -1% 감쇄, 4가지 자세 가중치 | [Architecture_Data_Flow.md](Architecture_Data_Flow.md) |
| | 건강 웰니스 참고 지표 카드 | Health Connect 연동 | `[x]` 완료 | `HealthConnectManager` | `READ_SLEEP`, `READ_STEPS` 2종 한정 | [Architecture_Data_Flow.md](Architecture_Data_Flow.md) |
| | 눈 배터리 타임라인 카드 | 24시간 배터리 추이 및 통계 | `[x]` 완료 | Jetpack Compose Canvas, LazyGrid | 30분 단위 바 차트 및 상태별 누적 시간 | - |
| | 오늘의 눈 건강 목표 카드 | 게이미피케이션 도전 과제 | `[x]` 완료 | `GoalAchievementCard.kt` | 레벨별 과제 진척도 표시 | - |
| **훈련 탭** | 눈동자 훈련 루틴 카드 | 원근 조절 & 시선 추적 미니게임 | `[x]` 완료 | Compose Canvas Animation (60fps) | 맥동, 점멸, 파동, 교차 등 총 8종 훈련 | - |
| | **눈동자 자가 점검 (Vision 2.0)** | 4대 프리미엄 시야 및 시력 전문가 진단 | `[x]` 완료 | CameraX, ML Kit Face Detection, 3D Canvas | 스마트 40cm 거리 측정, AR 캐릭터 가면, 3D 회전 격자 큐브, 6개국어 다국어화 | - |
| **응원 탭** | **3D 눈사람 & 글로벌 릴레이 카드** | 3D 눈사람 게이미피케이션 & 릴레이 응원 | `[x]` 완료 | Firebase Firestore, 3D Canvas, Credential Manager | 360도 회전 3D 눈사람, 12종 수집, 10초 쿨다운 | [snowflake_cheer_tab.md](docs/design/snowflake_cheer_tab.md) |
| | **내 프로필 이름 설정 팝업** | Google 연동 & Display Name 닉네임 설정 | `[x]` 완료 | `GoogleAuthManager`, `FirebaseCheerRepository` | Google 연동, 실시간 동기화 인디케이터, 태그 제거 간소화 | [profile_settings_dialog.md](docs/design/profile_settings_dialog.md) |
| | **따뜻한 응원 보내기 바텀시트** | 수신자 닉네임 검색 & 응원 전송 | `[x]` 완료 | `GlobalCheerManager`, `FirebaseCheerRepository` | 실시간 수신자 검증, 딥링크 공유 연동 | [send_cheer_bottom_sheet.md](docs/design/send_cheer_bottom_sheet.md) |
| **Pro 탭** | Pro 라운지 메인 카드 | 멤버십 구독 & AI 코치(루미 v3) | `[x]` 완료 | Google Play Billing, Gemini Nano | 6개국어 STT/TTS, 대화창 및 실행 버튼 미니멀 UI(이모지/아이콘 정돈), 일일 브리핑 | [ai_coach_lumi_v3.md](docs/design/ai_coach_lumi_v3.md) |
| **설정 탭** | 설정 메인 카드 | 권한 관리 및 로컬 데이터 초기화 | `[x]` 완료 | `SharedPreferences`, `AtomicFile` | 앱 데이터 영구 파기 및 시스템 권한 링크 | - |
| | **관리자 모드 컨트롤 타워** | QA 테스트 & AI 페르소나/보관기간 & 리셋 v2 | `[x]` 완료 | `AdminControlTowerDialog`, `AdminManager` | 중복 요소 제거, Gemini Nano 페르소나, 대화 보관기간 설정 | [admin_control_tower_v2.md](docs/design/admin_control_tower_v2.md) |

---

## 2. 코어 엔진 및 인프라 요약

*   **듀얼 파이프라인 다국어 번역 (`AppLocalization.kt`):** 한국어, 영어, 일본어, 스페인어, 프랑스어, 중국어 등 총 6개 국어 완벽 지원 (`EyeExamScreen` 및 모든 자가 진단/훈련 화면 다국어 키 100% 매핑 완료).
*   **스마트 카메라 & AR 캘리브레이션 (`CameraXLiveView`):** 전면 카메라와 ML Kit 얼굴 인식을 통한 실시간 40cm(35~45cm) 거리 통제 및 프로필 캐릭터(루미) AR 가면 필터 장착.
*   **온디바이스 AI (`GeminiNanoCoachManager`):** 클라우드 서버 없이 기기 내부 Gemini Nano를 활용한 프롬프트 코칭 (의학적 진단 고지 포함).

---

## 3. 아카이브 및 역사 자료 안내
과거의 단발성 QA 리포트, 구버전 마스터 인덱스, 개발 검증 로그 등은 프로젝트 루트의 비대화를 막기 위해 모두 **`task/archive/`** 및 **`docs/archive/`** 폴더로 안전하게 이관되었습니다.
