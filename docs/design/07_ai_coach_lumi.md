# [상세 설계서 07] AI 눈 코치 루미 채팅 · 음성(TTS/STT) · 액션 라우터 (AI Coach Lumi)

- **문서 ID**: `SPEC-07-AI`
- **관련 파일**: `AiCoachBottomSheet.kt` (1,154 lines), `ChatBubbleItem.kt`, `LumiAvatarCanvas.kt`, `LumiActionRouter.kt`, `GeminiNanoCoachManager.kt`, `IrisVoiceManager.kt`, `PolicyAndReportActions.kt` (`AiResponseReportDialog`)
- **데드 코드**: `QuickPromptChips.kt` (0 callers), `main/java/.../ui/AiCoachChatDialog.kt` (미컴파일 레거시)
- **상태**: `[x]` 프로덕션 6개 국어 대화·음성·액션 라우터 및 유료앱 UX(상태 배너 정리·생각 중 버블·`2열` 가이드 그리드·볼륨/브리핑 수정) 완료

---

## 1. 개요 (Overview)

플로팅 반딧불이 독(`IrisBuddyFloatingView`) 또는 Pro VIP 카드에서 열리는 AI 눈 코치 루미(`AiCoachBottomSheet.kt`)의 대화 UI, 14종 6개 국어 결정론적 액션 라우터, Gemini Nano 온디바이스 추론 + 의료 응급 증상 가드레일, 6개 국어 TTS/STT 파이프라인을 정의합니다.

---

## 2. 화면 설계 (`AiCoachBottomSheet.kt` + `ChatBubbleItem.kt` + `LumiAvatarCanvas.kt`)

* **시트 컨테이너**: `Dialog(usePlatformDefaultWidth = false)` + `fillMaxHeight(0.90f)` + **`widthIn(max = 520.dp)`** + 상단 `38×4dp` 드래그 핸들(`120.dp` 닫기) + `imePadding()`.
* **상단 헤더**: `LumiAvatarCanvas(48.dp, 10종 상태, 스마트 안경 오버레이)` + 제목 + 3버튼(`?` 9대 기능 가이드 / `🔊` TTS Mute / `✕` 닫기).
* **상태 배너**: 온디바이스 AI 모델 다운로드가 실제로 필요한 상태(`DOWNLOADABLE` / `DOWNLOADING`)일 때만 노출(사용자 친화 문구, `Gemini Nano` 기술 용어 비노출).
* **대화 스트림 (`LazyColumn`, `key = { it.id }`)**: `IrisScrollMoreOverlay(listState)` 스크롤 단서 적용 + 응답 생성 중 루미 아바타 + `coach_thinking_label` 생각 중 버블 표출.
  - **하루 첫 진입 브리핑**: `lastDailyLumiBriefingDate != todayStr` 시 배터리/사용시간/휴식/훈련 자동 브리핑 + `lastSpokenMessageId` 중복 스피치 방어.
  - **`?` 9대 기능 `2열(chunked(2))` 가이드 그리드 (`ChatBubbleItem`)**: `HelpOutline` 큐 + 가독성 확보(`minFontSizeSp = 10f`), 1단계 설명 출력 + 2단계 `[%s (이동하기)]` 무중단 이동(`executeDirectLaunch`). 팬텀 하단 여백 및 미사용 콜백 제거.
* **1-Tap 퀵 액션 리본 (`LazyRow`)**: 입력 바 상단에서 `QuickActionChipSpec` 기반 즉시 실행(외출 모드 칩에 구분된 `PictureInPictureAlt` 아이콘 적용).
* **하단 음성-우선 입력 바**: `LumiVoiceListeningBanner`(4바 이퀄라이저+부분 자막) + `50.dp` 마이크(`RECORD_AUDIO` → 인라인 `SpeechRecognizer` → 실패 시 시스템 `RecognizerIntent` 6개 국어 폴백) + `OutlinedTextField`(600자) + 전송 + 비의료 면책 & `[응답 신고]`(`AiResponseReportDialog` → 숨기기/이메일).

---

## 3. 데이터 & 기능 설계 (`LumiActionRouter`, `GeminiNanoCoachManager`, `IrisVoiceManager`)

* **`LumiActionRouter` 14종 6개국어 명령 (우선순위 1→13)**: `StartRest30s`, `StartFocusShift(modeIndex 0..7)`, `StartSmoothPursuit(modeIndex 0..7)`, `OpenEyeClarityCheck`(6단계 종합 점검 직접 진입), `ChangeFontScale(UP/DOWN/RESET)`, `ChangeColorTone`, `ChangeLanguage`, `ToggleOutingMode`, `ChangeVoiceVolume`, `ChangeVoiceTone` (`calm`/`friendly` 2종), `ShowLiveBriefing`, `OpenCheerTab`, `OpenQuickProfile`, `OpenPaywall`.
* **`GeminiNanoCoachManager` (`com.google.mlkit:genai-prompt:1.0.0-beta4`)**:
  - **응급 증상 가드레일 (`containsUrgentSymptom`)**: LLM 호출 전 6개 국어 응급 안과 키워드 감지 시 즉시 `[ACTION:SURPRISED]` 응급 진료 권고.
  - **한국어 페르소나 프롬프트 (`KOREAN_LUMI_SYSTEM_PROMPT`)**: 친근한 해요체 1~2문장, 3개 예시(모르는 질문 솔직 전환·휴식/훈련 추천·안경), **휴식 0회 또는 화면 사용 1시간 이상일 때 무조건 칭찬 금지**, 실시간 미제공 정보(날씨/뉴스) 솔직 안내 원칙 내장.
  - **슬라이딩 대화 기억 (`buildLumiPrompt`)**: 최근 4개 메시지(`messages.takeLast(4)`)만 컨텍스트에 주입하고 히스토리 내 `[ACTION:*]` 접두사를 제거해 자연스러운 꼬리 대화 유지(`LumiPromptBuilderTest` 검증).
  - **기기·습관 실시간 컨텍스트 (`buildDeviceAndHabitContextLine`)**: 눈 배터리, 화면 사용 시간(`ScreenTimeQueryResult.Success.minutes`), 휴식/훈련 횟수, 7일 평균 케어, 스마트폰 배터리(`BatteryManager`), 화면 밝기(`Settings.System.SCREEN_BRIGHTNESS`), 현재 시각, 최근 6단계 점검 기록(`EyeCheckHistoryStore.buildLumiCoachContextLine`) 통합 주입.
  - **첫 진입/브리핑 정직 분기**: `restCount + miniGameCount == 0` 또는 `fgMinutes >= 60`일 때 `lumi_reply_briefing_zero_care` 안내 노출.
  - **대화 보관**: `eye_exercise_prefs` / `chat_history` (최대 40건, `chat_retention_days` 기준 자동 만료).
* **`IrisVoiceManager`**: 매너 모드(`SILENT`/`VIBRATE`) 자동 무음, 남성(`0.78f`/`0.82f`)·여성(`0.96f`/`1.06f`) 피치 변환, `volume^0.38` Stevens 곡선.

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **RESOLVED** | `IrisVoiceManager.kt` | 매 발화 시 기기 하드웨어 `STREAM_MUSIC` 볼륨 강제 덮어쓰기 제거(`KEY_PARAM_VOLUME` 적용). |
| **RESOLVED** | `AiCoachBottomSheet.kt` | `ShowLiveBriefing` 선종료 버그 수정, 다운로드 필요 시에만 상태 배너 노출, 외출 칩 `PictureInPictureAlt`, `coach_thinking_label` 버블, `LazyRow` 퀵액션 적용. |
| **RESOLVED** | `ChatBubbleItem.kt` / `GeminiNanoCoachManager.kt` | `[ACTION:...]` 태그 파싱/히스토리 직렬화 복구, 팬텀 하단 여백/미사용 파라미터 제거, `?` 9대 기능 `2열(chunked(2))` 그리드 가독성 개선. |
| **LOW** | `QuickPromptChips.kt` | 미사용 데드 파일 정리 대상. |
