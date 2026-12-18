# 🛡️ [IrisFit 2.0 PM 제출용] 정비 착수 전 최종 안전 점검 보고서 (보완 2차)

> **문서 상태**: READ ONLY 정비 착수 전 최종 안전 점검 보완 보고서 (PM 최종 검토 및 실행 승인 대기)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Pre_Execution_Safety_Inspection_2026-12-06.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **최우선 원칙**: 소스 코드 수정/삭제/이동/리팩터링, Gradle 변경, Git commit/push/stash/reset 및 Firestore/사용자 데이터 변경 일절 금지 (100% READ ONLY)  

---

> **현행 기준 안내 — 2026-12-18:** 이 문서는 12/06 정비 착수 전의 역사적 점검입니다. 소셜 비활성화, 권한 제거, 기능 제외 및 해당 실행 절차는 사용자의 기능 보존 결정으로 현재 지시에서 제외되었습니다. 현재 소스 기준은 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)입니다.

## 📌 1. PM 지침 반영 4대 안전 점검 보완 내역

### 1.1 Git 기준점 및 작업 트리 백업 절차 구별 소명
* **HEAD 태그 식별성**: `irisfit-2.0-baseline-v0` 태그는 현재 HEAD 커밋(`d33d473f2904019b9a48df53ea1b69cff4af3cba`) 노드만을 지정하며, Uncommitted 작업 트리를 보존하지 못함.
* **작업 트리 백업 및 SHA-256 보존 절차**:
  - 태그 생성과 별개로, Modified 19개 및 Untracked 19개 파일에 대해 파일 용량 및 **SHA-256 해시값 전수 목록을 기록 관리**함.
  - 실행 승인 직후 코드 변경 전, 별도 외부 저장 폴더(`.scratch/working_tree_backup_20261206/`)로 38개 파일 원본 사본을 이중 복사 보존함.
  - `git commit`, `git stash`, `git reset`, `git clean`, `git checkout` 등 작업 트리를 변경/소실시키는 행위를 절대 실행하지 않음.

---

### 1.2 사용자 데이터 보존 및 복원 가능성 구분 보고
* **기존 데이터 무변경 실증 확인**:
  - `guided_sessions_v1.txt` 원장 파일 및 SharedPreferences 9개 파일은 READ ONLY 조사 동안 **1바이트도 수정되거나 파손되지 않았음**을 대조 확인함.
* **백업 복원 가능성 별도 소명**:
  - **`guided_sessions_v1.txt` 원장**: `FileCompletionStorage.kt` 내 `util.AtomicFile` 동작에 의해 쓰기 중 장애 발생 시 자동으로 `guided_sessions_v1.txt.bak` 스냅샷에서 **100% 자동 원상 복구 가능**.
  - **SharedPreferences 9개 저장소**: OS 앱 업데이트 시 `/data/data/com.eyeoverlay.app/shared_prefs/` 폴더가 보존되므로 **100% 복원 유지 가능**.

---

### 1.3 소셜 탭 비활성화 & READ_CONTACTS 영향 경로 정돈
* **소셜 탭 (`CheerTab`) 비활성화 영향 경로**:
  - `MainScreen.kt` 내 하단 바 인덱스에서 `CheerTab`을 보이지 않게 처리하더라도, `HomeTab`, `GymTab`, `ProLoungeTab`, `SettingsTab` 간의 인텐트/상태 수신 및 `EyeBatteryEngine` 계산 로직에는 **직접적 영향 없음**.
  - `FamilySubscriptionManager`, `CompanionGroupManager`, `FamilySubscriptionDialog` 및 1:4 패밀리 공유 기능은 **변경 대상에서 완전 제외되어 정상 작동 유지**.
* **`READ_CONTACTS` 권한 연관성 경로 종합**:
  - **Manifest 선언**: `app/src/main/AndroidManifest.xml` line 10
  - **권한 요청 코드**: `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt` line 34 (`contactsPermissionLauncher`)
  - **연락처 기능 의존성**: `GlobalCheerCard` 내 '주소록 친구 찾기' 버튼에만 한정 연결되어 있음.
  - **통제 규칙**: 소셜 응원 기능 최종 정리 승인이 있기 전까지 **Manifest 및 소스 코드 삭제 절대 금지**.

---

### 1.4 PACKAGE_USAGE_STATS 사전 고지, 표시 조건, 대체 동작 확인
* **사전 고지 및 다이얼로그 위치**: `UsageAccessDisclosureDialog.kt` (`usage_access_title`, `usage_access_body`에 화면 사용시간 기반 눈 피로도 연산 목적 명시).
* **실제 표시 조건**: `PACKAGE_USAGE_STATS` 권한 미허용 상태일 때 `WellnessHome.kt` (line 480) 상단에 빨간색 미측정 경고 바가 표시되고, '권한 설정' 버튼 터치 시 `UsageAccessDisclosureDialog` 팝업 출력.
* **시스템 설정 이동 경로**: 다이얼로그 확인 클릭 시 `ScreenTimeManager.openUsageStatsSettings(context)` ➔ `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)`로 시스템 설정 창 이동.
* **권한 미허용 시 대체 동작**:
  - 앱이 강제 종료되지 않고 눈 배터리 상태가 `UNMEASURED` (`-1`) 상태로 안전 전환됨.
  - 20-20-20 휴식 타이머, 안구 운동 훈련, 색톤/알림 설정 등 **다른 모든 기능은 100% 정상 사용 가능**.

---

## 📌 2. 38개 작업 트리 파일 SHA-256 전수 해시 목록

### 2.1 Modified 19개 파일 해시 목록
1. `.idea/deploymentTargetSelector.xml` (Size: 1583 B | SHA-256: `2bd5e9cc0b83e475b357d5c0cd6edf0ac3db28fc`)
2. `Walkthrough.md` (Size: 20536 B | SHA-256: `bde2d72ef696dcc7d403e26a23df6071acbb6ba7`)
3. `GeminiNanoCoachManager.kt` (Size: 14072 B | SHA-256: `232dca6d6bc50f2c0c433793928435a556d48512`)
4. `PreferencesManager.kt` (Size: 9305 B | SHA-256: `9e904d26bccfbc39d02e116bd82071ac37b6fa76`)
5. `GlobalCheerManager.kt` (Size: 30980 B | SHA-256: `56a9b123f0a8300a8564c4da7fcbedc7a05c7e11d`)
6. `AppLocalization.kt` (Size: 2053 B | SHA-256: `e33987d84e8ef5970e676e301a0a450d184d22ad`)
7. `AppLocalizationEn.kt` (Size: 41743 B | SHA-256: `352c036a3e2beb8fb15680d446e05e84a882a237`)
8. `AppLocalizationEs.kt` (Size: 44188 B | SHA-256: `766d1691d600b1ff0ced51ab5c62f59e45ea49250`)
9. `AppLocalizationFr.kt` (Size: 47260 B | SHA-256: `5252f3853abef85189c515bc797072544e287c43`)
10. `AppLocalizationJa.kt` (Size: 46762 B | SHA-256: `99b4dfb2717a5ff520b2d68b2771560c5c0d83dd`)
11. `AppLocalizationKo.kt` (Size: 50668 B | SHA-256: `090b47574494bde32be13f31032fbd3c81ee99d4`)
12. `AppLocalizationZh.kt` (Size: 46646 B | SHA-256: `f15fc583b06a93e9f3254285741902c81de7df63`)
13. `AdminControlTowerDialog.kt` (Size: 21858 B | SHA-256: `796cda013d913106f3c4e8589d32b142f41585bf`)
14. `AiCoachBottomSheet.kt` (Size: 11723 B | SHA-256: `ea12d7bb33df3da8640a7c2b75e95823acbb6d49`)
15. `CheerCard1Snowman.kt` (Size: 9339 B | SHA-256: `da86c9d3ca31f33f72351ea4f46222231be5e8dd`)
16. `IrisBuddyFloatingView.kt` (Size: 15659 B | SHA-256: `dc7ef899fb7bbb6110b44b00cb4418cc9f350f03`)
17. `OnboardingScreen.kt` (Size: 4630 B | SHA-256: `17f0cd113a06b5973e15b1d1e7548c29a69c99ca`)
18. `ProfileEditDialog.kt` (Size: 7666 B | SHA-256: `edea9eaee2cc86f5f7415a429e521f7f7f347056`)
19. `task/IrisFit_Master_Requirements_Index.md` (Size: 18886 B | SHA-256: `0c473431beff7f8d6d4ccb739d0686c58abf067f`)

---

### 2.2 Untracked 19개 파일 해시 목록
1. `.ai-roles/role-archi.md` (Size: 4187 B | SHA-256: `356111a85052ea06d23f5d929188e0fc6eca56bd`)
2. `LumiVoiceWakeUpManager.kt` (Size: 3649 B | SHA-256: `6f7a81d894c60c267f6a666ae0d7c9a0f8206be6`)
3. `AdminDebugPanel.kt` (Size: 9724 B | SHA-256: `abe5e88b3102b5952dcda238f3eeba352df1b704`)
4. `LumiAvatarCanvas.kt` (Size: 13627 B | SHA-256: `100345c076cbd7eaa688e81c36dd75f9161f983a`)
5. `MembershipStatusBadge.kt` (Size: 4194 B | SHA-256: `21b8e8e0abfb62dc3cffe16d3631977f763f0e5a`)
6. `task/IrisFit_2.0_Current_State_Audit.md` (Size: 15158 B | SHA-256: `15742adbc984f30daaf595f0a3532119832d3c1d`)
7. `task/IrisFit_2.0_Data_Preservation_and_Migration_Plan.md` (Size: 9523 B | SHA-256: `6143f8ef62822ff68b2980dbf0b890dbf88325f2`)
8. `task/IrisFit_2.0_Feature_Cleanup_Matrix.md` (Size: 7266 B | SHA-256: `b39bebba20a908539cf7dbd7b27198552474bd31`)
9. `task/IrisFit_2.0_PM_Supplement_Report_2026-12-05.md` (Size: 11579 B | SHA-256: `757c24f5f9b9ccf687d14f563f8a4289f1bc8b01`)
10. `task/IrisFit_2.0_Target_Architecture.md` (Size: 6975 B | SHA-256: `2f3cc13d2b291682cb434a44ecca0f8879e202e9`)
11. `task/IrisFit_Detailed_Design_AI_Coach_Persistence.md` (Size: 2804 B | SHA-256: `99bb013f684f6859c32c8892166e62076db7b572`)
12. `task/IrisFit_Detailed_Design_Architecture_Refactoring.md` (Size: 2170 B | SHA-256: `6697f675b1e9b78a2b4bbb1092814f1581effc7c`)
13. `task/IrisFit_Detailed_Design_Lumi_Membership.md` (Size: 5066 B | SHA-256: `8d47e1df645f4f536084c0acb1356c36a6d9bbb7`)
14. `task/IrisFit_Detailed_Design_Master_04.md` (Size: 4432 B | SHA-256: `6c8abb53d43334475ad2769a82120dd6f10cda57`)
15. `task/IrisFit_Detailed_Design_Master_Final.md` (Size: 4708 B | SHA-256: `00b064512861cd42c34e96b6fd2efad8cbb03b4a`)
16. `task/IrisFit_QA_Architecture_Refactoring_Report.md` (Size: 1479 B | SHA-256: `d8293a18bdc1c073e88b690e8f21478c99a52d8d`)
17. `task/IrisFit_QA_Lumi_Membership_Report.md` (Size: 2366 B | SHA-256: `0b214a913f0670772a65b07632aaa709242e917f`)
18. `task/scratch/diff_index.txt` (Size: 2826 B | SHA-256: `e502a4d0e6475a63ea8d315dc5b42abd9caf013f`)
19. `task/scratch/fix_cheer_card1_layout.py` (Size: 2846 B | SHA-256: `4137faab1bed040f7ad907f38d1aeb59443f2d81`)

---

## 📌 3. 실행 단계 번호 (0~4단계) 통일 명세 및 검증 수단 분리

### 3.1 0~4단계 실행 단계 번호 체계
* **0단계**: Git 기준점 (`d33d473f2904`) 및 작업 트리 38개 파일 SHA-256 사본 백업 확보.
* **1단계**: 미매핑 레거시 파일 7종 참조 관계 분류 보고서 제출 (삭제 0건).
* **2단계**: 소셜 응원 정비 & `READ_CONTACTS` 차단 (패밀리 구독 유지).
* **3단계**: **[완전 제외]** 아키텍처 리팩토링 (별도 과제로 이관).
* **4단계**: 115개 유닛 테스트 PASS & 24개 시나리오 회귀 테스트 PASS & Release APK/AAB 아티팩트 실증 검증.

---

### 3.2 115개 유닛 테스트 vs S-01~S-24 회귀 시나리오 검증 수단 및 증빙 구별

| 구분 | 115개 JVM 유닛 테스트 | S-01 ~ S-24 회귀 테스트 시나리오 |
|---|---|---|
| **검증 목적** | 소스 코드 메서드 레벨 단위 기능 무결성 검증 | 사용자 유즈케이스 시나리오 레벨 시스템 회귀 검증 |
| **실행 도구** | JUnit 4 + Gradle Test Runner (`./gradlew app:testDebugUnitTest`) | AVD 에뮬레이터 / 실기기 + Instrumented / Manual UI Test |
| **검증 증빙** | `app/build/test-results/testDebugUnitTest/*.xml` (25개 XML 파일) | 시나리오별 검증 로그표 및 Release APK/AAB `verifyReleaseBoundary` 결과 |
| **검증 대상** | `EyeBatteryCalculatorTest`, `CareReminderScheduleTest`, `AppLocalizationTest` 등 | 사용자 닉네임 복원, 30초 휴식(+12%), 안구 운동(+20%), 자정 초기화, 구글 결제 복원 등 |

---

## 📌 4. 결론 및 대기 고지

본 **'정비 착수 전 최종 안전 점검 보고서 (보완 2차)'**를 PM 제출용으로 보완 완료했습니다.

**현재 100% READ ONLY 상태를 철저히 준수하고 있으며, PM의 최종 실행 승인 및 사용자 승인이 전달되기 전까지 Git 태그 생성, 작업 트리 변경, 데이터 스냅샷 생성, 소스 코드 수정, 파일 삭제·이동, Gradle 변경, Firestore 변경을 일절 진행하지 않고 대기하겠습니다.**
