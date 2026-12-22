# IrisFit 중앙 가이드 (IrisFit Master Central Walkthrough)

본 문서는 **IrisFit (아이리스핏)** 프로젝트의 중앙 컨트롤 가이드(Single Source of Truth - SSOT)입니다.  
프로젝트의 비전, 탭별/화면별 상세 설계서 마스터 인덱스, 기능 구현 현황, 시스템 아키텍처, 역할별(ASO, 아키텍트, 개발자, QA, 보안/정책) 검증 기준 및 개발 규칙으로 연결되는 중앙 탐색 허브 역할을 수행합니다.

---

## 📌 1. 앱 핵심 개요 & 프리미엄 가치 (Core Philosophy)

* **앱 이름**: IrisFit (아이리스핏)
* **비즈니스 모델**: **유료 앱 (Paid App / 1회 결제 평생 소장)**
* **핵심 차별화 가치 (USP)**:
  1. **광고 0% / 추가 구독료 0원**: 월간/년간 구독 피로감 없는 단일 결제 라이프타임 혜택.
  2. **100% 온디바이스 AI 코칭**: 구글 Gemini Nano 온디바이스 AI 기반 24시간 개인 맞춤형 피로 리포트 및 코칭 (서버 유출 제로).
  3. **실시간 눈 건강 배터리 (Eye Health Battery)**: 화면 사용시간 + 자이로/가속도 센서(자세) + 명암/거리 연동 피로도 4단계 시각화.
  4. **3D 행성/위성 궤도 안구 운동 (Smooth Pursuit & Focus Shift)**: 3D 위성 궤도를 본뜬 눈동자 근육 이완 및 원근 조절 안구 체조.
  5. **선택형 Health Connect 연동**: 수면 시간 및 일간 활동 데이터를 반영하는 스마트 피로 회복 알고리즘.
  6. **10종 동적 앱 아이콘 & 홈 화면 배터리 위젯**: 스트릭 달성 시 변신하는 10가지 듀오링고 스타일 아이콘과 실시간 위젯.

---

## 🧭 2. 중앙 마스터 문서 인덱스 (Master Documentation Hub)

| 구분 | 주요 문서명 | 주요 내용 및 목적 |
| :--- | :--- | :--- |
| **요구사항 현황** | **[Product_Requirements_Status.md](Product_Requirements_Status.md)** | 탭별/카드별/팝업별 전수 기능 구현 상태, 사용 기술, 특이사항 및 상세 설계 연결 |
| **아키텍처 설계** | **[Architecture_Data_Flow.md](Architecture_Data_Flow.md)** | MVVM 모듈화 구조, Local-First Firestore 비동기 동기화, Health Connect 파이프라인 |
| **품질 & QA 검증** | **[Release_QA_Checklist.md](Release_QA_Checklist.md)** | PR 머지 및 배포 전 자동화/수동 테스트 매트릭스, 24시간 화면 사용 10종 시나리오 |
| **개발 플레이북** | **[IRIS_FIT_PLAYBOOK.md](IRIS_FIT_PLAYBOOK.md)** | UI 컴포넌트(`IrisCard` 등) 규칙, 6개 국어 다국어 원칙, 렌더링 성능 최적화 가이드 |
| **개인정보 정책** | **[PRIVACY_POLICY.md](PRIVACY_POLICY.md)** | 100% 온디바이스 로컬 처리 원칙 및 소셜 응원 기능 보안 정책 명시 |
| **ASO & 마케팅** | **[.ai-roles/role-aso.md](.ai-roles/role-aso.md)** | Google Play 유료 앱 스토어 등록정보(제목, 설명, 7종 스크린샷 훅 문구) 및 전환율 최적화 |
| **콘솔 배포 초안** | **[STORE_LISTING_DRAFT.md](docs/STORE_LISTING_DRAFT.md)** | Google Play 콘솔 스토어 등록 정보 및 릴리스 노트 다국어 초안 |

---

## 📱 3. 탭 / 화면 / 팝업 / 카드 단위 상세 설계서 인덱스 (Detailed Design Docs)

각 화면이나 카드, 팝업 단위의 세부 비즈니스 로직, 데이터 모델, UI 인터랙션은 아래 **상세 설계서 (`docs/design/*.md`)**에서 관리됩니다.

### 🏠 홈 탭 (Home Tab)
* **[눈 건강 배터리 & 홈 탭 대시보드 상세 설계서](docs/design/home_tab_eye_battery_spec.md)**  
  - 4단계 눈 배터리 수식 (15분당 -1% 감쇄, 자세 가중치 4종), Health Connect(수면/걸음) 연동 회복 지수, 24시간 타임라인 캔버스, Gemini Nano 24h AI 심층 리포트 팝업 및 이메일 내보내기, 7일 회복 리듬 카드.

### 🏋️ 훈련 탭 (Eye Gym & Vision Assessment Tab)
* **[눈동자 훈련 탭 종합 상세 설계서](docs/design/eye_gym_tab_comprehensive_spec.md)**  
  - 1탭 스마트 맞춤 처방 스트립, 4대 자가 점검 카드, 원근 조절 및 시선 추적 훈련 진입/복귀 네비게이션.
* **[Vision 2.0 4대 검진 & 3D 안구 운동 상세 설계서](docs/design/vision_assessment_and_3d_gym_games_spec.md)**  
  - 란돌트 C/방사형/3D 큐브/저대비 4대 자가 진단, CameraX 스마트 40cm 거리 측정 및 캘리브레이션, 3D 위성 궤도(Smooth Pursuit) 및 원근 조절(Focus Shift) 미니게임.

### ❄️ 응원 탭 (Snowflake Cheer Tab)
* **[눈송이 응원 탭 메인 & 게이미피케이션 상세 설계서](docs/design/snowflake_cheer_tab.md)**  
  - 3D 눈사람 360도 인터랙티브 캔버스, 12종 3D 조디악 컬렉션, 블라인드 박스 성장 단계(Stage 0~5), 10초 쿨다운, 응원 인박스.
* **[내 프로필 이름 설정 팝업 상세 설계서](docs/design/profile_settings_dialog.md)**  
  - Display Name 모델(레거시 #태그 완전 삭제), Google 계정 연동 및 실시간 동기화, 안드로이드 시스템 알림음 이동.
* **[따뜻한 응원 보내기 바텀시트 상세 설계서](docs/design/send_cheer_bottom_sheet.md)**  
  - 닉네임 검색 버튼 검증, 라디오 카드 스타일 응원 프리셋, Firestore 직접 전송 & FCM 푸시, 딥링크 발송, 알림 지우기 DB 자동 삭제.

### 👑 Pro 라운지 탭 (Pro Lounge Tab)
* **[Pro 라운지 탭 4단 레이아웃 종합 상세 설계서](docs/design/pro_lounge_tab_comprehensive_spec.md)**  
  - 1단 멤버십 패스 배너(Google Play Billing 및 패밀리 공유), 2단 루미 VIP 카드, 3단 루미 프렌즈 3D 캐러셀, 4단 dynamic 앱 아이콘.
* **[AI 코치 '루미' PRO VIP 프로모션 카드 상세 설계서](docs/design/ai_coach_lumi_vip_card.md)**  
  - VIP 럭셔리 그라데이션 카운터, 외출 모드 오버레이 런처, 1:1 AI 대화 숏컷.
* **[루미 프렌즈 갤러리 3D 캐러셀 상세 설계서](docs/design/lumi_friends_3d_gallery.md)**  
  - 12종 조디악 3D 아트토이 가로 슬라이딩 Coverflow, 360도 회전 3D 캔버스, 해금/잠금 상태.
* **[IrisFit 앱 아이콘 모음 (Sanctuary) 상세 설계서](docs/design/irisfit_app_icon_sanctuary.md)**  
  - 10종 다이내믹 앱 아이콘 런처 동적 스위칭 (`DynamicIconManager`).

### ⚙️ 설정 탭 & AI 음성 (Settings & Everyday AI)
* **[설정 탭 & 루미 AI 음성/페르소나 상세 설계서](docs/design/settings_tab_and_voice_persona_spec.md)**  
  - 권한/데이터 파기, 루미 4종 페르소나 및 음성(TTS/STT), 물리 음량 연동 Mute, 블루라이트 나이트 필터 (`BlueLightFilterService`).
* **[관리자 모드 컨트롤 타워 v2 상세 설계서](docs/design/admin_control_tower_v2.md)**  
  - QA 테스트 모드, Gemini Nano 프롬프트 오버라이드, 눈 배터리 강제 주입, 응원 카운트 리셋.

### 🤖 AI 대화 인터페이스 (AI Coach Interface)
* **[AI 눈 코치 루미 채팅 & 음성 인터랙션 v3.0 상세 설계서](docs/design/ai_coach_lumi_v3.md)**  
  - 상단 물음표(`?`) 1-Tap 가이드, 9대 기능 3x3 컴팩트 그리드, 2단계 무중단 화면 이동, 6개 국어 STT/TTS, 오프닝 음성 재호출 방어.

### 🧩 시스템 서비스, 백그라운드 & 위젯 (System Integrations)
* **[외출 모드 자동 복원 수신기 상세 설계서](docs/design/system_integrations_and_outing_restore_spec.md)**  
  - `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` 수신 시 사용자 외출 모드 상태 자동 복원.
* **[홈 위젯 & 오버레이 시스템 서비스 상세 설계서](docs/design/widgets_and_overlay_service_spec.md)**  
  - 홈 화면 실시간 눈 배터리 위젯 (`IrisFitWidgetProvider`), 화면 위에 떠있는 눈먼지 루미 뷰 (`IrisBuddyOverlayService`), Quick Tile (`LumiOutingTileService`), 유튜브 감지 접근성 서비스 (`YouTubeDetectionAccessibilityService`).

---

## 👥 4. 역할별 담당 업무 & AI 에이전트 페르소나 (AI Roles)

IrisFit 개발 프로세스는 `.ai-roles/` 디렉토리의 역할 정의서에 따라 세분화되어 진행됩니다:

1. **📢 ASO & 제품 관리 (ASO / PM)** (`.ai-roles/role-aso.md`):
   - 유료 앱 스토어 전환율 최적화, 1회 구매 평생 소장 가치 전달, 스토어 등록정보 작성 및 4단계 추적 체계 총괄.
2. **🏗️ 소프트웨어 아키텍트 (Architect)** (`.ai-roles/role-archi.md`):
   - MVVM 모듈화 구조 설계, StateFlow/Repository 단일 진실 공급원(SSOT) 관리, 메모리/CPU 성능 모니터링.
3. **💻 코어 개발자 (Developer)** (`.ai-roles/role-dev.md` & `role-dev-b.md`):
   - Jetpack Compose UI 구현, CameraX / ML Kit 연동, Firebase Firestore & Google Play Billing 파이프라인 빌드.
4. **🔍 QA & 품질 검증 (QA Specialist)** (`.ai-roles/role-qa.md`):
   - 24시간 피로도 시뮬레이션, 6개 국어 RTL/다국어 검증, 기기 다변화(S24, Foldable, Tablet) 레이아웃 테스팅.
5. **🛡️ 보안 & 정책 감사 (Policy & Security)** (`.ai-roles/role-policy.md`):
   - 100% 온디바이스 개인정보 보호 검증, Google Play 정책 준수(의료기기 미해당 고지 포함), Credential Manager 보안 연동.

---

## 🔄 5. 4단계 표준 추적 체계 (4-Step Standard Traceability System)

모든 신규 기능 추가 및 기존 기능 수정 시 다음 4단계를 무조건 준수합니다:

```mermaid
flowchart LR
    Step1["📄 1단계<br/>상세 설계서 작성<br/>(docs/design/*.md)"] --> Step2["🏗️ 2단계<br/>개발 코드 & 주석<br/>(app/src/...)"]
    Step2 --> Step3["🔍 3단계<br/>QA 검증 리포트<br/>(24h 시뮬레이션)"]
    Step3 --> Step4["📦 4단계<br/>ASO/PM 최종 패키지 검수<br/>(Git Feature Commit & Push)"]
```

1. **📄 1단계 (상세 설계서)**: 비즈니스 로직, 수식, UI 규격을 `docs/design/*.md`에 상세히 정의.
2. **🏗️ 2단계 (개발 문서 및 코드)**: 설계서를 기준으로 개발 진행 및 코드 주석/아키텍처 가이드 명시.
3. **🔍 3단계 (QA 검증 시뮬레이션)**: 시나리오 기반 검증 및 6개 국어/다양한 해상도 기기 테스트 수행.
4. **📦 4단계 (최종 패키지 검수 & Git Commit)**: `feature/` 브랜치에 기능별로 쪼개어 커밋 및 푸시.
