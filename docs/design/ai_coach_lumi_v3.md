# [상세 설계서] AI 눈 코치 루미 채팅 · 음성(TTS/STT) · 액션 라우터 v3.0 (AI Coach Lumi v3)

- **문서 ID**: `DES-AI-COACH-V3`
- **관련 파일**: `AiCoachBottomSheet.kt` (1,154 lines), `ChatBubbleItem.kt`, `LumiAvatarCanvas.kt`, `LumiActionRouter.kt`, `GeminiNanoCoachManager.kt`, `IrisVoiceManager.kt`, `PolicyAndReportActions.kt` (`AiResponseReportDialog`)
- **미사용(Dead Code) 파일**: `QuickPromptChips.kt` (0 callers), `main/java/.../ui/AiCoachChatDialog.kt` (미컴파일 레거시)
- **상태**: `[~]` 프로덕션 6개 국어 대화·음성·액션 라우터 가동 중 (**하드웨어 미디어 볼륨 강제 덮어쓰기 버그, 브리핑 즉시 닫힘 버그, `[ACTION:GO_*]` 태그 스트립 순서 버그 확인**)

---

## 1. 개요 (Overview)

AI 눈 코치 루미(`AiCoachBottomSheet.kt`)는 `MainScreen`의 플로팅 반딧불이 독(`IrisBuddyFloatingView`) 또는 Pro 라운지 VIP 카드에서 호출되는 풀스크린 하단 모달 시트(`fillMaxHeight(0.90f)`, `maxWidth = 640.dp`, 드래그 핸들 `120.dp` 닫기 제스처)입니다. **14종 6개국어 결정론적 액션 라우터(`LumiActionRouter`)**, **온디바이스 Gemini Nano (`ML Kit GenAI Prompt API`) + 의료 응급 증상 가드레일**, **상단 `?` 9대 기능 3×3 2단계 이동 가이드**, **6개 국어 STT/TTS 파이프라인**을 통합합니다.

---

## 2. 화면 설계 (`AiCoachBottomSheet.kt` + `ChatBubbleItem.kt` + `LumiAvatarCanvas.kt`)

```
┌────────────────────────────────────────────────────────┐
│            ━━━ (38×4dp 수직 드래그 닫기 핸들)           │
│ [LumiAvatarCanvas 48dp] AI 눈 코치 루미      ❓  🔊  ✕ │  <-- 물음표 가이드, TTS Mute, 닫기
├────────────────────────────────────────────────────────┤
│ [Gemini Nano 상태 배너: 활성 / 다운로드 가능[다운로드] / 로컬 폴백]
├────────────────────────────────────────────────────────┤
│  LazyColumn (key = it.id, 최대 40건, 보관기간 자동 만료) │
│   ├─ [오늘 첫 진입 자동 브리핑] (배터리/사용시간/휴식/훈련)│
│   ├─ [? 가이드 말풍선] ──▶ 9대 기능 3×3 컴팩트 그리드   │
│   │    (ic_ms_* 정식 커스텀 벡터 드로어블 10종 적용)     │
│   ├─ [1단계 기능 설명 말풍선] + [ %s (이동하기) ▶ ] 버튼 │
│   └─ 사용자 말풍선(우) / 루미 말풍선(좌, ZodiacFaceAvatar)│
├────────────────────────────────────────────────────────┤
│ [LumiVoiceListeningBanner] (STT 중 4바 이퀄라이저+부분자막)│
│  [ 🎤 50dp ]  [ 메시지 입력 (최대 600자) ]      [ ➢ ]   │
│  비의료 안내 면책 문구                   [ ⚠️ 응답 신고 ]│  <-- AiResponseReportDialog
└────────────────────────────────────────────────────────┘
```

---

## 3. 데이터 설계 (Models, Action Router & Guardrails)

### 3.1 `LumiActionRouter` 14종 6개국어 결정론적 액션 (`LumiActionRouter.kt`)
사용자 입력은 Gemini Nano 호출 **이전**에 `LumiActionRouter.parse(text)`로 우선 매칭됩니다 (우선순위 1→13):
1. `StartRest30s` | 2. `StartFocusShift(modeIndex)` | 3. `StartSmoothPursuit(modeIndex)` | 4. `OpenEyeClarityCheck` (`SmartDistanceEyeCheckDialog`) | 5. `ChangeFontScale(UP/DOWN/RESET)` | 6. `ChangeColorTone(AppColorTone)` | 7. `ChangeLanguage(langCode)` | 8. `ToggleOutingMode(enable)` | 9. `ChangeVoiceVolume(UP/DOWN/MUTE/UNMUTE)` | 10. `ChangeVoiceTone(calm)` (`"calm"` ↔ `"friendly"` 2종) | 11. `ShowLiveBriefing` | 12. `OpenCheerTab` | 13. `OpenQuickProfile` | 14. `OpenPaywall`.

### 3.2 `GeminiNanoCoachManager` 상태, 응급 가드레일 & 저장소
* **모델 상태**: `UNKNOWN`, `AVAILABLE`, `DOWNLOADABLE`, `DOWNLOADING`, `UNAVAILABLE`, `ERROR`.
* **의료 응급 증상 가드레일 (`containsUrgentSymptom`)**: LLM 호출 및 로컬 폴백 **이전**에 6개 국어 응급 키워드(갑작스런 시력 저하, 심한 안통, 외상, 화학물질 노출, 섬광/커튼/복시 등) 감지 시 즉시 `[ACTION:SURPRISED]` 안과/응급실 내원 권고 반환.
* **시스템 프롬프트**: `PreferencesManager.customGeminiSystemPrompt`가 비어있지 않으면 관리자 커스텀 지침 사용, 아니면 `DEFAULT_SYSTEM_PROMPT` 사용.
* **대화 영속화**: `eye_exercise_prefs` / `chat_history` (JSON 배열, 최근 40건 유지, `chat_retention_days` 기준 만료 자동 파기, `0`=영구).
* **응답 신고 (`PolicyAndReportActions.kt` — `AiResponseReportDialog`)**: 4가지 사유(`inaccurate`, `medical`, `inappropriate`, `other`), 숨기기 또는 `mailto:support@irisfit.app` 리포트 이메일 발송.

### 3.3 `LumiAvatarCanvas` 상태 (`LumiAvatarCanvas.kt`)
* 10종 상태: `SLEEPING`, `GRUMPY`, `HAPPY_POP`, `SPARKLE`, `GHOST`, `DRAGGING`, `SURPRISED`, `CHEER`, `ANALYZE`, `PEEK`.
* 활성 3D 캐릭터(`selected_profile_zodiac_id` 0..12) 얼굴 크롭 + 호흡/흔들림 애니메이션 + 스마트 안경 오버레이(`isWearingGlasses && state != SLEEPING`).

### 3.4 `IrisVoiceManager` TTS/STT 정책 (`IrisVoiceManager.kt`)
* **매너 모드 정책**: `RINGER_MODE_SILENT` / `RINGER_MODE_VIBRATE` 시 자동 무음 (`forcePlay = true` 제외).
* **6개 국어 STT 2차 폴백**: 인라인 `SpeechRecognizer` 실패/오류 시 시스템 `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` 다이얼로그로 자동 폴백 (`ko-KR`, `en-US`, `ja-JP`, `es-ES`, `zh-CN`, `fr-FR`).
* **성우 피치/속도**: 남성 차분(`0.78f / 0.92f`), 남성 친근(`0.82f / 0.98f`), 여성 차분(`0.96f / 0.94f`), 여성 친근(`1.06f / 1.02f`) + Stevens 멱법칙 음량 곡선(`volume^0.38`).

---

## 4. 현행 코드 감사 및 결함/개선 과제 (Code Audit Findings)

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `IrisVoiceManager.kt:416-423` | `speak()` 호출마다 `audioManager.setStreamVolume(STREAM_MUSIC, ...)`으로 기기의 실제 미디어 볼륨을 `lumiTtsVolume`(기본 85%)으로 **강제 덮어쓰기**함! 사용자의 물리 볼륨 설정을 무시하고 큰 소리가 나는 치명적 UX 결함. |
| **HIGH** | `AiCoachBottomSheet.kt:417-432` | `executeDirectLaunch(LumiAction.ShowLiveBriefing)`가 `closeSheet()`(대화창 닫기 + `onDispose` TTS 즉시 중단)를 호출한 **뒤에** `appendCoachReply()`를 실행하여, `[눈 상태 브리핑 (이동하기)]` 클릭 시 브리핑이 보이지도 들리지도 않고 시트만 닫혀버림. |
| **MEDIUM** | `AiCoachBottomSheet.kt` → `ChatBubbleItem.kt` | `AiCoachBottomSheet`가 `[ACTION:...]` 태그를 먼저 제거(`parseActionTag`)한 문자열을 `ChatBubbleItem`에 전달하므로, LLM 응답 속 `[ACTION:GO_*]` 태그를 파싱하는 `parseTargetAction()`이 동작하지 않음. 또한 대화 저장 시 `targetAction`이 직렬화되지 않아 재오픈 시 `[이동하기]` 버튼이 소실됨. |
| **LOW** | `AiCoachBottomSheet.kt:135, 692-705` / `ChatBubbleItem.kt` / `QuickPromptChips.kt` | v2 시절 제거된 `showVolumeBar`, `quickActions` 변수 및 4개 미사용 콜백, `QuickPromptChips.kt` 데드 파일 잔존. |
