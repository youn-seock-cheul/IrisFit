# [상세 설계서 04] 눈송이 응원 탭, 프로필 팝업, 보내기·수신함 & Firebase 백엔드 (Cheer Tab)

- **문서 ID**: `SPEC-04-CHEER`
- **관련 파일**: `CheerTab.kt`, `IrisQuickProfileDialog.kt` (`IrisProfileAvatarButton`, `ZodiacFaceAvatar`, `ZodiacLockedFaceSilhouette`), `drawable-nodpi/lumi_origin_profile_3d.webp`, `drawable-nodpi/snowman_zodiac_face_01..12.webp`, `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt`, `ProfileAvatarManager.kt`, `SnowmanSoundManager.kt`, `GlobalCheerManager.kt`, `GoogleAuthManager.kt`, `FirebaseCheerRepository.kt`, `FirebaseSubscriptionRepository.kt`, `IrisFitFirebaseMessagingService.kt`, `CheerNotificationDeleteReceiver.kt`, `firestore.rules`, `functions/index.js`
- **데드 코드**: `SnowmanBuilderCanvas.kt`, `ShortsRemixShareManager.kt` (`GoogleAuthManager.kt`는 페이월·설정 Google 계정 연결로 프로덕션 재연결 완료)
- **상태**: `[x]` Firebase 백엔드 6대 계약 정렬 · Lumi Friends 영구 보존(7일 삭제 제거 + Firestore 볼트 백업) · 유료앱 UX/다국어 정화 완료 · 2027-01-01 갱신: 응원 보내기 성장 상한 `+2`(#63), 프로필 아바타·잠금 실루엣·선택 테두리·헤더 정렬(#64·#65·#68·#69)

---

## 1. 개요 (Overview)

응원 탭(`CheerTab.kt`, Tab `2`)의 **3D 눈사람 블라인드 박스(Stage 0~5)**, **12종 조디악 3D 도감**, 전역 **내 프로필 & 화면 설정 공통 팝업(`IrisQuickProfileDialog`)**, **따뜻한 응원 보내기 · 받은 응원 수신함 바텀시트**, 그리고 **Firebase Firestore / FCM / Cloud Functions** 백엔드 파이프라인의 통합 명세입니다.

---

## 2. 화면 설계 (`CheerTab.kt` & `IrisQuickProfileDialog.kt`)

### 2.1 눈송이 응원 탭 메인 (`CheerTab.kt` — `520.dp` 1열 + 스크롤 단서)
* **상단 3D 도감 배너 (`Surface` onClick → 3×4 도감 팝업)**: `unlockedZodiacCount / 12` 표시.
* **중앙 3D 눈사람 블라인드 박스 (`IrisCard`)**:
  - `Snowman3DInteractiveCanvas` (`204dp` / `232dp`): 수평 360° 턴테이블 관성 회전, 수직 `-42°..+42°`, 탭 젤리 바운스+사운드, 더블탭 정면 복귀, 후면 회전 시 `ZodiacCollectorBackMedallion` 표출.
  - 5단계 프로그레스 + 일일 성장 리듬(`오늘 성장 X/2 · 보내기 · 답장` + 습관 배지).
  - Stage 5 도달 시: 습관 미완료 → `[눈 휴식 시작하기]`(Tab 0) / 완료+Pro → `[블라인드 박스 개봉]` / 완료+Free → `[업그레이드 보관]` / `[초기화]`.
  - 하단 2버튼: `[➢ 응원 보내기 / 쿨타임]` (`showSendSheet`) | `[✉️ 받은 응원 (N)]` (`showInboxSheet`).
* **도감 진열장 & 감상 다이얼로그 (`CheerTab.kt:1117-1330`)**: 3×4 그리드(`76.dp`), 비Pro 7일 동결/업그레이드 배너, `248.dp` 360° 정밀 감상 다이얼로그.

### 2.2 내 프로필 & 화면 설정 공통 팝업 (`IrisQuickProfileDialog.kt`)
* 전역 `LocalQuickProfileLauncher`로 어느 탭에서도 우상단 `IrisProfileAvatarButton`(`40.dp`) 클릭 시 오픈 (`0.92f`, `max 460.dp`).
* **5개 섹션**:
  1. **헤더 & 인라인 닉네임 편집**: 2줄 헤더(PR #69) — 1행은 왼쪽 타이틀(`quick_profile_title`) + 오른쪽 닫기 `IconButton(36.dp)`, 2행은 `52.dp` 활성 아바타 + 순수 닉네임(`#태그` 비노출, 최대 16자) + `[이름 변경]` + 캐릭터 부제목. 부제목은 `profileAvatarTitleKey(effectiveId)`로 계산해 무드 아바타(`101..104`)는 `ProfileAvatarManager.moodTitleKey`, 12지·No.00은 `SnowmanZodiacCatalog.forThemeId(id).titleKey`를 쓴다(무드 ID가 `normalizeThemeId`를 거쳐 `No.05~08` 조디악 이름으로 표시되던 버그 수정). 닉네임은 `PreferencesManager` + `GlobalCheerManager` 메모리 + `FirebaseCheerRepository` 저장.
  2. **루미 & 12종 조디악 얼굴 선택 (`4×3` 그리드)**: **No.00 오리지널 루미 + 무드 아바타 4종(`101..104`)은 첫날 무료 해금**, 12지 조디악(`No.01~12`)은 `SnowmanGalleryManager` 수집 시 해금. 아바타 렌더링(PR #64·#65):
     - **No.00 오리지널 루미**: 프로필 전용 파스텔 3D 이미지 `lumi_origin_profile_3d.webp` (`SnowmanZodiacCatalog.originLumi.drawableRes`).
     - **해금된 12지**: 표정 얼굴 클로즈업 12종 `snowman_zodiac_face_01..12.webp`를 타일 가득 `ContentScale.Crop`으로 표시. 도감·3D 화면은 기존 투명 배경 전신 `snowman_zodiac_XX` 아트를 그대로 사용.
     - **무드 아바타(`101..104`)**: `lumi_mood_1_optimal`~`lumi_mood_4_danger` 스티커를 `0.92` 배율 `Fit`으로 표시.
     - **잠긴 12지**: 얼굴/색이 드러나지 않는 단색 실루엣 대신 **파스텔 3D 프로스티드 점토 실루엣**(`ZodiacLockedFaceSilhouette`)으로 렌더링. 캐릭터별 머리 영역 크롭(`zodiacLockedFaceFrame` 12종, `scale`·`translateYFraction`)으로 전신 `snowman_zodiac_XX` 알파를 잘라 내고, 테마 `accentColor`/`accentDark` 기반 접지 그림자 + 대각선 하이라이트 그라데이션(`BlendMode.SrcIn`) + 좌상단 스페큘러 림(`BlendMode.SrcAtop`)을 오프스크린 레이어에서 합성한다.
     - **선택 상태 강조(PR #68)**: 선택된 타일 테두리·체크 배지·라벨은 `MaterialTheme.colorScheme.primary` 대신 해당 캐릭터의 `spec.accentColor`를 사용하고, 체크 아이콘 잉크는 `selectedCheckTint(accent)`(밝은 파스텔 → 어두운 잉크, 진한 색 → 흰색), 선택 라벨 텍스트는 `selectedAccentText(spec, isDark)`로 대비를 맞춘다. 글씨 크기 카드 선택 강조도 활성 아바타의 `accentColor`를 따른다.
  3. **글씨 크기 1-Tap (3버튼)**: `NORMAL(100%)` / `LARGE(115%)` / `EXTRA_LARGE(130%)`.
  4. **화면 컬러톤 2열 스와치**: 6종(`WHITE` 무료 / 5종 Pro 잠금 → Paywall).
  5. **휴대폰 시스템 알림음 설정**: `ACTION_CHANNEL_NOTIFICATION_SETTINGS` (`irisfit_cheer_channel_v2`).

### 2.3 응원 보내기 & 받은 응원 수신함 바텀시트 (`CheerTab.kt:656-1114`)
* **보내기 시트**: 닉네임 입력 + `[검색]`(`handles/{sha256}` 조회) + 최근 친구 칩 + 상호배타 단일 상태 배너 + 4종 고정 프리셋 라디오 카드 + `[응원 보내고 눈사람 키우기]`(Firestore 전송 + 성장, 하루 보내기 최대 `+2`) + `[다른 폰으로 응원 링크 보내기]`(`ACTION_SEND` `irisfit://cheer?from=...&msg=...`).
* **수신함 시트 (최대 2슬롯)**: 발신자/시간/메시지 + `[❤️ 감사 답장 (+1)]` + `[링크로 답장하기]`.

---

## 3. 데이터 & 백엔드 설계

* **성장 & 보관 규칙**: 일일 최대 `+2/일`. PR #63 (`843df6c`)부터 보내기·링크 공유 성장 상한이 `MAX_DAILY_SEND_GROWTH = 2`, 답장/수신 보너스 `MAX_DAILY_REPLY_GROWTH = 1`이며 두 상한과 함께 오늘 총 성장 상한 `MAX_DAILY_TOTAL_GROWTH = 2`를 적용한다(답장 `+1`은 오늘 총 성장이 `2` 미만일 때만). 하루 성장 표시 필은 `오늘 성장 %d/2 · 보내기 %d/2 · 답장 %d/1`(`cheer_daily_growth_pill_fmt`), 상한 도달 안내 문구도 `오늘 성장 2칸을 모두 채웠어요 · 내일 다시 자라요`로 통일했으며 `GlobalCheerStageATest.testDailyGrowthCaps_AllowTwoSendGrowthWithinDailyTotalTwo`가 세 상수를 검증한다. 최소 3일/사이클, Stage 5 + 당일 눈 습관 1건 이상 시 개봉. 12종 모두 수집 후에는 `★1→★3` 업그레이드. **구독 취소·만료 시에도 Lumi Friends 소장 데이터를 절대 삭제하지 않고 영구 보존**하며(`SnowmanGalleryManager.enforceProCollectionPolicy` 7일 삭제 제거), Google 계정 연결 시 `users/{uid}/vault/lumi_friends`에 경량 백업·재설치 복원을 지원합니다.
* **쿨다운/큐 상수**: `COOLDOWN_MS = 10_000L`, `MAX_INBOX_SLOTS = 2`, `MAX_PENDING_QUEUE = 10`, `QUEUE_TTL_MS = 7일`.
* **사운드 (`SnowmanSoundManager`)**: 44.1kHz PCM 합성 (0 눈 밟기 / 1~2 마림바 / 3 실로폰 / 4 크리스탈 / 5 오르골), `RINGER_MODE_NORMAL` 준수.
* **SharedPreferences**: `iris_global_cheer_prefs`, `iris_snowman_gallery_prefs`, `eye_exercise_prefs`.
* **Cloud Functions (`functions/index.js`)**: `sendCheerPushNotification`(`status == "pending"` 선점, 서버 10s 쿨다운 & 24h 중복 수신자 차단, `getMessaging().send({ fid })`), `sendCheerReactionNotification`(`cheer_reactions/{messageId}` + `recipientAcknowledged == true` 검증).

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `FirebaseCheerRepository.kt` / `MainActivity.kt` | Firebase/Cloud Functions 6대 계약(`#tagCode`, `status="pending"`, `recipientAcknowledged`, `cheer_reactions`, `fid` 토큰, `clear_message_id` 선삭제) 정렬 완료. |
| **RESOLVED** | `CheerTab.kt` | 구 `showProfileDialog` 데드 코드(기술 용어 포함) 제거, `cheer_default_user`/`cheer_sending`, 일일 성장 `weight(1f)`, Stage 5 따뜻한 `tertiaryContainer` 강조, 동결 유예(`isProUnlocked \|\| isCollectionFrozen`) 일치화, 조디악 타이틀 파싱 정리 완료. |
| **RESOLVED** | `IrisQuickProfileDialog.kt` | 닉네임 `iris_global_cheer_prefs` 동기화 및 잠긴 컬러톤 클릭 시 `quick_profile_color_locked_toast` 안내 후 Paywall 이동 적용. |
| **RESOLVED** | `IrisQuickProfileDialog.kt` / `GlobalCheerManager.kt` | 2027-01-01: No.00/12지 파스텔 얼굴 아바타·잠금 3D 실루엣·캐릭터 고유색 선택 테두리·2줄 헤더 및 무드 아바타 이름 버그(#64·#65·#68·#69), 보내기 성장 상한 `+2`(#63) 반영 완료. |
| **LOW** | `GlobalCheerManager.kt` / `GoogleAuthManager.kt` | 공유 링크 `irisfit://` 커스텀 스킴 유지; 미사용 `GoogleAuthManager.kt` 정리 대상. |

---

## 5. 2027-01-01 갱신 내역 (PR #63·#64·#65·#68·#69)

* **PR #63 (`843df6c`) — 응원 보내기 하루 성장 `+2` / 총 `+2` 상한 유지**: `GlobalCheerManager.MAX_DAILY_SEND_GROWTH` `1 → 2`, `MAX_DAILY_TOTAL_GROWTH = 2` 신설. 직접 보내기·링크 공유·답장·수신 보너스 모두 `sendGrowth + replyGrowth < 2`를 확인해 오늘 총 성장은 2칸을 넘지 않는다. 6개 언어 성장 필·상한 안내 문구 갱신.
* **PR #64 (`4db6dbf`) — No.00 오리지널 루미 파스텔 이미지 & 12지 표정 얼굴 12종**: `SnowmanZodiacCatalog.originLumi`가 `lumi_origin_profile_3d.webp`를 사용하고, 프로필의 해금된 12지 타일은 `snowman_zodiac_face_01..12.webp` 클로즈업으로 교체. 도감·3D 화면 아트는 변경 없음.
* **PR #65 (`0ab891d`) — 잠긴 12지 3D 프로스티드 파스텔 얼굴 실루엣**: `ZodiacLockedFaceSilhouette` + `zodiacLockedFaceFrame(themeId)` 추가. 잠긴 12지는 테마 파스텔 색의 입체 실루엣만 보이고 얼굴·문양·원색은 노출되지 않는다.
* **PR #68 (`153ae3a`) — 프로필 선택 테두리 캐릭터 고유색**: 선택 테두리·체크 배지·선택 라벨이 `spec.accentColor`(및 `accentDark`) 기반으로 바뀌고 `selectedCheckTint`·`selectedAccentText`로 명암을 보정.
* **PR #69 (`bbfd913`) — 팝업 상단 2줄 헤더 & 무드 이름 버그 수정**: 타이틀·닫기 1행 + 아바타·닉네임·부제목 2행 구조로 정렬하고, 무드 아바타(`101..104`)가 `normalizeThemeId`를 거쳐 `No.05~08` 조디악 이름으로 표시되던 문제를 `profileAvatarTitleKey`로 수정.
