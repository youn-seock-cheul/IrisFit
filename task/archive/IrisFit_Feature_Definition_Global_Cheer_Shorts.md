# 📄 IrisFit 기능 정의서 (Feature Definition) — FEAT-CHEER-01
## 무료 회원 전용 글로벌 익명 응원 & 9:16 유튜브 쇼츠 바이럴 공유

- **문서 ID**: `FEAT-CHEER-01`
- **작성자**: 🎨 ASO 마케팅 전문가 ([`role-aso.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-aso.md)) & 💻 시니어 Android 개발자 ([`role-dev.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/.ai-roles/role-dev.md))
- **작성일**: 2026-11-20
- **추적 문서**: 
  - 진입점: [`Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/Walkthrough.md)
  - 상위 로드맵: [`task/IrisFit_PM_User_Walkthrough.md`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/task/IrisFit_PM_User_Walkthrough.md)

---

## 1. 기능 개요 (Overview)
무료 유저의 참여 유도와 바이럴 유입(Viral Loop)을 극대화하기 위해, **[글로벌 익명 응원 릴레이]**와 **[9:16 유튜브 쇼츠 바이럴 인증]**을 홈 화면에 **[기본 무료]**로 구현한다.

---

## 2. 핵심 구현 및 명세 (Key Specifications)

### 1) 글로벌 익명 응원 릴레이 (`GlobalCheerManager.kt`)
- **익명 매칭**: 배터리 20% 이하 무작위 유저 1명 매칭 (국가 깃발, 배터리 %, 상단 배지 노출)
- **원탭 3종 다국어 템플릿**: `👀 10초 휴식`, `⚡ 에너지 20%`, `☕ 따뜻한 차`
- **스마트 스팸 방지**: 하루 최대 3회 제한, 야간 차단(22시~08시), 핑퐁 제어

### 2) 9:16 유튜브 쇼츠 인증 & 바이럴 공유 (`ShortsRemixShareManager.kt`)
- **세로형 9:16 애니메이션 카드**: 🪫 방전 ➔ 🔋 완충 모션 생성
- **유튜브 쇼츠 & 딥링크 공유**: 시스템 공유 팝업 호출 및 딥링크/해시태그 자동 복사
  `#EyeBattery #RechargeYourEyes #EyeCareChallenge https://play.google.com/store/apps/details?id=com.eyeoverlay.app`

### 3) 홈 화면 대시보드 카드 연동 ([`GlobalCheerCard.kt`](file:///C:/Users/youns/AndroidStudioProjects/IrisFit_LabA/app/src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt))
- 홈 화면에 무료 전용 릴레이 카드를 상시 탑재하여 원탭 응원 및 9:16 쇼츠 공유 지원.

---

## 3. 검증 내역 (Verification Lineage)
- **JVM 단위 테스트**: 121개 테스트 100% 통과 (`./gradlew testDebugUnitTest`)
- **Release 빌드 경계 검증**: `./gradlew verifyReleaseBoundary` 통과
- **실기기 배포**: Galaxy S23 (`SM-S916N`) 배포 및 홈 화면 릴레이 카드 표시 확인 완료
