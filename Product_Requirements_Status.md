# IrisFit 제품 요구사항 & 기능 구현 현황 마스터 (Product Requirements & Implementation Status)

본 문서는 IrisFit 프로젝트의 모든 기능 요구사항과 탭별/화면별/팝업별/서비스별 구현 상태를 **전수 검토**하여 최신화한 단일 진실 공급원(SSOT) 요구사항 현황표입니다.

---

## 1. 탭별 & 영역별 전수 기능 구현 현황 (Tab & Feature Summary Matrix)

| 탭 / 영역 | 카드명 / 팝업명 / 서비스명 | 주요 기능명 및 명세 | 구현 상태 | 핵심 사용 기술 & 클래스 | 특이사항 및 제약사항 | 상세 설계 문서 링크 |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- |
| **홈 탭** | 상단 대시보드 카드 | 실시간 눈 건강 배터리 & 자세 센서 | `[x]` 완료 | `UsageStatsManager`, `SmartDevicePoseDetector`, `PoseClassifier` | 15분당 -1% 감쇄, 자세 가중치 4종 (바른자세/거북목/누움/상하운동) 반영 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | 건강 웰니스 참고 지표 카드 | Health Connect 건강 데이터 연동 | `[x]` 완료 | `HealthConnectManager` | `READ_SLEEP`, `READ_STEPS` 연동을 통한 배터리 수면/걸음 회복도 자동 계산 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | 눈 배터리 타임라인 카드 | 24시간 타임라인 & **AI 24시간 심층 리포트** | `[x]` 완료 | Compose Canvas, `GeminiNanoCoachManager` | 24h 타임라인 시각화 + **AI 24시간 심층 리포트 보기** 팝업 및 이메일 전송 연동 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | 최근 7일 회복 리듬 카드 | 주간 회복 통계 및 연속 달성 스트릭 | `[x]` 완료 | `BatteryTrendCard`, `GoalAchievementCard` | 홈 탭 4번째 배치, 주간 웰니스 회복 패턴 추적 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | 눈 편한 컬러톤 / 나이트 필터 | 블루라이트 차단 & 화면 색상 필터 | `[x]` 완료 | `ColorToneDialog`, `BlueLightFilterService` | 상단 디스플레이 오버레이를 활용한 화면 색온도 및 나이트 필터 제어 | [settings_tab_and_voice_persona_spec.md](docs/design/settings_tab_and_voice_persona_spec.md) |
| **훈련 탭** | **눈동자 훈련 탭 종합 (Eye Gym Tab)** | 1탭 스마트 처방, 4대 자가점검, 훈련 팝업 연계 | `[x]` 완료 | `GymTab.kt`, `GuidedSessionViewModel` | 1탭 추천 스트립, 4대 자가 점검, 훈련 완료 시 **[이전으로 돌아가기]** 복귀 네비게이션 | [eye_gym_tab_comprehensive_spec.md](docs/design/eye_gym_tab_comprehensive_spec.md) |
| | **Vision 2.0 4대 안과 자가 점검** | 시력/난시/중심시야/대비감도 자가 진단 | `[x]` 완료 | `EyeExamScreen.kt`, `GazeTracker`, `GazeEvaluator` | 란돌트 C, 방사형, 3D 큐브, 저대비 명암 4종 진단 및 측정 기록 저장 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **스마트 카메라 40cm 권한 & 거리** | CameraX 런타임 권한 & 40cm 거리 측정 | `[x]` 완료 | CameraX, ML Kit, `SmartCameraDistanceProvider` | 스마트 240dp 센서 거리 캘리브레이션 및 미연동 시 가이드 노출 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **3D 위성/행성 궤도 추적 훈련** | 3D 행성 궤도 Smooth Pursuit 안구 운동 | `[x]` 완료 | `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas` | 지구/목성/토성/금성 궤도 무한대(∞), 8자, 부드러운 S자 3D 위성 추적 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **원근 조절 안구 체조 미니게임** | 모양체근 원근 교차 이완 트레이닝 | `[x]` 완료 | `EyeGymGameScreen.kt`, Compose Canvas | 20초간 먼 곳/가까운 곳 초점 조절 체조 및 결과 자동 저장 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| **응원 탭** | **3D 눈사람 & 글로벌 릴레이 카드** | 3D 눈사람 게이미피케이션 & 릴레이 응원 | `[x]` 완료 | `Snowman3DInteractiveCanvas`, `FirebaseCheerRepository` | 360도 회전 3D 눈사람, 12종 수집, 10초 쿨다운, 알림 사운드 | [snowflake_cheer_tab.md](docs/design/snowflake_cheer_tab.md) |
| | **내 프로필 이름 설정 팝업** | Google 연동 & Display Name 닉네임 설정 | `[x]` 완료 | `IrisQuickProfileDialog`, `GoogleAuthManager` | Google 계정 소유권 연동, 레거시 #태그 완전 삭제, 안드로이드 알림음 연동 | [profile_settings_dialog.md](docs/design/profile_settings_dialog.md) |
| | **따뜻한 응원 보내기 바텀시트** | 닉네임 검색 수신자 검증 & 응원 전송 | `[x]` 완료 | `AiCoachBottomSheet`, `GlobalCheerManager` | 닉네임 검색 버튼 검증, 라디오 카드 스타일, Firestore & FCM 푸시, 딥링크 발송, 알림 지우기 DB 삭제 | [send_cheer_bottom_sheet.md](docs/design/send_cheer_bottom_sheet.md) |
| **Pro 탭** | **멤버십 구독 패스 배너 (1단)** | 결제 상태 및 정식 멤버십 결제 버튼 | `[x]` 완료 | `BillingManager`, `EntitlementManager`, `PaywallScreen` | Google Play Billing 라이프타임 패스 및 패밀리 결제 공유 연동 | [pro_lounge_tab_comprehensive_spec.md](docs/design/pro_lounge_tab_comprehensive_spec.md) |
| | **AI 코치 루미 VIP 프로모션 카드 (2단)**| 외출 모드 런처 & 1:1 챗팅 숏컷 | `[x]` 완료 | `IrisBuddyOverlayService`, `GeminiNanoCoachManager` | PRO VIP 그라데이션 카운터 디자인, 반딧불이 미리보기 팝업 | [ai_coach_lumi_vip_card.md](docs/design/ai_coach_lumi_vip_card.md) |
| | **루미 프렌즈 갤러리 3D 캐러셀 (3단)**| 3D 아트토이 조디악 컬렉션 12종 | `[x]` 완료 | `Snowman3DInteractiveCanvas`, `HorizontalPager` | 12종 조디악 3D Coverflow 캐러셀, 360도 인터랙티브 회전 | [lumi_friends_3d_gallery.md](docs/design/lumi_friends_3d_gallery.md) |
| | **IrisFit 앱 아이콘 모음 (4단)** | 10종 다이내믹 앱 아이콘 변경 | `[x]` 완료 | `DynamicIconManager`, `DynamicIconSelectorDialog` | 앱 아이콘 커스텀 생츄어리 런처 테마 동적 스위칭 | [irisfit_app_icon_sanctuary.md](docs/design/irisfit_app_icon_sanctuary.md) |
| **설정 탭** | 설정 메인 카드 | 권한 관리, 알림 설정 및 로컬 데이터 파기 | `[x]` 완료 | `SettingsTab.kt`, `CareReminderScheduler` | 시스템 권한 링크, 복구 알림 주기, 로컬 저장 데이터 영구 초기화 | [settings_tab_and_voice_persona_spec.md](docs/design/settings_tab_and_voice_persona_spec.md) |
| | **생활밀착 AI 친구 (루미) 설정** | 루미 4종 페르소나 및 음성 설정 | `[x]` 완료 | `IrisVoiceManager`, `PreferencesManager` | 기본/친근/전문/귀여운 4종 페르소나, 피치 변환 및 다국어 TTS/STT | [settings_tab_and_voice_persona_spec.md](docs/design/settings_tab_and_voice_persona_spec.md) |
| | **관리자 모드 컨트롤 타워 v2** | QA 테스트 모드 & AI 프롬프트 오버라이드 | `[x]` 완료 | `AdminControlTowerDialog`, `AdminManager` | Gemini Nano 프롬프트 커스텀, 눈 배터리 강제 주입, 응원 리셋 | [admin_control_tower_v2.md](docs/design/admin_control_tower_v2.md) |
| **AI 인터페이스**| **AI 눈 코치 루미 채팅 & 음성 v3.0** | 대화형 AI 안구 코칭 및 음성 인터랙션 | `[x]` 완료 | `AiCoachChatDialog`, `GeminiNanoCoachManager` | 상단 물음표 가이드(`?`), 9대 기능 3x3 그리드, 2단계 무중단 이동, 6개 국어 STT, 과거 대화 음성 재호출 방어 | [ai_coach_lumi_v3.md](docs/design/ai_coach_lumi_v3.md) |
| **시스템 서비스**| **외출 모드 자동 복원 수신기** | 업데이트/재부팅 후 서비스 자동 복원 | `[x]` 완료 | `BroadcastReceiver`, `BOOT_COMPLETED` | 앱 업데이트 및 스마트폰 재부팅 시 외출 모드 수신기 자동 복원 | [system_integrations_and_outing_restore_spec.md](docs/design/system_integrations_and_outing_restore_spec.md) |
| | **홈 화면 배터리 위젯** | 2x2 / 4x2 실시간 배터리 위젯 | `[x]` 완료 | `IrisFitWidgetProvider`, `IrisFitWidgetProviders` | 앱을 열지 않고도 홈 화면에서 눈 배터리 잔량 확인 | [widgets_and_overlay_service_spec.md](docs/design/widgets_and_overlay_service_spec.md) |
| | **화면 오버레이 눈먼지 루미 뷰** | 오버레이 떠있는 루미 및 외출 모드 | `[x]` 완료 | `IrisBuddyOverlayService`, `IrisBuddyFloatingView` | 기기 사용 중 스크린 상단에 루미 캐릭터 플로팅 시각화 | [widgets_and_overlay_service_spec.md](docs/design/widgets_and_overlay_service_spec.md) |
| | **유튜브 감지 접근성 서비스** | 유튜브 실행 감지 스마트 브레이크 | `[x]` 완료 | `YouTubeDetectionAccessibilityService` | 유튜브 시청 감지 시 스마트 눈 휴식 알림 가이드 팝업 | [widgets_and_overlay_service_spec.md](docs/design/widgets_and_overlay_service_spec.md) |

---

## 2. 코어 데이터 모델 & 백엔드 통신 상태 (Backend & Infrastructure)

- **소셜 응원 백엔드 (Firebase Firestore)**: `users/{uid}`, `handles/{handleKey}`, `cheer_messages/{docId}` 구조를 통한 원자적 전송, 수신함 비동기 동기화, 알림 지우기 시 DB 자동 삭제.
- **인증 시스템 (Google Credential Manager & Firebase Auth)**: 익명 로그인에서 Google 소셜 계정으로의 무손실 연동(`linkWithCredential`), display_name 닉네임 동기화.
- **온디바이스 AI 파이프라인 (Gemini Nano AICore)**: 인터넷 연결 없이 기기 내부에서 작동하는 Gemini Nano 프롬프트 코칭 및 24시간 심층 분석 리포트 생성.
- **결제 및 라이선스 (Google Play Billing API v7)**: 단일 1회 결제 평생 소장 패스 및 패밀리 그룹 공유(`FamilySubscriptionManager`) 검증.
- **다국어 현지화 (AppLocalization Dual Pipeline)**: 한국어(ko), 영어(en), 일본어(ja), 스페인어(es), 프랑스어(fr), 중국어(zh) 6개 국어 완전 호환.

---

## 3. 종합 검증 & 이슈 이력관리

- 모든 탭, 팝업, 카드 및 백그라운드 서비스는 Samsung Galaxy S24 (`SM-S916N`, Android 15) 실기기에서 정상 동작 검증이 완료되었습니다.
- 본 현황표는 코드가 수정되거나 신규 기능이 개발될 때마다 `Walkthrough.md`와 상호 연동되어 항상 최신 상태로 갱신됩니다.
