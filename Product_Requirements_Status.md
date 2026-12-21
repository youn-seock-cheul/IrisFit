# IrisFit 제품 요구사항 마스터 인덱스 (Product Requirements Master Index)

본 문서는 IrisFit 프로젝트의 모든 기능 요구사항과 구현 상태를 한눈에 파악할 수 있는 **고수준 마스터 인덱스(SSOT Index)**입니다. 세부적인 UI 카드 단위 및 팝업 단위 설계는 개별 상세 설계서 링크를 참조하십시오.

---

## 1. 탭별 기능 구현 현황 (Tab & Feature Summary)

| 탭 / 영역 | 카드명 / 팝업명 | 주요 기능명 | 구현 상태 | 핵심 사용 기술 | 특이사항 및 제약사항 | 상세 설계 문서 링크 |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- |
| **홈 탭** | 상단 대시보드 카드 | 눈 건강 배터리 & 자세 센서 | `[x]` 완료 | `UsageStatsManager`, Gyro/Accel Sensor | 15분당 -1% 감쇄, 4가지 자세 가중치 | [Architecture_Data_Flow.md](Architecture_Data_Flow.md) |
| | 건강 웰니스 참고 지표 카드 | Health Connect 연동 | `[x]` 완료 | `HealthConnectManager` | `READ_SLEEP`, `READ_STEPS` 2종 한정 | [Architecture_Data_Flow.md](Architecture_Data_Flow.md) |
| | 눈 배터리 타임라인 카드 (`RestHistoryCard`) | 24시간 타임라인 & **AI 심층 리포트 버튼** | `[x]` 완료 | Jetpack Compose Canvas, Gemini Nano | **AI 24시간 심층 리포트 보기 (Beta)** 버튼 및 하이엔드 임상 리포트/이메일 전송 연동 | - |
| | 최근 7일 회복 리듬 카드 | 주간 회복 및 연속 달성 통계 | `[x]` 완료 | Jetpack Compose Bar Chart | 홈 탭 3번째 위치 배치 완료 | - |
| **훈련 탭** | **눈동자 훈련 탭 종합 (Eye Gym Tab)** | 스마트 처방, 자가 점검, 원근 조절/시선 추적 훈련 | `[x]` 완료 | Compose Canvas, CameraX, ML Kit | 1탭 맞춤 처방, 4대 자가 점검, 훈련 팝업 연계 및 **[이전으로 돌아가기]** 네비게이션 | [eye_gym_tab_comprehensive_spec.md](docs/design/eye_gym_tab_comprehensive_spec.md) |
| | **스마트 카메라 40cm 권한 연결** | 런타임 카메라 권한 연결 및 스마트 240dp 캘리브레이션 | `[x]` 완료 | CameraX, `RequestPermission` | 미연동 시 카메라 권한 허용 가이드 카드 노출 | [system_integrations_and_outing_restore_spec.md](docs/design/system_integrations_and_outing_restore_spec.md) |
| **응원 탭** | **3D 눈사람 & 글로벌 릴레이 카드** | 3D 눈사람 게이미피케이션 & 릴레이 응원 | `[x]` 완료 | Firebase Firestore, 3D Canvas, Credential Manager | 360도 회전 3D 눈사람, 12종 수집, 10초 쿨다운 | [snowflake_cheer_tab.md](docs/design/snowflake_cheer_tab.md) |
| | **내 프로필 이름 설정 팝업** | Google 연동 & Display Name 닉네임 설정 | `[x]` 완료 | `GoogleAuthManager`, `FirebaseCheerRepository` | Google 연동, 실시간 동기화 인디케이터, 태그 제거 간소화 | [profile_settings_dialog.md](docs/design/profile_settings_dialog.md) |
| | **따뜻한 응원 보내기 바텀시트** | 수신자 닉네임 검색 & 응원 전송 | `[x]` 완료 | `GlobalCheerManager`, `FirebaseCheerRepository` | 실시간 수신자 검증, 딥링크 공유 연동 | [send_cheer_bottom_sheet.md](docs/design/send_cheer_bottom_sheet.md) |
| **Pro 탭** | **멤버십 구독 패스 배너** (1단) | 체험 상태 및 '정식 멤버십 구독' 단일 버튼 | `[x]` 완료 | Google Play Billing | Pro 라운지 맨 상단 배치 | [ai_coach_lumi_v3.md](docs/design/ai_coach_lumi_v3.md) |
| | **AI 코치 루미 VIP 프로모션 카드** (2단) | 외출 모드 런처 & 1:1 챗팅 숏컷 | `[x]` 완료 | `IrisBuddyOverlayService`, Gemini Nano | 화려한 PRO VIP 그라데이션 디자인, 인앱 반딧불이 프리미엄 팝업 | [ai_coach_lumi_vip_card.md](docs/design/ai_coach_lumi_vip_card.md) |
| | **루미 프랜즈 갤러리 3D 캐러셀** (3단) | 3D 아트토이 조디악 컬렉션 12종 (360° 회전) | `[x]` 완료 | `Snowman3DInteractiveCanvas`, `HorizontalPager` | 수집/잠금 상태 표시, 360도 인터랙티브 회전 | [lumi_friends_3d_gallery.md](docs/design/lumi_friends_3d_gallery.md) |
| | **IrisFit 앱 아이콘 모음** (4단) | 10종 다이내믹 앱 아이콘 변경 | `[x]` 완료 | `DynamicIconManager` | 앱 아이콘 커스텀 생츄어리 | [irisfit_app_icon_sanctuary.md](docs/design/irisfit_app_icon_sanctuary.md) |
| **시스템** | **외출 모드 자동 복원 수신기** | 앱 배포/업데이트 및 재부팅 후 서비스 자동 복원 | `[x]` 완료 | `BroadcastReceiver`, `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` | 사용자가 켜둔 외출 모드 상태 자동 복원 | [system_integrations_and_outing_restore_spec.md](docs/design/system_integrations_and_outing_restore_spec.md) |
| **설정 탭** | 설정 메인 카드 | 권한 관리 및 로컬 데이터 초기화 | `[x]` 완료 | `SharedPreferences`, `AtomicFile` | 앱 데이터 영구 파기 및 시스템 권한 링크 | - |
| | **생활밀착 AI 친구 (루미) 설정** | 페르소나, 음성 및 AI 페르소나 커스텀 | `[x]` 완료 | `IrisVoiceManager`, `PreferencesManager` | 설정 탭 내 페르소나 및 음성 설정 메뉴 | - |
| | **관리자 모드 컨트롤 타워** | QA 테스트 & AI 페르소나/보관기간 & 리셋 v2 | `[x]` 완료 | `AdminControlTowerDialog`, `AdminManager` | 중복 요소 제거, Gemini Nano 페르소나, 대화 보관기간 설정 | [admin_control_tower_v2.md](docs/design/admin_control_tower_v2.md) |

---

## 2. 코어 엔진 및 인프라 요약

*   **탭 간 최적화된 아키텍처 재배치:** Pro 라운지(멤버십 패스 -> AI 코치 VIP 카드 -> 루미 프랜즈 3D 캐러셀 -> IrisFit 앱 아이콘 모음), 홈 탭(눈 배터리 타임라인 + AI 심층 리포트 버튼 & 7일 리듬), 눈동자 훈련 탭(자가 점검 + 훈련 카드 + 건강 목표 맨 하단), 설정 탭(AI 친구 설정 추가) 완료.
*   **시스템 내구성 강화:** 앱 배포/업데이트 및 재부팅 시에도 사용자의 외출 모드를 자동으로 복원하는 `IrisOutingRestoreReceiver` 탑재.
*   **듀얼 파이프라인 다국어 번역 (`AppLocalization.kt`):** 한국어, 영어, 일본어, 스페인어, 프랑스어, 중국어 등 총 6개 국어 완벽 지원.
*   **온디바이스 AI (`GeminiNanoCoachManager`):** 클라우드 서버 없이 기기 내부 Gemini Nano를 활용한 프롬프트 코칭 및 24시간 눈 피로 심층 분석 리포트(이메일 내보내기 포함).

---

## 3. 아카이브 및 역사 자료 안내
과거의 단발성 QA 리포트, 구버전 마스터 인덱스, 개발 검증 로그 등은 프로젝트 루트의 비대화를 막기 위해 모두 **`task/archive/`** 및 **`docs/archive/`** 폴더로 안전하게 이관되었습니다.
