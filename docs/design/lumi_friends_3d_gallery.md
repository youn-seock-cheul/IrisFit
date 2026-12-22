# [상세 설계서] 루미 프렌즈 갤러리 3D 캐러셀 카드 (Lumi Friends 3D Gallery)

- **문서 ID**: `DES-CARD-PRO-GALLERY-01`
- **관련 파일**: `ProLoungeTab.kt` (`L233-372`), `Snowman3DInteractiveCanvas.kt`, `SnowmanGalleryManager.kt`
- **상위 문서**: [pro_lounge_tab_comprehensive_spec.md](pro_lounge_tab_comprehensive_spec.md)
- **상태**: `[~]` 12종 Coverflow 캐러셀 동작 중 (하드코딩 한국어, 4개 언어 키 누락, Pro 만료 동결 게이트 미반영 확인)

---

## 1. 개요 (Overview)

Pro 라운지 탭 3단에 배치되어 사용자가 수집한 12종 조디악 3D 아트토이(`No.01`~`No.12`)를 가로 스와이프 Coverflow 캐러셀(`HorizontalPager`)로 탐색하고 카드 내에서 직접 **360° 인터랙티브 3D 회전** 감상할 수 있는 카드 컴포넌트입니다.

---

## 2. 화면 설계 (`ProLoungeTab.kt:233-372`)

* **헤더**: 타이틀 + 우측 수집 카운터 (`"${snowmanCollection.size}/12 수집"`).
* **캐러셀 (`HorizontalPager`, `pageCount = 12`)**:
  - 중앙 카드 확대 + 양옆 카드 스케일/알파 감쇄 Coverflow 모션.
  - 카드 내부: `Snowman3DInteractiveCanvas(size = 190.dp, interactive = isCollected, lockedSilhouette = !isCollected)`.
  - **수집됨 (`isCollected`)**: 3D 아트토이 렌더링 + 360° 회전 활성화 + 스타 레벨(`★1~3`) + `"수집 완료: {completedAtStr}"`.
  - **미수집 (`!isCollected`)**: 잠금 실루엣 + `"루미 프랜즈 #%02d (미수집)"` + `"눈 휴식 및 훈련을 완료하면 해제됩니다"`.
* **하단 인디케이터**: 12개 페이징 도트.

---

## 3. 데이터 설계

* **데이터 소스**: `SnowmanZodiacCatalog.all` (12종 고정 메타) × `SnowmanGalleryManager.collectionList` (`iris_snowman_gallery_prefs` / `snowman_collection_json`).

---

## 4. 현행 코드 감사 및 결함/개선 과제

| 심각도 | 위치 | 내용 |
| :---: | :--- | :--- |
| **HIGH** | `ProLoungeTab.kt:241, 315, 326, 338, 344` & `AppLocalization{Ja,Es,Zh,Fr}` | 상태 문구 5건이 한국어로 하드코딩되어 있으며, `gallery_subtitle`, `gallery_instruction` 키가 `Ja/Es/Zh/Fr`에서 누락됨. |
| **MEDIUM** | `ProLoungeTab.kt:233-372` | `CheerTab` 3×4 도감과 달리 Pro 만료 시 `isUnlocked`를 확인하지 않아 7일 동결 기간 동안에도 제한 없이 3D 회전/감상이 노출됨. |
