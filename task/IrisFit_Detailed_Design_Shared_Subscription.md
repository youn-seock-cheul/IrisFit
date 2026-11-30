# 📐 IrisFit 상세 설계서 (Detailed Design) — DES-SUB-01
## 넷플릭스형 1:N 공유 구독 & 90일 Pro 무료체험 상세 설계

- **문서 ID**: `DES-SUB-01`
- **작성자**: 💻 시니어 Android 개발자 ([`role-dev.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-dev.md)) & 🛡️ QA 엔지니어 ([`role-qa.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-qa.md))
- **작성일**: 2026-11-20
- **추적 문서**: 
  - 진입점: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
  - 상위 기능 정의: [`task/IrisFit_Feature_Definition_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Feature_Definition_Shared_Subscription.md)
  - 하위 개발 구조: [`task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md)

---

## 1. 구독 상태 머신 (Subscription State Machine)

```mermaid
stateDiagram-v2
    [*] --> FREE_TRIAL: 신규 앱 설치 (90일 체험 시작)
    
    state FREE_TRIAL {
        [*] --> TrialActive: 설치 후 90일 이내
        TrialActive --> TrialExpired: 90일 지남
    }

    FREE_TRIAL --> HOST: Google Play $4/월 결제 (방장)
    FREE_TRIAL --> FAMILY_MEMBER: 6자리 초대 코드 입력 (멤버)
    
    TrialExpired --> FREE: 기본기능 평생무료 전환 (Pro 잠금)
    
    FREE --> HOST: Google Play $4/월 결제 (방장)
    FREE --> FAMILY_MEMBER: 6자리 초대 코드 입력 (멤버)

    HOST --> FREE: 방장 구독 해지/만료 (RTDN 알림)
    FAMILY_MEMBER --> FREE: 방장 구독 만료로 그룹 해산 (RTDN 알림)
```

---

## 2. 모듈별 상세 명세 (Module Details)

### 1) 6자리 초대 코드 생성 및 검증 알고리즘
- **코드 형식**: 6자리 대문자 알파벳 및 숫자 조합 (예: `8F3K9A`)
- **오인 방지 규칙**: 헷갈리기 쉬운 문자 (`I`, `O`, `0`, `1`) 제외 집합(`ABCDEFGHJKLMNPQRSTUVWXYZ23456789`) 사용
- **난수 생성기**: `java.security.SecureRandom` 기반 암호학적 안전 난수 생성

### 2) 90일 설치 체험 기간 계산식
- 최초 설치 시각(`firstInstallTime`) 저장
- `NINETY_DAYS_MS = 90L * 24 * 60 * 60 * 1000L` (7,776,000,000 ms)
- `daysRemaining = ((NINETY_DAYS_MS - elapsed) / 86400000L)`

### 3) 엣지 케이스 및 예외 방어 (Defensive Design)
- **오프라인 상태 (Offline Grace Period)**: 로컬 `SharedPreferences`에 직전 유효 구독 및 체험 상태를 암호화하여 보관, 네트워크 단절 시에도 기존 권한 유지.
- **방장 결제 환불/구독 해지 (RTDN)**: Google Play Developer API 및 RTDN Cloud Pub/Sub Webhook 수신 시 소속 멤버 3명 전원 `FREE`로 일괄 안전 강등.
- **가족 정원 초과 예방**: 동반자 4명째 입력 시 `GroupActionResult.Error("가족 그룹 정원(4명)이 가득 찼습니다")` 내보냄.

---

## 3. UI 및 인터랙션 상세 명세

| 화면 / 컴포넌트 | 상태 | 표시 텍스트 & 아이콘 | 클릭 동작 |
|---|---|---|---|
| **PlanStatusBadge** | `HOST` | `Pro 방장 👑` (골드 테마) | Paywall / 구독 관리 창 열기 |
| **PlanStatusBadge** | `FAMILY_MEMBER` | `Pro 멤버 👥` (블루 테마) | 동반자 그룹 정보 창 열기 |
| **PlanStatusBadge** | `FREE_TRIAL` | `Pro 90일 체험 D-N` (에메랄드) | Paywall / 구독 혜택 창 열기 |
| **PlanStatusBadge** | `FREE` | `기본 평생무료 🔒` (그레이) | Paywall / 구독 신청 창 열기 |
| **ProSubscriptionTab** | 전체 | Pro 4대 혜택 & 1:4 동반자 공유 | 결제 및 6자리 코드 입력 |
| **PaywallScreen** | 전체 | "기본 기능 평생 무료" 고지 | $4/월 결제 연동 |

---

## 4. 상호 추적성 (Traceability Matrix)
- **Walkthrough**: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
- **기능 정의서**: [`task/IrisFit_Feature_Definition_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Feature_Definition_Shared_Subscription.md)
- **개발 구조서**: [`task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md)
