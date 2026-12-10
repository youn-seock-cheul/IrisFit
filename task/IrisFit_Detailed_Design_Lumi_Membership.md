# [DES-IRISFIT-MASTER-04] Lumi AI Eye Coach & 4-Tier Membership Policy Detailed Design

---

## 1. 개요 및 배경 (Overview & Background)

본 상세 설계서는 AI 코치 브랜드명을 **「루미 (Lumi)」**로 일원화하고, 초롱초롱한 4중 레이어 큰 눈망울 Canvas 아바타 및 음성 기상 파이프라인(`DES-AI-LUMI-03`)과 3단계 멤버십 권한 수명주기 및 4대 상태 배지 UI(`DES-SUB-POLICY-03`)를 정밀하게 구축하기 위한 통합 설계서입니다.

---

## 2. 세부 스펙 및 아키텍처 설계

### Part 1. AI 눈 코치 ‘루미 (Lumi)’ 아바타 & 음성 기상 (`DES-AI-LUMI-03`)

#### 1-1. 브랜드 명칭 일괄 교체
- 앱 내 AI 코치 표기를 「루미 (Lumi)」로 통일.
- `AppLocalizationKo.kt`, `AppLocalizationEn.kt`, `AppLocalizationJa.kt`, `AppLocalizationEs.kt`, `AppLocalizationZh.kt`, `AppLocalizationFr.kt` 6개 국어 매핑 갱신.
- `AiCoachBottomSheet.kt` 헤더 및 웰컴 메시지 연동.

#### 1-2. 초롱초롱 눈망울 아바타 (`LumiAvatarCanvas.kt` < 250라인)
- **크기**: 기본 64.dp, 터치/말풍선 활성 시 76.dp (1.2배 Zoom-in) `animateDpAsState` 애니메이션.
- **Canvas 4중 레이어 조형 (Big-Eye 45% 이상)**:
  1. 외곽 딥 네이비 림 (`#0F172A`)
  2. 아이스 블루(`#38BDF8`) ➔ 에메랄드 민트(`#10B981`) 수직 그라데이션 홍채
  3. 딥 네이비 동공 (`#0F172A`)
  4. 더블 하이라이트 (좌상단 순백색 빛망울 100% + 우하단 반사광 60%)
- **살아있는 미세 표현**: 3.5~5초 불규칙 눈 깜빡임(Blinking), 시선 추적(Eye Tracking), 터치 손가락 착지 튕김.
- **6대 감정/동작 상태**:
  - `SLEEPING`: 책상 거치 시 눈 감고 Zzz 파동 + 음성 기상 대기
  - `GRUMPY`: 눈 배터리 30% 이하 시 찡그림 모션 + 휴식 팁
  - `HAPPY_POP`: 터치 시 76.dp 확대 + 눈웃음 + PCM 벨 사운드 + 시트 오픈
  - `SPARKLE`: 20초 훈련 완료 시 360도 회전 + PCM 실로폰음
  - `GHOST`: 5초 미조작 시 Alpha 35% 페이드 아웃
  - `DRAGGING`: 손가락 이동 따라 매달리기 ➔ 떼면 좌/우 가장자리 자동 착지

#### 1-3. 음성 호출 기상 (`LumiVoiceWakeUpManager.kt` < 250라인)
- **작동 조건**: 앱 포그라운드 + Lumi `SLEEPING` 모드 시 `SpeechRecognizer` 제한 활성화.
- **호출 키워드**: "루미", "루미야", "일어나", "Lumi", "Hey Lumi", "ルミ"
- **생명주기 안전성**: `ON_PAUSE` 시 음성 리스너 즉시 해제. `RECORD_AUDIO` 옵트인(Opt-in) 체크.

#### 1-4. 앱 업데이트 및 재실행 대비 4대 영속성 보존 항목 (Data Persistence & Upgrade Welcome)
- **1) 루미 화면 배치 위치 좌표 (`lumiPositionX`, `lumiPositionY`)**: 사용자가 드래그로 배치한 위치를 보존하여 업데이트 후 위치 리셋 피로감 방지.
- **2) 사용자 개인화 설정 (`isLumiVoiceWakeUpEnabled`, `isTtsEnabled`, `aiTone`)**: 음성 호출 기상 허용 상태 및 TTS 음성 톤 설정 영구 보존.
- **3) 친밀도 및 상호작용 기록 (`lumiInteractionCount`, `lumiWorkoutCompletedCount`, `lumiFirstMetTimestamp`)**: 터치 횟수, 훈련 완주 횟수, 처음 만난 D-day 시간을 영구 저장하여 *"벌써 함께 훈련한 지 N일째네요!"* 감성 UX 연동.
- **4) 기상 직후 '업데이트 웰컴 이벤트' 트리거 (`checkAndTriggerUpdateWelcome`)**: `versionCode` 상승 감지 시 루미가 초기화되는 대신 *"새로운 모습으로 업그레이드되었어요!"* 1회성 반김 메시지 출력.

---

### Part 2. 4대 멤버십 상태 배지 UI & 관리자 QA 스위처 (`DES-SUB-POLICY-03`)

#### 2-1. 3단계 멤버십 권한 수명주기
- **Free (무료)**: 홈/타임라인/목표, 안구 운동, 눈송이 응원, 로컬 루미 코치 무료 제공.
- **90일 체험 Pro**: 최초 설치 후 90일간 Pro 기능 활성화 (동반자 초대 불가, D+90 경과 시 무료 전환).
- **유료 Pro (Host / Companion)**: Host는 최대 3명 동반자 관리, 환불 시 전원 Free 전환, 동반자 승격 시 독자 Host 전환.

#### 2-2. 4대 멤버십 상태 배지 (`MembershipStatusBadge.kt` < 250라인)
1. `FREE`: `Icons.Rounded.LockOpen` "FREE"
2. `FREE_TRIAL`: `Icons.Rounded.HourglassTop` "PRO 체험 D-89" (D-10 시 앰버 경고)
3. `FAMILY_HOST`: `Icons.Rounded.WorkspacePremium` "PRO · 호스트 (2/4)"
4. `FAMILY_MEMBER`: `Icons.Rounded.Group` "PRO · 동반자"

#### 2-3. 관리자 QA 스위처 (`AdminDebugPanel.kt` < 250라인)
- 관리자 모드 내 Free, 90일 체험(D-day 슬라이더 1~90), 유료 Pro(Host/Companion 스위치 + 0~3명 동반자 조절) 실시간 MOCK 강제 전환 지원.

---

## 3. 검증 및 품질 요구사항

- **REFACTOR-UI-01**: 모든 신규/수정 파일 250라인 이하 준수.
- **Vector Graphics**: production UI 내 이모지 0건, `Icons.Rounded.*` 100% 적용.
- **i18n**: 6개 국어 (`AppLocalization.kt`) 100% 동기화.
- **Automated Tests**: `./gradlew testDebugUnitTest` 전수 패스.
