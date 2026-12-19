# 📖 [IrisFit 2.0 PM 제출용] 1단계: 미매핑 레거시 파일 참조 관계 및 재활용 분류 보고서

> **문서 상태**: READ ONLY 1단계 이행 완료 및 PM 검토 제출본 (2단계 정비 착수 전 PM 승인 대기)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Phase_1_Unmapped_Files_Classification_Report_2026-12-06.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/이동/삭제/파일명 변경 금지, Gradle/빌드 설정 변경 금지, Git commit/push/stash/reset 금지 (100% READ ONLY)  

---

> **현행 기준 안내 — 2026-12-18:** 이 분류는 12/06 당시 파일 구성의 역사적 기록입니다. 당시 후속 단계의 비활성화·권한 제거 제안은 현재 기능 보존 결정으로 실행 대상이 아닙니다. 현재 소스 기준은 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)를 참조하십시오.

## 📌 1. 1단계 수행 목적 및 조사 방법

PM의 1단계 승인 지침에 따라, 기존 식별된 `src/main/java/` 아래 **미매핑 레거시 파일 7종**에 대하여 단지 Release 빌드 미포함이라는 이유만으로 임의 삭제하지 않고, **프로젝트 전체 참조 관계, 간접 의존성, 미사용 여부 및 향후 재활용/보존 가치를 전수 조사**하였습니다.

---

## 📌 2. 미매핑 레거시 파일 7종 전수 분류 매트릭스

| 번호 | 미매핑 파일 경로 | Gradle SourceSet & Release 포함 여부 | 프로젝트 전체 참조 관계 | 간접 의존성 및 미사용 여부 | [분류 결과] 재활용 가능성 및 보존 권고 |
|---|---|---|---|---|---|
| **1** | `src/main/java/com/example/myapplication/MainActivity.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `AUDIT_REPORT_KO.md`, `role-dev.md` 등 문서에서 레거시 구조로 참조됨 | `production/kotlin/MainActivity.kt`가 활성 진입점이므로 현재 릴리즈 빌드 미사용 | **[레거시 구조 참고용 보존]**: 초기 단일 Activity 아키텍처 이력을 증명하는 가치 있는 소스이므로 삭제 없이 `src/main/java/` 내 안전 보존 권고. |
| **2** | `src/main/java/com/example/myapplication/ui/AiCoachChatDialog.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `production/kotlin/ui/AiCoachChatDialog.kt` 및 `AiCoachBottomSheet.kt`로 대체됨 | 현재 프로덕션 렌더링 동선에서는 미사용 상태 | **[구형 기기 백업 UI 보존]**: `ModalBottomSheet`를 지원하지 않는 저사양/구형 OS 기기용 백업 다이얼로그로 높은 재활용 가치 보유. |
| **3** | `src/main/java/com/example/myapplication/ui/CalibrationScreen.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `PreferencesManager.saveCalibrationData()` 오프셋 연산 수식 내장 | `GazeTracker` 시선 추적 좌표 캘리브레이션 연산과 간접 연관 | **[시선 추적 QA/테스트 도구 보존]**: CameraX + ML Kit 시선 추적의 좌표 오프셋 검증을 위한 핵심 QA/디버그 도구로 재활용 가치 매우 높음. |
| **4** | `src/main/java/com/example/myapplication/ui/DynamicIconSelectorDialog.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `DynamicIconManager.kt` 10종 Activity Alias 스위칭 제어 | 10가지 동적 앱 아이콘 전환 로직과 간접 연관 | **[개발/QA 동적 아이콘 테스트 도구 보존]**: 10종 듀오링고 스타일 아이콘 수동 수위칭 검증용 내부 QA 다이얼로그로 활용 가능. |
| **5** | `src/main/java/com/example/myapplication/ui/PrivacyPolicyDialog.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `production/kotlin/ui/PrivacyPolicyDialog.kt`와 100% 동일 구조 | `production/kotlin` 버전에 활성 다이얼로그 존재 | **[레거시 약관 참고용 보존]**: 원본 UI 스냅샷 비교용 레거시 자산으로 소스 삭제 없이 보존 권고. |
| **6** | `src/main/java/com/example/myapplication/ui/WellnessHome.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `production/kotlin/ui/WellnessHome.kt`로 대치됨 | `production/kotlin` 버전에 M3 활성 홈 화면 존재 | **[레거시 메인 UI 참고용 보존]**: 원본 M3 레이아웃 비교용 레거시 스냅샷으로 소스 삭제 없이 보존 권고. |
| **7** | `src/main/java/com/example/myapplication/ui/YouTubeAccessibilityGuideDialog.kt` | Unmapped (build.gradle.kts 미지정) / Release APK DEX **미포함** | `YouTubeDetectionAccessibilityService.kt` (debug)와 연결됨 | 연구용 접근성 서비스 가이드 다이얼로그 | **[접근성 연구/가이드 도구 보존]**: 접근성 서비스 설정 우회 가이드 연구용 개발 자산으로 가치가 높으므로 보존 권고. |

* **1단계 검증 결론**: 상기 7개 미매핑 파일은 모두 Release APK/AAB에 포함되지 않는 미매핑 파일이지만, **단 1개의 소스 파일도 삭제하거나 이동하지 않고 개발/QA/연구 도구로 100% 보존 조치**합니다.

---

## 📌 3. SharedPreferences 데이터 보존 vs 복원 정확한 소명

PM의 추가 확인 지침에 따라 **일반 앱 업데이트 시 보존**과 **실제 별도 백업 복원 가능성**을 명확히 구분하여 소명합니다:

1. **일반 앱 업데이트 시 보존 (Standard OS Package Update Retention)**:
   - Android Package Manager 표준 동작에 따라, 앱 업데이트(`versionCode` 상향 덮어씌우기) 시 `/data/data/com.eyeoverlay.app/shared_prefs/` 폴더 내 9개 SharedPreferences `.xml` 파일은 **OS 레벨에서 100% 자동 유지 보존**됩니다.
2. **별도 백업 파일에서의 복원 (Manual XML File Restoration across Devices)**:
   - **[명확한 정정 및 명시]**: 일반 사용자 환경(Non-rooted / UI 내보내기 기능 없음)에서는 SharedPreferences `.xml` 파일을 사용자가 직접 추출하여 타 기기로 복원할 수 있는 **내장 인앱 복원 UI 기능이 현재 미구현(Unimplemented) 상태**입니다.
   - 따라서 일반 사용자 대상의 기기 간 수동 SharedPreferences 백업/복원은 **검증 완료된 기능으로 표현하지 않고 '미구현 상태'로 명시**합니다.

---

## 📌 4. 결론 및 1단계 완료 보고

1. **[미매핑 파일 7종 전수 보존]**: 7개 미매핑 파일에 대해 참조 관계, 간접 의존성, 재활용 가능성 조사를 완료하였으며, 소스 코드 수정·삭제·이동·파일명 변경 없이 **100% 안전 보존**합니다.
2. **[READ ONLY 대기 고지]**:
   - 본 1단계 완료 보고서를 PM 제출용으로 생성하였으며, **2단계(소셜 탭 비활성화, READ_CONTACTS 차단 등) 정비 작업 착수는 PM의 별도 실행 승인이 부여될 때까지 진행하지 않고 READ ONLY 대기**하겠습니다.
