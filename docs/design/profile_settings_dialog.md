# [상세 설계서] 내 프로필 & 화면 설정 공통 팝업 (Quick Profile & Display Settings Dialog)

- **문서 ID**: `DES-POPUP-PROFILE-01`
- **관련 파일**: `IrisQuickProfileDialog.kt` (`IrisQuickProfileDialog`, `IrisProfileAvatarButton`, `ZodiacFaceAvatar`), `ProfileAvatarManager.kt`, `AppFontScale.kt`, `PreferencesManager.kt`, `GlobalCheerManager.kt`, `FirebaseCheerRepository.kt`
- **진입점**: `MainScreen.kt` `LocalQuickProfileLauncher` (모든 5개 탭 우상단 `IrisProfileAvatarButton` 및 `AiCoachBottomSheet` 경유)
- **상태**: `[~]` 프로덕션 5섹션 UI 동작 중 (닉네임 저장소 이중화 누락 버그 및 `firestore.rules` `#tagCode` 충돌 확인됨)

---

## 1. 개요 (Overview)

앱 어디서나 우상단 프로필 아바타 버튼(`IrisProfileAvatarButton`, `40.dp` 원형 + 우하단 `16.dp` `Tune` 배지)을 눌러 호출하는 전역 퀵 설정 팝업입니다. **인라인 닉네임 수정**, **루미 & 12종 조디악 프로필 얼굴 선택**, **1-Tap 글씨 크기 변경**, **6종 화면 컬러톤 변경**, **안드로이드 알림 채널 사운드 설정 이동** 5개 섹션을 단일 스크롤 다이얼로그(`0.92f` 폭, `max 460.dp`)에 제공합니다.

---

## 2. 화면 설계 (5-Section Dialog Layout)

```
┌────────────────────────────────────────┐
│ [ZodiacFaceAvatar 52dp] 내 프로필 & 화면 설정 [✕]│  <-- Section 1: 헤더 & 순수 닉네임
│   한글  [ 🖊️ 이름 변경 ]                 │      (레거시 #태그 비노출)
│   No.00 오리지널 루미                   │
├────────────────────────────────────────┤
│ ┌────────────────────────────────────┐ │  <-- [이름 변경] 탭 시 펼침 (최대 16자)
│ │ [ 닉네임 입력창 ]   [저장] [취소]  │ │
│ └────────────────────────────────────┘ │
├────────────────────────────────────────┤
│ [2] 루미 프렌즈 프로필 얼굴    N / 12  │  <-- unlockedFriendsCount / 12 (No.00 제외)
│  ┌──────────────────────────────────┐  │
│  │ No.00 오리지널 3D 루미 (항상 해금)│  │  <-- 풀폭 스타터 카드
│  └──────────────────────────────────┘  │
│  [01 쥐] [02 소] [03 호랑이] [04 🔒]   │  <-- 4×3 조디악 페이스 그리드
│  [05 🔒] ...                [12 🔒]   │      (Starter-3: 01~03 첫날부터 무료 해금!)
│  [ ❄️ 응원 탭에서 3D 프렌즈 모으기 → ] │  <-- 12종 미만 시 노출 (Tab 2 이동)
├────────────────────────────────────────┤
│ [3] 글씨 크기 (1-Tap)                  │  <-- AppFontScaleManager
│  [ 보통 100% ] [ 크게 115% ] [ 아주크게 130% ]
├────────────────────────────────────────┤
│ [4] 화면 컬러톤 (2열 6종 스와치)        │  <-- AppColorTone (0 무료 / 1~5 Pro 잠금)
│  [화이트] [그린🔒] [블루🔒] ...         │
├────────────────────────────────────────┤
│ [5] 🔔 휴대폰 시스템 알림음 설정     ❯ │  <-- ACTION_CHANNEL_NOTIFICATION_SETTINGS
└────────────────────────────────────────┘
```

---

## 3. 데이터 설계 (Data Models & Unlock Rules)

| 항목 | 저장소 / 클래스 | 세부 규칙 |
| :--- | :--- | :--- |
| **프로필 아바타 해금** | `ProfileAvatarManager.kt` (`eye_exercise_prefs` / `selected_profile_zodiac_id`) | `STARTER_UNLOCKED_IDS = setOf(0, 1, 2, 3)` — **No.00 오리지널 루미 + 스타터 3종(01 쥐, 02 소, 03 호랑이)은 설치 첫날부터 무료 해금**. `No.04~12`는 `SnowmanGalleryManager.collectionList` 수집 시 해금. |
| **아바타 얼굴 크롭** | `ZodiacFaceAvatar` | `scaleX/Y = 1.48f`, `BiasAlignment(0f, -0.58f)`, 잠금 시 `alpha = 0.32f`. |
| **글꼴 배율** | `AppFontScaleManager` (`eye_exercise_prefs` / `app_font_scale_step`) | `NORMAL(1.00f)`, `LARGE(1.15f)`, `EXTRA_LARGE(1.30f)` → `MainActivity` `LocalDensity` 즉시 반영. |
| **화면 컬러톤** | `ColorTonePreferences` (`appearance_v1.txt`) | `AppColorTone.entries` 6종 (`WHITE` 무료, 나머지 5종 `entitlementManager.isColorToneUnlocked(index)` 검증 → 잠금 시 페이월 이동). |
| **알림음 채널 이동** | `Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS` | 대상 채널 ID: `"irisfit_cheer_channel_v2"` (미지원 시 `ACTION_APP_NOTIFICATION_SETTINGS` 폴백). |

---

## 4. 기능 설계: 닉네임 변경 플로우 (`IrisQuickProfileDialog.kt:339-350`)

1. 사용자가 `[이름 변경]` 클릭 → `OutlinedTextField` (최대 16자) 표시.
2. `[저장]` 클릭 시 실행 순서:
   - `PreferencesManager.userNickname = clean` (`eye_exercise_prefs` 저장)
   - `GlobalCheerManager.setMyNicknameInMemory(clean)` (메모리 상태 갱신)
   - `FirebaseCheerRepository.registerProfileForUid(uid, clean, "")` (Firestore `users/{uid}` 및 `handles/{sha256(clean.lowercase())}` 기록 시도)

---

## 5. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **CRITICAL** | `FirebaseCheerRepository.kt:135-190` vs `firestore.rules:41-43` | `IrisQuickProfileDialog`가 `tagCode = ""`로 순수 닉네임을 저장하나, `firestore.rules`의 `validUser()`는 `tagCode.matches('^[0-9]{4}$')` 및 `handle == nickname + '#' + tagCode`를 강제하므로 **운영 보안 규칙에서 100% `PERMISSION_DENIED` 실패**함. 또한 `handles/{sha256(nickname)}`은 전역 유일키이므로 문서가 표방하는 "동명이인 허용"과 구조적으로 충돌하며, 타인의 핸들 덮어쓰기/충돌 검사도 누락됨. |
| **HIGH** | `IrisQuickProfileDialog.kt:339-350` | `eye_exercise_prefs`에만 `user_nickname`을 저장하고 `iris_global_cheer_prefs`에는 기록하지 않음! 프로세스 재시작 시 `GlobalCheerManager.init()`가 `iris_global_cheer_prefs`에서 구/빈 닉네임을 읽어오는 불일치 버그 발생. |
| **MEDIUM** | `CheerTab.kt:591` (`GoogleAuthManager`) | Google 계정 연동(`linkWithCredential`) 기능이 구 인라인 다이얼로그(Dead Code)에만 남아 있어 `IrisQuickProfileDialog`에서는 Google 계정 백업/연동을 수행할 수 없음. |
