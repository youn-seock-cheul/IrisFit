# 🏗️ [IrisFit 2.0 PM 제출용] 정비 개발 계획 및 작업 범위 제안서 (수정 3차)

> **문서 상태**: **PM 정밀 검토 보완 반영본** (구현 착수 전 최종 승인 대기)  
> **작성 일자**: 2026-12-06  
> **저장 위치**: `task/pm/IrisFit_2.0_Development_Workplan.md`  
> **총괄 관리자**: ASO Specialist & 4단계 표준 추적 총책임자  
> **PM 지침 준수**:  
> - Git 작업 트리(Modified 19개, Untracked 19개) 변경 없이 보존  
> - Firestore 패밀리 컬렉션(`family_subscriptions`, `companion_groups`) 서버 읽기/쓰기 권한 100% 유지  
> - `READ_CONTACTS` Manifest 선언, 요청 코드, 의존 관계 종합 정리  
> - Eye Battery 산식 기존 승인 표준 반영 (휴식 +12, 눈 운동 +20, 상한 각 +200, 최대 100, 자정 초기화)  
> - 100% READ ONLY 유지 (소스 코드 수정/삭제/이동 및 Git commit/stash/reset 금지)  

---

## 📌 1. 정비 개발 단계 및 PM 보완 내역

| 정비 단계 | 조정 내용 | 세부 통제 및 준수 방침 |
|---|---|---|
| **0단계** | Git 기준점 & 데이터 안전 | HEAD(`d33d473f2904`) 및 작업 트리(Modified 19개, Untracked 19개) 상태 보존, `irisfit-2.0-baseline-v0` 태그 관계 명시 |
| **1단계** | 미매핑 레거시 파일 분류 | 미매핑 7종 파일의 참조 관계 및 재활용 가능성 분류 (삭제 금지) |
| **2단계** | 소셜 기능 & Firestore 보존 | 패밀리 공유 컬렉션 읽기/쓰기 권한 100% 유지, 소셜 컬렉션 보존, `READ_CONTACTS` 의존 구조 정돈 |
| **3단계** | [완전 제외] 아키텍처 리팩토링 | 핵심 기능 정비 범위에서 완전 제외 (별도 과제로 이관) |
| **4단계** | 회귀 테스트 & Release 검증 | 115개 유닛 테스트 통과 + 승인된 점수 산식(휴식 +12, 운동 +20, 상한 각 +200, 최대 100) 반영 24개 시나리오 회귀 검증 |

---

## 📌 2. 단계별 세부 수행 계획

### 0단계: Git 및 데이터 안전 기준점 확보 (Phase 0: Safety & Baseline Setup)
* **목적**: 정비 작업 착수 직전 복구 가능한 원천 기준점 명시 및 작업 트리 보존.
* **Git 상태 및 태그 관계 명시**:
  - **현재 브랜치**: `master` (origin/master와 동일)
  - **HEAD 커밋**: `d33d473f2904019b9a48df53ea1b69cff4af3cba` (`fix: restore missing gym_focus_guide keys correctly`)
  - **작업 트리 상태 보존**: Modified 19개 파일 및 Untracked 19개 파일은 `git commit`, `git stash`, `git reset`, `git clean` 없이 현재 상태 그대로 안전 보존함.
  - **태그 생성 관계**: 생성할 `irisfit-2.0-baseline-v0` 태그는 현재 HEAD 커밋(`d33d473f2904`) 노드를 가리키며, 작업 트리의 수정사항을 커밋하거나 변경하지 않고 기준점 커밋을 식별하는 용도로만 사용함.
* **원장 데이터 안전 기준점**:
  - **원장 파일 위치**: runtime `context.filesDir/guided_sessions_v1.txt`
  - **데이터 보존 방침**: 기존 원본 파일 및 사용자 설정은 **100% 보존**되며 변경/삭제되지 않음.
* **완료 조건**: Git 상태 기록 제출 및 PM 승인 후 기준점 태그 생성.

---

### 1단계: 미매핑 레거시 파일 참조 관계 분류 (Task 1: Unmapped File Reference Classification)
* **목적**: `src/main/java/` 아래 미매핑 파일 7종을 삭제하지 않고 Debug/테스트/개발도구 참조 관계 분류.
* **미매핑 파일 7종 참조 관계 분류 매트릭스**:

| 파일명 / 경로 | 현행 컴파일 상태 | 참조 관계 및 주요 역할 분류 | 향후 활용 방안 |
|---|---|---|---|
| `src/main/java/.../MainActivity.kt` | Unmapped (미컴파일) | 레거시 단일 액티비티. `production/kotlin/MainActivity.kt`로 대체됨 | 레거시 구조 참고용 보존 (삭제 안 함) |
| `src/main/java/.../ui/AiCoachChatDialog.kt` | Unmapped (미컴파일) | 레거시 AI 대화 창. `AiCoachBottomSheet.kt`로 대체됨 | 바텀시트 미지원 구형 기기 백업 UI로 보존 |
| `src/main/java/.../ui/CalibrationScreen.kt` | Unmapped (미컴파일) | 시선 추적 5포인트 캘리브레이션 뷰 | 시선 추적 테스트/QA 도구로 보존 |
| `src/main/java/.../ui/DynamicIconSelectorDialog.kt` | Unmapped (미컴파일) | 레거시 동적 아이콘 선택 창 | 개발 테스트용 다이얼로그로 보존 |
| `src/main/java/.../ui/PrivacyPolicyDialog.kt` | Unmapped (미컴파일) | 레거시 약관 창. `production/kotlin/ui/PrivacyPolicyDialog.kt`로 대체됨 | 레거시 참고용 보존 |
| `src/main/java/.../ui/WellnessHome.kt` | Unmapped (미컴파일) | 레거시 홈 화면. `production/kotlin/ui/WellnessHome.kt`로 대체됨 | 레거시 참고용 보존 |
| `src/main/java/.../ui/YouTubeAccessibilityGuideDialog.kt` | Unmapped (미컴파일) | 접근성 가이드 안내 창 | 개발/연구용 도구로 보존 |

* **완료 조건**: 7종 파일에 대한 참조 분류 보고서 제출 (소스 파일 삭제 0건).

---

### 2단계: 소셜 기능 정비 & 패밀리 구독 보존 (Task 2: Social Cleanup & Family Subscription Retention)

* **Firestore 컬렉션별 보존 및 서버 권한 관리 제안**:
  - **1:4 패밀리 공유 컬렉션 (`family_subscriptions`, `companion_groups`)**:
    - **서버 읽기·쓰기 권한 100% 유지 (차단 절대 금지)**. `FamilySubscriptionManager.kt`, `CompanionGroupManager.kt`, `FamilySubscriptionDialog.kt` 및 1:4 공유 기능이 정상 동작하도록 서버 Security Rules 권한을 변경 없이 완전히 유지함.
  - **소셜 응원 컬렉션 (`users`, `cheer_cards`, `community_relays`, `global_stats`)**:
    - 기존 사용자 데이터를 영구 보존하며, 소셜 기능 정비 시 클라이언트 단위의 미사용 쓰기 이벤트만 정돈함.
* **`READ_CONTACTS` 권한 종합 대조**:
  - **Manifest 선언**: `app/src/main/AndroidManifest.xml` 상단에 `<uses-permission android:name="android.permission.READ_CONTACTS" />` 추가 선언됨.
  - **실제 권한 요청 코드**: `src/production/kotlin/com/example/myapplication/ui/GlobalCheerCard.kt` 내 `contactsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`.
  - **의존 관계**: `GlobalCheerCard.kt`에서 로컬 주소록 친구를 찾아 응원 카드를 보내는 기능에 의존함.
  - **정비 제안**: 소셜 응원 기능 미사용 정비 확정 시, 실제 소스 코드 상의 요청 핸들러와 매니페스트 선언을 함께 안전하게 정리함 (별도 사용자 승인 전 소스 변경 금지).
* **완료 조건 및 테스트**: `./gradlew app:verifyReleaseBoundary` 통과, JVM 115개 유닛 테스트 100% PASS.

---

### 3단계: [완전 제외] Repository / UseCase 아키텍처 리팩토링 (Task 3: Excluded from Current Scope)
* **PM 지침 준수**: **이번 정비 작업의 필수 범위에서 완전 제외함**.
* **향후 방침**: IrisFit 2.0 핵심 기능 및 오프라인 정비 완료 후, 별도의 아키텍처 개선 과제로 PM/사용자 승인을 받아 추진함.

---

### 4단계: 24개 시나리오 회귀 테스트 및 Release 검증 (Task 4: 24 Scenario Regression & Release Verification)

* **115개 유닛 테스트 기준 유지**: `./gradlew app:testDebugUnitTest --rerun-tasks` (115개 test cases 100% PASS).
* **기존 승인 점수 산식 표준 대조 반영 (EyeBatteryEngine 스펙)**:
  - **30초 눈 휴식 완료**: **`+12%`** (`REST_RECOVERY_PERCENT = 12`)
  - **안구 운동 완료**: **`+20%`** (`TRAINING_RECOVERY_PERCENT = 20`)
  - **일일 보상 상한**: 휴식 상한 `+200%`, 운동 상한 `+200%` (`coerceAtMost(200L)`)
  - **배터리 최고치 캡**: **`최대 100%`** (`coerceIn(0, 100)`)
  - **자정 리셋**: **`자정 (00:00) 날짜 변경 시 100% 초기화 및 당일 스냅샷 저장`**
* **24개 세부 검증 시나리오 매트릭스**:

| 번호 | 검증 시나리오명 | 사전 조건 | 실행 절차 | 기대 결과 | 실패 기준 |
|---|---|---|---|---|---|
| **S-01** | 초기 설치 배터리 점수 | 신규 설치 / 사용 기록 없음 | 앱 최초 기동 및 홈 화면 진입 | 배터리 점수 100% (`OPTIMAL`) 표시 | 점수가 100%가 아니거나 에러 발생 |
| **S-02** | 60분 사용 배터리 차감 | 전경 사용시간 60분 적재 | 배터리 연산 엔진 실행 | 배터리 점수 80% (`OPTIMAL`) 차감 계산 | 점수 차감 오차 발생 시 |
| **S-03** | 120분 사용 상태 전이 | 전경 사용시간 120분 적재 | 배터리 연산 엔진 실행 | 점수 60% 및 상태 `CAUTION` 전이 | 상태 전이 미발생 시 |
| **S-04** | 180분 사용 경고 전이 | 전경 사용시간 180분 적재 | 배터리 연산 엔진 실행 | 점수 40% 및 상태 `WARNING` 전이 | `WARNING` 미전이 시 |
| **S-05** | 240분 사용 위험 전이 | 전경 사용시간 240분 적재 | 배터리 연산 엔진 실행 | 점수 20% 및 상태 `DANGER` 전이 | `DANGER` 미전이 시 |
| **S-06** | 야간 사용시간 가중치 | 22:00~06:00 사이 사용 | 야간 가중치(1.5x) 연산 실행 | 주간 대비 1.5배 빠른 점수 차감 | 가중치 미적용 시 |
| **S-07** | 동영상/게임 가중치 | 비디오/게임 전경 실행 | 가중치(1.2x) 연산 실행 | 일반 앱 대비 1.2배 빠른 차감 | 가중치 미적용 시 |
| **S-08** | 30초 휴식 회복 연산 | 30초 눈 휴식 세션 완주 | `confirm()` 실행 및 원장 저장 | **배터리 점수 +12% 회복 상승** (`REST_RECOVERY_PERCENT=12`) | 회복 점수 오차 발생 시 |
| **S-09** | 안구 운동 회복 연산 | 안구 운동(3D/Gym) 완주 | `completeWorkout()` 실행 | **배터리 점수 +20% 회복 상승** (`TRAINING_RECOVERY_PERCENT=20`) | 회복 점수 오차 발생 시 |
| **S-10** | 휴식 일일 보상 상한 | 당일 30초 휴식 17회 이상 완주 | 배터리 연산 엔진 실행 | **휴식 누적 보상 상한 +200% 제한 적용** | 상한 초과 적용 시 |
| **S-11** | 운동 일일 보상 상한 | 당일 안구 운동 11회 이상 완주 | 배터리 연산 엔진 실행 | **운동 누적 보상 상한 +200% 제한 적용** | 상한 초과 적용 시 |
| **S-12** | 배터리 점수 100% 캡 | 휴식/보너스로 점수 > 100% | 배터리 연산 엔진 실행 | **배터리 점수 최대 100% 캡 제한** | 100% 초과 표시 시 |
| **S-13** | 자정 (00:00) 초기화 | 자정 날짜 변경 브로드캐스트 | `refreshDate()` 실행 | **당일 스냅샷 저장 및 배터리 점수 100% 초기화** | 초기화 미발생 시 |
| **S-14** | Usage Access 거부 처리 | 사용 접근 권한 미동의 | 홈 배터리 렌더링 진입 | 배터리 점수 `UNMEASURED` 표시 | 앱 Crash 또는 오류 점수 표시 |
| **S-15** | 헬스 연동 거부 처리 | Health Connect 권한 미동의 | 헬스 연동 옵션 활성화 시도 | 헬스 권한 요청 창 연결 및 미동의 시 안함 처리 | 앱 Crash 시 |
| **S-16** | TSV 완주 원장 저장 | 휴식/훈련 세션 완주 | `FileCompletionStorage.save()` | `guided_sessions_v1.txt`에 `v1` TSV 라인 저장 | 원장 파일 누락 또는 포맷 파손 시 |
| **S-17** | TSV 완주 원장 복원 | 기존 `guided_sessions_v1.txt` 존재 | 앱 재기동 및 repository 로드 | 기존 완주 기록 100% 정상 복원 | 기존 완주 기록 누락 시 |
| **S-18** | SharedPreferences 복원 | 닉네임, 루미 좌표 설정 존재 | 앱 재기동 및 뷰 렌더링 | 닉네임 및 루미 화면 위치 100% 복원 | 설정 초기화 현상 발생 시 |
| **S-19** | 5종 색톤 설정 복원 | 특정 색톤 선택 저장 | 앱 재기동 및 테마 적용 | 선택된 색톤 메인 테마 적용 | 색톤 초기화 시 |
| **S-20** | 정시 케어 알림 스케줄링 | 알림 시간 설정 완료 | AlarmManager 스케줄링 | 정시 PendingIntent 알림 등록 | 알림 스케줄 누락 시 |
| **S-21** | 재부팅 알림 자동 재등록 | `BOOT_COMPLETED` 브로드캐스트 | Receiver 동작 시뮬레이션 | 케어 알림 자동 재등록 완료 | 알림 재등록 실패 시 |
| **S-22** | 구글 결제 구매 복원 | 유료 결제 내역 존재 | '구매 복원' 버튼 터치 | `EntitlementManager` Pro 활성화 | 구매 내역 미복원 시 |
| **S-23** | 1:4 패밀리 구독 유지 | 패밀리 초대 코드 존재 | `FamilySubscriptionDialog` 실행 | **패밀리 공유 및 서버 권한 100% 유지 작동** | 패밀리 기능 미작동 시 |
| **S-24** | 상용 아티팩트 빌드 검증 | 빌드 스크립트 실행 | `assembleRelease` & `bundleRelease` | APK/AAB 아티팩트 정상 생성 및 서명 검증 | 빌드 실패 시 |

* **완료 조건**: 115개 유닛 테스트 + 24개 시나리오 회귀 테스트 100% PASS, `app-release.apk` 및 `app-release.aab` 생성 확인.

---

## 📌 3. 정비 작업 일정 및 승인 대기 고지

| 작업 단계 | 주요 작업 내용 | 예상 소요 | 위험 요소 및 회귀 방지책 | 승인 필요 여부 |
|---|---|---|---|---|
| **0단계** | Git 기준점 기록 및 `irisfit-2.0-baseline-v0` 태그 생성 | 0.5시간 | 작업 트리 보존 (commit/reset 금지) | PM 사전 승인 |
| **1단계** | 미매핑 레거시 파일 7종 참조 관계 분류 보고서 작성 | 1시간 | 소스 삭제 없음 (위험 제로) | PM 검토 승인 |
| **2단계** | 소셜 기능 정비 & `READ_CONTACTS` 권한 정비 (패밀리 구독 유지) | 2시간 | 패밀리 서버 권한 100% 유지 / 회귀 테스트 검증 | PM/사용자 승인 |
| **3단계** | **[완전 제외]** 아키텍처 리팩토링 | 0시간 | 범위 제외 | 별도 안건 |
| **4단계** | 115개 유닛 테스트 + 24개 시나리오 회귀 테스트 & Release 검증 | 2시간 | 승인된 점수 스펙(+12, +20, 상한 +200, 최대 100) 회귀 검증 | PM 최종 검토 |

---

## 📌 4. 결론 및 대기 고지

본 **'수정된 IrisFit 2.0 정비 개발 계획서 (수정 3차)'**를 PM 검토용으로 제출하며, **PM 및 사용자분의 단계별 별도 승인이 전달되기 전까지 어떠한 소스 코드 수정, 파일 삭제, 리팩터링, Git commit/reset/stash도 진행하지 않고 READ ONLY 모드로 대기**하겠습니다.
