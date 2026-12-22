# IrisFit 중앙 가이드 (IrisFit Master Central Walkthrough)

본 문서는 **IrisFit (아이리스핏)** 프로젝트의 **중앙 컨트롤 가이드(Single Source of Truth — SSOT)**입니다.  
프로젝트 개요, 전체 요구사항 및 구현 현황 매트릭스, 탭·화면·팝업·카드 단위 상세 설계서 인덱스, 시스템 아키텍처, 역할별(ASO·아키텍트·개발자·QA·보안/정책) 운영 원칙, 그리고 전수 코드 감사에서 식별된 핵심 릴리스 차단/개선 과제를 한눈에 연결합니다.

---

## 📌 1. 앱 핵심 개요 & 빌드 사양 (Core Specs)

* **앱 이름**: IrisFit (아이리스핏)
* **패키지 / 네임스페이스**: `applicationId = "com.irisfit.app"` / `namespace = "com.example.myapplication"`
* **타깃 SDK / 버전**: `minSdk = 33` (Android 13+) · `targetSdk = 36` · `compileSdk = 36` · `v1.0.0 (Build 26112920)`
* **핵심 기술 스택**: Jetpack Compose Material 3, ML Kit GenAI Prompt API (Gemini Nano On-Device), Health Connect `1.1.0` (`READ_SLEEP`/`READ_STEPS`), Firebase BOM `35.3.0` (Auth/Firestore/FCM/Functions), Google Play Billing `9.2.1` (`SUBS`), Play Integrity `1.4.0`, Credential Manager `1.6.0`
* **비의료 고지**: *IrisFit은 건강한 화면 휴식 습관 형성을 돕는 웰니스 소프트웨어이며 의료기기가 아닙니다. 질병이나 안과 질환의 진단, 치료, 예방 목적으로 사용할 수 없습니다.*

> [!WARNING]
> **비즈니스 모델 정렬 필요 (ASO/정책 결정 사항)**:
> - **현행 코드 & `PRIVACY_POLICY.md`**: 광고 0% + **90일 카드 없는 무료 웰컴 체험** + **Google Play 월간/연간 개인 정기구독** (`irisfit_pro_monthly`, `irisfit_pro_yearly`, PBL `9.2.1`).
> - **`.ai-roles/role-aso.md` & `role-policy.md`**: 선결제 유료 앱(Paid App / 1회 결제 평생 소장, 인앱 구독 0원)으로 기재.
> - 출시 전 최종 수익화 모델(선결제 유료 앱 vs Freemium 월/연간 구독)을 확정하고 스토어/정책/결제 코드를 단일 기준으로 통일해야 합니다.

---

## 🧭 2. 중앙 마스터 문서 인덱스 (Master Documentation Hub)

| 구분 | 문서명 | 주요 내용 및 역할 |
| :--- | :--- | :--- |
| **요구사항 현황 (SSOT)** | **[Product_Requirements_Status.md](Product_Requirements_Status.md)** | 전수 코드 감사 기반 탭·화면·팝업·카드·서비스별 구현 상태(`[x]`/`[~]`/`[!]`/`[ ]`), 데드 코드 목록, 우선순위별 결함 원장 |
| **아키텍처 & 데이터 흐름** | **[Architecture_Data_Flow.md](Architecture_Data_Flow.md)** | `production`/`main`/`debug`/`release` 소스셋 구조, 배터리·Health Connect·Firebase·Billing 데이터 파이프라인 |
| **출시 & QA 체크리스트** | **[Release_QA_Checklist.md](Release_QA_Checklist.md)** | 단위 테스트, 정적 분석, 릴리스 경계(`verifyReleaseBoundary`), 16KB ELF 정렬, 실기기 수동 QA 매트릭스 |
| **개발 플레이북** | **[IRIS_FIT_PLAYBOOK.md](IRIS_FIT_PLAYBOOK.md)** | `IrisComponents` 디자인 시스템, Compose 지연 읽기 성능 최적화, 6개 국어 다국어 원칙 |
| **개인정보처리방침** | **[PRIVACY_POLICY.md](PRIVACY_POLICY.md)** | 한/영 개인정보처리방침 (로컬 온디바이스 처리 + 선택적 Firebase 응원 + Play 정기구독 기준) |
| **ASO & 스토어 초안** | **[.ai-roles/role-aso.md](.ai-roles/role-aso.md)** · **[STORE_LISTING_DRAFT.md](docs/STORE_LISTING_DRAFT.md)** · **[PLAY_CONSOLE_DECLARATIONS_DRAFT.md](docs/PLAY_CONSOLE_DECLARATIONS_DRAFT.md)** | Google Play 스토어 카피, 스크린샷 훅, 데이터 보안/건강 앱 선언 초안 |

---

## 📱 3. 탭 · 화면 · 팝업 · 카드 단위 상세 설계서 인덱스 (`docs/design/*.md`)

모든 상세 설계서는 **화면 설계 · 데이터 설계 · 기능 설계 · 현행 코드 감사 결함** 4대 구성으로 최신화되었습니다.

### 🧱 코어 앱 쉘 & 네비게이션 (Core Shell)
* **[코어 앱 쉘, 네비게이션 & 적응형 레이아웃 상세 설계서](docs/design/core_navigation_and_adaptive_shell_spec.md)** (`DES-CORE-NAV-01`)
  - `MainActivity`, `MainScreen` 5탭 적응형(`NavigationBar` / `NavigationRail`), 딥링크/푸시 라우팅, `AppFontScaleManager`, 데드 `OnboardingScreen`.
* **[폴더블·S시리즈 일관 Look & Feel 적응형 UX 개선 상세 설계서](docs/design/adaptive_foldable_ux_spec.md)** (`DES-UI-ADAPTIVE-01`)
  - 확정 기획: 1열 `520.dp` 가운데 정렬, 좌측 `NavigationRail` 유지, 실측 폭 기반 3단계 버튼 적응형(짧은 문구→`12.sp` 축소[확대 글꼴 비축소]→2줄 안전망), 하단 흐림+`▼ 더 보기` 스크롤 단서, 전 12개 화면/시트/팝업 적용.

### 🏠 홈 탭 (Home Tab)
* **[홈 탭 대시보드 & 눈 건강 배터리 엔진 상세 설계서](docs/design/home_tab_eye_battery_spec.md)** (`DES-TAB-HOME-01`)
  - `HomeTab`, `EyePedometerCard`(수평 게이지·실시간 자세·3액션 타일·인라인 Health Connect), `RestHistoryCard`(48슬롯 타임라인·Pro AI 24h 리포트 팝업·이메일 전송), 인라인 7일 회복 리듬, 피로 경고 시작 팝업, 30초 가이드 휴식 모달, `EyeBatteryEngine` 정밀 수식(`85/65/45` 임계치, 앱 카테고리/야간 배율, 자세 가감 델타, 시간순 회복 `+12%/+20%`).

### 🏋️ 훈련 탭 (Eye Gym & Vision Assessment Tab)
* **[눈동자 훈련 탭 종합 상세 설계서](docs/design/eye_gym_tab_comprehensive_spec.md)** (`DES-TAB-GYM-01`)
  - `GymTab`(`GymAndExamTab`), 1탭 스마트 맞춤 처방 5분기 로직, 자가 점검 카드(`EyeCheckHistoryStore`), 원근/시선 카드, `GoalAchievementCard`(10단계 목표), `CompletionRepository`(`guided_sessions_v1.txt`), `GuidedSession` & `EndSignalPlayer`.
* **[Vision 2.0 4대 자가점검, 40cm 명료도 팝업 & 안구 운동 게임 상세 설계서](docs/design/vision_assessment_and_3d_gym_games_spec.md)** (`DES-GAME-VISION-3D-01`)
  - `EyeExamScreen`(4대 검사 + `CameraXLiveView` 릴리스 차단 이슈), `SmartDistanceEyeCheckDialog`(AI 코치 전용 7단계 란돌트 C), `EyeGymGameScreen`(4종 모드·L1~L3·20/40/60s·`IrisChimePlayer`), `SmoothPursuitGameScreen` + `SatelliteOrbitCanvas`(2D 정밀 레티클 & 4종 궤도 수식), Debug/Release `SmartCameraDistanceProvider`.

### ❄️ 응원 탭 (Snowflake Cheer Tab)
* **[눈송이 응원 탭 메인 & 3D 눈사람 게이미피케이션 상세 설계서](docs/design/snowflake_cheer_tab.md)** (`DES-TAB-CHEER-01`)
  - `CheerTab`, `Snowman3DInteractiveCanvas`(12지신 3D 턴테이블 + `SnowmanSoundManager`), Stage 0~5 블라인드 박스, 일일 `+2` 성장 상한, 습관 개봉 관문, `SnowmanGalleryManager`(7일 동결 유예·★1~3 업그레이드), 3×4 도감 진열장 & 360° 정밀 감상 팝업.
* **[내 프로필 & 화면 설정 공통 팝업 상세 설계서](docs/design/profile_settings_dialog.md)** (`DES-POPUP-PROFILE-01`)
  - `IrisQuickProfileDialog`(5섹션: 인라인 닉네임, No.00+12종 아바타 Starter-3 규칙, 1-Tap 글씨 크기, 6종 컬러톤, 알림음 채널 설정).
* **[응원 보내기 · 받은 응원 수신함 & Firebase 백엔드 파이프라인 상세 설계서](docs/design/send_cheer_bottom_sheet.md)** (`DES-SHEET-SEND-CHEER-01`)
  - `CheerTab` 보내기/수신함 바텀시트, `GlobalCheerManager`(10s 쿨다운·2슬롯·7일 TTL 대기큐), `FirebaseCheerRepository` vs `firestore.rules` & `functions/index.js` 계약 불일치 6건 전수 분석.

### 👑 Pro 라운지 탭 & 결제 (Pro Lounge & Billing)
* **[Pro 라운지 탭 4단 레이아웃 종합 상세 설계서](docs/design/pro_lounge_tab_comprehensive_spec.md)** (`DES-TAB-PRO-01`)
  - 4단 레이아웃, `EntitlementManager` 기능 게이트, `PlanStatusBadge`, 데드 패밀리/무결성 코드 인벤토리.
* **[구독 페이월 & Google Play Billing 결제 파이프라인 상세 설계서](docs/design/paywall_and_billing_spec.md)** (`DES-POPUP-PAYWALL-01`)
  - `PaywallScreen`, `BillingManager`(PBL `9.2.1`, `irisfit_pro_monthly`/`irisfit_pro_yearly`), 90일 웰컴 체험 분리 고지, 구매 복원.
* **[AI 코치 '루미' PRO VIP 카드 & 외출 모드 프리뷰 팝업 상세 설계서](docs/design/ai_coach_lumi_vip_card.md)** (`DES-CARD-PRO-VIP-01`)
* **[루미 프렌즈 갤러리 3D 캐러셀 카드 상세 설계서](docs/design/lumi_friends_3d_gallery.md)** (`DES-CARD-PRO-GALLERY-01`)
* **[IrisFit 앱 아이콘 모음 (Sanctuary) 상세 설계서](docs/design/irisfit_app_icon_sanctuary.md)** (`DES-CARD-PRO-ICONS-01`)

### ⚙️ 설정 탭, AI 코치 루미 & 관리자 (Settings, AI & Admin)
* **[설정 탭, 케어 알림, 테마, 다국어 & 데이터 관리 상세 설계서](docs/design/settings_tab_and_voice_persona_spec.md)** (`DES-TAB-SETTINGS-01`)
  - `SettingsTab` 4섹션, `CareReminderSettings`/`CareReminderScheduler`(20/40/60분·3시간대), `ColorToneDialog`, 6개 국어 `AppLocalization`(71개 키 누락 현황), 전체 로컬 데이터 파기.
* **[AI 눈 코치 루미 채팅 · 음성(TTS/STT) · 액션 라우터 v3.0 상세 설계서](docs/design/ai_coach_lumi_v3.md)** (`DES-AI-COACH-V3`)
  - `AiCoachBottomSheet`, `ChatBubbleItem`, `LumiAvatarCanvas`, `LumiActionRouter`(14종 6개국어 명령), `GeminiNanoCoachManager`(응급 증상 가드레일·로컬 폴백·보관기간), `IrisVoiceManager`, `AiResponseReportDialog`.
* **[관리자 모드 컨트롤 타워 v2.0 상세 설계서](docs/design/admin_control_tower_v2.md)** (`DES-ADMIN-CONTROL-TOWER-02`)
  - `AdminManager`(`BuildConfig.DEBUG`·SHA-256·5회 10분 잠금), `AdminControlTowerDialog` 3카세트, `AdminDebugPanel`. *(구 `admin_mode_reset.md`, `ai_coach_lumi_and_admin_v2.md` 통합 대체)*

### 🧩 위젯, 오버레이 & 시스템 연동 (System Services)
* **[홈 화면 위젯, 눈먼지 외출 모드 오버레이 & 인앱 플로팅 독 상세 설계서](docs/design/widgets_and_overlay_service_spec.md)** (`DES-SYS-WIDGET-OVERLAY-01`)
  - 유일 등록 위젯 `IrisFitWidget1Provider`(`800×380` 캔버스), `IrisBuddyOverlayService`(21개 앱 감지·민감 앱 제외·20초 미니 휴식), `IrisBuddyFloatingView`, `LumiOutingTileService`.
* **[시스템 브로드캐스트 수신기, 부팅 복원 & 빌드 릴리스 경계 상세 설계서](docs/design/system_integrations_and_outing_restore_spec.md)** (`DES-SYS-INTEGRATION-01`)
  - `IrisOutingRestoreReceiver`, `CheerNotificationDeleteReceiver`, `CareReminderReceiver`, `ProcessStartReminderRecovery`, `VerifyReleaseBoundary` / `VerifyNativeAlignment`.

---

## 👥 4. 역할별 AI 페르소나 & Git/4단계 추적 규칙

1. **AI 역할 정의서 (`.ai-roles/`)**:
   - **ASO / 총괄 Lead** (`role-aso.md`) · **수석 아키텍트** (`role-archi.md`) · **시니어 개발자** (`role-dev.md`, `role-dev-b.md`) · **시니어 QA & 릴리스 매니저** (`role-qa.md`) · **보안 & Play 정책 감사** (`role-policy.md`).
2. **Git 브랜치 & 커밋 규칙**:
   - **`master` 브랜치 직접 개발/커밋 엄격 금지** → 항상 `feature/<기능명>` 브랜치 생성 후 기능/모듈 단위로 커밋을 쪼개어 `commit & push`.
3. **4단계 표준 추적 체계 (4-Step Traceability)**:
   ```mermaid
   flowchart LR
       Step1["📄 1단계<br/>상세 설계서 갱신<br/>(docs/design/*.md)"] --> Step2["🏗️ 2단계<br/>코드 구현 & 주석<br/>(app/src/...)"]
       Step2 --> Step3["🔍 3단계<br/>QA·보안·빌드 검증<br/>(Unit/UI/Boundary)"]
       Step3 --> Step4["📦 4단계<br/>최종 패키지 검수<br/>(Feature Commit & Push)"]
   ```

---

## 🚨 5. 전수 감사 핵심 발견 요약 (즉시 수정 권고 Top 10)

상세 목록은 **[Product_Requirements_Status.md §3](Product_Requirements_Status.md)** 참조.
1. **[BUILD BLOCKER]** `IrisComponents.kt:191` 미커밋 변경 중 파일 중간 `import` 삽입 컴파일 오류.
2. **[RELEASE BLOCKER]** `EyeExamScreen.kt`가 Debug 전용 `CameraXLiveView`를 직접 참조하여 Release 빌드 컴파일 실패.
3. **[RELEASE BLOCKER]** `app/src/main/AndroidManifest.xml:18`에 `CAMERA` 권한 잔존 → `verifyReleaseBoundary` 무조건 실패.
4. **[CRITICAL BACKEND]** `FirebaseCheerRepository.kt`와 `firestore.rules` / `functions/index.js` 간 6대 계약 불일치(`#tagCode`, `status="sent"` vs `"pending"`, `delete` 금지, `cheer_reactions` 문서 ID/필드, FCM 토큰 `take(128)` 절삭 vs FID).
5. **[CRITICAL LOGIC]** `EyeExamScreen.kt` 란돌트 C 시력 검사 채점 미구현(항상 `1.3/1.1` 고정) + 좌/우안 스왑 버그.
6. **[CRITICAL UI]** `ProLoungeTab.kt` 1단 멤버십 배너가 `planType`을 무시하고 유료/만료 사용자 모두에게 `"웰컴 체험 중"` 하드코딩 표출.
7. **[HIGH UX]** `IrisVoiceManager.speak()`가 매 발화마다 기기 하드웨어 `STREAM_MUSIC` 볼륨을 85%로 강제 덮어쓰기.
8. **[HIGH UX]** `AiCoachBottomSheet.executeDirectLaunch(ShowLiveBriefing)`가 브리핑 출력 전 시트를 닫아버려 브리핑 미노출.
9. **[HIGH I18N]** `AppLocalization{Ja,Es,Zh,Fr}.kt` 71개 키 누락 + `GymTab`/`ProLoungeTab`/`RestHistoryCard`/`WellnessHome`/`EyeExamScreen` 다수 한국어 하드코딩.
10. **[HIGH POLICY/DATA]** `UsageAccessDisclosureDialog` 미호출, `WellnessHome` Health Connect 권한 요청 데드 코드, `IrisQuickProfileDialog` 닉네임 `iris_global_cheer_prefs` 미저장, 비즈니스 모델(유료 앱 vs 정기구독) 문서 불일치.
