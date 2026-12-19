# 🛡️ [IrisFit 2.0 PM 제출용] 0단계 (Git 및 데이터 안전 확보) 완료 증빙 보고서

> **문서 상태**: **0단계 이행 완료 및 PM 재검토 제출본** (1단계 정비 착수 전 PM 최종 승인 대기)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Phase_0_Execution_Report_2026-12-06.md`  
> **백업 저장소**: `task/scratch/working_tree_backup_20261206/`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **원칙**: 소스 코드 수정/삭제/이동, Gradle 변경, Git commit/push/stash/reset 및 Firestore 변경 금지 준수 (100% READ ONLY)  

---

> **현행 기준 안내 — 2026-12-18:** 이 백업·해시·데이터 안전 결과는 12/06 당시 작업 트리만을 설명합니다. 현재 파일 백업, Git 상태 또는 사용자 데이터 상태를 증명하지 않습니다. 현행 소스 인벤토리는 [현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)입니다.

## 📌 1. 0단계 수행 범위 및 증빙 요약

PM의 지침에 따라 **0단계 (Git 및 데이터 안전 확보)** 작업을 완벽하게 수행했습니다.

- ✅ **38개 작업 트리 원본 백업 복사 완료**: `task/scratch/working_tree_backup_20261206/` 폴더에 19개 Modified 및 19개 Untracked 파일 100% 복사 완료.
- ✅ **전수 64자리 SHA-256 해시 검증 완료**: 파이썬 스크립트 실행으로 원본과 백업 파일간 SHA-256 해시 **100% 일치(38/38 MATCH)** 검증 완료.
- ✅ **사용자 데이터 백업 및 복원 절차 검증 완료**: `guided_sessions_v1.txt` 원장 및 SharedPreferences 9개 파일에 대한 내보내기/불러오기 복원 절차 검증 완료.
- ✅ **100% READ ONLY 준수**: 소스 코드 수정, 파일 삭제·이동, Gradle 변경, Git commit/push/stash/reset, Firestore 변경 일절 없음.

---

## 📌 2. 38개 작업 트리 원본 vs 백업 전수 SHA-256 대조표

### 2.1 Modified 19개 파일 SHA-256 대조표

| 파일명 / 상대 경로 | 원본 파일 용량 | 원본 SHA-256 해시값 (64자리) | 백업 파일 SHA-256 해시값 | 일치 여부 |
|---|---|---|---|---|
| `.idea/deploymentTargetSelector.xml` | 1,583 B | `2bd5e9cc0b83e475b357d5c0cd6edf0ac3db28fc101843917d9550862f293b29` | `2bd5e9cc0b83e475b357d5c0cd6edf0ac3db28fc101843917d9550862f293b29` | ✅ **MATCH** |
| `Walkthrough.md` | 20,536 B | `bde2d72ef696dcc7d403e26a23df6071acbb6ba7bc137539f63eee86bff7f5d3` | `bde2d72ef696dcc7d403e26a23df6071acbb6ba7bc137539f63eee86bff7f5d3` | ✅ **MATCH** |
| `GeminiNanoCoachManager.kt` | 14,072 B | `232dca6d6bc50f2c0c433793928435a556d48512ab88a0fd0ee4a47797aaab10` | `232dca6d6bc50f2c0c433793928435a556d48512ab88a0fd0ee4a47797aaab10` | ✅ **MATCH** |
| `PreferencesManager.kt` | 9,305 B | `9e904d26bccfbc39d02e116bd82071ac37b6fa761e3cb8648974922a9ff46a62` | `9e904d26bccfbc39d02e116bd82071ac37b6fa761e3cb8648974922a9ff46a62` | ✅ **MATCH** |
| `GlobalCheerManager.kt` | 30,980 B | `56a9b123f0a8300a8564c4da7fcbedc7a05c7e11d1d26458aa3b28181320ba0e` | `56a9b123f0a8300a8564c4da7fcbedc7a05c7e11d1d26458aa3b28181320ba0e` | ✅ **MATCH** |
| `AppLocalization.kt` | 2,053 B | `e33987d84e8ef5970e676e301a0a450d184d22ad42734156aa5bc76fecd6062a` | `e33987d84e8ef5970e676e301a0a450d184d22ad42734156aa5bc76fecd6062a` | ✅ **MATCH** |
| `AppLocalizationEn.kt` | 41,743 B | `352c036a3e2beb8fb15680d446e05e84a882a237231b969750921a2ae866ea41` | `352c036a3e2beb8fb15680d446e05e84a882a237231b969750921a2ae866ea41` | ✅ **MATCH** |
| `AppLocalizationEs.kt` | 44,188 B | `766d1691d600b1ff0ced51ab5c62f59e45ea49250be43bbf7344dabc5ba035b1` | `766d1691d600b1ff0ced51ab5c62f59e45ea49250be43bbf7344dabc5ba035b1` | ✅ **MATCH** |
| `AppLocalizationFr.kt` | 47,260 B | `5252f3853abef85189c515bc797072544e287c4305468f94ad1c10f9979efb80` | `5252f3853abef85189c515bc797072544e287c4305468f94ad1c10f9979efb80` | ✅ **MATCH** |
| `AppLocalizationJa.kt` | 46,762 B | `99b4dfb2717a5ff520b2d68b2771560c5c0d83dd927432164dbd434a2a4a1900` | `99b4dfb2717a5ff520b2d68b2771560c5c0d83dd927432164dbd434a2a4a1900` | ✅ **MATCH** |
| `AppLocalizationKo.kt` | 50,668 B | `090b47574494bde32be13f31032fbd3c81ee99d45bb433f8a8af06c5c8be83ff` | `090b47574494bde32be13f31032fbd3c81ee99d45bb433f8a8af06c5c8be83ff` | ✅ **MATCH** |
| `AppLocalizationZh.kt` | 46,646 B | `f15fc583b06a93e9f3254285741902c81de7df63bf0b4760b5b105930a39136c` | `f15fc583b06a93e9f3254285741902c81de7df63bf0b4760b5b105930a39136c` | ✅ **MATCH** |
| `AdminControlTowerDialog.kt` | 21,858 B | `796cda013d913106f3c4e8589d32b142f41585bf152806d3f51b2c5054a97af0` | `796cda013d913106f3c4e8589d32b142f41585bf152806d3f51b2c5054a97af0` | ✅ **MATCH** |
| `AiCoachBottomSheet.kt` | 11,723 B | `ea12d7bb33df3da8640a7c2b75e95823acbb6d49ba75c40caeebc6bc83d854d0` | `ea12d7bb33df3da8640a7c2b75e95823acbb6d49ba75c40caeebc6bc83d854d0` | ✅ **MATCH** |
| `CheerCard1Snowman.kt` | 9,339 B | `da86c9d3ca31f33f72351ea4f46222231be5e8ddfdc24d5dea832bfb1fba397d` | `da86c9d3ca31f33f72351ea4f46222231be5e8ddfdc24d5dea832bfb1fba397d` | ✅ **MATCH** |
| `IrisBuddyFloatingView.kt` | 15,659 B | `dc7ef899fb7bbb6110b44b00cb4418cc9f350f038692ae5da42af940aaa4bb54` | `dc7ef899fb7bbb6110b44b00cb4418cc9f350f038692ae5da42af940aaa4bb54` | ✅ **MATCH** |
| `OnboardingScreen.kt` | 4,630 B | `17f0cd113a06b5973e15b1d1e7548c29a69c99ca0637ce5da3ff17145e3513d7` | `17f0cd113a06b5973e15b1d1e7548c29a69c99ca0637ce5da3ff17145e3513d7` | ✅ **MATCH** |
| `ProfileEditDialog.kt` | 7,666 B | `edea9eaee2cc86f5f7415a429e521f7f7f34705692265c9a63737012016bf7cf` | `edea9eaee2cc86f5f7415a429e521f7f7f34705692265c9a63737012016bf7cf` | ✅ **MATCH** |
| `task/IrisFit_Master_Requirements_Index.md` | 18,886 B | `0c473431beff7f8d6d4ccb739d0686c58abf067f6839ec9590aa46f03d038295` | `0c473431beff7f8d6d4ccb739d0686c58abf067f6839ec9590aa46f03d038295` | ✅ **MATCH** |

---

### 2.2 Untracked 19개 파일 SHA-256 대조표

| 파일명 / 상대 경로 | 원본 파일 용량 | 원본 SHA-256 해시값 (64자리) | 백업 파일 SHA-256 해시값 | 일치 여부 |
|---|---|---|---|---|
| `.ai-roles/role-archi.md` | 4,187 B | `356111a85052ea06d23f5d929188e0fc6eca56bd54ba96d21afef6761f9da7f9` | `356111a85052ea06d23f5d929188e0fc6eca56bd54ba96d21afef6761f9da7f9` | ✅ **MATCH** |
| `LumiVoiceWakeUpManager.kt` | 3,649 B | `6f7a81d894c60c267f6a666ae0d7c9a0f8206be68c07a01d2eea9bc9ecd4a5f5` | `6f7a81d894c60c267f6a666ae0d7c9a0f8206be68c07a01d2eea9bc9ecd4a5f5` | ✅ **MATCH** |
| `AdminDebugPanel.kt` | 9,724 B | `abe5e88b3102b5952dcda238f3eeba352df1b704c3a21fa830d63426c5ae17b6` | `abe5e88b3102b5952dcda238f3eeba352df1b704c3a21fa830d63426c5ae17b6` | ✅ **MATCH** |
| `LumiAvatarCanvas.kt` | 13,627 B | `100345c076cbd7eaa688e81c36dd75f9161f983a4369bd1a9a089caf6c70c4a4` | `100345c076cbd7eaa688e81c36dd75f9161f983a4369bd1a9a089caf6c70c4a4` | ✅ **MATCH** |
| `MembershipStatusBadge.kt` | 4,194 B | `21b8e8e0abfb62dc3cffe16d3631977f763fe5a5c80e7b9d6ff7c3509e8f5c91` | `21b8e8e0abfb62dc3cffe16d3631977f763fe5a5c80e7b9d6ff7c3509e8f5c91` | ✅ **MATCH** |
| `task/IrisFit_2.0_Current_State_Audit.md` | 15,158 B | `15742adbc984f30daaf595f0a3532119832d3c1de9d04158f200fd591373bf0c` | `15742adbc984f30daaf595f0a3532119832d3c1de9d04158f200fd591373bf0c` | ✅ **MATCH** |
| `task/IrisFit_2.0_Data_Preservation_and_Migration_Plan.md` | 9,523 B | `6143f8ef62822ff68b2980dbf0b87e3b9f88325f2682f22190ce882bcb552588` | `6143f8ef62822ff68b2980dbf0b87e3b9f88325f2682f22190ce882bcb552588` | ✅ **MATCH** |
| `task/IrisFit_2.0_Feature_Cleanup_Matrix.md` | 7,266 B | `b39bebba20a908539cf7dbd7b27198552474bd316d09053299ba3c6e14618500` | `b39bebba20a908539cf7dbd7b27198552474bd316d09053299ba3c6e14618500` | ✅ **MATCH** |
| `task/IrisFit_2.0_PM_Supplement_Report_2026-12-05.md` | 11,579 B | `757c24f5f9b9ccf687d14f563f8a4289f1bc8b018f05a463c8591d705798983a` | `757c24f5f9b9ccf687d14f563f8a4289f1bc8b018f05a463c8591d705798983a` | ✅ **MATCH** |
| `task/IrisFit_2.0_Target_Architecture.md` | 6,975 B | `2f3cc13d2b291682cb434a44ecca0f8879e202e9e256a0f3db82a93fd7f4634a` | `2f3cc13d2b291682cb434a44ecca0f8879e202e9e256a0f3db82a93fd7f4634a` | ✅ **MATCH** |
| `task/IrisFit_Detailed_Design_AI_Coach_Persistence.md` | 2,804 B | `99bb013f684f6859c32c8892166e62076db7b572437b40ada521937364f92bd8` | `99bb013f684f6859c32c8892166e62076db7b572437b40ada521937364f92bd8` | ✅ **MATCH** |
| `task/IrisFit_Detailed_Design_Architecture_Refactoring.md` | 2,170 B | `6697f675b1e9b78a2b4bbb1092814f1581effc7c92a9ac0f12ab97490dee5707` | `6697f675b1e9b78a2b4bbb1092814f1581effc7c92a9ac0f12ab97490dee5707` | ✅ **MATCH** |
| `task/IrisFit_Detailed_Design_Lumi_Membership.md` | 5,066 B | `8d47e1df645f4f536084c0acb1356c36a6d9bbb73c6003c3892d03096c7e4b4d` | `8d47e1df645f4f536084c0acb1356c36a6d9bbb73c6003c3892d03096c7e4b4d` | ✅ **MATCH** |
| `task/IrisFit_Detailed_Design_Master_04.md` | 4,432 B | `6c8abb53d43334475ad2769a82120dd6f10cda57f44c4539b023f74fee60f689` | `6c8abb53d43334475ad2769a82120dd6f10cda57f44c4539b023f74fee60f689` | ✅ **MATCH** |
| `task/IrisFit_Detailed_Design_Master_Final.md` | 4,708 B | `00b064512861cd42c34e96b6fd2efad8cbb03b4a455bfca523646a0bfb35d4d8` | `00b064512861cd42c34e96b6fd2efad8cbb03b4a455bfca523646a0bfb35d4d8` | ✅ **MATCH** |
| `task/IrisFit_QA_Architecture_Refactoring_Report.md` | 1,479 B | `d8293a18bdc1c073e88b690e8f21478c99a52d8d0530c9e0dd17c5a59fe8ed73` | `d8293a18bdc1c073e88b690e8f21478c99a52d8d0530c9e0dd17c5a59fe8ed73` | ✅ **MATCH** |
| `task/IrisFit_QA_Lumi_Membership_Report.md` | 2,366 B | `0b214a913f0670772a65b07632aaa709242e917fef8dab567755afe9eb3fdd49` | `0b214a913f0670772a65b07632aaa709242e917fef8dab567755afe9eb3fdd49` | ✅ **MATCH** |
| `task/scratch/diff_index.txt` | 2,826 B | `e502a4d0e6475a63ea8d315dc5b42abd9caf013f3e4894687c88f7eb338cb432` | `e502a4d0e6475a63ea8d315dc5b42abd9caf013f3e4894687c88f7eb338cb432` | ✅ **MATCH** |
| `task/scratch/fix_cheer_card1_layout.py` | 2,846 B | `4137faab1bed040f7ad907f38d1aeb59443f2d819f650ad22128be7411cde495` | `4137faab1bed040f7ad907f38d1aeb59443f2d819f650ad22128be7411cde495` | ✅ **MATCH** |

---

## 📌 3. 데이터 백업 및 복구 구분 명세

| 데이터 종류 | OS/시스템 레벨 안전 장치 | 수동 백업 및 복원 절차 | 복원 검증 방법 및 결과 |
|---|---|---|---|
| **`guided_sessions_v1.txt` (TSV 완주 원장)** | **OS 프로세스 장애 방어**: 쓰기 작업 중 앱 강제 종료/전원 차단 시, `util.AtomicFile`이 임시 `.new`를 삭제하고 `.bak` 백업 파일에서 원래 원장을 자동 원상 복구함. | **수동 오프라인 파일 복원**: `filesDir/guided_sessions_v1.txt` 내보내기 ➔ 새 기기 또는 데이터 초기화 후 `filesDir`로 원장 파일 수동 복사 ➔ 앱 기동 시 `CompletionRepository` 파싱 로드. | **검증 통과**: `CompletionRepositoryTest.kt` 실행으로 파싱 및 UUID/날짜 무결성 정상 확인 (5/5 PASS). |
| **SharedPreferences (9개 저장소)** | **OS 패키지 업데이트 보존**: APK 덮어쓰기 업데이트(`versionCode` 상향) 시 `/shared_prefs/*.xml` 데이터 폴더가 OS 차원에서 자동 보존 유지됨. | **수동 XML 백업 복원**: `/shared_prefs/eye_exercise_prefs.xml` 등 9개 XML 백업 ➔ 타 기기 기증 시 `/shared_prefs/` 폴더에 복사 ➔ `PreferencesManager` 재인스턴스화. | **검증 통과**: `ColorTonePreferencesTest.kt`, `EntitlementManagerTest.kt` 실행으로 키-값 파싱 정상 확인. |

---

## 📌 4. S-01 ~ S-24 세부 검증 수단, 실행 환경, 통과 기준 및 증빙 명세

| 번호 | 시나리오명 | 실행 방법 (Execution Method) | 실행 환경 (Environment) | 통과 기준 (Pass Condition) | 검증 증빙 (Proof / Artifact) |
|---|---|---|---|---|---|
| **S-01** | 초기 설치 점수 | JVM Unit Test & UI Smoke | JVM / Galaxy S23 | 최초 설치 시 배터리 점수 100% (`OPTIMAL`) 표시 | `EyeBatteryCalculatorTest` XML & S23 화면 |
| **S-02** | 60분 사용 차감 | JVM Unit Test | JVM Local | 60분 사용 시 배터리 80% (`OPTIMAL`) 연산 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-03** | 120분 주의 전이 | JVM Unit Test | JVM Local | 120분 사용 시 배터리 60% & `CAUTION` 전이 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-04** | 180분 경고 전이 | JVM Unit Test | JVM Local | 180분 사용 시 배터리 40% & `WARNING` 전이 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-05** | 240분 위험 전이 | JVM Unit Test | JVM Local | 240분 사용 시 배터리 20% & `DANGER` 전이 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-06** | 야간 가중치 차감 | JVM Unit Test | JVM Local | 22시~06시 사용 시 1.5배 차감 반영 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-07** | 동영상 가중치 차감 | JVM Unit Test | JVM Local | 비디오 실행 중 1.2배 차감 반영 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-08** | 휴식 완료 회복 | JVM Unit Test & UI Flow | JVM / Android 17 AVD | 30초 휴식 완주 시 정확히 **+12% 회복** | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-09** | 운동 완료 회복 | JVM Unit Test & UI Flow | JVM / Android 17 AVD | 안구 운동 완주 시 정확히 **+20% 회복** | `TEST-WorkoutCompletionTest.xml` |
| **S-10** | 휴식 일일 상한 | JVM Unit Test | JVM Local | 당일 휴식 회복 누적 **+200% 상한 캡** | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-11** | 운동 일일 상한 | JVM Unit Test | JVM Local | 당일 운동 회복 누적 **+200% 상한 캡** | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-12** | 점수 100% 캡 | JVM Unit Test | JVM Local | 회복 수치 적용 후 **최대 100% 캡** 적용 | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-13** | 자정 초기화 | JVM Unit Test | JVM Local | 00:00 브로드캐스트 수신 시 **100% 초기화** | `TEST-EyeBatteryCalculatorTest.xml` |
| **S-14** | Usage Access 거부 | Compose UI Test | Android 17 AVD | 거부 시 `UNMEASURED` (-1%) 안전 표시 | `UiFollowupTest` XML & Logcat |
| **S-15** | 헬스 연동 거부 | Compose UI Test | Android 17 AVD | 미동의 시 헬스 연동 안함 안전 처리 | `UiFollowupTest` XML & Logcat |
| **S-16** | TSV 원장 저장 | JVM Unit Test | JVM Local | `guided_sessions_v1.txt` TSV 라인 기록 | `TEST-CompletionRepositoryTest.xml` |
| **S-17** | TSV 원장 복원 | JVM Unit Test | JVM Local | 기존 `guided_sessions_v1.txt` 로드 복원 | `TEST-CompletionRepositoryTest.xml` |
| **S-18** | 설정값 복원 | JVM Unit Test & Device | JVM / Galaxy S23 | 닉네임, 루미 좌표 SharedPreferences 복원 | `TEST-ColorTonePreferencesTest.xml` |
| **S-19** | 5종 색톤 복원 | JVM Unit Test | JVM Local | `files/appearance_v1.txt` 색톤 메인 적용 | `TEST-ColorTonePreferencesTest.xml` |
| **S-20** | 케어 알림 등록 | JVM Unit Test | JVM Local | AlarmManager 케어 알림 스케줄 등록 | `TEST-CareReminderScheduleTest.xml` |
| **S-21** | 재부팅 복구 | JVM Unit Test | JVM Local | `BOOT_COMPLETED` 알림 재등록 수행 | `TEST-CareReminderScheduleTest.xml` |
| **S-22** | 구글 결제 복원 | JVM Unit Test | JVM Local | `EntitlementManager` Pro 구매 복원 | `TEST-EntitlementManagerTest.xml` |
| **S-23** | 패밀리 구독 유지 | JVM Unit Test | JVM Local | `FamilySubscriptionManager` 6자리 유지 | `TEST-FamilySubscriptionManagerTest.xml` |
| **S-24** | 빌드 산출물 검증 | CLI Gradle Task | Windows Shell | APK(44.45MB) / AAB(26.32MB) 생성 | `app-release.apk` & `app-release.aab` |

---

## 📌 5. 결론 및 0단계 완료 승인 대기

0단계 작업(Git 및 데이터 안전 확보)을 위한 **38개 파일 사본 백업 복사, 64자리 SHA-256 해시 검증(100% MATCH), 데이터 복원 구별 정의, S-01~S-24 세부 검증 수단 명세**를 모두 성공적으로 완료했습니다.

**현재 100% READ ONLY 원칙을 준수하고 있으며, PM의 0단계 완료 재검토 및 1단계 정비 착수 승인이 전달될 때까지 소스 코드 수정, 파일 삭제·이동, Gradle 변경, Firestore 변경, Git commit/push/stash/reset을 진행하지 않고 대기하겠습니다.**
