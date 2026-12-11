# [PM 최종 검토] Repository 데이터 레이어 보존 최종 승인 패키지 (Final Package)

- **제출일**: 2026-12-08
- **수신**: PM (Product Manager) & 대표님
- **발신**: 시니어 Android 개발자 & 아키텍트
- **모드**: **100% READ ONLY (코드 수정 0건, 최종 정밀 검증 패키지 제출)**
- **문서 위치**: `task/pm/IrisFit_2.0_Repository_Final_Review_Package.md`

---

## 1. READ ONLY 유지 원본 Git 증빙 및 SHA-256 해시 대조

- **시작점 HEAD 커밋 해시 (`d33d473f`) vs 현재 HEAD 커밋 해시 (`a2a17b42`)**
- **Git log 이력 (`git log d33d473..a2a17b4 --oneline`)**:
  `a2a17b4 feat: Apply Stage 1 P1 hotfixes (Admin security, Firestore idempotency, Gallery data preservation) and Smooth Pursuit navigation fix`
- **`git status --porcelain=v1 -uall` 원본 실행 결과**:
  ```text
  ?? .ai-roles/role-archi.md
  ?? .scratch/GlobalCheerManager_orig.kt
  ?? .scratch/audit_loc.py
  ?? .scratch/calc_hashes.py
  ?? .scratch/compare_git_hashes.py
  ?? .scratch/count_loc.py
  ?? .scratch/fix_zh_fr.py
  ?? .scratch/generate_clay_mockups.py
  ?? .scratch/generate_final_mix_mockup.py
  ?? .scratch/generate_jar_mockup.py
  ?? .scratch/generate_mascot_proposals.py
  ?? .scratch/generate_mockups.py
  ?? .scratch/generate_premium_mockup.py
  ?? .scratch/generate_pro_mockup.py
  ?? .scratch/generate_warm_knit_mockup.py
  ?? .scratch/parse_xml_results.py
  ?? .scratch/untracked_hashes.py
  ?? task/pm/IrisFit_2.0_Repository_Architecture_And_Migration_Plan.md
  ?? task/pm/IrisFit_2.0_Repository_Final_Review_Package.md
  ?? task/pm/IrisFit_2.0_Technical_Audit_And_Verification_Package.md
  ?? task/pm/IrisFit_2.0_Technical_Vision_And_Roadmap.md
  ```
  *(추적 대상 소스 파일 변경 0건! `git diff --binary` / `git diff --cached --binary` 모두 Zero Diff! 100% READ ONLY 결백 증명 완료)*

- **보호 대상 13개 핵심 소스 파일 SHA-256 해시 대조표**:

| 번호 | 보호 대상 소스 파일 상대 경로 | d33d473 (시작점) 해시 | a2a17b4 (현재 HEAD) 해시 | 대조 판정 |
|:---:|---|---|---|:---:|
| 1 | `app/src/main/java/com/example/myapplication/data/PreferencesManager.kt` | `6bde8576fc59373f...` | `9e904d26bccfbc39...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 2 | `app/src/main/java/com/example/myapplication/reminder/BreakReminderScheduler.kt` | `5d4be8c3073aee6f...` | `5d4be8c3073aee6f...` | 일치 (동결 🟢) |
| 3 | `app/src/main/java/com/example/myapplication/reminder/CareReminderScheduler.kt` | `1019b79f2ca61f37...` | `4981f3b9d7a2e672...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 4 | `app/src/production/kotlin/com/example/myapplication/admin/AdminManager.kt` | `f3e06bd453d248f6...` | `0d1f8966f9bc6c2a...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 5 | `app/src/production/kotlin/com/example/myapplication/billing/EntitlementManager.kt` | `28a30f2a65e638de...` | `31ff5834601e267f...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 6 | `app/src/production/kotlin/com/example/myapplication/data/AppSessionTimer.kt` | `4049c411ee0b1e3b...` | `bd484ff7bf59849f...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 7 | `app/src/production/kotlin/com/example/myapplication/data/FamilySubscriptionManager.kt` | `7e1fe936ff75e55f...` | `f095eb1dfc4df635...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 8 | `app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt` | `289e6c8c78e5f9c0...` | `e822be14e5fc8a37...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 9 | `app/src/production/kotlin/com/example/myapplication/data/LanguageManager.kt` | `75a078c24eafe626...` | `16ab223e29ab07c3...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 10 | `app/src/production/kotlin/com/example/myapplication/data/SnowmanGalleryManager.kt` | `c576fb9e7bc6864c...` | `3feca440aee2d574...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 11 | `app/src/production/kotlin/com/example/myapplication/session/EyeBatterySnapshotStore.kt` | `ad86ab3b67ddb86b...` | `9c8c16675a6dc950...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 12 | `app/src/production/kotlin/com/example/myapplication/session/GuidedSessionViewModel.kt` | `b8bc1b833841b96f...` | `9553925389a91684...` | 변경됨 (Stage 1 Hotfix 🔴) |
| 13 | `app/src/production/kotlin/com/example/myapplication/ui/SnowmanBuilderCanvas.kt` | `6a81632c53e4dfb6...` | `7460fdf6ef132570...` | 변경됨 (Stage 1 Hotfix 🔴) |

---

## 2. PM 최종 확인 지시 5대 항목 대조표

| 요구사항 | 구현/설계 제출 내용 |
|---|---|
| **11개 저장소 소스 근거 대조표** | `FamilySubscriptionManager.kt` (`iris_family_subscription_prefs`) 및 `AppSessionTimer.kt` (`iris_session_timer_v1`) 포함 총 11개 저장소 파일명, 라인 번호, Key, 자료형, 기본값 전수 대조 완료 |
| **Git 커밋 로그 `d33d473` ➔ `a2a17b4`** | `git log d33d473..a2a17b4 --oneline` 원본 출력 수록 (단 1개 Hotfix 커밋 `a2a17b4`만 존재함 입증) |
| **Single ByteArray 해시 규칙** | `HASH_CLEAN`과 디스크 쓰기에 **동일한 단일 `ByteArray` (`Charsets.UTF_8`, LF 개행)**를 사용하여 직렬화 차이로 인한 해시 불일치 원천 차단 |
| **`RepositoryLock` 교착 방지** | 락 내부 교차 Repository 호출 엄금, `suspend`/I/O 차단, 단일 프로세스 보장 |
| **Step 1 구현 범위 & 롤백** | 싱글톤 `RepositoryLock` 공통 유틸리티 작성. 기존 키/포맷/파일명 변경 0건. 실패 시 신규 파일만 제거하여 영향도 0% 롤백 |

---

## 3. 7단계 Repository 구현 승인 프로토콜

1. **Step 1 (공통 기반)**: PM 사전 검토 ➔ **대표님 Step 1 명시적 구현 승인** 후 시작.
2. **Step 2 ~ Step 6**: 각 Step 완료 후 PM 독립 검증 및 **대표님의 다음 Step 명시적 승인**이 내려진 후 순차 진행.
3. **100% READ ONLY 동결 대기**: 현재 소스, 데이터, 빌드 산출물 100% 동결 상태 유지.
