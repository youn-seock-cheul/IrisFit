# Google Play Console Declarations (Draft)

이 문서는 앱 출시 시 Google Play Console에 입력해야 할 주요 선언 항목의 초안입니다. (현행 소스 코드 기준)

## 1. 데이터 보안 (Data Safety)

### 1.1 수집하는 데이터
*   **개인정보 (Personal Info):** 
    *   이름/이메일 등 수집하지 않음. 
    *   Firebase Auth를 통한 '익명 기기 식별자(Anonymous User ID)'만 수집.
*   **건강 및 피트니스 (Health & Fitness):**
    *   Health Connect를 통해 `Sleep`, `Steps` 데이터를 기기 로컬에서만 읽음 (서버 전송 없음).
*   **앱 활동 (App Activity):**
    *   Firebase Analytics / Crashlytics (앱 상호작용 및 크래시 로그 수집 - 선택 사항).
    *   Usage Stats를 통한 스크린 타임은 기기 로컬에서만 처리.

### 1.2 데이터 사용 목적
*   **앱 기능 (App Functionality):** 건강 지표(배터리) 제공, 응원(Cheer) 데이터 저장.
*   **분석 (Analytics):** 앱 오류 추적.

### 1.3 제3자 공유
*   데이터를 타사에 판매하거나 광고 목적으로 공유하지 않음을 명시.

## 2. 건강 앱 선언 (Health App Declaration)
*   **분류:** 의료 기기가 아닌 "일반 웰니스(General Wellness)" 및 피트니스 앱으로 선언.
*   **주의사항:** 앱 소개나 스크린샷에 '치료', '시력 회복', '안과 질환 예방' 등의 단어 절대 사용 금지.

## 3. 광고 및 인앱 결제
*   **광고:** "아니오(광고를 포함하지 않음)" 선택.
*   **인앱 구매:** "예" (Google Play Billing Library 포함됨).

## 4. 콘텐츠 등급 (Content Rating)
*   **분류:** 유틸리티 / 건강 및 피트니스.
*   **등급:** 만 3세 이상 (폭력성, 선정성 없음). (다만 Privacy Policy에는 COPPA 대응을 위해 13세 이상 권장으로 작성됨)
