# [상세 설계서] 눈송이 응원 탭 메인 & 3D 눈사람 게이미피케이션 (Snowflake Cheer Tab)

- **문서 ID**: `DES-TAB-CHEER-01`
- **관련 파일**: `CheerTab.kt`, `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt`, `SnowmanSoundManager.kt`, `GlobalCheerManager.kt`, `FirebaseCheerRepository.kt`
- **연계 팝업/시트 설계서**: [profile_settings_dialog.md](profile_settings_dialog.md) (`IrisQuickProfileDialog`), [send_cheer_bottom_sheet.md](send_cheer_bottom_sheet.md) (응원 보내기/수신함 바텀시트)
- **미사용(Dead Code) 참조 파일**: `CheerTab.kt:469-653` (구 인라인 프로필 다이얼로그), `GoogleAuthManager.kt` (도달 불가!), `SnowmanBuilderCanvas.kt`, `ShortsRemixShareManager.kt`
- **상태**: `[~]` 프로덕션 UI 및 3D 게이미피케이션 구현 완료 (Firestore 보안 규칙 불일치, 7일 동결 그리드 카운터 불일치, `GoogleAuthManager` 미연결 결함 식별됨)

---

## 1. 개요 (Overview)

눈송이 응원 탭(`CheerTab.kt`, Tab index `2`)은 사용자가 매일 눈 휴식 습관을 실천하고 친구와 따뜻한 응원을 주고받으며 **12종 조디악 3D 눈사람 블라인드 박스(Stage 0~5)**를 성장·수집·업그레이드(★1~★3)하는 소셜 게이미피케이션 화면입니다.

---

## 2. 화면 설계 (Screen, Cards & Dialogs)

### 2.1 메인 탭 구조 (`CheerTab.kt`)
```
┌────────────────────────────────────────────────────────┐
│  눈 건강 응원 릴레이             [아바타 ──▶ QuickProfile]│  <-- IrisScreenHeader
├────────────────────────────────────────────────────────┤
│ [1] 상단 3D 도감 배너 (Surface onClick ──▶ 진열장 팝업)  │
│     🧊 루미 프렌즈 3D 도감                 N / 12 해금  │
├────────────────────────────────────────────────────────┤
│ [2] 3D 눈사람 블라인드 박스 쇼케이스 (IrisCard)          │
│     ├─ 헤더: 미스터리 타이틀(Stage<5) / 캐릭터명 + Stage X/5│
│     ├─ Snowman3DInteractiveCanvas (204dp / 232dp)      │  <-- 360° 관성 회전 + 탭 젤리 바운스
│     ├─ 5단계 세그먼트 프로그레스 바                      │
│     ├─ 일일 성장 리듬 필: 오늘 성장 X/2 · 보내기 · 답장  │
│     │   + 우측 습관 배지 (오늘 눈 휴식 완료 / 필요)      │
│     ├─ [Stage 5 조건부 패널]                            │
│     │   ├─ 습관 미완료: [눈 휴식 시작하기] ──▶ Home 탭  │
│     │   ├─ 습관 완료 + Pro: [블라인드 박스 개봉]        │
│     │   └─ 습관 완료 + Free: [업그레이드 보관] / [초기화]│
│     └─ 하단 액션 버튼 2종                               │
│         [ ➢ 응원 보내기 / 쿨타임 ]  [ ✉️ 받은 응원 (N) ] │
└────────────────────────────────────────────────────────┘
```

### 2.2 내부 호스팅 팝업 / 바텀시트 목록 (`CheerTab.kt`)
| 컴포넌트 | 위치 | 도달 여부 | 설명 |
| :--- | :--- | :---: | :--- |
| **Send Cheer ModalBottomSheet** | `CheerTab.kt:656-983` | **활성** | 닉네임 검색 검증, 4종 라디오 프리셋, 서버 전송 / 딥링크 공유 ([상세 설계](send_cheer_bottom_sheet.md)) |
| **Received Cheer Inbox Sheet** | `CheerTab.kt:986-1114` | **활성** | 최대 2슬롯 수신함, `[감사 답장 (+1)]`, 답장 링크 공유 ([상세 설계](send_cheer_bottom_sheet.md)) |
| **12종 3D 도감 진열장 Dialog** | `CheerTab.kt:1117-1255` | **활성** | 3×4 그리드 (`No.01`~`No.12`, 각 `76.dp`), 미해금 시 실루엣, 비Pro 시 7일 동결/업그레이드 배너 |
| **360° 3D 정밀 감상 Inspector** | `CheerTab.kt:1258-1330` | **활성** | 개봉 직후 또는 도감 수집 아이템 탭 시 오픈 (`248.dp` 360° 회전, `No.XX · ★N · 완료일 · 함께한 친구 3명`) |
| **구 인라인 프로필 편집 Dialog** | `CheerTab.kt:469-653` | **DEAD** | `showProfileDialog`가 `false` 고정. `GoogleAuthManager` 연동과 실시간 서버 🟢/🟠/🔴 도트가 이 데드 블록 안에만 존재! |

---

## 3. 데이터 설계 (Data Models, 3D Assets & Persistence)

### 3.1 3D 캐릭터 카탈로그 (`SnowmanZodiacCatalog`, `Snowman3DInteractiveCanvas.kt`)
* `themeId = 0`: `lumi_origin_00` (No.00 오리지널 루미 — 프로필 전용 기본 캐릭터)
* `themeId = 1..12`: `snowman_zodiac_01..12` (12지신 조디악 아트토이: 쥐, 소, 호랑이, 토끼, 용, 뱀, 말, 양, 원숭이, 병아리, 강아지, 돼지)
* **3D 물리/렌더링**:
  - 수평 360° Yaw 드래그 (`VelocityTracker` + `exponentialDecay` 턴테이블 관성), 수직 Pitch `-42°..+42°`.
  - 탭 시 젤리 Squash & Stretch + 파티클 버스트 + `SnowmanSoundManager.playStageTouchSound()` (44.1kHz PCM 합성: 0단계 눈 밟는 소리, 1~2 마림바, 3 실로폰 코드, 4 크리스탈, 5 오르골 아르페지오; `RINGER_MODE_NORMAL` 준수).
  - 더블 탭 시 정면 리셋. 후면(`|wrappedYaw| > 90°`) 회전 시 `ZodiacCollectorBackMedallion` (`IRISFIT`, 번호, 스타 레벨) 표출.

### 3.2 블라인드 박스 성장 및 7일 동결 유예 정책 (`SnowmanGalleryManager.kt`)
* **성장 규칙**:
  - 스테이지: `Stage 0 → 5` (일자를 넘겨도 영속 유지).
  - 일일 성장 상한: **최대 +2/일** (응원 보내기/링크 공유 `+1` + 감사 답장/딥링크 수신 `+1` → 1사이클 최소 3일).
  - **개봉 관문**: `snowmanStage >= 5 && hasCompletedEyeHabitToday` (`sessionModel.records` 당일 1건 이상).
* **추첨 및 업그레이드 규칙**:
  - `getOrRollPendingThemeId()`: 미수집 조디악(1~12) 중 중복 없이 무작위 추첨 → 12종 모두 수집 시 `starLevel < 3` 항목 중 무작위 추첨하여 스타 레벨 업그레이드 (`MAX_STAR_LEVEL = 3`).
* **Pro 만료 7일 동결 유예 (`enforceProCollectionPolicy`)**:
  - `billingSyncSettled == true` 이후 비Pro 상태 진입 시 `snowman_pro_frozen_since_ms` 기록 → 7일(`GRACE_FREEZE_DAYS = 7`) 경과 시 영구 보관 컬렉션 초기화.

### 3.3 SharedPreferences 저장소 키
| 파일명 | 주요 키 |
| :--- | :--- |
| `iris_global_cheer_prefs` | `snowman_persistent_stage` (`0..5`), `daily_send_growth_count` (`0..1`), `daily_reply_growth_count` (`0..1`), `cheer_sent_count_today`, `cheer_received_count_today`, `last_sent_timestamp`, `last_cheer_date`, `cheer_receiving_enabled`, `cheer_inbox_json` (최대 2), `cheer_pending_queue_json` (최대 10, TTL 7일), `cheer_recent_friends_json` (최대 10), `cheer_sent_today_json`, `cheer_dynamic_users_json` (최대 40), `user_nickname`, `user_tag_code` |
| `iris_snowman_gallery_prefs` | `snowman_collection_json` (파싱 오류 시 `_raw_corrupted` 백업), `snowman_cycle_count`, `snowman_pending_blindbox_theme_id`, `snowman_pro_frozen_since_ms` |

---

## 4. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `CheerTab.kt:469-653` & `GoogleAuthManager.kt` | 구 프로필 다이얼로그(`showProfileDialog`)가 `false` 고정 데드 코드가 되면서, **Google 계정 연동(`GoogleAuthManager`)과 서버 연결 상태 인디케이터(🟢/🟠/🔴)**에 사용자가 접근할 경로가 완전히 사라짐. `IrisQuickProfileDialog`로 이관하거나 정리 필요. |
| **MEDIUM** | `CheerTab.kt` 상단 배너 vs 3×4 도감 그리드 | Pro 만료 7일 동결 유예(`!isProUnlocked && isCollectionFrozen`) 중 상단 카운터는 `unlockedZodiacMap.size`를 표시하나, 도감 그리드는 `if (isProUnlocked)`만 체크해 모든 항목이 잠금 실루엣으로 표시되는 UI 불일치 발생. |
| **MEDIUM** | `CheerTab.kt` `LaunchedEffect(Unit)` → `GlobalCheerManager.init()` | 탭 전환으로 `CheerTab`에 재진입할 때마다 `GlobalCheerManager.init(context)`와 `FirebaseCheerRepository.initialize(context)`가 반복 호출되어 프로필 등록/FCM 토큰 조회가 중복 실행됨. |
| **LOW** | `SnowmanBuilderCanvas.kt`, `ShortsRemixShareManager.kt` | 0개 호출부의 데드 코드. |
