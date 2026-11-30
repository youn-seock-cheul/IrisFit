# [상세 설계서] 눈사람 아트토이 컬렉션 & 감성 사운드 UX 고도화

- **문서 ID**: `DES-CHEER-ARTTOY-01`
- **관련 탭/카드**: [TAB-05] 눈송이 응원 탭 ➔ [CARD-05.1] 3D 눈사람 성장 & 스노우 갤러리 (컬렉션)
- **작성자**: 총괄 PM
- **상태**: 기획 PM 피드백 반영 완료 (6개 국어, 5/5 수신 보호, PCM 사운드 명세)

---

## 1. 개요 (Overview)
본 설계서는 5단계 완성 눈사람의 **유저 주도 수동 보관(Manual Archive), 스노우 갤러리(컬렉션 DB) 구축, 아트토이 6종 테마 바리에이션, 6개 국어(한/영/일/서/중/프) 전체 지원, 완성 대기 중 수신 눈송이 보호 큐, 및 고품질 PCM 합성 사운드 UX**에 관한 정밀 시스템 규격을 정의합니다.

---

## 2. 기획 PM 피드백 반영 정밀 시스템 규격 (Detailed Specifications)

### 2.1 [보완 항목 1] 6개 국어(한/영/일/서/중/프) 전수 지원
AppLocalization.kt의 6개 지원 국어 전체에 아트토이 6종 테마 명칭과 갤러리 UI 문구가 100% 매핑됩니다.
- **한국어 (`ko`)**: `No.01 포레스트 베리`, `No.02 코지 캐시미어`, `No.03 문라이트 펄`, `No.04 미스티 라벤더`, `No.05 딥 슬립 에디션`, `No.06 오로라 크리스탈`
- **영어 (`en`)**: `No.01 Forest Berry`, `No.02 Cozy Cashmere`, `No.03 Moonlight Pearl`, `No.04 Misty Lavender`, `No.05 Deep Sleep Edition`, `No.06 Aurora Crystal`
- **일본어 (`ja`)**: `No.01 フォレストベリー`, `No.02 コージーカシミヤ`, `No.03 ムーンライトパール`, `No.04 ミスティラベンダー`, `No.05 ディープスリープエディション`, `No.06 オーロラクリスタル`
- **스페인어 (`es`)**: `No.01 Baya del Bosque`, `No.02 Cachemira Acogedora`, `No.03 Perla de Luz de Luna`, `No.04 Lavanda Brumosa`, `No.05 Edición Sueño Profundo`, `No.06 Cristal de Aurora`
- **중국어 (`zh`)**: `No.01 森林浆果`, `No.02 舒适羊绒`, `No.03 月光珍珠`, `No.04 迷雾薰衣草`, `No.05 深度睡眠版`, `No.06 极光水晶`
- **프랑스어 (`fr`)**: `No.01 Baie de Forêt`, `No.02 Cachemire Douillet`, `No.03 Perle Clair de Lune`, `No.04 Lavande Brumeuse`, `No.05 Édition Sommeil Profond`, `No.06 Cristal d'Aurore`

---

### 2.2 [보완 항목 2] 5/5 완성 대기 상태 시 추가 수신 눈송이 보호 (Pending Queue)
- **예외 발생 시나리오**: 유저가 5/5 완성을 달성한 후, 아직 `[✨ 갤러리에 보관하고 새 눈사람 시작]` 버튼을 누르지 않은 상태에서 타 유저로부터 추가 눈송이가 도착한 경우.
- **데이터 보호 규칙**:
  1. 추가 수신된 눈송이는 증발하거나 마이너스 처리되지 않고, **수신함 대기열(`pendingQueue`, FIFO)**에 안전하게 보관됩니다.
  2. 유저가 수동 보관 버튼을 탭하여 갤러리에 보관을 마치고 **새 회차(0/5)가 개시되는 즉시, 대기열의 눈송이가 1개 꺼내어져 자동으로 1/5 단계로 즉각 반영**됩니다.

---

### 2.3 [보완 항목 3] 고품질 PCM Waveform 합성 오디오 엔진 (`SnowmanSoundManager`)
기계적인 비프음(ToneGenerator 단일 톤)을 배제하고, external file dependency 없이 100% 안심 구동되는 **경량 PCM 파형 오디오 합성(AudioTrack procedural synthesis) 방식**으로 맑고 기분 좋은 힐링 질감을 생성합니다.
- **0단계 (0/5)**: 뽀드득 눈 밟는 소리 (Pink Noise + Low-pass Envelope Crunch)
- **1~2단계 (1/5, 2/5)**: 은은한 저음 마림바 톤 (Warm Sine-Triangle Marimba)
- **3단계 (3/5)**: 맑은 우드/실로폰 화음 (Wood/Xylophone Resonance)
- **4단계 (4/5)**: 크리스탈 벨 소리 (High-Frequency Crystal Clink)
- **5단계 (5/5)**: 오르골/하프 아르페지오 (Music Box Arpeggio Chord)
- **발송음**: 스파클 윈드차임 (Windchime Glissando)
- **정책**: 안드로이드 OS 무음 모드 준수, 앱 내부 사운드 ON/OFF 연동.

---

### 2.4 수동 보관 데이터 구조 (`SnowmanCollectionItem`)
- `no`: 완성 회차 번호 (`No.01`~)
- `themeId`: 테마 식별자 (`1` ~ `6`)
- `completedAt`: 완성 일시 타임스탬프 (`YYYY.MM.DD HH:mm`)
- `friends`: 눈송이를 보태준 지인 닉네임#태그 리스트 (`listOf(...)`)

---

## 3. 추적성 매트릭스 (Traceability Matrix)
- **설계서 ID**: `DES-CHEER-ARTTOY-01` (v1.1)
- **마스터 대장**: `IrisFit_Master_Requirements_Index.md` #27항목 보완 업데이트 완료
- **상태**: 기획 PM 피드백 반영 후 최종 승인 완료
