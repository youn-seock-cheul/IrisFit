# 📄 IrisFit 기능 정의서 (Feature Definition) — FEAT-SUB-01
## 넷플릭스형 1:N 공유 구독 & 90일 Pro 무료체험 시스템

- **문서 ID**: `FEAT-SUB-01`
- **작성자**: 📋 심사 정책 & 컴플라이언스 전문가 ([`role-policy.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-policy.md)) & 🎨 ASO 마케팅 카피라이터 ([`role-aso.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-aso.md))
- **작성일**: 2026-11-20
- **추적 문서**: 
  - 진입점: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
  - 상위 로드맵: [`task/IrisFit_PM_User_Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_PM_User_Walkthrough.md)
  - 하위 상세 설계: [`task/IrisFit_Detailed_Design_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Detailed_Design_Shared_Subscription.md)

---

## 1. 기능 개요 (Overview)
사용자 유입 장벽을 없애기 위해 기존 $1회 결제 선결제 유료 앱 모델에서 **"기본 기능 평생 무료 + Pro 전용 기능 90일 무료체험 + 넷플릭스형 1:4 동반자 공유($4/월)"** 구독 모델로 전환한다.

---

## 2. 핵심 유저 스토리 (User Stories)

1. **무료 사용자 (Free User)**:
   - "앱을 설치하고 90일이 지나도 눈 건강 배터리, 화면 사용 집계, 기본 눈 휴식 기능은 평생 비용 없이 무료로 이용하고 싶다."
2. **신규 사용자 (Trial User)**:
   - "설치 후 90일 동안 원근조절, 시선추적 3D, 헬스연동 등 모든 Pro 전용 기능을 부담 없이 무료로 체험하고 싶다."
3. **구독 방장 (Host)**:
   - "매달 $4/월을 결제하면 나뿐만 아니라 가족/연인 3명(총 4명)에게 6자리 초대 코드로 Pro 권한을 선물하고 싶다."
4. **구독 멤버 (Guest)**:
   - "방장이 전달해 준 6자리 초대 코드를 입력하면 별도 결제 없이 Pro 기능을 즉시 함께 이용하고 싶다."

---

## 3. 기능 요구사항 세부 명세 (Functional Requirements)

| 요구사항 ID | 기능 명칭 | 세부 내용 | 제공 플랜 범위 |
|---|---|---|---|
| `FR-01` | **기본 기능 평생 무료** | 눈 건강 배터리 계산, 화면 사용 통계, 기본 30초 눈 휴식, 기본 초록 색톤 | **전체 사용자 (평생 무료)** |
| `FR-02` | **Pro 90일 무료 체험** | 앱 설치 후 90일간 Pro 전용 4대 기능 제한 없이 전체 해제 | **신규 설치 사용자 (90일간)** |
| `FR-03` | **Pro 4대 전용 기능** | ① 원근 조절 훈련 ② 3D 위성 시선 추적 ③ 헬스 연동 ④ 4종 앱 색톤 | **Pro 회원 (Host / Guest / Trial)** |
| `FR-04` | **1:4 동반자 공유** | 방장 결제 시 6자리 초대 코드 발급, 최대 3명 멤버 합류 가능 (총 4명) | **HOST 결제자 & FAMILY_MEMBER** |
| `FR-05` | **자동 권한 회수 (RTDN)** | 방장 구독 해지/만료 시 소속 멤버 3명 전원 FREE 플랜으로 자동 강등 | **전체 공유 그룹** |
| `FR-06` | **투명한 UX 문구** | "기본 기능 평생 무료"와 "Pro 90일 무료체험"을 앱 전반에 명확히 표기 | **전체 UI 화면** |

---

## 4. 상호 추적성 (Traceability Matrix)
- **Walkthrough**: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
- **상세 설계서**: [`task/IrisFit_Detailed_Design_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Detailed_Design_Shared_Subscription.md)
- **개발 구조서**: [`task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_Architecture_Code_Structure_Shared_Subscription.md)
