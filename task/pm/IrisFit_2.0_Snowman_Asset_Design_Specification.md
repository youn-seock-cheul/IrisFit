# [IrisFit Snowman v3.3] 3D 렌더링 에셋 디자인 콘셉트 및 제작 규격서

- **작성일**: 2026-12-08
- **수신**: 대표님 & PM (Product Manager)
- **발신**: 시니어 Android 개발자 & 아키텍트 (Arttoy Transition Task Force)
- **상태**: **최종 시안(Premium Snowman) 확정 및 본 제작 승인 대기 (Final Approval Granted)**
- **문서 위치**: `task/pm/IrisFit_2.0_Snowman_Asset_Design_Specification.md`

---

## 1. 대표 캐릭터 시안 최종 확정 (Final Mockup Approved)

대표님께서 여러 시안(찰흙, 웜 니트, 항아리 등)을 심도 있게 비교 검토하신 끝에, 최종적으로 **`premium_snowman_sheet_1x6.webp` (Premium 2.5D Mockup)** 시안을 공식 프로토타입으로 채택하셨습니다.

![Final Approved Mockup - Premium Snowman](C:/Users/youns/AppData/Local/Google/AndroidStudio2026.2.2/projects/irisfit_laba.63dead6f/.artifacts/01fac22a-279b-4faf-817a-ae88527c1e93/scratch/premium_snowman_sheet_1x6.webp)

### 🎨 확정된 조형 및 렌더링 기준 (Base Standards)
1. **비율**: 안정적이고 세련된 **둥근 2단 비율** (너무 찌그러지거나 퍼지지 않은 균형 잡힌 구형).
2. **팔 조형**: 날카로운 나뭇가지가 아닌, 본체와 통일감 있는 **둥근 눈뭉치 팔**.
3. **얼굴 디테일**: 미간이 넓은 귀여운 눈과 하이라이트(Catchlight), 둥글고 짧은 당근 코, 은은한 핑크빛 볼터치(Blush).
4. **아이덴티티**: 배 중앙에 **IrisFit 고유의 눈동자(Eye) 앰블럼 뱃지** 부착.
5. **액세서리 질감**: 완성 단계(Stage 5)에서 장착되는 모자와 목도리는 펠트(Felt) 및 털실(Yarn) 특유의 포근한 양감과 두께감을 표현.
6. **착용 방식**: (최종 믹스의 삐딱한 틸트 대신) 시안 본연의 **안정적이고 반듯한 착장 형태**를 표준으로 삼음.

---

## 2. 10종 캐릭터 테마 라인업

확정된 프리미엄 베이스 조형(Premium Snowman)을 바탕으로 컬러 및 모티브를 다변화하여 10종을 구성합니다.

| No. | 캐릭터 ID | 시각적 특징 (컬러 및 모티브) |
|---|---|---|
| 1 | `char_01_classic_red` | (대표 시안) 포근한 코랄 레드 털모자 & 목도리, 가슴에 푸른 홍채(Eye) 심볼 |
| 2 | `char_02_sky_cloud` | 스카이 블루 모자 & 짙은 파랑 목도리, 몽글몽글한 구름 뱃지 |
| 3 | `char_03_mint_choco` | 산뜻한 민트/스카이 블루 체크 모자 & 그린 목도리, 상큼한 눈꽃 뱃지 |
| 4 | `char_04_pink_berry` | 딸기 우유빛 핑크 털모자 & 버건디 목도리, 귀여운 홍조 포인트 |
| 5 | `char_05_creamy_yellow` | 따뜻한 크림 옐로우 모자 & 아이보리 텍스처, 샛노란 별 모양 뱃지 |
| 6 | `char_06_ocean_wave` | 깊은 바다빛 오션 블루 모자 & 민트색 목도리, 푸른 눈송이 뱃지 |
| 7 | `char_07_lavender_dream` | 파스텔 라벤더 모자 & 연보라 목도리, 몽환적인 눈동자 뱃지 |
| 8 | `char_08_cozy_brown` | 브라운 계열의 포근한 털모자 & 니트 목도리, 따뜻한 감성 뱃지 |
| 9 | `char_09_emerald_forest` | 에메랄드 그린 모자 & 딥 그린 목도리, 나뭇잎 형태 뱃지 |
| 10 | `char_10_midnight_star` | 다크 네이비 모자 & 노란색 별자리 장식 목도리, 별빛 눈동자 뱃지 |

---

## 3. 이미지 에셋 제작 규격 (Image Specification)

- **포맷 및 해상도**: 
  - 포맷: **WebP (Lossy 압축, Quality 85~90%)**
  - 해상도: **512 × 512 px** (고밀도 디스플레이 선명도 및 메모리 최적화 균형)
- **배경 및 여백**:
  - 배경: **투명 알파 채널 (`.webp` with Alpha Transparency)**
  - 여백: 모든 스테이지(0~5) 에셋에서 캐릭터가 캔버스 중앙에 동일한 바운딩 박스 비율로 위치하도록 패딩 표준화 (스테이지 전환 시 덜컹거림 방지).
- **파일 용량 목표**:
  - 장당 평균 **45 KB 이하** (6단계 총합 ~270 KB / 10종 총합 ~2.7 MB).

---

## 4. 향후 진행 계획 (Next Steps)

1. **대표님 최종 시안 승인 완료** (`premium_snowman_sheet_1x6.webp`).
2. 확정된 디자인 가이드라인을 바탕으로, 전문 3D 아티스트/렌더러를 통해 **나머지 9종을 포함한 총 60장(10종 × 6단계)의 최종 고화질 WebP 에셋 양산에 돌입**합니다.
3. 에셋 양산이 완료되면 앱 내 `res/drawable`에 탑재하고, Coil 기반의 `SnowmanBuilderCanvas` 렌더링 엔진을 활성화하는 최종 구현 작업을 시작합니다.
