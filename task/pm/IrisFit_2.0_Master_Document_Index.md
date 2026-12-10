# 🧭 IrisFit 2.0 메인 마스터 통합 문서 및 문서 추적 지도 (Master Document & Index)

> **문서 상태**: **PM 승인 완료 메인 마스터 문서** (IrisFit 2.0 최상위 통합 가이드)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Master_Document_Index.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **최상위 원칙**: 기존 사용자 데이터 100% 보존, READ ONLY 준수 및 4단계 표준 추적 체계 연결  

---

## 📌 1. 현재 프로젝트 상태 및 마스터 선언

IrisFit 프로젝트는 현재 **IrisFit 2.0 전수 감사 및 사전 영향 분석을 완료**하고, 사용자가 선택한 **A안 정책 기반 최종 상세 설계 승인을 획득**한 상태입니다.

- **현재 진행 단계**: **Eye Battery v2.0 구현 및 데이터 무결성 보완 PM 최종 승인 완료 (`구현 승인 완료`)**, **Google Play 출시 적합성 및 전체 앱 품질 검토 단계 진입**
- **Git 기준점**: HEAD 커밋 `d33d473f2904` (`fix: restore missing gym_focus_guide keys correctly`), 생성 예정 태그 `irisfit-2.0-baseline-v0`
- **작업 트리 보존**: Modified 19개 / Untracked 19개 파일 SHA-256 전수 해시 검증 완료 (`task/scratch/working_tree_backup_20261206/`에 사본 안전 보관)

---

## 📐 2. 4단계 표준 추적 체계 및 문서 연결 지도 (Document Map)

IrisFit의 모든 정책, 설계, 검증 및 보고서 문서들은 아래 **4단계 표준 추적 체계**를 통해 단일 마스터로 연결되어 추적됩니다:

```
[1단계: 진입점 & 로드맵]
 ├── Walkthrough.md (루트 인덱스)
 └── task/IrisFit_PM_User_Walkthrough.md (통합 로드맵 마스터)
       │
       ▼
[2단계: 2.0 감사 & 후보 분석]
 ├── task/IrisFit_2.0_Current_State_Audit.md (전수 조사 보고서)
 ├── task/IrisFit_2.0_Feature_Cleanup_Matrix.md (기능 분류 매트릭스)
 └── task/pm/IrisFit_2.0_Feature_Cleanup_Candidate_Analysis.md (기능 정리 후보 분석)
       │
       ▼
[3단계: 최종 상세 설계 & 개발 계획]
 ├── task/pm/IrisFit_2.0_Eye_Battery_Final_Design_Specification.md (A안 확정 최종 상세 설계서)
 ├── task/pm/IrisFit_2.0_UI_UX_Implementation_Plan.md (📐 PM 승인 4단계 UI/UX 정비 구현 완료 및 검증 보고서)
 └── task/pm/IrisFit_2.0_Development_Workplan.md (0~4단계 정비 개발 계획서)
       │
       ▼
[4단계: 이행 증빙, 품질 진단 및 정밀 검증 보고서]
 ├── task/pm/IrisFit_2.0_UI_UX_Quality_Audit_and_Roadmap.md (🎨 훈련 회귀 테스트 증빙 & 4대 상용 언어 구별 UI/UX 최종 완결 보고서)
 ├── task/pm/IrisFit_2.0_Google_Play_Compliance_and_Quality_Audit_Report.md (📱 AlarmManager 비정확 알람 스펙 정정 & 출시 적합성 v8 완결 보고서)
 ├── task/pm/IrisFit_2.0_Implementation_Completion_Report_2026-12-06.md (⭐️ 사용자 승인 이력 소명 & Eye Battery v2.0 및 Phase 1~4 정비 완료 검증 보고서)
 ├── task/pm/IrisFit_2.0_Phase_0_Execution_Report_2026-12-06.md (0단계 완료 증빙)
 ├── task/pm/IrisFit_2.0_Phase_1_Unmapped_Files_Classification_Report_2026-12-06.md (1단계 분류)
 ├── task/pm/IrisFit_2.0_Phase_2_Social_Impact_Analysis_Report_2026-12-06.md (2단계 영향 분석)
 └── task/pm/IrisFit_2.0_Pre_Execution_Safety_Inspection_2026-12-06.md (착수 전 안전 점검)
```

---

## 📁 3. 주요 문서별 연결 상세 및 역할 명세

### 3.1 최상위 마스터 및 로드맵 문서
1. **[`Walkthrough.md`](../../Walkthrough.md)**
   - **역할**: 저장소 루트 진입점. 개발자가 가장 먼저 확인하는 고수준 인덱스 및 최근 개발 이력 요약.
2. **[`task/IrisFit_PM_User_Walkthrough.md`](../IrisFit_PM_User_Walkthrough.md)**
   - **역할**: 사용자와 PM이 함께 확인하는 제품 로드맵, 과거 QA 검수 이력, Release Hold 상태 마스터 기준 문서.

---

### 3.2 IrisFit 2.0 PM 승인 완료 핵심 설계 및 개발 계획 문서 (`task/pm/`)
1. ⭐️ **[`task/pm/IrisFit_2.0_Eye_Battery_Final_Design_Specification.md`](IrisFit_2.0_Eye_Battery_Final_Design_Specification.md)**
   - **역할**: **[PM 승인 완료] 최종 상세 설계서**. A안(자정 100% 초기화, 실시간 차감, 휴식 +12%, 운동 +20%, 각각 누적 상한 +200%p, 최대 100%, PoseDelta 제외, 수면/활동 지표 분리) 확정 스펙 명시.
2. ⭐️ **[`task/pm/IrisFit_2.0_Development_Workplan.md`](IrisFit_2.0_Development_Workplan.md)**
   - **역할**: **[PM 승인 완료] 정비 개발 계획서**. 0단계(Git/데이터 안전) ➔ 1단계(미매핑 파일 분류) ➔ 2단계(소셜 정비 & READ_CONTACTS 차단, 패밀리 구독 유지) ➔ 4단계(115개 유닛 테스트 & S-01~S-24 회귀 검증) WBS 계획 명시.
3. ⭐️ **[`task/pm/IrisFit_2.0_Feature_Cleanup_Candidate_Analysis.md`](IrisFit_2.0_Feature_Cleanup_Candidate_Analysis.md)**
   - **역할**: **[PM 승인 완료] 기능 정리 후보 분석 보고서**. KEEP(유지), DEFER(보류), REMOVE(제거) 항목의 근거 및 부작용 분석.

---

### 3.3 단계별 실증 및 이행 검증 보고서 (`task/pm/`)
1. 📱 **[`task/pm/IrisFit_2.0_Google_Play_Compliance_and_Quality_Audit_Report.md`](IrisFit_2.0_Google_Play_Compliance_and_Quality_Audit_Report.md)**
   - **역할**: **Google Play 출시 적합성 & 전체 앱 품질 진단 보고서**. 10대 검토 영역 PASS/FAIL 진단 및 출시 전 `READ_CONTACTS` 불필요 권한 차단 필수 권고사항 포함.
2. ⭐️ **[`task/pm/IrisFit_2.0_Implementation_Completion_Report_2026-12-06.md`](IrisFit_2.0_Implementation_Completion_Report_2026-12-06.md)**
   - **역할**: **[PM 구현 승인 완료] Eye Battery v2.0 구현 완료 및 최종 검증 보고서**. 117개 유닛 테스트 100% PASS, 7단계 날짜 변경 시나리오 재검증, 상용 아티팩트 빌드 증빙 포함.
3. **[`task/pm/IrisFit_2.0_Phase_0_Execution_Report_2026-12-06.md`](IrisFit_2.0_Phase_0_Execution_Report_2026-12-06.md)**
   - **역할**: **0단계 완료 증빙**. Working tree 38개 파일의 64자리 SHA-256 해시 대조(`38/38 MATCH`) 및 데이터 복구 구분 명세.
4. **[`task/pm/IrisFit_2.0_Phase_1_Unmapped_Files_Classification_Report_2026-12-06.md`](IrisFit_2.0_Phase_1_Unmapped_Files_Classification_Report_2026-12-06.md)**
   - **역할**: **1단계 완료 보고서**. 미매핑 레거시 파일 7종 참조 관계 분류(삭제 0건) 및 SharedPreferences 수동 복원 미구현 소명.
5. **[`task/pm/IrisFit_2.0_Phase_2_Social_Impact_Analysis_Report_2026-12-06.md`](IrisFit_2.0_Phase_2_Social_Impact_Analysis_Report_2026-12-06.md)**
   - **역할**: **2단계 사전 영향 분석 보고서**. 소셜 탭 비활성화 영향, `READ_CONTACTS` 권한 대조, 패밀리 구독 100% 독립성 검증.
6. **[`task/pm/IrisFit_2.0_Pre_Execution_Safety_Inspection_2026-12-06.md`](IrisFit_2.0_Pre_Execution_Safety_Inspection_2026-12-06.md)**
   - **역할**: **착수 전 최종 안전 점검 보고서**. 8대 안전 점검 및 위험 요소 리포트.
7. **[`task/pm/IrisFit_2.0_Eye_Battery_Engine_Analysis_Report_2026-12-06.md`](IrisFit_2.0_Eye_Battery_Engine_Analysis_Report_2026-12-06.md)**
   - **역할**: **엔진 산정 기준 정밀 분석 보고서**. 7가지 사례(A~G) 수식 산출 근거 및 깊은 수면/활동 보너스 분석.

---

### 3.4 2.0 선행 감사 및 기초 조사 문서 (`task/`)
1. **[`task/IrisFit_2.0_Current_State_Audit.md`](../IrisFit_2.0_Current_State_Audit.md)**: 현재 프로젝트 전수 조사 보고서
2. **[`task/IrisFit_2.0_Target_Architecture.md`](../IrisFit_2.0_Target_Architecture.md)**: 목표 아키텍처 제안서
3. **[`task/IrisFit_2.0_Feature_Cleanup_Matrix.md`](../IrisFit_2.0_Feature_Cleanup_Matrix.md)**: 기초 기능 분류 매트릭스
4. **[`task/IrisFit_2.0_Data_Preservation_and_Migration_Plan.md`](../IrisFit_2.0_Data_Preservation_and_Migration_Plan.md)**: 기초 데이터 보존 계획서

---

## 📌 4. 핵심 데이터 및 아키텍처 보존 마스터 규칙

1. **기존 사용자 데이터 100% 보존**:
   - `files/guided_sessions_v1.txt` TSV 완주 원장 파일 및 SharedPreferences 9개 저장소(`eye_exercise_prefs` 등) 데이터는 어떠한 정비 작업에서도 **손상되거나 삭제되지 않음**.
2. **패밀리 구독 기능 100% 유지**:
   - `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt`, `FamilySubscriptionDialog.kt` 및 Firestore `family_subscriptions`, `companion_groups` 컬렉션은 정비 대상에서 제외되어 **100% 정상 가동 유지**.
3. **오버레이 및 미사용 권한 Release 차단**:
   - `SYSTEM_ALERT_WINDOW` 및 `EyeExerciseOverlayService`는 `debug` SourceSet에만 유지되며, Release 빌드 진입은 `verifyReleaseBoundary` 태스크에 의해 하드 차단됨.
   - `READ_CONTACTS` 권한은 소셜 기능 정비 승인 시 `<uses-permission android:name="android.permission.READ_CONTACTS" tools:node="remove" />`로 제출용 차단 처리.

---

## 📌 5. 검증 체계 및 테스트 증빙 연결

- **JVM 단위 테스트 117개 (100% PASS)**:
  - 실행 명령: `./gradlew app:testDebugUnitTest --rerun-tasks`
  - XML 증빙 위치: `app/build/test-results/testDebugUnitTest/*.xml` (`EyeBatterySnapshotStoreTest` 포함 25개 XML 결과 파일 전수 PASS)
- **Release 경계 검증 (PASS)**:
  - 실행 명령: `./gradlew app:verifyReleaseBoundary --rerun-tasks` (Prohibited overlay permissions 0건)
- **상용 아티팩트 빌드 검증 (SUCCESS)**:
  - Release APK (44.45 MB): `app/build/outputs/apk/release/app-release.apk`
  - Release AAB (26.33 MB): `app/build/outputs/bundle/release/app-release.aab`

---

## 🚀 다음 진행 단계 고지 (Google Play 출시 적합성 검토)

본 메인 마스터 통합 문서[`task/pm/IrisFit_2.0_Master_Document_Index.md`](IrisFit_2.0_Master_Document_Index.md) 및 구현 완료 보고서[`task/pm/IrisFit_2.0_Implementation_Completion_Report_2026-12-06.md`](IrisFit_2.0_Implementation_Completion_Report_2026-12-06.md)를 통해 **IrisFit 2.0 Eye Battery 구현 PM 최종 승인이 완료**되었습니다.

PM 지침에 따라 Eye Battery 구현 작업을 종료하고, 다음 단계인 **Google Play 출시 적합성 및 전체 앱 최종 품질 검토 단계**로 정식 진입합니다.
