# 🏗️ IrisFit 개발 구조서 (Architecture & Code Structure) — ARCH-SUB-01
## 넷플릭스형 1:N 공유 구독 & 90일 Pro 무료체험 개발 구조 및 소스 매핑

- **문서 ID**: `ARCH-SUB-01`
- **작성자**: 💻 시니어 Android 개발자 ([`role-dev.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-dev.md))
- **작성일**: 2026-11-20
- **추적 문서**: 
  - 진입점: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
  - 상위 기능 정의: [`task/IrisFit_Feature_Definition_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Feature_Definition_Shared_Subscription.md)
  - 상위 상세 설계: [`task/IrisFit_Detailed_Design_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Detailed_Design_Shared_Subscription.md)

---

## 1. 프로젝트 클래스 및 소스 파일 매핑 (Source Code Mapping)

```text
com.example.myapplication
├── data/
│   ├── model/
│   │   └── FamilySubscriptionModels.kt       [PlanType, SubscriptionStatus, GroupActionResult]
│   └── FamilySubscriptionManager.kt           [StateFlow, 6자리 난수 코드, SharedPreferences, RTDN 강등]
├── ui/
│   ├── MainScreen.kt                          [5탭 내비게이션, ProSubscriptionTab, PlanStatusBadge]
│   ├── FamilySubscriptionDialog.kt            [방장 코드 공유 & 멤버 6자리 코드 입력 창]
│   ├── PaywallScreen.kt                       [Pro 4대 혜택 & 기본기능 평생무료 안심 결제 창]
│   └── CompanionGroupScreen.kt                [동반자 그룹 관리]
├── session/
│   └── AppLocalization.kt                     [4개 다국어 nav_pro 문자열 매핑]
└── test/
    └── FamilySubscriptionManagerTest.kt       [단위 테스트]
```

---

## 2. 주요 클래스 인터페이스 정의 (Key Interfaces & Data Contracts)

### 1) 데이터 모델 (`FamilySubscriptionModels.kt`)
```kotlin
enum class PlanType { FREE, TRIAL, HOST, FAMILY_MEMBER }

data class SubscriptionStatus(
    val planType: PlanType = PlanType.FREE,
    val isProUnlocked: Boolean = false,
    val inviteCode: String? = null,
    val maxMembers: Int = 4,
    val currentMembers: Int = 1,
    val memberEmails: List<String> = emptyList(),
    val expiryTimestamp: Long = 0L,
    val isTrialActive: Boolean = false,
    val trialDaysRemaining: Int = 0
)
```

### 2) 백엔드 데이터베이스 스키마 (PostgreSQL)
```sql
CREATE TABLE subscription_groups (
    group_id VARCHAR(64) PRIMARY KEY,
    host_user_id VARCHAR(64) NOT NULL,
    invite_code VARCHAR(6) UNIQUE NOT NULL,
    max_members INT NOT NULL DEFAULT 4,
    current_members INT NOT NULL DEFAULT 1,
    subscription_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
```

---

## 3. 단위 테스트 및 무결성 검증 체계 (Test Lineage)

- **JVM 단위 테스트**: `FamilySubscriptionManagerTest.kt`, `EntitlementManagerTest.kt` 포함 **121개 테스트 100% 통과 (`./gradlew testDebugUnitTest`)**
- **Release 빌드 경계 검증**: `./gradlew verifyReleaseBoundary` 통과 (카메라/오버레이 SDK 완전 배제)
- **16 KB Native Alignment**: `./gradlew verifyReleaseBundleNativeAlignment` 통과

---

## 4. 상호 추적성 (Traceability Matrix)
- **Walkthrough**: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
- **기능 정의서**: [`task/IrisFit_Feature_Definition_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Feature_Definition_Shared_Subscription.md)
- **상세 설계서**: [`task/IrisFit_Detailed_Design_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Detailed_Design_Shared_Subscription.md)
