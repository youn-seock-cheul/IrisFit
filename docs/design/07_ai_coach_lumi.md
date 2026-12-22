# [상세 설계서 07] AI 눈 코치 루미 채팅 · 음성(TTS/STT) · 액션 라우터 (AI Coach Lumi)

- **문서 ID**: `SPEC-07-AI`
- **관련 파일**: `AiCoachBottomSheet.kt` (1,154 lines), `ChatBubbleItem.kt`, `LumiAvatarCanvas.kt`, `LumiActionRouter.kt`, `GeminiNanoCoachManager.kt`, `IrisVoiceManager.kt`, `PolicyAndReportActions.kt` (`AiResponseReportDialog`)
- **데드 코드**: `QuickPromptChips.kt` (0 callers), `main/java/.../ui/AiCoachChatDialog.kt` (미컴파일 레거시)
- **상태**: `[~]` 프로덕션 6개 국어 대화·음성·액션 라우터 가동 중 (**미디어 볼륨 강제 덮어쓰기 버그, 브리핑 선종료 버그, `[ACTION:GO_*]` 태그 스트립 순서 버그 확인**)

---

## 1. 개요 (Overview)

플로팅 반딧불이 독(`IrisBuddyFloatingView`) 또는 Pro VIP 카드에서 열리는 AI 눈 코치 루미(`AiCoachBottomSheet.kt`)의 대화 UI, 14종 6개 국어 결정론적 액션 라우터, Gemini Nano 온디바이스 추론 + 의료 응급 증상 가드레일, 6개 국어 TTS/STT 파이프라인을 정의합니다.

---

## 2. 화면 설계 (`AiCoachBottomSheet.kt` + `ChatBubbleItem.kt` + `LumiAvatarCanvas.kt`)

* **시트 컨테이너**: `Dialog(usePlatformDefaultWidth = false)` + `fillMaxHeight(0.90f)` + **`widthIn(max = 520.dp)`** + 상단 `38×4dp` 드래그 핸들(`120.dp` 닫기) + `imePadding()`.
* **상단 헤더**: `LumiAvatarCanvas(48.dp, 10종 상태, 스마트 안경 오버레이)` + 제목 + 3버튼(`?` 9대 기능 가이드 / `🔊` TTS Mute / `✕` 닫기).
* **상태 배너**: Gemini Nano 상태(`AVAILABLE` / `DOWNLOADABLE`[다운로드 버튼] / `DOWNLOADING` / 로컬 폴백).
* **대화 스트림 (`LazyColumn`, `key = { it.id }`)**: `IrisScrollMoreOverlay(listState)` 스크롤 단서 적용.
  - **하루 첫 진입 브리핑**: `lastDailyLumiBriefingDate != todayStr` 시 배터리/사용시간/휴식/훈련 자동 브리핑 + `lastSpokenMessageId` 중복 스피치 방어.
  - **`?` 9대 기능 3×3 그리드 (`ChatBubbleItem`)**: `ic_ms_*` 정식 벡터 아이콘 10종, 1단계 설명 출력 + 2단계 `[%s (이동하기)]` 무중단 이동(`executeDirectLaunch`). *(좁은 폭에서도 글자가 뭉개지지 않도록 최소 높이 `34.dp` + `12.sp`/2줄 안전망 적용 대상)*
* **하단 음성-우선 입력 바**: `LumiVoiceListeningBanner`(4바 이퀄라이저+부분 자막) + `50.dp` 마이크(`RECORD_AUDIO` → 인라인 `SpeechRecognizer` → 실패 시 시스템 `RecognizerIntent` 6개 국어 폴백) + `OutlinedTextField`(600자) + 전송 + 비의료 면책 & `[응답 신고]`(`AiResponseReportDialog` → 숨기기/이메일).

---

## 3. 데이터 & 기능 설계 (`LumiActionRouter`, `GeminiNanoCoachManager`, `IrisVoiceManager`)

* **`LumiActionRouter` 14종 6개국어 명령 (우선순위 1→13)**: `StartRest30s`, `StartFocusShift`, `StartSmoothPursuit`, `OpenEyeClarityCheck`, `ChangeFontScale(UP/DOWN/RESET)`, `ChangeColorTone`, `ChangeLanguage`, `ToggleOutingMode`, `ChangeVoiceVolume`, `ChangeVoiceTone` (`calm`/`friendly` 2종), `ShowLiveBriefing`, `OpenCheerTab`, `OpenQuickProfile`, `OpenPaywall`.
* **`GeminiNanoCoachManager` (`com.google.mlkit:genai-prompt:1.0.0-beta4`)**:
  - **응급 증상 가드레일 (`containsUrgentSymptom`)**: LLM 호출 전 6개 국어 응급 안과 키워드 감지 시 즉시 `[ACTION:SURPRISED]` 응급 진료 권고.
  - **시스템 프롬프트**: `customGeminiSystemPrompt` 우선, 미설정 시 `DEFAULT_SYSTEM_PROMPT`.
  - **대화 보관**: `eye_exercise_prefs` / `chat_history` (최대 40건, `chat_retention_days` 기준 자동 만료).
* **`IrisVoiceManager`**: 매너 모드(`SILENT`/`VIBRATE`) 자동 무음, 남성(`0.78f`/`0.82f`)·여성(`0.96f`/`1.06f`) 피치 변환, `volume^0.38` Stevens 곡선.

---

## 4. 현행 코드 감사 결함

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `IrisVoiceManager.kt:416-423` | `speak()`마다 `audioManager.setStreamVolume(STREAM_MUSIC, ...)`으로 기기 물리 볼륨을 85%로 강제 덮어쓰는 버그. |
| **HIGH** | `AiCoachBottomSheet.kt:417-432` | `executeDirectLaunch(ShowLiveBriefing)`가 `closeSheet()`를 먼저 호출해 브리핑 응답 출력과 음성이 즉시 중단됨. |
| **MEDIUM** | `AiCoachBottomSheet` → `ChatBubbleItem` | `[ACTION:...]` 태그가 먼저 제거된 뒤 `parseTargetAction()`이 호출되어 LLM 응답 내 이동 태그가 무력화됨; 저장 시 `targetAction` 미직렬화. |
| **LOW** | `AiCoachBottomSheet.kt:135, 692`, `QuickPromptChips.kt` | v2 잔여 미사용 변수/콜백 및 데드 파일 정리 필요. |
