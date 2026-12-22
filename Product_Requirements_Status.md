# IrisFit 제품 요구사항 & 전수 기능 구현 현황 마스터 (Product Requirements & Implementation Status)

본 문서는 **2026-12-22 전수 소스 코드 감사**를 통해 IrisFit 프로젝트의 모든 탭·화면·팝업·카드·백그라운드 서비스·백엔드 파이프라인의 **실제 구현 현황과 결함**을 가감 없이 기록한 단일 진실 공급원(SSOT) 요구사항 현황표입니다.

**상태 범례**: `[x]` 프로덕션 정상 구현 · `[~]` 구현됨(기능/다국어/UX 결함 존재) · `[!]` 릴리스·백엔드 차단 결함 · `[ ]` 미구현 / 데드 코드 / 디버그 스텁

---

## 1. 탭 · 화면 · 팝업 · 카드별 전수 기능 구현 현황 (Full Feature Matrix)

| 탭 / 영역 | 화면 / 카드 / 팝업 / 서비스명 | 주요 기능 명세 | 구현 상태 | 핵심 구현 클래스 | 감사 특이사항 및 제약 | 상세 설계 문서 |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- |
| **코어 쉘** | **루트 액티비티 & 5탭 적응형 쉘** | 5탭 `NavigationBar`/`NavigationRail`, 딥링크, 폰트 스케일, 테마 | `[~]` | `MainActivity.kt`, `MainScreen.kt`, `IrisAdaptiveLayout.kt`, `AppFontScale.kt` | `IrisComponents.kt:191` 미커밋 `import` 컴파일 오류; 알림 탭 시 `clear_message_id` 선삭제 충돌 | [core_navigation_and_adaptive_shell_spec.md](docs/design/core_navigation_and_adaptive_shell_spec.md) |
| | **폴더블·S시리즈 일관 Look & Feel 적응형 UX** | 1열 `520.dp` 가운데 정렬, 실측 3단계 버튼 텍스트(단축→12sp→2줄), 하단 흐림+`더 보기` (12개 화면) | `[ ]` | `IrisAdaptiveLayout.kt`, `IrisComponents.kt`, 12개 대상 UI | **기획 확정 및 상세 설계 완료** (구현 착수 대기) | [adaptive_foldable_ux_spec.md](docs/design/adaptive_foldable_ux_spec.md) |
| | 온보딩 화면 (`OnboardingScreen`) | 최초 실행 닉네임 등록 온보딩 | `[ ]` | `OnboardingScreen.kt` | **데드 코드** (`MainScreen`이 `isOnboardingCompleted=true` 강제 설정으로 바이패스) | [core_navigation_and_adaptive_shell_spec.md](docs/design/core_navigation_and_adaptive_shell_spec.md) |
| **홈 탭** | **눈 건강 배터리 대시보드 카드** | 수평 게이지(`85/65/45`), 4축 자세 배지, 3액션 타일, 인라인 Health Connect, 공유 | `[~]` | `WellnessHome.kt`, `EyeBatteryEngine.kt`, `ScreenTimeManager.kt`, `SmartDevicePoseDetector.kt`, `HealthConnectManager.kt` | 홈 Health Connect 권한 런처 데드 코드; Usage Access 미허용 CTA 없음; 공유/폴백 한국어 하드코딩; `handheld` 자세 미기록 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | **24시간 타임라인 & AI 심층 리포트** | 48슬롯(30분) 상태 바, 3요약 필, Pro AI 24h 리포트 팝업 & 이메일 | `[~]` | `RestHistoryCard.kt`, `GeminiNanoCoachManager.kt` | AI 리포트 팝업 다수 한국어 하드코딩, Report ID 리컴포지션 변조, 48슬롯 자세 미스케일링 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | **최근 7일 회복 리듬 카드** | 최근 7일 휴식+훈련 완료 막대 차트 & 연속 스트릭 | `[~]` | `HomeTab.kt` (인라인 `rhythmCard`) | `todayDate` 자정 미갱신 버그 (`BatteryTrendCard.kt`는 데드 코드) | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| | **피로 경고 시작 팝업 & 30초 휴식 모달** | WARNING/DANGER 시 1회성 팝업; 30초 원형 타이머 & 완료 저장 | `[x]` | `HomeTab.kt`, `GuidedSessionCard.kt`, `GuidedSession.kt`, `EndSignalPlayer.kt` | 마커 모드 & `EndSignalMode` 선택기는 프로덕션 UI 미노출 | [home_tab_eye_battery_spec.md](docs/design/home_tab_eye_battery_spec.md) |
| **훈련 탭** | **눈동자 훈련 탭 & 1탭 맞춤 처방** | 피로도/시간대 5분기 추천 스트립, 자가점검/원근/시선 진입 카드 | `[~]` | `GymTab.kt` (`GymAndExamTab`), `EyeCheckHistoryStore.kt` | 한국어 하드코딩 6건+, `"모체근"` 오타, `hour` 미갱신 | [eye_gym_tab_comprehensive_spec.md](docs/design/eye_gym_tab_comprehensive_spec.md) |
| | **오늘의 눈 건강 목표 카드** | 10단계 계층형 챌린지, 전체 보기 팝업, 3배수 달성 알림 | `[x]` | `GoalAchievementCard.kt` | 홈 탭이 아닌 **훈련 탭 최하단**에 배치됨 | [eye_gym_tab_comprehensive_spec.md](docs/design/eye_gym_tab_comprehensive_spec.md) |
| | **Vision 2.0 4대 자가 점검** | 40cm 카메라 캘리브레이션, 란돌트 C/난시/3D큐브/저대비 & 리포트 | `[!]` | `EyeExamScreen.kt`, `CameraXLiveView`(Debug 전용!) | **릴리스 컴파일 차단**(`CameraXLiveView` 참조); 란돌트 C 정답 미채점 + 좌/우안 스왑; 저대비 단일 고정; 다국어 혼재 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **40cm 스마트 7단계 명료도 팝업** | Debug 카메라 / Release 40cm 센서 + 실제 채점 7단계 란돌트 C | `[~]` | `SmartDistanceEyeCheckDialog.kt`, `SmartCameraDistanceProvider.kt` (debug/release) | **AI 코치 시트에서만 진입 가능**(훈련 탭 미연결); 카메라 건너뛰기 후 플래그 잔류 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **원근 조절 안구 체조 미니게임** | 4종 모드(펄스 무료 / 깜빡임·파동·듀얼 Pro), L1~L3, 20/40/60초, PCM 차임 | `[~]` | `EyeGymGameScreen.kt`, `ClinicalTrainingSetupSection`, `IrisChimePlayer.kt` | Mode 0 4초 애니메이션 vs 5초/5초 안내 비동기화; 완료 시 `[이전으로 돌아가기]` 정상 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| | **시선 추적 훈련 미니게임** | 4종 궤도(∞ 무료 / 8·원·S Pro), L1~L3, 20/40/60초, Vsync 추적 | `[~]` | `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt` | 실제 화면은 **2D 미니멀 흰색 레티클** (3D 행성·위성 그래픽 없음); PAUSED 취소 시 화면 이탈 불일치 | [vision_assessment_and_3d_gym_games_spec.md](docs/design/vision_assessment_and_3d_gym_games_spec.md) |
| **응원 탭** | **3D 눈사람 블라인드 박스 & 3D 도감** | Stage 0~5 성장(+2/일), 습관 관문, 12지신 3D 회전/★1~3 업그레이드, 3×4 도감 & 360° 감상 | `[~]` | `CheerTab.kt`, `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt`, `SnowmanSoundManager.kt` | 7일 동결 유예 시 상단 카운터 vs 3×4 그리드 잠금 불일치; 탭 재진입마다 `init()` 중복 호출; 구 프로필 다이얼로그 & `GoogleAuthManager` 도달 불가 | [snowflake_cheer_tab.md](docs/design/snowflake_cheer_tab.md) |
| | **내 프로필 & 화면 설정 공통 팝업** | 5섹션(인라인 닉네임, No.00+12종 아바타 Starter-3, 글씨 3단계, 6컬러톤, 알림음) | `[~]` | `IrisQuickProfileDialog.kt`, `ProfileAvatarManager.kt` | 닉네임을 `iris_global_cheer_prefs`에 미저장(재시작 시 유실); `firestore.rules` `#tagCode` 충돌 | [profile_settings_dialog.md](docs/design/profile_settings_dialog.md) |
| | **응원 보내기 · 수신함 & Firebase 푸시** | 닉네임 검색, 4종 라디오 프리셋, 10s 쿨다운, 2슬롯 수신함, 감사 답장, 딥링크 공유 | `[!]` | `CheerTab.kt`, `GlobalCheerManager.kt`, `FirebaseCheerRepository.kt`, `CheerNotificationDeleteReceiver.kt`, `functions/index.js`, `firestore.rules` | **백엔드 계약 6건 불일치**(`#tagCode`, `status="sent"`, `delete` 금지, `cheer_reactions` ID/필드, FCM 토큰 `take(128)` vs FID); 딥링크 `irisfit://` 공유 | [send_cheer_bottom_sheet.md](docs/design/send_cheer_bottom_sheet.md) |
| **Pro 라운지** | **1단 멤버십 상태 배너** | 현재 구독/체험 상태 표시 & 페이월 진입 | `[!]` | `ProLoungeTab.kt` (`L67-118`) | **`planType` 무시 버그**: 유료 구독자/만료자 모두 `"웰컴 체험 중 · D-1"` 한국어 하드코딩 노출 | [pro_lounge_tab_comprehensive_spec.md](docs/design/pro_lounge_tab_comprehensive_spec.md) |
| | **2단 AI 코치 '루미' PRO VIP 카드** | 딥 그라데이션 카드, 외출 모드 프리뷰 팝업, 1:1 챗 숏컷 | `[~]` | `ProLoungeTab.kt` (`L120-231, 593-654`) | `isUnlocked` Pro 게이트 누락; 프리뷰 팝업 한국어 하드코딩; 4개 언어 키 누락 | [ai_coach_lumi_vip_card.md](docs/design/ai_coach_lumi_vip_card.md) |
| | **3단 루미 프렌즈 3D 캐러셀** | 12종 Coverflow `HorizontalPager` + 360° 3D 회전 | `[~]` | `ProLoungeTab.kt` (`L233-372`), `Snowman3DInteractiveCanvas.kt` | 한국어 하드코딩 5건; Pro 만료 동결 게이트 미반영 | [lumi_friends_3d_gallery.md](docs/design/lumi_friends_3d_gallery.md) |
| | **4단 IrisFit 앱 아이콘 모음** | 10종 동적 런처 아이콘 (`MainActivityDefault..Galaxy`) | `[x]` | `ProLoungeTab.kt` (`L396-590`), `DynamicIconManager.kt` | 1번 무료 / 2~10번 Pro + 누적 0~10회 조건; `sanctuary_card_title` 4개 언어 키 누락 | [irisfit_app_icon_sanctuary.md](docs/design/irisfit_app_icon_sanctuary.md) |
| | **구독 페이월 & Play Billing 9.2.1** | 90일 체험 분리 고지, 월/연간 동적 가격, 구매/승인/복원 | `[~]` | `PaywallScreen.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `PlanStatusBadge.kt` | 오프라인 클럭 가드 미연결; ASO/정책 문서(유료 앱 평생 소장)와 모델 불일치; 패밀리 공유 매니저는 데드/스텁 | [paywall_and_billing_spec.md](docs/design/paywall_and_billing_spec.md) |
| **설정 탭** | **설정 4섹션 & 케어 알림 & 다국어** | 케어 알림(20/40/60m·3시간대), 6개국어, Usage/Health 권한, 외출 모드, 컬러톤, 데이터 파기 | `[~]` | `SettingsTab.kt`, `CareReminderSettings.kt`, `ColorToneDialog.kt`, `CareReminderScheduler.kt`, `AppLocalization.kt` | **4개 언어(`Ja/Es/Zh/Fr`) 71개 키 누락**; 케어 알림 OS 로케일 사용; Usage Access 사전 고지 미호출; 4종 페르소나/블루라이트 오버레이 UI 없음 | [settings_tab_and_voice_persona_spec.md](docs/design/settings_tab_and_voice_persona_spec.md) |
| | **관리자 모드 컨트롤 타워 v2** | Debug 전용 5탭 + SHA-256 인증, 배터리/응원/프롬프트/보관기간/멤버십 QA | `[~]` | `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt` | `AdminDebugPanel`의 D-day 및 동반자 수 슬라이더가 미연결 No-op | [admin_control_tower_v2.md](docs/design/admin_control_tower_v2.md) |
| **AI 코치** | **AI 눈 코치 루미 v3 (채팅·음성·라우터)** | `?` 9대 기능 3×3 2단계 이동, 14종 6개국어 액션 라우터, Gemini Nano + 응급 가드레일, STT/TTS, 응답 신고 | `[~]` | `AiCoachBottomSheet.kt`, `ChatBubbleItem.kt`, `LumiActionRouter.kt`, `GeminiNanoCoachManager.kt`, `IrisVoiceManager.kt`, `PolicyAndReportActions.kt` | **`IrisVoiceManager` 하드웨어 미디어 볼륨 85% 강제 덮어쓰기**; `ShowLiveBriefing` 닫힘 선행 버그; `[ACTION:GO_*]` 태그 조기 제거 | [ai_coach_lumi_v3.md](docs/design/ai_coach_lumi_v3.md) |
| **시스템 & 위젯** | **홈 화면 4×2 캔버스 위젯** | `800×380` 다크 네이비 배터리+휴식/훈련 목표 달성률 위젯 | `[x]` | `IrisFitWidgetProviders.kt` (`IrisFitWidget1Provider`) | 유일 등록 위젯 (위젯 2~6 및 구 `IrisFitWidgetProvider`는 미등록 데드/잔존 XML 16개) | [widgets_and_overlay_service_spec.md](docs/design/widgets_and_overlay_service_spec.md) |
| | **눈먼지 외출 모드 오버레이 & QS 타일** | 21개 영상/독서 앱 감지, 민감 앱 제외, 34dp 오비 + 20초 미니 휴식 카드, QS 타일, 부팅 복원 | `[~]` | `IrisBuddyOverlayService.kt`, `IrisBuddyFloatingView.kt`, `LumiOutingTileService.kt`, `IrisOutingRestoreReceiver.kt` | 재시작 직후 12초 폴링 윈도우 미감지; QS 타일 토글 비동기 지연; `BlueLightFilterService`·`YouTubeDetectionAccessibilityService`는 스텁 | [widgets_and_overlay_service_spec.md](docs/design/widgets_and_overlay_service_spec.md) · [system_integrations_and_outing_restore_spec.md](docs/design/system_integrations_and_outing_restore_spec.md) |
| **빌드/릴리스** | **Gradle 릴리스 경계 & 16KB ELF 검증** | 금지 권한/모듈 차단, 서명 검증, 64비트 16KB 정렬 검증 | `[!]` | `app/build.gradle.kts`, `AndroidManifest.xml` | **`main/AndroidManifest.xml:18` `CAMERA` 권한 잔존 → `verifyReleaseBoundary` 실패** | [system_integrations_and_outing_restore_spec.md](docs/design/system_integrations_and_outing_restore_spec.md) |

---

## 2. 미사용(Dead Code) & 스텁 인벤토리 (정리 후보)

* **UI/화면 데드 코드**: `OnboardingScreen.kt`, `BetaNoticeDialog`(`MainScreen.kt:363`), `BatteryTrendCard.kt`, `UsageAccessDisclosureDialog.kt`(정책 복원 필요), `PursuitOrbitSelectDialog.kt`, `PursuitOrbitSelectScreen.kt`, `TrainingSetupCard.kt`, `GymRxModeSelectableList.kt`, `GymRxModeGrid`, `SnowmanBuilderCanvas.kt`, `MembershipStatusBadge.kt`, `EyeComfortSettingsTab.kt`, `PrivacyPolicyDialog.kt`(중복 2부), `QuickPromptChips.kt`, `CheerTab.kt:469-653`(구 프로필 다이얼로그).
* **매니저/서비스/위젯 데드 코드 & 스텁**: `GoogleAuthManager.kt`(구 프로필 다이얼로그에만 연결), `ShortsRemixShareManager.kt`, `CompanionGroupManager.kt`(No-op 스텁), `FamilySubscriptionManager.kt`(테스트 전용), `AppIntegrityManager.kt`(테스트 전용, Fail-Open), `BreakReminderScheduler.kt`(프로덕션 `start()` 미호출), `IrisFitWidgetProvider.kt`(미등록), `IrisFitWidget2Provider.kt`(4라인 스텁), 위젯 2~6 잔존 XML 16개, `production/.../BlueLightFilterService.kt`(4라인 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt`(즉시 `disableSelf()`), 미컴파일 레거시 `src/main/java/.../ui/*`.

---

## 3. 전수 감사 결함 원장 (Prioritized Remediation Backlog)

### 🔴 P0 — 빌드 / 릴리스 / 백엔드 치명적 차단 결함 (Release Blockers)
1. **`IrisComponents.kt:191` 미커밋 컴파일 오류**: 파일 중간에 삽입된 `import` 문 상단 이동 필요.
2. **Release 컴파일 차단 (`EyeExamScreen.kt:78, 259`)**: Debug 전용 `CameraXLiveView` 제거 → `SmartCameraDistanceProvider`로 통합.
3. **`VerifyReleaseBoundary` 위반 (`main/AndroidManifest.xml:18`)**: `CAMERA` 권한을 `main`에서 제거 (`debug/AndroidManifest.xml`에만 유지).
4. **Firestore / Cloud Functions 6대 계약 불일치 (`FirebaseCheerRepository.kt` vs `firestore.rules` & `functions/index.js`)**:
   - 프로필 `#tagCode` 규격 통일(Display Name vs `nickname#1234`), `cheer_messages` 생성 시 `status = "pending"` 준수, `delete` 대신 `recipientAcknowledged = true` 업데이트 적용, `cheer_reactions` 문서 ID=`messageId` & 스키마 준수, `user_devices`에 절삭된 FCM 토큰 대신 FID 또는 `functions/index.js` `token` 필드 일치화.
5. **Vision 2.0 시력 검사 가짜 채점 & 좌/우안 스왑 (`EyeExamScreen.kt:369-437`)**: 실제 `answer == direction` 채점 및 좌/우안 매핑 수정.
6. **Pro 라운지 1단 멤버십 배너 하드코딩 (`ProLoungeTab.kt:67-118`)**: `planType` (`FREE_TRIAL` / `FAMILY_HOST` / `EXPIRED` / `FREE`) 분기 및 `AppLocalization` 적용.

### 🟠 P1 — 핵심 기능 · UX · 다국어 · 정책 결함 (High)
7. **`IrisVoiceManager.kt:416-423` 하드웨어 미디어 볼륨 강제 덮어쓰기 제거** (사용자 물리 볼륨 존중).
8. **`AiCoachBottomSheet.kt:417-432` `ShowLiveBriefing` 시트 선종료 버그 수정** (브리핑 시 시트 유지).
9. **4개 언어(`Ja/Es/Zh/Fr`) 71개 번역 키 동기화 + 전 화면 한국어/영문 하드코딩 제거** (`GymTab`, `ProLoungeTab`, `RestHistoryCard`, `WellnessHome`, `EyeExamScreen`).
10. **비즈니스 모델(유료 앱 평생 소장 vs 90일 체험 + 월/연간 정기구독) 최종 확정** 및 `.ai-roles/role-aso.md`, `role-policy.md`, `PRIVACY_POLICY.md`, `STORE_LISTING_DRAFT.md`, `PaywallScreen.kt` 단일화.
11. **`IrisQuickProfileDialog.kt:339-350` 닉네임 저장소 동기화** (`iris_global_cheer_prefs` 동시 영속화) + `GoogleAuthManager` 연결 여부 결정.
12. **`WellnessHome.kt` Health Connect 권한 런처 연결 & `UsageAccessDisclosureDialog` 사전 고지 복원** (Play 정책 준수).
13. **`MainActivity.kt:127-131` 응원 알림 탭 시 `clear_message_id` 선삭제 수정** (수신함 감사 답장 보호).
14. **`ProLoungeTab.kt` 2단 VIP 버튼 & 3단 3D 갤러리 `isUnlocked` Pro 게이트 일치화**.

### 🟡 P2 — 정밀도 · 유지보수 · QA 편의 개선 (Medium / Low)
15. `GuidedSessionViewModel.kt:429` 48슬롯 타임라인 자세 시간 비례 스케일링 & `PoseMinutes.handheld` 기록 여부 정리.
16. `HomeTab.kt:116` `todayDate` `remember(sessionModel.today)` 자정 갱신 수정; `RestHistoryCard.kt:319` Report ID `remember` 고정 및 분 단위 포맷 수정.
17. `ChatBubbleItem.kt` `[ACTION:GO_*]` 태그 스트립 순서 수정 및 `targetAction` 히스토리 직렬화.
18. `CareReminderScheduler.kt` 알림 문구 `AppLocalization` 연동 (앱 내 선택 언어 일치).
19. `AdminDebugPanel.kt` D-day / 동반자 수 슬라이더 `EntitlementManager` 실제 연동 + `setDebugAdminOverride(true)`.
20. `LumiOutingTileService.kt` 비동기 상태 반영 개선, `EyeGymGameScreen` Mode 0 주기 동기화, `SmoothPursuitGameScreen` PAUSED 취소 동작 통일, 데드 코드 및 위젯 2~6 잔존 XML 16개 정리.
