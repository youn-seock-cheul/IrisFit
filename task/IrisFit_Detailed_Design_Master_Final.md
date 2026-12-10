# [DES-IRISFIT-MASTER-FINAL] IrisFit v2.0 AI 눈 코치 & 멤버십 마스터 고도화 상세 설계서

## 1. 개요
본 문서는 유료 구독 전환율 극대화와 감성적 완성도 제고를 위해 기획된 IrisFit v2.0 마스터 지시서(DES-IRISFIT-MASTER-FINAL)의 상세 설계 및 구현 방안을 정의합니다. 
주요 기능으로 AI 눈 코치 ‘루미(Lumi)’ 풀 패키지, 3단계 멤버십 정책 및 UI, 관리자 QA 시뮬레이터 고도화를 포함합니다.

## 2. 모듈 분할 및 구조 (REFACTOR-UI-01 원칙 준수)
모든 UI 컴포넌트는 단일 파일 250라인 이하의 모듈로 분할하여 작성 및 유지보수합니다.

### 2.1 AI 눈 코치 '루미' (Lumi) 모듈
- **`LumiAvatarCanvas.kt`**: 3D 클레이 질감, 동적 비율(22~25%), 스마트 안경 탈부착 렌더링, 다중 표정/제스처 구현.
- **`IrisBuddyFloatingView.kt`**: 책상 거치 물리 센서 감지, 30초 점진적 성장 애니메이션, 드래그 제스처 래핑 컴포넌트.
- **`LumiVoiceWakeUpManager.kt`**: 안드로이드 `SpeechRecognizer` 기반 백그라운드/유휴 음성 호출 감지 엔진.
- **`GeminiNanoCoachManager.kt`**: Gemini Nano AI 추론 텍스트 생성 및 행동 태그(`[ACTION:XXX]`) 파싱 파이프라인.

### 2.2 3단계 멤버십 UI 모듈
- **`MembershipStatusBadge.kt`**: 상단 헤더 및 라운지에 노출되는 4대 상태 배지(무료, 90일 체험, 유료 호스트, 유료 동반자).
- **`PlanType.kt` / `EntitlementManager.kt`**: 3단계 구독 플랜 수명주기, 권한 분기, 동반자 초대 및 그룹 해체 비즈니스 로직 처리.

### 2.3 관리자 QA 시뮬레이터 모듈
- **`AdminDebugPanel.kt`**: 멤버십 강제 전환 스위치, 15% 배터리 상태 시뮬레이션, 수신 눈송이 큐 보호 및 초기화 도구.
- **`GlobalCheerManager.kt`**: 대기 큐 및 수신함 관리, `isRead` 즉각 업데이트를 통한 중복 발송 차단 보강.

## 3. 기능 상세 구현 방안

### 3.1 AI 눈 코치 '루미' 3D 강아지 조형 및 인터랙션
*   **30초 성장 연출**: `Animatable`을 사용해 0~30초간 scale 및 모양 변형 애니메이션 적용 (눈 알갱이 -> 귀 솟음 -> 눈/코/입 완성). `SnowmanSoundManager` 연동 (시작음, 완료음). 터치 시 `snapTo(1f)`로 100% 스킵.
*   **3D 질감**: `LumiAvatarCanvas` 내 `RadialGradient` 및 `DropShadow` 속성 조정 (검은 테두리 제거 100%).
*   **물리 센서 반응**: `SmartDevicePoseDetector` (가속도/자이로)와 연동. `FLAT`/`FACE_DOWN` 시 상태를 `SLEEPING` 혹은 `HIDE`(은신) 모션으로 매핑, `HAND_HELD_ACTIVE` 전환 시 `POP_UP` 모션 연결.
*   **음성 기상**: `LumiVoiceWakeUpManager` 활성화 시 "루미야" 등 트리거 감지 ➔ 바텀 시트 열림 ➔ `IrisVoiceManager` 응답.
*   **Gemini Nano 태그 연동**: 응답 문장 앞단의 `[ACTION:XXX]` 태그 파싱 ➔ `LumiState` 업데이트 ➔ 즉각적인 표정 변화 및 애니메이션 렌더링.

### 3.2 3단계 멤버십 정책 & 4대 상태 배지
*   `PlanType`: `FREE`, `FREE_TRIAL`, `FAMILY_HOST`, `FAMILY_MEMBER`.
*   상태 전환(환불/승격 등) 시 Host/Member 여부에 따라 `EntitlementManager`가 그룹 해체 및 권한 회수 이벤트를 발생시키도록 설계.
*   `MembershipStatusBadge` 내 Material Design `Icons.Rounded` 전용 사용 (이모지 0건 규정 준수). (아이콘: `LockOpen`, `HourglassTop`, `WorkspacePremium`, `Group`).

### 3.3 관리자 QA 및 무결성 제어
*   `AdminDebugPanel`에서 라디오 버튼 및 슬라이더를 통해 모든 `PlanType` 및 체험일/동반자 수를 강제 Mocking 가능하게 구현.
*   수신함(Pending Queue) 적재 시 `GlobalCheerManager.clearPendingQueueAndInbox`로 원자적 Clear 지원 및 클라우드(Firestore) `isRead = true` 업데이트로 중복/과거 메시지 재수신 완벽 차단.
*   "젤다" 등의 테스트 계정 샌드박스 격리 (하드코딩 제거 및 로컬 프로필 이름 동기화 구조로 원상 복구 완료).

## 4. 유닛 테스트 및 QA (B 개발자 - Watcher 관점)
*   **테스트 대상**:
    - `LumiAvatarCanvas` 렌더링 파라미터 무결성
    - `GlobalCheerManager` 수신 큐 사이즈 한도 및 `isRead` 갱신
    - `EntitlementManager` 권한 변경(Host <-> Member <-> Free)에 따른 상태 변이 정확성
*   **기준치**: 단위 테스트(`testDebugUnitTest`) 100% 통과, UI 프레임 드랍 방지, 메모리 릭 발생 0%.
*   **다국어 (AppLocalization)**: 한국어, 영어, 일본어, 중국어, 스페인어, 프랑스어 총 6개 국어 '해요체' 통일 여부 점검. (이모지 0건)
