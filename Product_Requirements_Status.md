# IrisFit 제품 요구사항 & 전수 기능 구현 현황 마스터 (Product Requirements & Implementation Status)

본 문서는 **2026-12-22 전수 소스 코드 감사**를 통해 IrisFit 프로젝트의 모든 탭·화면·팝업·카드·백그라운드 서비스·백엔드 파이프라인의 **실제 구현 현황과 결함**을 기록한 단일 진실 공급원(SSOT) 요구사항 현황표입니다. 2027-01-01 머지분(PR #58~#70: 사용 시간 기준 안내·소모 속도 배지, 프로필 아바타·실루엣, 먼지 루미 팝업 아바타, 응원 성장 상한, CI/DevAgent)을 반영해 갱신했습니다.

**상태 범례**: `[x]` 프로덕션 정상 구현 · `[~]` 구현됨(기능/다국어/UX 결함 존재) · `[!]` 릴리스·백엔드 차단 결함 · `[ ]` 미구현 / 데드 코드 / 설계 확정 대기

---

## 1. 탭 · 화면 · 팝업 · 카드별 전수 기능 구현 현황 (Full Feature Matrix)

| 탭 / 영역 | 화면 / 카드 / 팝업 / 서비스명 | 주요 기능 명세 | 구현 상태 | 핵심 구현 클래스 | 감사 특이사항 및 제약 | 상세 설계 문서 |
| :--- | :--- | :--- | :---: | :--- | :--- | :--- |
| **코어 쉘** | **루트 액티비티 & 5탭 적응형 쉘** | 전 폼팩터 하단 5탭 `NavigationBar`, 딥링크, 폰트 스케일, 테마 | `[~]` | `MainActivity.kt`, `MainScreen.kt`, `IrisAdaptiveLayout.kt`, `AppFontScale.kt` | 알림 탭 시 `clear_message_id` 선삭제 충돌 잔존 (`IrisComponents.kt` 빌드 오류 해결 완료) | [01_core_and_design_system.md](docs/design/01_core_and_design_system.md) |
| | **폴더블·S시리즈 일관 Look & Feel UX** | 1열 `520.dp` 가운데 정렬, 실측 3단계 버튼(단축→12sp→2줄), 하단 흐림+`더 보기` (12개 화면) | `[x]` | `IrisAdaptiveLayout.kt`, `IrisComponents.kt`, `DesignSystemPreview.kt`, 12개 대상 UI | 단위 테스트 140/140 + 5종 폼팩터 프리뷰(344/411/674/841dp/130%) 검증 + S24(`SM_S942N`) 디버그 설치·실행 완료 | [01_core_and_design_system.md](docs/design/01_core_and_design_system.md) |
| | 온보딩 화면 (`OnboardingScreen`) | 최초 실행 닉네임 등록 온보딩 | `[ ]` | `OnboardingScreen.kt` | **데드 코드** (`MainScreen`이 `isOnboardingCompleted=true` 강제 설정으로 바이패스) | [01_core_and_design_system.md](docs/design/01_core_and_design_system.md) |
| **홈 탭** | **눈 건강 배터리 대시보드 카드** | 수평 게이지(`85/65/45`), 배터리 소모 속도 배지(`보통/빠른/절약/휴식/운전·거치 중`) + 1탭 일시정지, `오늘의 사용 시간` ⓘ 계산 기준, `(i)` 안내 다이얼로그, 3액션 타일, 인라인 Health Connect, 공유 | `[~]` | `WellnessHome.kt`, `EyeBatteryEngine.kt`, `EyeBatteryDrainRate.kt`, `ScreenTimeManager.kt`, `SmartDevicePoseDetector.kt`, `HealthConnectManager.kt` | `(i)` `battery_info` 툴팁·다국어 폴백/공유 문구 정화 완료 (`handheld` 자세 분 단위 미기록 잔존); 2027-01-01 #61·#62·#66·#70 반영 | [02_home_tab.md](docs/design/02_home_tab.md) |
| | **홈 눈 자가점검 타일 · 7일 케어 스트릭** | 타일 1 `눈 자가점검` 교체, 피로 팝업 1순위 연결, `currentCareStreak` 통합 스트릭 | `[x]` | `WellnessHome.kt`, `HomeTab.kt`, `GoalAchievementCard.kt`, `RestHistory.kt`, `GuidedSessionViewModel.kt` | 6단계 점검 완료 시 20초 케어 원장 반영(`recordCareRestCredit`), 10단계 목표 달성도 `rests + exercises` 연동 완료 | [02_home_tab.md](docs/design/02_home_tab.md) |
| | **24시간 타임라인 & AI 심층 리포트** | 48슬롯(30분) 상태 바, 3요약 필, 24h AI 리포트 팝업 & 이메일 | `[x]` | `RestHistoryCard.kt`, `GeminiNanoCoachManager.kt` | 24h 리포트 `report_badge_24h`·`report_distribution_title`·분 단위·이메일 문구 6개국어 정화 & Report ID 고정 완료 | [02_home_tab.md](docs/design/02_home_tab.md) |
| | **최근 7일 회복 리듬 카드** | 최근 7일 휴식+훈련 완료 막대 차트 & 연속 케어 스트릭 (`streak_days_short_fmt`) | `[x]` | `HomeTab.kt` (인라인 `rhythmCard`) | `RestHistory.currentCareStreak` 연동 및 `todayDate` 자정 갱신 완료 (`BatteryTrendCard.kt` 데드 코드) | [02_home_tab.md](docs/design/02_home_tab.md) |
| | **피로 경고 시작 팝업 & 30초 휴식 모달** | WARNING/DANGER 1회성 팝업(1순위 `눈 자가점검` 스티키 CTA); 30초 원형 타이머 & 완료 저장 | `[x]` | `HomeTab.kt`, `GuidedSessionCard.kt`, `GuidedSession.kt`, `EndSignalPlayer.kt` | 피로 팝업 1순위 버튼 `onNavigateToExam()` 전환 완료 | [02_home_tab.md](docs/design/02_home_tab.md) |
| **훈련 탭** | **눈동자 훈련 탭 · 비스크롤 4구역 오로라 16종** | `AppColorTone` 동적 오로라, 원근·깜빡임 8종 + 시선 스트레칭 8종, 루미 `💬` 안내 팝업 | `[x]` | `GymTab.kt`, `TrainingAuroraComponents.kt`, `EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt` | 중앙 카드 내부만 스크롤, 외출 루미 3종 칩(`자가점검/원근조절/시선추적`) + 20초 미니휴식 원장 기록 완료 | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| | **오늘의 눈 건강 목표 카드** | 10단계 계층형 챌린지, 전체 보기 팝업, 3배수 달성 알림, 통합 케어 스트릭 | `[x]` | `GoalAchievementCard.kt` | `currentCareStreak` 및 `rests + exercises` 실데이터 연동 완료 | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| | **6단계 눈 종합 케어 점검 & 루미 케어 메모리** | 일상어 6단계(또렷함 5단계/선 번짐 3종/바둑판 20×20 4종/흐린 글자·적녹 3종/색감 숫자/깜빡임 하이브리드+건너뛰기), `💬` 루미 설명 팝업, 기록 변화 비교 및 코치 연동 | `[x]` | `EyeExamScreen.kt`, `VisionCareSteps.kt`, `EyeCheckHistoryStore.kt`, `SmartCameraDistanceProvider.kt` | 동적 오로라 엔진 연동 + 완료 시 `recordCareRestCredit(20)` 자동 기록, 6개국어 155/155 단위 테스트 및 Release 경계 통과 | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| **온보딩·구독** | **6단계 시작 안내 & 안 A($3.99/$24.99)** | 문제 공감→눈 배터리→6단계·16종 소개→루미 코치→월간 단독 선물 카드(연간 우측 보조)→프로필 설정 | `[x]` | `PaywallScreen.kt`, `AnnualPlanManageScreen.kt`, `AdminDebugPanel.kt`, `BillingManager.kt` | `건너뛰기` → 신규/유효 사용자 프로필 설정(`page=5`), 만료/환불 시 구독 안내(`page=4`) | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| **AI 코치** | **루미 대화 가이드 & 16종 라우팅** | 한국어 페르소나 프롬프트, `takeLast(4)` 슬라이딩 기억, 기기·습관 컨텍스트, 6단계 점검/16종 훈련 라우팅 | `[x]` | `GeminiNanoCoachManager.kt`, `LumiActionRouter.kt`, `AiCoachBottomSheet.kt`, `ChatBubbleItem.kt` | 휴식 0회/1시간+ 정직 브리핑, `[ACTION:*]` 스트립, `LumiPromptBuilderTest` 검증 완료 | [07_ai_coach_lumi.md](docs/design/07_ai_coach_lumi.md) |
| | **40cm 스마트 7단계 명료도 팝업** | Debug 카메라(`240dp`) / Release 40cm 센서 + `(?)` 툴팁 + 스티키 시작 푸터 + 7단계 란돌트 C | `[x]` | `SmartDistanceEyeCheckDialog.kt`, `SmartCameraDistanceProvider.kt` (debug/release) | `(?)` `clarity_tooltip`·스티키 `camera_exam_btn_test_start` 푸터·다국어 정화 완료 (AI 코치 시트 진입) | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| | **원근 조절 안구 체조 미니게임** | 4종 모드(펄스 무료 / 깜빡임·파동·듀얼 Pro), L1~L3, 20/40/60초, PCM 차임 | `[~]` | `EyeGymGameScreen.kt`, `ClinicalTrainingSetupSection`, `IrisChimePlayer.kt` | Mode 0 4초 애니메이션 vs 5초/5초 안내 비동기화; 완료 시 `[이전으로 돌아가기]` 정상 | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| | **시선 추적 훈련 미니게임** | 4종 궤도(∞ 무료 / 8·원·S Pro), L1~L3, 20/40/60초, Vsync 추적 | `[~]` | `SmoothPursuitGameScreen.kt`, `SatelliteOrbitCanvas.kt` | 실제 화면은 **2D 미니멀 흰색 레티클** (3D 행성·위성 그래픽 없음); PAUSED 취소 시 화면 이탈 불일치 | [03_gym_and_vision.md](docs/design/03_gym_and_vision.md) |
| **응원 탭** | **3D 눈사람 블라인드 박스 & 3D 도감** | Stage 0~5 성장(일 +2칸: 보내기 최대 +2·답장 +1, 총 +2 상한 #63), 습관 관문, 12지신 3D 회전/★1~3 업그레이드, 3×4 도감 & 360° 감상 | `[x]` | `CheerTab.kt`, `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt`, `SnowmanSoundManager.kt` | 구 `showProfileDialog` 데드 코드 제거, `cheer_sending`/warm Stage 5 강조/동결 유예 일치화 완료 | [04_cheer_tab.md](docs/design/04_cheer_tab.md) |
| | **내 프로필 & 화면 설정 공통 팝업** | 5섹션(2줄 헤더·인라인 닉네임, No.00 파스텔 3D + 12지 표정 얼굴 + 잠긴 12지 3D 실루엣, 글씨 3단계, 6컬러톤, 알림음) | `[x]` | `IrisQuickProfileDialog.kt`, `ProfileAvatarManager.kt` | 닉네임 `iris_global_cheer_prefs` 동기화 & 잠긴 컬러톤 토스트(`quick_profile_color_locked_toast`) 반영; 2027-01-01 #64·#65·#68·#69 반영(선택 테두리 캐릭터 고유색, 무드 이름 수정) | [04_cheer_tab.md](docs/design/04_cheer_tab.md) |
| | **응원 보내기 · 수신함 & Firebase 푸시** | 닉네임 검색, 4종 라디오 프리셋, 10s 쿨다운, 2슬롯 수신함, 감사 답장, 딥링크 공유 | `[~]` | `CheerTab.kt`, `GlobalCheerManager.kt`, `FirebaseCheerRepository.kt`, `CheerNotificationDeleteReceiver.kt`, `functions/index.js`, `firestore.rules` | **백엔드 계약 6건 정렬 완료** (`cheer_default_user`, `cheer_sending`, 조디악 타이틀 파싱 정리; 딥링크 `irisfit://` 유지) | [04_cheer_tab.md](docs/design/04_cheer_tab.md) |
| **Pro 라운지** | **1단 멤버십 상태 배너** | 7상태 구독 요약 & 월간→연간($12) `DEFERRED` 변경 진입 | `[x]` | `ProLoungeTab.kt`, `PlanStatusBadge.kt` | `SubscriptionStatus` 7상태 반영 및 연간 `DEFERRED` 전환 CTA 연결 완료 | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| | **2단 AI 코치 '루미' VIP 카드** | 딥 그라데이션 카드, 외출 모드 프리뷰 팝업, 1:1 대화 숏컷 | `[x]` | `ProLoungeTab.kt` | 전 기능 통합 구독(무료/유료 경계 폐지) 정책 정렬 & 6개국어 정화 완료 | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| | **3단 루미 프렌즈 3D 캐러셀** | 12종 Coverflow `HorizontalPager` + 360° 3D 회전 | `[x]` | `ProLoungeTab.kt`, `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt` | 만료 시 7일 삭제 로직 제거(영구 보존) + Firestore `vault/lumi_friends` 경량 백업 연동 | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| | **4단 IrisFit 앱 아이콘 모음** | 10종 동적 런처 아이콘 (`MainActivityDefault..Galaxy`) | `[x]` | `ProLoungeTab.kt`, `DynamicIconManager.kt` | `pro_sanctuary_count_fmt` 등 6개국어 동기화 완료 | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| | **전면 구독 게이트 · Play Billing 9.2.1 · RTDN** | 60일 신규 무료 체험($2/월), 연간 $12(`DEFERRED`), Google 로그인, Gemini Nano 사전 고지, RTDN/`subscriptionsv2.get`, D-30..D-1 알림 | `[x]` | `MainActivity.kt`, `PaywallScreen.kt`, `BillingManager.kt`, `EntitlementManager.kt`, `FirebaseSubscriptionRepository.kt`, `SubscriptionRenewalReminderScheduler.kt`, `functions/index.js` | 로컬 90일 체험 제거 · 단일 구독(`irisfit_pro`) + 60일 Offer + `DEFERRED` + Play RTDN 검증 + D-30..D-1 알림 구현 (Play Console 상품 등록 및 `functions` 배포 남음) | [05_pro_and_billing.md](docs/design/05_pro_and_billing.md) |
| **설정 탭** | **설정 4섹션 & 케어 알림 & 다국어** | 상단 7상태 멤버십·Google 계정·연장 알림 카드, `(?)` 3종 툴팁, 케어 알림, 6개국어 100% 일치(각 1,661키) | `[x]` | `SettingsTab.kt`, `GoogleAuthManager.kt`, `CareReminderSettings.kt`, `AppLocalization.kt` | Google 계정 연결·연장 결제 알림 안내·구 90일 문구 전수 교체·6개국어 1,661키 정합(2027-01-01 #61·#62·#63·#66·#70 반영) | [06_settings_and_admin.md](docs/design/06_settings_and_admin.md) |
| | **관리자 모드 컨트롤 타워 v2** | Debug 전용 5탭 + SHA-256 인증, 7상태 60일 구독 QA 시뮬레이터 | `[x]` | `AdminControlTowerDialog.kt`, `AdminDebugPanel.kt`, `AdminManager.kt` | `AdminDebugPanel` 7상태(`NONE/TRIAL 1..60d/ACTIVE 1M·1Y/CANCELED/BILLING_RETRY/EXPIRED/REFUNDED`) QA 시뮬레이터 완비 | [06_settings_and_admin.md](docs/design/06_settings_and_admin.md) |
| **AI 코치** | **AI 눈 코치 루미 (채팅·음성·라우터)** | `?` 9대 기능 `2열` 가이드·2단계 이동, `LazyRow` 1-Tap 퀵액션, `coach_thinking_label`, 14종 6개국어 라우터, STT/TTS | `[x]` | `AiCoachBottomSheet.kt`, `ChatBubbleItem.kt`, `LumiActionRouter.kt`, `GeminiNanoCoachManager.kt`, `IrisVoiceManager.kt`, `PolicyAndReportActions.kt` | 볼륨 덮어쓰기·브리핑 선종료·`[ACTION]` 태그·기술용어(`Gemini Nano` 등) 제거, `2열` 가이드·생각 중 버블·팬텀 여백 제거 완료 | [07_ai_coach_lumi.md](docs/design/07_ai_coach_lumi.md) |
| **시스템 & 위젯** | **홈 화면 4×2 캔버스 위젯** | `800×380` 다크 네이비 배터리+휴식/훈련 목표 달성률 위젯 | `[x]` | `IrisFitWidgetProviders.kt` (`IrisFitWidget1Provider`) | 유일 등록 위젯 (미사용 위젯 2~6 XML 정리 완료) | [08_widgets_and_system.md](docs/design/08_widgets_and_system.md) |
| | **눈먼지 외출 모드 오버레이 & QS 타일** | 21개 영상/독서 앱 감지, 민감 앱 제외, 34dp 오비 + 20초 미니 휴식 카드, 팝업 아바타 = 선택 프로필 얼굴(#67), QS 타일, 부팅 복원 | `[~]` | `IrisBuddyOverlayService.kt`, `IrisBuddyFloatingView.kt`, `LumiOutingTileService.kt`, `IrisOutingRestoreReceiver.kt` | QS 타일 즉시 반영 완료 (재시작 직후 12초 폴링 윈도우 잔존; 스텁 서비스 정리 후보); 보행 감지(`TYPE_STEP_DETECTOR`) 반투명 레드 톤 경고는 PR 진행 중(2027-01-01 기준 미머지) | [08_widgets_and_system.md](docs/design/08_widgets_and_system.md) |
| **빌드/릴리스** | **Gradle 릴리스 경계 & 16KB ELF 검증** | 금지 권한/모듈 차단, 서명 검증, `verifyReleaseBoundary`, 16KB ELF 검증 준비 | `[x]` | `app/build.gradle.kts`, `AndroidManifest.xml` | `main/AndroidManifest.xml` `CAMERA` 권한 제거 및 `:app:verifyReleaseBoundary` / `:app:compileReleaseKotlin` 통과 | [08_widgets_and_system.md](docs/design/08_widgets_and_system.md) |

---

## 2. 미사용(Dead Code) & 스텁 인벤토리 (정리 후보)

* **UI/화면 데드 코드**: `OnboardingScreen.kt`, `BetaNoticeDialog`(`MainScreen.kt:363`), `BatteryTrendCard.kt`, `PursuitOrbitSelectDialog.kt`, `PursuitOrbitSelectScreen.kt`, `TrainingSetupCard.kt`, `GymRxModeSelectableList.kt`, `GymRxModeGrid`, `SnowmanBuilderCanvas.kt`, `MembershipStatusBadge.kt`, `EyeComfortSettingsTab.kt`, `PrivacyPolicyDialog.kt`(중복 2부), `QuickPromptChips.kt`. (`CheerTab.kt` 구 프로필 다이얼로그 블록 정리 완료, `UsageAccessDisclosureDialog.kt` 프로덕션 재연결 완료)
* **매니저/서비스/위젯 데드 코드 & 스텁**: `GoogleAuthManager.kt`, `ShortsRemixShareManager.kt`, `CompanionGroupManager.kt`(No-op 스텁), `FamilySubscriptionManager.kt`(테스트 전용), `AppIntegrityManager.kt`(테스트 전용, Fail-Open), `BreakReminderScheduler.kt`(프로덕션 `start()` 미호출), `IrisFitWidgetProvider.kt`(미등록), `IrisFitWidget2Provider.kt`(4라인 스텁), `production/.../BlueLightFilterService.kt`(4라인 스텁), `debug/.../YouTubeDetectionAccessibilityService.kt`(즉시 `disableSelf()`), 미컴파일 레거시 `src/main/java/.../ui/*`.

---

## 3. 전수 감사 결함 원장 (Prioritized Remediation Backlog)

### 🔴 P0 — 빌드 / 릴리스 / 백엔드 치명적 차단 결함 (Release Blockers — 해결 완료)
1. ~~**`IrisComponents.kt:191` 미커밋 컴파일 오류**~~: *(해결 완료 — 상단 `import` 정리 및 적응형 버튼 재구축)*
2. ~~**Release 컴파일 차단 (`EyeExamScreen.kt`)**~~: *(해결 완료 — `SmartCameraDistancePreview`로 통합, `compileReleaseKotlin` 통과)*
3. ~~**`VerifyReleaseBoundary` 위반 (`main/AndroidManifest.xml:18`)**~~: *(해결 완료 — `CAMERA` 권한 제거 및 `verifyReleaseBoundary` 통과)*
4. ~~**Firestore / Cloud Functions 6대 계약 불일치**~~: *(해결 완료 — `#tagCode`, `status="pending"`, `delete`→`recipientAcknowledged=true`, `cheer_reactions/{messageId}`, `token` 및 `size()<=512` 일치)*
5. ~~**Vision 2.0 시력 검사 가짜 채점 & 좌/우안 스왑 (`EyeExamScreen.kt`)**~~: *(해결 완료 — 3회 시행 `2/3` 채점 및 좌/우안 순서 복구)*
6. ~~**Pro 라운지 1단 멤버십 배너 하드코딩 (`ProLoungeTab.kt`)**~~: *(해결 완료 — `PlanType` 분기 및 6개국어 `AppLocalization` 적용)*

### 🟠 P1 — 핵심 기능 · UX · 다국어 · 정책 결함 (High)
7. ~~**`IrisVoiceManager.kt` 하드웨어 미디어 볼륨 강제 덮어쓰기 제거**~~ *(해결 완료 — `KEY_PARAM_VOLUME`만 사용)*
8. ~~**`AiCoachBottomSheet.kt` `ShowLiveBriefing` 시트 선종료 버그 수정**~~ *(해결 완료 — 시트 유지 및 `executeAction(ShowLiveBriefing)` 호출)*
9. ~~**4개 언어(`Ja/Es/Zh/Fr`) 71개 번역 키 동기화 + 유료앱 UX 다국어·전문 용어 전수 정화**~~ *(해결 완료 — 누락 13키 + UX/툴팁 38키 포함 51키 추가 동기화, `Gemini Nano`/`Firestore`/`챗팅`/이모지/혼재 카피 제거, `AppLocalizationTest` 140/140 통과)*
10. ~~**비즈니스 모델 문서 단일화**~~ *(해결 완료 — `90일 무료 웰컴 체험 + Google Play 정기구독` 기준으로 `.ai-roles/role-aso.md`, `role-policy.md`, `Walkthrough.md` 통일)*
11. ~~**`IrisQuickProfileDialog.kt` 닉네임 저장소 동기화**~~ *(해결 완료 — `GlobalCheerManager.updateMyProfile`로 `iris_global_cheer_prefs` 및 `#tagCode` 동시 동기화)* · *(잔여: `GoogleAuthManager` 연결 결정)*
12. ~~**`WellnessHome.kt` Health Connect 권한 런처 연결 & `UsageAccessDisclosureDialog` 사전 고지 복원**~~ *(해결 완료)*
13. ~~**`MainActivity.kt` 응원 알림 탭 시 `clear_message_id` 선삭제 수정**~~ *(해결 완료 — 수신함 확인 및 감사 답장 보호)*
14. ~~**`ProLoungeTab.kt` 2단 VIP 버튼 & 3단 3D 갤러리 `isUnlocked` Pro 게이트 일치화**~~ *(해결 완료)*

### 🟡 P2 — 정밀도 · 유지보수 · QA 편의 개선 (Medium / Low — 해결 완료)
15. ~~**`GuidedSessionViewModel.kt` 48슬롯 타임라인 자세 시간 비례 스케일링**~~ *(해결 완료 — `PoseMinutes` 4필드 비율 스케일링)*
16. ~~**`HomeTab.kt` `todayDate` 자정 갱신 & `RestHistoryCard.kt` Report ID/분 단위 포맷 수정**~~ *(해결 완료)*
17. ~~**`ChatBubbleItem.kt` `[ACTION:*]` 태그 스트립 & `GeminiNanoCoachManager.kt` `targetAction` 히스토리 직렬화**~~ *(해결 완료)*
18. ~~**`CareReminderScheduler.kt` 알림 문구 6개 국어 `AppLocalization` 연동**~~ *(해결 완료)*
19. ~~**`AdminDebugPanel.kt` D-day / 동반자 수 슬라이더 `EntitlementManager` 연동 + `setDebugAdminOverride(true)`**~~ *(해결 완료)*
20. ~~**`LumiOutingTileService.kt` 즉시 상태 반영, `EyeGymGameScreen` Mode 0 5초/5초 주기 동기화, `SmoothPursuitGameScreen` PAUSED 취소 통일, 미사용 위젯 2~6 XML 10개 정리**~~ *(해결 완료)*

---

## 4. 2027-01-01 갱신 요약 (PR #58~#70 머지분)

* **PR #58 (`d3b4eb5`)**: CD `.github/workflows/deploy_internal.yml`에 `concurrency`(`group: play-deploy-${{ github.ref }}`, `cancel-in-progress: false`) 추가 및 `track:`→`tracks:` 수정. `server/src/agents/GeminiRunner.ts` 404 모델 세션 스킵(`unavailableModels`) 및 429 `RetryInfo.retryDelay` 대기(5~65초 클램프, 미제공 시 15/30/45초).
* **PR #60 (`0bcc959`)**: `GeminiRunner.ts` `fetch failed`·네트워크 오류(`cause` 체인 검사) 재시도 및 SDK 요청 90초 타임아웃(`RequestOptions { timeout: 90_000 }`).
* **PR #61 (`ac62874`) / #62 (`fefb1f2`) / #66 (`5f7c4bb`)**: 홈 `오늘의 사용 시간` ⓘ 계산 기준 다이얼로그 추가 → 쉬운 문구로 교체 → 하단 한 줄 캡션(`home_usage_basis_short`) 제거 및 1행 세로 정렬.
* **PR #63 (`843df6c`)**: 응원 보내기 성장 상한 `1→2`(`MAX_DAILY_SEND_GROWTH = 2`), 총 성장 상한 `MAX_DAILY_TOTAL_GROWTH = 2` 유지, 성장 필·안내 문구 갱신, `GlobalCheerStageATest` 검증.
* **PR #64 (`4db6dbf`) / #65 (`0ab891d`) / #68 (`153ae3a`) / #69 (`bbfd913`)**: No.00 `lumi_origin_profile_3d`, 12지 표정 얼굴 `snowman_zodiac_face_01..12`, 잠긴 12지 `ZodiacLockedFaceSilhouette`, 선택 테두리 `spec.accentColor`, 2줄 헤더 및 무드 아바타 이름(`101..104`) 수정.
* **PR #67 (`c9e208f`)**: 먼지 루미 오버레이 팝업 아바타를 선택 프로필 얼굴(`lumi_origin_profile_3d` / `snowman_zodiac_face_01..12`)로 일치(`isMoodSticker` = `101..104`만 `FIT_CENTER`).
* **PR #70 (`b8d9438`)**: 홈 자세 배지 → 배터리 소모 속도 배지(`보통 소모/빠른 소모/절약 중/휴식 중/운전·거치 중`) + 1탭 수동 일시정지(`EyeBatteryDrainRate.kt`, `EyeBatteryDrainPause`), 6개 언어 각 1,661키, `EyeBatteryDrainRateTest` 4개 테스트.
* **진행 중(미머지)**: 보행(`TYPE_STEP_DETECTOR`) 감지 시 먼지 루미 반투명 레드 톤 경고는 별도 PR 진행 중이며 2027-01-01 기준 머지되지 않음.
