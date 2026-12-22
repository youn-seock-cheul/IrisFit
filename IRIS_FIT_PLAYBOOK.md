# 👁️✨ IrisFit Project Playbook (개발·QA·PM 및 AI 에이전트 가이드)

본 문서는 IrisFit 프로젝트의 UI/UX 일관성, 렌더링 성능, 다국어 처리 및 협업 품질을 동일하게 유지하기 위한 **최고 수준의 개발 표준 가이드라인(Playbook)**입니다.
모든 개발자, QA, PM, 그리고 본 프로젝트에 투입되는 **AI 에이전트**는 코드를 작성하거나 기획/테스트하기 전 반드시 이 문서를 숙지하고 준수해야 합니다.

---

## 👨‍💻 1. 개발자 & AI 에이전트 개발 가이드 (Dev & AI Guidelines)

### A. UX/UI 디자인 시스템 규칙 (IrisComponents)
하드코딩된 UI 디자인을 엄격히 금지하며, 반드시 `IrisComponents.kt`에 정의된 규격을 사용합니다.
1. **카드 레이아웃 (`IrisCard`)**: 
   - `CardShape`는 **20.dp**로 통일되어 있습니다. 기본 `Card` 대신 반드시 `IrisCard`를 사용하세요.
   - 카드 헤더는 텍스트 대신 `IrisCardHeader(icon, title, subtitle)`를 사용하여 시각적 위계를 맞춥니다.
2. **버튼 규격 (`IrisPrimaryButton`, `IrisTonalButton`)**: 
   - 모든 주요 버튼은 높이 **46.dp**, 둥글기 **14.dp**(`ButtonShape`)로 통일됩니다. 
   - 커스텀 버튼이 필요하더라도 해당 `Shape`과 `Height` 규격을 반드시 준수하세요.
3. **색상 및 테마**: 
   - `Color(0xFF...)`와 같은 하드코딩 색상은 금지합니다.
   - 반드시 `MaterialTheme.colorScheme` (예: `primary`, `surfaceVariant`, `secondaryContainer`)을 사용하여 다크모드/컬러톤 동적 변경에 100% 대응하세요.

### B. Compose 렌더링 성능 최적화 (Performance)
1. **지연 읽기 (Deferred Reading) 필수**: 
   - 3D 궤도(위성), 파동, 애니메이션(`Animatable`) 등 프레임 단위로 변하는 State(`angle`, `scale` 등)는 컴포저블의 파라미터로 직접 넘기지 말고 **람다 `() -> Float` 형태**로 넘기세요. (상위 뷰의 Recomposition을 차단하고 Canvas의 Draw 페이즈만 업데이트하기 위함)
2. **List 성능 방어 (`LazyColumn`, `LazyVerticalGrid`)**: 
   - 리스트 렌더링 시 반드시 고유한 식별자 `key = { it.id }`를 제공하여 불필요한 전체 재렌더링을 방지하세요.
3. **파일 비대화 방지 (Max 250 lines)**: 
   - 단일 UI 컴포넌트 파일이 300줄을 초과하면, 다이얼로그나 개별 카드 컴포넌트로 파일을 즉시 분할(Modularize)하세요.

### C. 다국어 로컬라이징 (AppLocalization)
1. **하드코딩 스트링 금지**: UI에 노출되는 모든 텍스트는 `sessionModel.tr("키값")` 또는 `AppLocalization.get("lang", "키값")`을 사용하세요.
2. **6개 국어 동기화**: 새로운 키를 추가할 경우, 반드시 아래 6개 파일에 **동일한 Key**로 빠짐없이 추가해야 합니다.
   - `AppLocalizationKo.kt` (한국어)
   - `AppLocalizationEn.kt` (영어)
   - `AppLocalizationJa.kt` (일본어)
   - `AppLocalizationEs.kt` (스페인어)
   - `AppLocalizationFr.kt` (프랑스어)
   - `AppLocalizationZh.kt` (중국어)

### D. 전 화면 표준 UX 패턴 (IrisFit Standard UX Rules)
모든 화면·팝업·훈련 플로우는 아래 5대 표준 패턴을 필수 준수합니다:
1. **Zero-Scroll 즉시 실행 (Time-to-First-Action)**: 핵심 선택지와 시작(`CTA`) 버튼이 첫 화면에 스크롤 없이 바로 보여야 하며, `"▼ 더 보기"` 오버레이에 시작 버튼이 가려지지 않아야 합니다.
2. **점진적 정보 공개 (`(?)` 툴팁)**: 장황한 원리·의학 설명은 본문에 늘어놓지 않고 **`(?)` 아이콘 툴팁 다이얼로그**로 분리하여 원하는 사용자만 열람합니다.
3. **2×2 4분면 비주얼 선택 카드**: 4종 모드 선택 시 작은 상단 칩 대신 아이콘·제목·핵심 효과·추천/잠금 배지가 포함된 **2×2 4분면 카드**를 사용합니다.
4. **3계층 리포트 & 기술용어/한영 혼재 금지**: 분석 리포트는 **한 줄 요약 + 3종 KPI 지표 + 3줄 핵심 불릿**으로 구성하며, 내부 기술명(`Gemini Nano` 등)·프롬프트 태그(`[Status]` 등)·영문 혼재를 절대 노출하지 않습니다.
5. **무장식 훈련 캔버스 & 3종 퀵 스위처**: 실행(`PLAYING`) 중에는 상단 스위처/부가 UI를 숨겨 안구 집중을 유지하고, 준비/완료(`READY`/`FINISHED`) 상태에서는 `자가점검 ↔ 원근조절 ↔ 시선추적` 간 1탭 이동을 제공합니다.
6. **유료/프리미엄 가치 원칙 ("돈이 아깝지 않은 품질")**: 사용자가 유료 결제 가치를 체감할 수 있도록 모든 화면에서 **① 군더더기 없는 마감 완성도 ② 쉬운 설명력·표현력(기술용어·한영 혼재·오탈자 제로) ③ 직관적 흐름(UX)**을 최우선 기준으로 검증합니다.

---

## 🕵️‍♀️ 2. QA 테스트 가이드 (QA Testing Guidelines)

QA 엔지니어는 기능이 작동하는지 뿐만 아니라 아래의 품질 지표를 중점적으로 테스트해야 합니다.

1. **Jank(버벅임) 및 프레임 드랍 테스트 (성능 QA)**
   - `EyeGymGameScreen`, `SmoothPursuitGameScreen` 등 Canvas 애니메이션이 60fps로 부드럽게 동작하는지 확인합니다.
   - Android Studio의 **Layout Inspector**를 켜고 애니메이션 작동 중 상위 레이아웃의 `Recomposition Count`가 불필요하게 올라가지 않는지 확인합니다.
2. **디자인 시스템 정합성 QA**
   - 새롭게 추가된 화면의 버튼 크기(46.dp), 카드 모서리 반경(20.dp)이 기존 화면(`HomeTab`, `CheerTab`)과 이질감이 없는지 검수합니다.
   - 다크 모드(Dark Theme)로 전환했을 때 글자가 안 보이거나 깨지는 하드코딩 색상이 없는지 체크합니다.
3. **다국어 누락 검수 (Localization QA)**
   - 언어 설정을 `영어`, `일본어`, `스페인어`로 변경 후, 번역되지 않은 키값(`"cheer_card_title"` 형태의 원시 텍스트)이 화면에 노출되는지 확인합니다.
4. **회귀 테스트 (Regression Test)**
   - 앱 내 모든 유닛 테스트(`:app:testDebugUnitTest`)가 100% 통과(현재 115개)하는지 CI/CD 파이프라인에서 체크합니다.

---

## 👔 3. 총괄 PM의 개발 지시 가이드 (PM Directive Guidelines)

PM이 개발자나 AI 에이전트에게 새로운 기능 개발이나 수정을 지시할 때는 다음의 정보를 포함하면 **단번에 완벽한 품질의 결과물**을 얻을 수 있습니다.

**[개발 지시서(Prompt) 작성 템플릿]**
> **1. 목표 (Goal)**: (예: 신규 '수면 안대 모드' 화면 추가)
> **2. 참조 컴포넌트 (Reference)**: 반드시 `IrisComponents.kt`의 `IrisCard`, `IrisPrimaryButton`을 활용해 UI를 구성할 것. 색상은 `MaterialTheme.colorScheme.tertiaryContainer` 계열을 사용할 것.
> **3. 성능 요구사항**: 타이머가 들어가는 경우 Recomposition이 발생하지 않도록 람다(Deferred State)를 사용할 것.
> **4. 다국어**: 신규 텍스트 5개는 하드코딩하지 말고 6개 `AppLocalization*.kt` 파일에 모두 등록할 것.
> **5. 무결성 조건**: 기존 `GuidedSessionViewModel`의 핵심 비즈니스 로직(건강 데이터 연동 등)은 절대 수정하지 말 것. 테스트 코드 전수 통과 확인 후 보고할 것.

---

## 🤖 4. 미래의 AI 에이전트를 위한 시스템 프롬프트 (For Future AIs)

새로운 AI가 본 프로젝트에 투입될 경우, PM은 첫 대화에 아래 프롬프트를 입력해 주세요.
> "너는 지금부터 IrisFit 프로젝트의 수석 아키텍트야. 코드를 작성하거나 수정하기 전에 반드시 프로젝트 루트에 있는 `IRIS_FIT_PLAYBOOK.md`를 `read_file`로 읽고, 그 안의 UI/UX 디자인 시스템(`IrisComponents`), 성능 최적화 원칙, 다국어 처리 규칙을 100% 준수해서 답변해줘."

### D. 색상 시스템 및 테마 표준 (Color System)
IrisFit은 사용자 개인화(커스텀 컬러 톤)와 다크모드를 100% 지원하는 동적 디자인 시스템을 갖추고 있습니다. 따라서 특정 헥사(Hex) 코드를 하드코딩하여 UI를 꾸미는 것을 **절대 금지**합니다.

#### 기본 컬러 속성 매핑 규칙
모든 UI 컴포넌트의 배경(background)과 글자색(color/tint)은 아래의 `MaterialTheme.colorScheme` 속성을 사용해야 합니다:

- `surface`: 기본 카드의 배경색 (`IrisCard`의 기본값). 화이트(라이트모드) 또는 어두운 회색(다크모드)으로 표현됩니다.
- `surfaceVariant`: 약간의 음영이 들어간 보조 배경색. 리스트 아이템, 서브 섹션, 비활성화된 영역의 배경으로 사용합니다.
- `primary`: 앱의 주조색. 강조되는 버튼(예: `IrisPrimaryButton`), 진행 상태바(Progress), 메인 타이틀, 체크 표시(✓) 등에 사용합니다.
- `primaryContainer`: `primary` 색상 계열이지만 눈이 편안한 밝고 옅은 틴트 배경색. 선택된 아이템의 배경, 아이콘 박스 배경 등에 사용합니다.
- `outlineVariant`: 카드나 버튼의 테두리(Border)에 사용되는 은은한 라인 색상입니다.
- `onSurface` / `onSurfaceVariant`: 일반적인 본문 텍스트, 설명글(Subtext)의 색상입니다.

#### 컬러톤 연동 및 다크모드 무결성
IrisFit의 `Theme.kt`에는 WHITE, GREEN, BLUE, LAVENDER, PEACH, GRAY 등 6가지 컬러 톤이 정의되어 있으며, 유저가 설정에서 변경 시 전체 앱이 동적으로 실시간 변경됩니다. 위에서 언급한 시스템 컬러셋(`primary`, `primaryContainer`, `surface` 등)으로 UI를 작성해야만 이 테마 전환과 다크모드가 충돌 없이 아름답게 적용됩니다.
