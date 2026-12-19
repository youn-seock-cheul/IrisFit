# [PM 통합 개발 계획서] IrisFit Lumi AI Coach & 눈 훈련 통합 경험 개선 (Master Plan)

- **작성일**: 2026-12-13
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **목적**: Lumi AI 대화, 캐릭터 디자인, TTS 음성, 원근·시선 추적 훈련의 4대 영역 통합 경험(Integrated UX) 설계 및 최소 수선 범위 정의
- **기준 커밋**: `4c8e406fb3a46165d56518fb9e25c4a823994eec` (READ ONLY 100% 보존)
- **문서 위치**: `task/pm/IrisFit_Lumi_Integrated_Experience_Plan.md`

---

## 1. 현행 시스템 구현 실측 진단 (READ ONLY)

### ① 영역 1: AI Coach 대화 엔진 (`GeminiNanoCoachManager.kt`)
- **현 상태**: 온디바이스 Gemini Nano(`Generation.getClient()`) 우선 시도 후, 지원되지 않는 기기(예: S23+ 디버그 빌드)에서는 `Smart Local AI Persona Engine`으로 Fallback 동작함.
- **개선 지점**: 매 응답 서두에 "안녕하세요!", "코치로서 안내해 드려요." 같은 정형화된 서두 어구가 무조건 붙어 대화가 딱딱함. 질문 키워드와 피로 점수를 반영한 자연스러운 구어체("해요체") 대화 템플릿으로 정돈 필요.

### ② 영역 2: Lumi 캐릭터 디자인 & 채팅 UI (`LumiAvatarCanvas.kt`, `AiCoachBottomSheet.kt`)
- **현 상태**:
  - `LumiAvatarCanvas.kt` (225~250행)에 안경 림/다리/반사 드로잉 코드가 강제 적용되어 캐릭터 인상이 어색함.
  - `AiCoachBottomSheet.kt` (132행)의 `ModalBottomSheet`에 `.fillMaxHeight(0.85f).imePadding()`가 중복 적용되어 하단 내비게이션 바 위쪽에 과도한 빈 공간 발생.
- **개선 지점**:
  - 안경 제거(`isWearingGlasses = false`) 및 눈 반짝임/동공/볼터치 비례 미세 조정으로 세련되고 똑똑한 인상 구현.
  - `ModalBottomSheet` modifier 패딩 정돈으로 하단 내비게이션 바로 위까지 대화창 확장 및 IME 키보드 연동 최적화.

### ③ 영역 3: 음성 및 TTS 엔진 (`IrisVoiceManager.kt`, `SettingsTab.kt`)
- **현 상태**: Android `TextToSpeech` API를 사용하며, 여성 음성 2종("friendly", "calm")의 Pitch/Rate 조절만 지원함.
- **개선 지점**:
  - 신규 남성 음성 2종 추가:
    - **Male Voice A (차분한 중저음)**: `calm_male` (Pitch = 0.82f, Rate = 0.92f + 남성 보이스 프로필 `gender=male` 바인딩).
    - **Male Voice B (밝은 중음)**: `friendly_male` (Pitch = 0.95f, Rate = 1.05f + 남성 보이스 프로필 바인딩).
  - 설정 화면(`SettingsTab.kt`)에 음성 선택 라디오 버튼 및 미리듣기("안녕하세요! 루미입니다.") 버튼 탑재, `PreferencesManager` 영구 저장.

### ④ 영역 4: 눈 훈련 코칭 경험 (`EyeGymGameScreen.kt`, `SmoothPursuitGameScreen.kt`)
- **현 상태**: 훈련 진행 중 음성 안내가 없으며, 시선 추적(Smooth Pursuit) 화면의 시각 효과가 다소 장난스러움.
- **개선 지점**:
  - **원근 조절 (Focus & Shift)**: 기존 2색 보완 대비 유지를 바탕으로, 훈련 시작/중간 초점 이동("가까운 곳을 바라보세요")/종료 시 Lumi 코칭 음성 통합.
  - **시선 추적 (Smooth Pursuit)**: 장난스러운 행성 아이콘 대신 전문적인 정밀 기하학 원형 궤도로 그래픽 고도화 + 부드러운 시작/방향 전환 코칭 음성 통합.

---

## 2. 통합 사용자 경험 (Unified UX) 매핑 구조

```
[유저 앱 실행]
    │
    ├─► [1. 메인 / 웰니스 홈] ──► 3D Lumi 플로팅 아바타 (안경 없는 세련된 민트 디자인)
    │                                  │ (클릭 시)
    ├─► [2. AI Coach 대화창] ◄──────────┘ 자연스러운 구어체 대화 + 선택한 음성(남성 A/B, 여성) 재생
    │
    ├─► [3. 원근 조절 훈련] ──► 2색 시각적 대비 + Lumi 음성 코칭 ("가까이", "멀리")
    │
    └─► [4. 시선 추적 훈련] ──► 정밀 원형 궤도 그래픽 + Lumi 음성 코칭 ("부드럽게 따라오세요")
```

---

## 3. 영역별 최소 수선 및 구현 수용 계획 (Action Plan)

| 순서 | 영역 | 주요 수정 파일 | 최소 수선 계획 |
|:---:|---|---|---|
| **1** | **채팅 UI 패딩** | `AiCoachBottomSheet.kt` | `ModalBottomSheet` imePadding 중복 제거, 입력창 하단 내비게이션 바에 자연스럽게 밀착 |
| **2** | **Lumi 디자인** | `LumiAvatarCanvas.kt` | 안경 오버레이 제거, 동공 하이라이트/볼터치 수식 조정으로 세련된 지적 인상 구현 |
| **3** | **AI 대화 품질** | `GeminiNanoCoachManager.kt`<br>`AppLocalizationKo.kt` | 매 대화마다 반복되는 "안녕하세요!" 인사 제거, 구어체 질의응답 및 다국어 템플릿 정돈 |
| **4** | **남성 TTS 2종** | `IrisVoiceManager.kt`<br>`SettingsTab.kt` | 남성 음성 A(중저음)/B(밝은중음) 추가, 미리듣기 및 설정 저장 인터페이스 구현 |
| **5** | **눈 훈련 코칭** | `EyeGymGameScreen.kt`<br>`SmoothPursuitGameScreen.kt` | 원근 조절 및 시선 추적 훈련 시작/진행/완료 시 Lumi 음성 가이드 통합 |

---

## 4. 작업 및 이력 보존 선언

- **기준 커밋**: `4c8e406fb3a46165d56518fb9e25c4a823994eec` (보존 🟢)
- **작업 원칙**: 기존 소스 및 미커밋 변경 사항 100% 보존. `git restore/reset/clean/checkout` 일절 금지.
- **대기 상태**: 본 통합 구현 계획서 제출 후, PM님의 명시적 **"통합 구현 수선 착수 승인"**을 대기하겠습니다. 감사드립니다.
