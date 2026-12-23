# IrisFit 중앙 가이드 (IrisFit Master Central Walkthrough)

본 문서는 **IrisFit (아이리스핏)** 프로젝트의 **중앙 컨트롤 가이드(Single Source of Truth — SSOT)**입니다.  
프로젝트 개요, 8개 고정 슬롯 상세 설계서 인덱스, 기능 구현 현황, 시스템 아키텍처, 역할별 운영 원칙, 그리고 전수 코드 감사 결함 원장을 연결합니다.

---

## 📌 1. 앱 핵심 개요 & 빌드 사양 (Core Specs)

* **앱 이름**: IrisFit (아이리스핏)
* **패키지 / 네임스페이스**: `applicationId = "com.irisfit.app"` / `namespace = "com.example.myapplication"`
* **타깃 SDK / 버전**: `minSdk = 33` (Android 13+) · `targetSdk = 36` · `compileSdk = 36` · `v1.0.0 (Build 26112920)`
* **핵심 기술 스택**: Jetpack Compose Material 3, ML Kit GenAI Prompt API (Gemini Nano On-Device), Health Connect `1.1.0` (`READ_SLEEP`/`READ_STEPS`), Firebase BOM `35.3.0` (Auth/Firestore/FCM/Functions), Google Play Billing `9.2.1` (`SUBS`), Play Integrity `1.4.0`, Credential Manager `1.6.0`
* **비의료 고지**: *IrisFit은 건강한 화면 휴식 습관 형성을 돕는 웰니스 소프트웨어이며 의료기기가 아닙니다. 질병이나 안과 질환의 진단, 치료, 예방 목적으로 사용할 수 없습니다.*

> [!NOTE]
> **비즈니스 모델 최종 확정 ([billing.md](billing.md))**:
> - **광고 0% · 무료/유료 기능 경계 폐지(전 기능 단일 구독)** + **신규 회원 60일 무료 체험 Offer(월 $2 자동 전환)** + **기존 회원 연간 $12 변경(`ReplacementMode.DEFERRED`)** (Google Play Billing `9.2.1`, 단일 구독 `irisfit_pro` 하위 `monthly`/`yearly` Base Plan, Play RTDN + `subscriptionsv2.get` 검증, 만료 D-30·15·7~1일 전 연장 결제 사전 알림).

---

## 🧭 2. 중앙 마스터 문서 인덱스 (Master Documentation Hub)

| 구분 | 문서명 | 주요 내용 및 역할 |
| :--- | :--- | :--- |
| **요구사항 현황 (SSOT)** | **[Product_Requirements_Status.md](Product_Requirements_Status.md)** | 전수 코드 감사 기반 탭·화면·팝업·카드·서비스별 구현 상태(`[x]`/`[~]`/`[!]`/`[ ]`), 데드 코드 목록, 우선순위별 결함 원장 |
| **유료화·운영 정책서** | **[billing.md](billing.md)** | 60일 무료 체험($2/월), 연간 $12(`DEFERRED`), 전면 구독 게이트, RTDN 검증, D-30..D-1 알림, AI/이메일 정책 및 기술 검토 결과 |
| **아키텍처 & 데이터 흐름** | **[Architecture_Data_Flow.md](Architecture_Data_Flow.md)** | `production`/`main`/`debug`/`release` 소스셋 구조, 배터리·Health Connect·Firebase·Billing 데이터 파이프라인 |
| **출시 & QA 체크리스트** | **[Release_QA_Checklist.md](Release_QA_Checklist.md)** | 단위 테스트, 정적 분석, 릴리스 경계(`verifyReleaseBoundary`), 16KB ELF 정렬, 실기기 수동 QA 매트릭스 |
| **개발 플레이북** | **[IRIS_FIT_PLAYBOOK.md](IRIS_FIT_PLAYBOOK.md)** | `IrisComponents` 디자인 시스템, Compose 지연 읽기 성능 최적화, 6개 국어 다국어 원칙 |
| **개인정보처리방침** | **[PRIVACY_POLICY.md](PRIVACY_POLICY.md)** | 한/영 개인정보처리방침 (로컬 온디바이스 처리 + 선택적 Firebase 응원 + Play 정기구독 기준) |
| **ASO & 스토어 초안** | **[.ai-roles/role-aso.md](.ai-roles/role-aso.md)** · **[STORE_LISTING_DRAFT.md](docs/STORE_LISTING_DRAFT.md)** · **[PLAY_CONSOLE_DECLARATIONS_DRAFT.md](docs/PLAY_CONSOLE_DECLARATIONS_DRAFT.md)** | Google Play 스토어 카피, 스크린샷 훅, 데이터 보안/건강 앱 선언 초안 |

---

## 📱 3. 8개 고정 슬롯 상세 설계서 인덱스 (`docs/design/01~08_*.md`)

> [!IMPORTANT]
> **Living Spec 단일 파일 원칙 (문서 증식 방지)**:
> `docs/design/`에는 아래 **8개의 고정 슬롯 파일만** 유지합니다. 신규 기능 추가·UI 개편·버전 업그레이드 시 `_v2`/`_v3`/작업별 새 `.md` 파일을 생성하지 않고, **해당 도메인 파일을 직접 갱신(In-place Update)**합니다. 과거 이력은 Git이 관리합니다.

| 슬롯 | 상세 설계서 | 담당 범위 |
| :-: | :--- | :--- |
| **01** | **[01_core_and_design_system.md](docs/design/01_core_and_design_system.md)** | 코어 쉘(`MainActivity`, `MainScreen`), 5탭 적응형 레이아웃(`520.dp` 1열 + 좌측 레일), 3단계 버튼 적응형, 스크롤 단서, 딥링크 |
| **02** | **[02_home_tab.md](docs/design/02_home_tab.md)** | 홈 탭, 눈 건강 배터리 엔진(`85/65/45`·자세·Health Connect), 48슬롯 타임라인 & AI 리포트 팝업, 7일 회복 리듬, 30초 휴식 모달 |
| **03** | **[03_gym_and_vision.md](docs/design/03_gym_and_vision.md)** | 훈련 탭, 1탭 맞춤 처방, 10단계 목표 카드, Vision 2.0, 40cm 명료도 팝업, 원근 조절/시선 추적 게임, 완료 원장 |
| **04** | **[04_cheer_tab.md](docs/design/04_cheer_tab.md)** | 응원 탭, 3D 눈사람 블라인드 박스 & 12지신 도감, 전역 프로필 팝업(`IrisQuickProfileDialog`), 보내기/수신함 시트, Firebase |
| **05** | **[05_pro_and_billing.md](docs/design/05_pro_and_billing.md)** | Pro 라운지 4단(멤버십 배너·AI VIP 카드·3D 갤러리·10종 동적 아이콘), 구독 페이월, Play Billing `9.2.1`, 권한 게이트 |
| **06** | **[06_settings_and_admin.md](docs/design/06_settings_and_admin.md)** | 설정 탭 4섹션, 케어 알림(`20/40/60분`), 컬러톤 6종, 6개 국어 `AppLocalization`, 데이터 파기, Debug 관리자 타워 |
| **07** | **[07_ai_coach_lumi.md](docs/design/07_ai_coach_lumi.md)** | AI 눈 코치 루미 시트(`?` 3×3 가이드·2단계 이동), `LumiActionRouter` 14종 명령, Gemini Nano + 응급 가드레일, TTS/STT |
| **08** | **[08_widgets_and_system.md](docs/design/08_widgets_and_system.md)** | 홈 위젯(`IrisFitWidget1Provider`), 눈먼지 외출 오버레이, 인앱 플로팅 독, QS 타일, 시스템 수신기, `verifyReleaseBoundary` |

---

## 👥 4. 역할별 AI 페르소나 & Git / 4단계 추적 규칙

1. **AI 역할 정의서 (`.ai-roles/`)**: `role-aso.md` (ASO/총괄 Lead) · `role-archi.md` (수석 아키텍트) · `role-dev.md` & `role-dev-b.md` (시니어 개발자) · `role-qa.md` (시니어 QA/릴리스) · `role-policy.md` (보안/Play 정책).
2. **Git 브랜치 & 커밋 규칙**: **`master` 직접 개발/커밋 엄격 금지** → 항상 `feature/<기능명>` 브랜치에서 기능별 커밋으로 분할하여 `commit & push`.
3. **4단계 표준 추적 체계 (4-Step Traceability)**:
   ```mermaid
   flowchart LR
       Step1["📄 1단계<br/>고정 8개 설계서 중<br/>해당 파일 직접 갱신"] --> Step2["🏗️ 2단계<br/>코드 구현 & 주석<br/>(app/src/...)"]
       Step2 --> Step3["🔍 3단계<br/>QA·보안·빌드 검증<br/>(Unit/UI/Boundary)"]
       Step3 --> Step4["📦 4단계<br/>최종 패키지 검수<br/>(Feature Commit & Push)"]
   ```

---

## 🚨 5. 전수 감사 핵심 발견 요약 (즉시 수정 권고 Top 10 — 전 항목 해결 완료)

전체 20건 결함 원장은 **[Product_Requirements_Status.md §3](Product_Requirements_Status.md)** 참조.
1. ~~**[BUILD BLOCKER]** `IrisComponents.kt:191` 미커밋 변경 중 파일 중간 `import` 삽입 컴파일 오류.~~ *(해결 완료)*
2. ~~**[RELEASE BLOCKER]** `EyeExamScreen.kt`가 Debug 전용 `CameraXLiveView`를 직접 참조하여 Release 빌드 컴파일 실패.~~ *(해결 완료 — `SmartCameraDistancePreview` 전환 및 `compileReleaseKotlin` 통과)*
3. ~~**[RELEASE BLOCKER]** `app/src/main/AndroidManifest.xml:18`에 `CAMERA` 권한 잔존 → `verifyReleaseBoundary` 무조건 실패.~~ *(해결 완료 — `main` 매니페스트에서 제거 및 `verifyReleaseBoundary` 통과)*
4. ~~**[CRITICAL BACKEND]** `FirebaseCheerRepository.kt`와 `firestore.rules` / `functions/index.js` 간 6대 계약 불일치(`#tagCode`, `status="sent"` vs `"pending"`, `delete` 금지, `cheer_reactions` 문서 ID/필드, FCM 토큰 `take(128)` 절삭 vs FID).~~ *(해결 완료 — 클라이언트·규칙·Cloud Functions 6대 계약 일치)*
5. ~~**[CRITICAL LOGIC]** `EyeExamScreen.kt` 란돌트 C 시력 검사 채점 미구현(항상 `1.3/1.1` 고정) + 좌/우안 스왑 버그.~~ *(해결 완료 — 3회 시행 `2/3` 통과 기반 실제 시력 산출 및 좌/우안 매핑 복구)*
6. ~~**[CRITICAL UI]** `ProLoungeTab.kt` 1단 멤버십 배너가 `planType`을 무시하고 유료/만료 사용자 모두에게 `"웰컴 체험 중"` 하드코딩 표출.~~ *(해결 완료 — `PlanType`별 배지·타이틀·구독 CTA 분기 및 다국어 적용)*
7. ~~**[HIGH UX]** `IrisVoiceManager.speak()`가 매 발화마다 기기 하드웨어 `STREAM_MUSIC` 볼륨을 85%로 강제 덮어쓰기.~~ *(해결 완료 — 하드웨어 볼륨 덮어쓰기 제거, `KEY_PARAM_VOLUME` 사용)*
8. ~~**[HIGH UX]** `AiCoachBottomSheet.executeDirectLaunch(ShowLiveBriefing)`가 브리핑 출력 전 시트를 닫아버려 브리핑 미노출.~~ *(해결 완료 — 브리핑 실행 시 시트 유지 및 `executeAction(ShowLiveBriefing)` 연결)*
9. ~~**[HIGH I18N]** `AppLocalization{Ja,Es,Zh,Fr}.kt` 71개 키 누락~~ *(6개 국어 전체 키 정합성 복구 완료 — 단, `RestHistoryCard`/`WellnessHome`/`EyeExamScreen` 일부 한국어/영문 하드코딩은 P1 잔여 항목 관리)*
10. ~~**[HIGH POLICY/DATA]** `UsageAccessDisclosureDialog` 미호출, `WellnessHome` Health Connect 권한 요청 데드 코드, `IrisQuickProfileDialog` 닉네임 `iris_global_cheer_prefs` 미저장, 비즈니스 모델(유료 앱 vs 정기구독) 문서 불일치.~~ *(해결 완료 — 사전 고지·런처·프로필 동기화·역할 문서 단일화)*
