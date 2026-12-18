# IrisFit v1.0 출시 적합성 판정 및 마스터 개발 지시서 (확정본 v2.0)

- **작성일**: 2026-12-15
- **작성 역할**: 수석 프로덕트 매니저 (Android 앱 전담)
- **승인 이력**: 2026-12-15 앱총괄 책임자의 D1~D8 및 세부 방향 1·2·3 원결정 승인. 기능 제거 범위는 2026-12-18 사용자 결정으로 수정.
- **수신 역할**: IrisFit 서비스 기획 및 UX/ASO 총괄 리드, 시니어 Android 개발자 (`[Developer]`), 시니어 QA 엔지니어 (`[QA]`)
- **문서 상태**: **2026-12-15 원결정 이력 보존 · 2026-12-18 기능 보존 범위 수정 반영**

---

## 1. 2026-12-15 원결정 이력 (현재 적용 시 12/18 사용자 범위 수정 우선)

앱총괄 책임자와의 협의를 통해 작성된 v1.0 Google Play 출시 기준선의 원기록입니다. **2026-12-18 사용자 범위 수정은 본 문서의 기능 제거·제외 지시보다 우선합니다.**

### 사용자 범위 수정 — 2026-12-18

사용자의 최신 결정: **현재 소스에서 삭제할 기능은 없습니다. 완성도가 낮은 기능은 보완합니다.** 기능·화면·탭·메뉴·진입 경로를 삭제·숨김·비활성화하거나 기능에 필요한 권한·서비스·SDK를 제거하기 전에 사용자에게 확인합니다. Release 빌드에서 기능을 끄거나 제외하는 변경도 사전 확인 대상입니다.

따라서 본 문서의 D2, 방향 2·3, D4 및 `제거`, `전면 제외`, `비노출`, `4탭 단순화`, `Release에서 제거` 요구사항은 실행 지시에서 제외하고 역사적 제안으로만 보존합니다. Cheer, 가족 관리, 시력 자가 체크·카메라, 오버레이 등 현재 소스 기능은 보존합니다. 불완전하거나 정책 검토가 필요한 기능은 보존형 개선안을 우선 작성합니다.

D1 사업 모델, D3 AI 안전 안내, D5~D8의 출시 결정은 기능 보존 원칙과 충돌하지 않는 범위에서 참고합니다. 현재 구현 상태는 [12/18 현행 소스 기준서](IrisFit_Current_Source_Status_2026-12-18.md)를 따릅니다.

---

### 원결정 표 (2026-12-15, 12/18 사용자 범위 수정 적용)

| 결정 ID | 항목 | 2026-12-15 원결정 내용 (기능 삭제 충돌 시 실행 보류) | 당시 정책·제품 효과 |
|---|---|---|---|
| **D1** | 비즈니스 모델 | **무료 다운로드 + Pro 유료 구독(월간/연간) + 설치 후 90일 인앱 웰컴 무료체험** | 다운로드 진입장벽 해소 + 장기 리텐션 확보 후 구독 전환 |
| **방향 1** | 90일 체험 & Paywall 분리 | 설치 즉시 결제 수단 없이 90일간 로컬 해금되는 **'인앱 웰컴 무료체험(자동 결제 안 됨)'**과 Google Play **'유료 정기구독 결제'**를 문구·UX상 명확히 분리. 가격은 하드코딩 금지, `ProductDetails` 동적 현지 통화 가격만 표기 (Play Console 기준가 **안 A**: 한국 월 2,900원 / 연 19,000원, 글로벌 월 $1.99 / 연 $14.99) | Google Play 구독 정책(체험 조건·요금 불일치 리젝) 완벽 방어 |
| **방향 2** | Pro 혜택 & SKU 재정의 | 1:4 패밀리 공유(`family_pass_*`) 및 40cm 시표 아카이브를 제거하고, **개인용 Pro 구독(`irisfit_pro_monthly` 월 2,900원/$1.99, `irisfit_pro_yearly` 연 19,000원/$14.99)**으로 일원화 | 미구현/제외 기능 노출로 인한 '기만적 행위·작동 불가 기능' 리젝 차단 |
| **D2** | 서버·소셜·패밀리 공유 | **v1.0에서 전면 제외 (계정 없음 · 외부 서버 전송 0건 · 100% 온디바이스)** | 계정 삭제(앱+웹) 의무, UGC 신고·차단 의무, 서버 개인정보 수집 신고 부담 원천 제거 |
| **방향 3** | 응원(눈사람) 탭 & 온보딩 | 초기 실행 시 `닉네임#태그` 강제 입력(`OnboardingScreen.kt`) 및 서버 응원 송수신 제거. 눈사람 성장은 **100% 오프라인 휴식·운동 완료 리워드**로 전환(또는 4탭으로 단순화) | 앱 액세스 정책(불필요한 프로필 강제 금지) 및 완전 오프라인 완결성 확보 |
| **D3** | Gemini Nano AI 코치 | **지원 기기(`AVAILABLE`/`DOWNLOADABLE`)에서만 `'베타(Beta)'` 표기 노출 + 앱 내 부적절 응답 신고/피드백 버튼 필수 제공** | Google Play AI 생성 콘텐츠 정책 준수 + 미지원 기기 허위 동작 방지 |
| **D4** | 시력 자가 체크 (랜드로트 C/카메라) | **v1.0에서 전면 제외** (안구 짐 탭 시력 측정 카드, Pro 라운지 40cm 시표 아카이브, Release 내 카메라·얼굴인식 SDK 제외) | 의료기기 오인 리젝 및 불필요 민감 권한/SDK 포함 리스크 완전 제거 |
| **D5** | 개발자 계정 및 출시 트랙 | **개인 계정(2023-11 이후 생성) → 테스터 12명 이상 × 14일 연속 비공개 테스트** 후 프로덕션 신청 | 일정 내 14일 비공개 테스트 트랙 필수 편성 |
| **D6** | 패키지명 (`applicationId`) | Play Console 미등록 상태이므로 **`com.eyeoverlay.app` → `com.irisfit.app`으로 변경** | 첫 업로드 전 브랜드 정체성 일치 (업로드 후 영구 변경 불가) |
| **D7** | 출시 언어 · 국가 | **한국어(`ko`) + 영어(`en`)** 집중 검수 및 우선 출시 | 자동번역 어색함 및 의료 효능 표현 검수 범위를 한·영으로 압축해 심사 안정성 확보 |
| **D8** | 대상 연령 | **만 13세 이상 (아동 제외, Families 정책 비대상)** | 아동 대상 앱(Families) 규제 및 SDK 제한 회피 |

---

## 2. 2026-12-15 기능 경계 원기록 (12/18 보존 결정으로 제외안 실행 보류)

설치 후 **90일 웰컴 무료체험 기간(`FREE_TRIAL`, `D-90 ~ D-1`)** 동안 사용자는 카드 등록 없이 모든 Pro 기능을 체험할 수 있으며, 체험 종료(`EXPIRED`) 또는 구독 해지 후에는 아래와 같이 Free와 Pro가 구분됩니다.

| 기능 영역 | Free (무료 기본 제공) | Pro (90일 웰컴 체험 & 월간/연간 구독) | 12/15 당시 제외 제안 (12/18 보존 결정으로 실행 보류) |
|---|---|---|---|
| **눈 건강 배터리 & 홈** | 화면 사용시간(`UsageStats`) + 기기 자세 센서 기반 배터리 추정치(%), 4단계 상태, 일간·주간 기본 추이 | 월간(4주) 상세 트렌드 & Health Connect(수면·걸음) 회복 참고 지표 연동 | — |
| **눈 휴식 & 알림** | 20-20-20 30초 눈 휴식 세션, 휴식/케어 알림(`CareReminder`), 홈 위젯 1종(4x2) | 전체 동일 제공 (기본 습관 형성 기능은 잠그지 않음) | 다른 앱 위에 표시(시스템 오버레이) 스위치 |
| **안구 트레이닝 (Gym)** | 각 운동 소개 확인 및 기본 30초 휴식 | **원근 조절 루틴(Focus Shift 4종)** + **3D 위성 궤도 운동(Smooth Pursuit 4종)** 무제한 실행 | 랜드로트 C 시력 자가 측정 & 카메라 시력검사 |
| **온디바이스 AI 코치** | 기본 로컬 눈 휴식 가이드 | **Gemini Nano 맞춤 습관 코칭 & 24시간 피로 리포트 (지원 기기 한정 · Beta)** + TTS 음성 프로필 | 40cm 시표 변화 아카이브 |
| **꾸미기 & 리워드** | 기본 앱 테마(0번), 기본 런처 아이콘, 오프라인 눈사람 성장 | 프리미엄 컬러톤 테마 전체, 10종 동적 앱 아이콘 테마 | 서버 기반 응원 송수신, 1:4 패밀리/동반자 공유, 히든 관리자 패널 |

---

## 3. 마스터 개발 지시서 (To. 기획/UX/ASO 리드 & 시니어 Android 개발자)

> **역할 위임 및 준수 원칙**: 어떤 내부 클래스를 쓰고 어떤 UI 컴포넌트·리팩터링 패턴으로 구현할지는 IrisFit 서비스 기획 및 UX/ASO 총괄 리드와 시니어 Android 개발자에게 일임합니다. 단, 아래 10건의 요구사항(`IRIS-REQ-LAUNCH-001` ~ `010`)에 정의된 **'무엇을 왜 만들어야 하는지(What & Why)'**, **'정책 체크포인트'**, **'완료 기준(DoD)'**은 PM 승인 없이 축소·변경할 수 없으며, v1.0 출시 전까지 신규 기능 추가는 동결(Feature Freeze)합니다.

---

### 📋 [IRIS-REQ-LAUNCH-001] 패키지명(`applicationId`) `com.irisfit.app` 전환 및 딥링크 일원화 (P0)
* **무엇을 왜 (What & Why):**
  - 기존 `com.eyeoverlay.app`은 과거 오버레이 프로토타입 시절의 패키지명으로 현재 앱 정체성(IrisFit)과 맞지 않으며, 심사 시 시스템 오버레이 앱으로 오인될 수 있습니다. Play Console 첫 업로드 후에는 패키지명을 영구히 바꿀 수 없으므로 지금 `com.irisfit.app`으로 확정합니다.
* **상세 요구사항 (What):**
  1. `app/build.gradle.kts`의 `applicationId`를 `"com.irisfit.app"`으로 변경합니다. (내부 `namespace = "com.example.myapplication"` 유지 여부는 개발 리드 판단에 따르되, 최종 산출물 패키지 ID는 반드시 `com.irisfit.app`이어야 합니다.)
  2. 스토어 공유/업데이트 링크(`WellnessHome.kt`, `ShortsRemixShareManager.kt`, `AppVersionManager.kt`)와 신규 정책 문서 내 패키지 표기를 `com.irisfit.app`으로 통일합니다.
* **예외 처리 및 엣지 케이스:**
  - 기존 기기에서 `com.eyeoverlay.app` 디버그 빌드와 병행 설치될 때 혼동되지 않도록 QA 시 `com.irisfit.app` 단독 클린 설치 환경에서 위젯·알림·딥링크를 검증합니다.
  - `applicationId` 변경 시 `google-services` 플러그인이 남아 있으면 패키지가 불일치하여 빌드가 깨지므로 `IRIS-REQ-LAUNCH-003`과 연계해 정리합니다.
* **Google Play 정책 체크포인트:**
  - 스토어 등록정보, 개인정보처리방침, APK/AAB 패키지 ID 3자 일치 확인.
* **완료 기준 (DoD):**
  - Release AAB/APK 매니페스트 덤프(`aapt2 dump badging`)에서 `package: name='com.irisfit.app'` 확인.
  - 프로덕션 소스 및 v1.0 정책/스토어 문서 내 `com.eyeoverlay.app` 하드코딩 문자열 0건.

---

### 📋 [IRIS-REQ-LAUNCH-002] 개인용 Pro 구독(월/년) + 90일 인앱 웰컴 체험 분리 및 동적 가격 표기 (P0)
* **무엇을 왜 (What & Why):**
  - 현재 `PaywallScreen.kt`는 `"$3.99 / month"`, `"$39.99 / year"`를 하드코딩하고 1:4 패밀리 상품(`family_pass_*`)을 노출하며, 로컬 90일 무료체험(`EntitlementManager.kt`)과 스토어 구독 체험이 혼용되어 있습니다. 이는 Google Play **구독 정책(투명한 요금·체험·자동갱신 고지 의무)** 위반 사유입니다.
* **상세 요구사항 (What):**
  1. **개인 구독 상품 ID 전환**: `BillingManager.kt`와 `PaywallScreen.kt`의 SKU를 개인용 Pro 구독 상품 ID(예: `irisfit_pro_monthly`, `irisfit_pro_yearly`)로 통일합니다.
  2. **100% 동적 현지 통화 가격 표시**: `ProductDetails.subscriptionOfferDetails`에서 조회한 실제 `formattedPrice` 및 결제 주기(`billingPeriod`)만 화면에 표시합니다. 상품 조회 실패·오프라인 시에는 임의 달러 가격을 띄우지 말고 `"스토어 가격 정보를 불러오지 못했습니다. 네트워크를 확인한 뒤 다시 시도해 주세요"` 문구와 `[다시 불러오기]` 버튼을 표시합니다.
  3. **90일 인앱 웰컴 체험과 유료 구독의 명확한 분리 고지**:
     - 앱 설치 후 90일간은 결제 수단 등록이나 자동 과금 없이 제공되는 **'인앱 웰컴 무료체험(기간 종료 시 자동 유료 전환되지 않음)'**임을 명확히 안내합니다.
     - Paywall에서 구독 버튼을 누를 때는 Play Console에 등록된 실제 오퍼 조건(즉시 결제 또는 스토어 체험 오퍼, 갱신 주기, 가격, Google Play 구독 관리에서 언제든 해지 가능)을 사실 그대로 표시합니다.
  4. **구매 복원(`Restore Purchases`) 제공**: 기기 변경 및 재설치 사용자를 위해 Paywall 및 Pro 라운지/설정에 `[구매 내역 복원]` 버튼을 추가하고 `queryPurchasesAsync(ProductType.SUBS)` 결과를 즉시 반영·피드백합니다.
* **예외 처리 및 엣지 케이스:**
  - `USER_CANCELED`, `PENDING` 구매 대기, Play Store 미로그인, 오프라인 상태, 구독 만료/취소 후 재조회(`onResume` 시 `queryPurchases()`) 시 크래시나 잘못된 잠금 해제 없이 상태를 동기화합니다.
  - 기존 로컬 시계 역행 방어(`checkOfflineAndExpirationStatus`)가 실제 유료 구독자의 오프라인 사용까지 과도하게 잠그지 않도록 활성 구독과 90일 로컬 체험의 만료/유예 규칙을 명확히 분리합니다.
* **Google Play 정책 체크포인트:**
  - Google Play Billing Subscriptions Policy: 명확한 청구 금액·주기 표시, 숨겨진 자동결제 유도 금지, 구독 관리/해지 안내 및 개인정보처리방침/이용약관 접근 경로 제공.
* **완료 기준 (DoD):**
  - 코드 및 `AppLocalization*` 내 하드코딩 가격(`$3.99`, `$39.99` 등) 0건.
  - Paywall에 ①동적 조회 가격·주기(또는 오프라인 재시도 상태) ②자동 갱신 및 해지 안내 ③구매 복원 버튼 ④개인정보처리방침/이용약관 링크 4가지가 모두 존재.
  - Play Console 라이선스 테스터를 통한 실제 샌드박스 구매·취소·복원 검증 완료.

---

### 📋 [IRIS-REQ-LAUNCH-003] Firebase·서버·소셜·패밀리 범위 제안 (12/18 사용자 보존 결정으로 제거 지시 실행 중지)
* **무엇을 왜 (What & Why):**
  - D2·방향 2·방향 3 결정에 따라 v1.0은 **"계정 없음 · 외부 서버 전송 0건 · 100% 온디바이스"** 앱으로 출시합니다. Release 빌드에 Firebase(`auth`, `firestore`, `messaging`)와 `INTERNET` 권한이 남아 있으면 Data Safety 허위 신고, 계정 삭제(앱+웹) 미구현, UGC 신고·차단·모더레이션 미구현으로 리젝됩니다.
* **상세 요구사항 (What):**
  1. **Release 빌드에서 서버 의존성·서비스·권한 제거**:
     - `app/build.gradle.kts`의 `google.gms.google.services` 플러그인과 `firebase-messaging`, `firebase-bom`, `firebase-auth`, `firebase-firestore`를 제거합니다. (Play Integrity를 v1.0에서 사용할 경우 `INTERNET` 필요 여부와 Data Safety 영향을 확인하고, 불필요 시 함께 정리합니다.)
     - `AndroidManifest.xml`의 `MyFirebaseMessagingService` 선언을 제거합니다.
     - Release Merged Manifest에 `android.permission.INTERNET`, `com.google.android.c2dm.permission.RECEIVE`가 0건이 되도록 구성합니다. (※ Google Play Billing Library는 Play 스토어 앱과 IPC 바인딩으로 통신하므로 앱 자체 `INTERNET` 권한 없이 동작합니다.)
  2. **1:4 패밀리/동반자 공유 UI 제거**:
     - `PaywallScreen.kt`의 동반자 하이라이트 및 초대 버튼 제거.
     - `ProLoungeTab.kt`의 `'컴패니언 Pro 가족 관리'` 카드 및 `MainScreen.kt`의 `CompanionGroupScreen` 진입 경로 제거.
  3. **온보딩 강제 프로필(`닉네임#태그`) 및 서버 응원 제거**:
     - 최초 실행 시 `닉네임#태그` 입력을 강제하는 `OnboardingScreen.kt`를 제거하거나, 가입·닉네임 입력 없는 간단한 환영/권한 안내 화면으로 교체해 즉시 홈 화면 진입을 허용합니다.
     - `SettingsTab.kt`의 프로필(`닉네임#태그`) 행과 응원 수신 알림 스위치를 제거합니다.
     - `CheerTab.kt`의 서버 송수신 카드(Card 2·3) 및 테스트용 롱프레스 초기화 토스트를 제거하고, 하단 탭을 **4탭(홈 / 안구 운동 / Pro 라운지 / 설정)**으로 정리하거나 눈사람 성장을 **100% 로컬 휴식·운동 완료 연동 리워드**로 전환합니다.
* **예외 처리 및 엣지 케이스:**
  - 기존 테스트/로컬 설치 사용자의 `SharedPreferences`에 남아 있는 이전 프로필/그룹 키가 있어도 크래시 없이 무시되도록 안전 처리합니다.
* **Google Play 정책 체크포인트:**
  - App Access(가입 없이 핵심 기능 즉시 접근), Account Deletion(계정 없음 선언), UGC 정책(외부 사용자 간 콘텐츠 공유 없음), Data Safety(외부 서버 수집 0건) 동시 충족.
* **완료 기준 (DoD):**
  - Release Merged Manifest에 `INTERNET`, `c2dm.permission.RECEIVE`, `MyFirebaseMessagingService` 0건.
  - `releaseRuntimeClasspath`에 `com.google.firebase:*` 의존성 0건.
  - 비행기 모드(완전 오프라인)에서 신규 설치 → 온보딩 → 홈 → 30초 휴식 → 안구 운동 → 설정 전 흐름이 오류 없이 완주됨.

---

### 📋 [IRIS-REQ-LAUNCH-004] 시력 자가 체크·카메라·오버레이 범위 제안 (12/18 사용자 보존 결정으로 제거 지시 실행 중지)
* **무엇을 왜 (What & Why):**
  - D4 결정에 따라 의료기기 오인 위험이 가장 높은 시력 자가 체크(랜드로트 C / 40cm 시표 / 카메라 시력검사)를 v1.0에서 제외하고, Release APK 용량(44MB)과 불필요한 Data Safety 부담을 키우는 미사용 얼굴인식·CameraX SDK 및 작동 불가 스위치(오버레이)를 제거합니다.
* **상세 요구사항 (What):**
  1. **작동 불가·제외 UI 제거**:
     - `GymTab.kt`의 `gym_exam_title`(시력 자가 체크) 카드 제거.
     - `ProLoungeTab.kt`에서 ①`'40cm 시표 변화 아카이브'` 카드 ②`'다른 앱 위에 표시 허용(pro_overlay_switch_label)'` 스위치 ③`CameraEyeExamDialog` 호출 제거.
     - Pro 라운지 4종 혜택 카드를 실제 작동하는 개인 Pro 기능(① 원근 조절 & 3D 위성 궤도 운동 ② 24시간 AI 눈 피로 리포트 & 음성 코치(Beta) ③ Health Connect 수면·걸음 연동 ④ 프리미엄 컬러톤 & 10종 동적 아이콘)으로 재구성합니다.
  2. **Release SDK 제거 및 경계 검증(`VerifyReleaseBoundary`) 실효화**:
     - `app/build.gradle.kts`의 `com.google.mlkit:face-detection`과 `androidx.camera:camera-*` 4종을 Release 빌드에서 제거(또는 `debugImplementation` 한정)합니다.
     - `VerifyReleaseBoundary`가 ① `CAMERA`, `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, `READ_CONTACTS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `INTERNET` 권한 부재와 ② `runtimeModules` 내 `face-detection`, `androidx.camera`, `com.google.firebase` 모듈 부재를 **실제로 `check()`로 검증**하도록 강화합니다.
* **예외 처리 및 엣지 케이스:**
  - `MainScreen`이나 `GuidedSessionViewModel`에 남아 있는 `onNavigateToExam`, `onStartCameraSession` 등 미사용 콜백이 Release UI에서 호출되지 않도록 정리합니다.
* **Google Play 정책 체크포인트:**
  - Minimum Functionality / Broken Functionality 방지, 불필요 민감 SDK/권한 배제 원칙 준수.
* **완료 기준 (DoD):**
  - `./gradlew app:verifyReleaseBoundary --rerun-tasks` 통과 (권한 및 `runtimeModules` 검사 포함).
  - Release 앱의 모든 탭·버튼·스위치를 눌러 보았을 때 아무 기능도 안 하거나 미구현 토스트만 띄우는 요소 0건.

---

### 📋 [IRIS-REQ-LAUNCH-005] 히든 관리자 패널(`AdminManager`) Release 빌드 완전 격리 (P0)
* **무엇을 왜 (What & Why):**
  - 현재 `SettingsTab.kt`에서 버전 행을 5회 탭하면 관리자 암호 다이얼로그가 열리고, `AdminManager.kt`를 통해 결제 없이 Pro 강제 승격·배터리 조작이 가능하며 주석에 기본 암호(`IrisFit@2026!`)가 평문 기재되어 있습니다. 상용 빌드에 결제 우회 백도어가 남으면 보안 사고 및 정책 위반입니다.
* **상세 요구사항 (What):**
  1. 버전 5회 탭 트리거와 관리자 UI(`AdminPasswordDialog`, `AdminControlTowerDialog`)는 `BuildConfig.DEBUG`일 때만 동작하거나, `admin` 패키지 전체를 `debug` 소스셋으로 이동하여 Release 바이너리에서 완전히 제외합니다.
  2. 소스 코드·주석 내 평문 비밀번호 문자열(`IrisFit@2026!`)을 삭제합니다.
* **예외 처리 및 엣지 케이스:**
  - Pro/배터리 계산 로직이 `AdminManager.forcedBatteryLevel`에 의존하고 있다면 Release 경로에서 조건 분기 없이 깔끔히 분리되거나 기본 `null` 경로만 컴파일되도록 보장합니다.
* **Google Play 정책 체크포인트:**
  - Payments & Security: 앱 내 결제 우회 경로 및 하드코딩 자격증명 제거.
* **완료 기준 (DoD):**
  - Release 빌드에서 설정 > 앱 버전을 10회 연속 탭해도 어떠한 관리자 창도 열리지 않음.
  - Release 바이너리/소스셋에 활성 관리자 백도어 및 평문 비밀번호 주석 0건.

---

### 📋 [IRIS-REQ-LAUNCH-006] 온디바이스 Gemini Nano AI 코치 '베타' 표기, 미지원 기기 분기 및 신고 기능 (P0)
* **무엇을 왜 (What & Why):**
  - Google Play **AI 생성 콘텐츠 정책**은 생성형 AI 출력물에 대해 앱 내 부적절한 응답 신고/피드백 수단을 의무화하고 있습니다. 또한 ML Kit GenAI Prompt API(`com.google.mlkit:genai-prompt:1.0.0-beta4`)는 AICore 지원 기기에서만 작동하므로, 미지원 기기에서 AI가 동작하는 것처럼 오인시키면 허위 진술에 해당합니다.
* **상세 요구사항 (What):**
  1. **`BETA` 배지 & 기기 지원 상태 정직 분기**:
     - `AiCoachBottomSheet.kt` 및 Pro 라운지 AI 24시간 리포트에 `BETA` 배지를 명시합니다.
     - `GeminiNanoCoachManager.checkStatus()` 결과에 따라 `AVAILABLE`/`DOWNLOADABLE`/`DOWNLOADING` 상태는 정상 안내하고, `UNAVAILABLE` 기기에서는 `"이 기기는 온디바이스 Gemini Nano를 지원하지 않아 기본 생활습관 가이드를 제공합니다"`를 명확히 표시합니다.
  2. **AI 생성 응답 신고/피드백 기능 추가**:
     - AI 코치 응답 및 24시간 피로 리포트 하단에 `[응답 신고 / 피드백]` 버튼을 제공합니다.
     - 클릭 시 사유 선택(부정확한 정보 / 의료 오인 우려 / 부적절한 표현 / 기타) 후 해당 응답을 숨김 처리하거나, 로컬 기록 후 개발자 메일(`mailto:support@irisfit.app`)로 내용을 전달할 수 있게 합니다(외부 서버 전송 없음 유지).
* **예외 처리 및 엣지 케이스:**
  - 모델 다운로드 중 네트워크 끊김, AICore 서비스 미설치, 추론 타임아웃, 안전 키워드(갑작스러운 시력 저하·통증·외상) 감지 시 생성형 AI 호출 전 로컬 안전 안내(안과 전문의 상담 권장)가 우선 노출되어야 합니다.
* **Google Play 정책 체크포인트:**
  - AI-Generated Content Policy(부적절 AI 콘텐츠 신고 메커니즘 필수) 및 의료 비진단 고지.
* **완료 기준 (DoD):**
  - AI 코치 바텀시트 및 24h 리포트 화면에 ① `BETA` 표시 ② 비의료 고지 ③ `[응답 신고]` 버튼 ④ 지원/미지원 기기 상태 안내가 모두 확인됨.

---

### 📋 [IRIS-REQ-LAUNCH-007] Health Connect 권한 최소화 (`READ_SLEEP`, `READ_STEPS` 2종 한정) (P0)
* **무엇을 왜 (What & Why):**
  - Google Play의 **Health Connect 권한 심사**는 매니페스트에 선언된 모든 데이터 유형마다 앱 내 사용 근거·화면 흐름을 검증하며, 핵심 기능에 직접 쓰이지 않거나 불필요한 권한이 있으면 100% 거절합니다. 현재 매니페스트는 `READ_HEART_RATE`, `READ_EXERCISE`까지 4종을 선언하고 있으나 실제 사용자 안내와 회복 참고 지표는 수면·걸음 중심입니다.
* **상세 요구사항 (What):**
  1. `AndroidManifest.xml` 및 `HealthConnectManager.kt`에서 **`android.permission.health.READ_SLEEP`과 `android.permission.health.READ_STEPS` 2종만 유지**하고, `READ_HEART_RATE`와 `READ_EXERCISE` 선언 및 조회 코드를 제거합니다.
  2. `SettingsTab.kt`의 토스트 문구(`"수면·걸음·수분·심박수"`)와 사전 고지 다이얼로그(`health_connect_disclosure_body`), `HealthConnectRationaleActivity` 안내 문구를 `"수면 및 걸음 수"` 2종으로 정확히 일치시킵니다.
* **예외 처리 및 엣지 케이스:**
  - Health Connect 미설치 기기, Android 13(Play 스토어 별도 앱 설치 필요) vs Android 14+(시스템 통합) 분기, 사용자가 수면만 허용하고 걸음을 거부한 부분 허용 상태에서도 크래시 없이 동작해야 합니다.
* **Google Play 정책 체크포인트:**
  - Google Play Health Connect Permissions Policy(최소 권한 원칙, 명시적 사전 고지, 광고/판매 목적 사용 금지, `ACTION_SHOW_PERMISSIONS_RATIONALE` / `VIEW_PERMISSION_USAGE` 인텐트 필터 정상 연결).
* **완료 기준 (DoD):**
  - Release Merged Manifest 내 `android.permission.health.*`가 정확히 `READ_SLEEP`, `READ_STEPS` 2개만 존재함.
  - 사전 고지·토스트·개인정보처리방침·Console 신고 문안이 모두 `수면·걸음 수` 2종으로 일치.

---

### 📋 [IRIS-REQ-LAUNCH-008] 비의료·웰니스 표현 전면 순화 및 한국어·영어 다국어 정밀 정비 (P0)
* **무엇을 왜 (What & Why):**
  - 현재 `AppLocalizationKo.kt` 및 `AppLocalizationEn.kt`에는 `"안과 자가 측정"`, `"맞춤 처방"`, `"Ophthalmological"`, `"prescription"`, `"Extraocular muscle stretching"` 등 의료 행위·효능으로 오인될 표현이 남아 있고, 일부 화면에 한국어가 하드코딩되어 있습니다. D7 결정에 따라 v1.0은 **한국어·영어**를 우선 검수하여 상용 품질을 고정합니다.
* **상세 요구사항 (What):**
  1. **의료·효능 금지어 전면 순화** (고지 문구 *"의료 진단·치료·처방이 아닙니다"* 맥락은 제외):
     - `"처방"` / `"prescription"` ➔ `"가이드"` / `"루틴"` (`"guide"` / `"routine"`)
     - `"안과"` / `"Ophthalmological"` / `"Ciliary/Extraocular Muscle"` ➔ `"시선 휴식"` / `"눈 휴식 루틴"` (`"visual focus"` / `"eye relaxation"`)
     - `"측정"`(눈 배터리/피로도 맥락) ➔ `"추정 지표"` / `"습관 지수"` (`"estimated indicator"` / `"habit index"`)
     - `"시력 회복/개선/유연성 되찾기"` ➔ `"편안한 눈 휴식 습관 기르기"`
  2. **하드코딩 한국어 제거 및 한·영 100% 현지화**:
     - `ProLoungeTab.kt` TTS 음성 목록 다이얼로그 내 하드코딩 한국어(`"연결됨"`, `"기기에 설치된 한국어 Voice 목록"`, `"미리듣기"`, `"듣기 전 연결불가"` 등) 및 `SettingsTab.kt` 토스트 문구를 `AppLocalization` 키로 이전합니다.
     - `AndroidManifest.xml` 10종 런처 아이콘 `activity-alias`의 `android:label`을 `@string/` 리소스(`values/strings.xml`, `values-ko/strings.xml`)로 분리해 영어 환경에서 한글·이모지 깨짐 없이 표시되게 합니다.
     - `AppLocalization`의 기본 언어가 미지원 로케일일 때는 영어(`en`)로 안전하게 폴백되도록 확인합니다.
* **예외 처리 및 엣지 케이스:**
  - TTS 음성 목록 조회 시 기기 언어(`en-US` vs `ko-KR`)에 맞춰 설치된 음성을 필터링/안내하도록 빈 상태 메시지를 처리합니다.
* **Google Play 정책 체크포인트:**
  - Health Content & Misleading Claims Policy(의학적 진단·치료 효능 주장 금지).
* **완료 기준 (DoD):**
  - 비고지 UI 문자열에서 `안과`, `처방`, `진단`, `치료`, `ophthalmolog`, `prescription`, `clinical`, `ciliary`, `extraocular` grep 결과 0건.
  - 기기 언어를 영어(`en-US`)로 설정 후 4개 탭, Paywall, 온보딩, 설정, TTS 다이얼로그, 런처 아이콘 이름 전체에서 한글 노출 0건.

---

### 📋 [IRIS-REQ-LAUNCH-009] 공개 개인정보처리방침(Privacy Policy) 재작성 및 Notion URL 연결 (P0)
* **공식 공개 URL (확정):**
  - `https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec`
* **무엇을 왜 (What & Why):**
  - 현재 `PRIVACY_POLICY.md`에는 내부 검토자용 메모(`"verify the actual build before publishing"`), 과거 패키지명(`com.eyeoverlay.app`), 혼재된 메일(`support@irisfit.app` vs `support@iris-fit.app`)이 섞여 있고, 앱 내에 공개 URL 링크가 없습니다. Google Play는 로그인 없이 브라우저로 열리는 공개 개인정보처리방침 URL을 앱과 스토어 등록정보 모두에 요구합니다.
* **상세 요구사항 (What):**
  1. `PRIVACY_POLICY.md` 및 확정된 Notion 페이지(`https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec`) 내용을 아래 v1.0 확정 사양(영문/국문)으로 일치시킵니다.
  2. 설정 > 개인정보처리방침 화면 및 Paywall 하단에 위 공식 URL을 여는 버튼(`Intent.ACTION_VIEW` → `https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec`)을 연결합니다.
* **Google Play Notion 호스팅 사전 점검 체크리스트:**
  - [ ] **비로그인(시크릿 창) 접근 확인**: Notion 우측 상단 `[공유] → [웹에 게시]`가 활성화되어 있고, 로그인하지 않은 시크릿 브라우저에서 위 URL 접속 시 로그인 창이나 권한 오류 없이 즉시 전문이 열려야 함.
  - [ ] **앱 식별자 일치**: 페이지 본문에 앱 이름 **`IrisFit`** 및 패키지명 **`com.irisfit.app`**이 정확히 표기되어 있어야 함 (`com.eyeoverlay.app` 잔존 금지).
  - [ ] **단일 문의처 일치**: 개발자 연락처가 **`support@irisfit.app`**으로 통일되어 있어야 함.
  - [ ] **v1.0 데이터 흐름 100% 일치**: ① 계정 없음·외부 서버 전송 없음 ② `UsageStatsManager`·자세 센서 ③ Health Connect **`READ_SLEEP`, `READ_STEPS` 2종 한정** 선택 연동(외부 전송·광고 사용 금지) ④ 온디바이스 Gemini Nano(AICore) ⑤ Google Play Billing 정기구독 처리 사실이 누락 없이 기재되어야 함.
  - [ ] **시행일 및 문서 청결성**: 시행일(`2026-12-15`) 명시 및 내부 작업자 메모 문구 0건.
* **Notion 페이지 붙여넣기용 개인정보처리방침 전문 (영문 + 국문):**

```markdown
# IrisFit Privacy Policy / 개인정보처리방침

**Effective Date / 시행일:** December 15, 2026 (2026년 12월 15일)
**App Name / 앱 이름:** IrisFit
**Package Name / 패키지명:** com.irisfit.app
**Contact / 문의처:** support@irisfit.app

---

## [English] Privacy Policy for IrisFit

IrisFit ("we", "our", or "us") respects your privacy. IrisFit is designed as an offline-first, 100% on-device eye-rest and digital wellness habit application with no user accounts and no developer-operated backend servers.

### 1. Information Processed Locally on Your Device
IrisFit does not require account registration and does not transmit your personal usage, sensor, or health records to our servers. The following data is processed strictly locally on your device only when you choose to use the corresponding features:

- **Screen Usage Statistics (`UsageStatsManager` / `PACKAGE_USAGE_STATS`, Optional):** If you grant Usage Access permission, IrisFit reads daily foreground app-usage totals locally on your device to calculate an estimated screen-time wellness indicator ("Eye Health Battery"). Raw per-app browsing or usage history is never uploaded off your device.
- **Device Posture & Environment Sensors (Accelerometer, Gyroscope, Proximity, Light):** Sensor values are processed transiently in device memory while the app is active to estimate viewing posture. Raw sensor telemetry is not stored permanently or sent to external servers.
- **Health Connect Data (`READ_SLEEP`, `READ_STEPS` Only, Optional):** Health Connect integration is turned off by default. Only if you explicitly enable it and grant permission, IrisFit reads your sleep duration (`READ_SLEEP`) and daily step count (`READ_STEPS`) solely on-device to display a daily wellness recovery indicator. **We never transmit Health Connect data off your device, never share or sell it to third parties, and never use it for advertising.**
- **Local Habit Records & Preferences:** Rest and eye-exercise session logs, app preferences, and the install timestamp for the optional 90-day no-charge in-app welcome trial are stored locally in app-private storage (`AtomicFile` and `SharedPreferences`).
- **On-Device AI Coach (Beta, Supported Devices Only):** On supported devices, habit coaching uses Google ML Kit GenAI Prompt API via Android AICore (Gemini Nano) locally on the device without developer-operated cloud inference servers.

### 2. In-App Subscriptions (Google Play Billing)
IrisFit offers optional monthly and annual Pro subscriptions processed directly by Google Play Billing. All payment transactions, billing details, renewals, and cancellations are handled by Google Play. We do not collect, process, or store your credit card numbers or financial account information.

### 3. Data Sharing, Ads, and Third-Party Analytics
- IrisFit contains **no advertisements** and no third-party ad networks.
- IrisFit does not operate external user databases and does not sell, rent, or share your personal data with third parties.

### 4. Data Retention and Deletion
All app data remains locally on your device. You can permanently delete all locally stored session records and preferences at any time via **Settings > Delete All Data** inside the app, or by uninstalling IrisFit from your device. You may also revoke Usage Access or Health Connect permissions at any time through your Android system settings.

### 5. Children's Privacy
IrisFit is intended for users aged 13 and older and does not knowingly collect personal information from children under 13.

### 6. Non-Medical Disclaimer
IrisFit is a general wellness and screen-rest habit application, not a medical device. It does not diagnose, treat, cure, or prevent any medical or ophthalmic condition.

### 7. Changes and Contact Us
We may update this Privacy Policy from time to time and post the updated version at this URL. For privacy questions or support, contact: **support@irisfit.app**

---

## [한국어] IrisFit 개인정보처리방침

IrisFit(이하 '앱')은 사용자의 개인정보를 중요하게 생각하며, 회원가입과 외부 개발자 서버가 없는 **100% 온디바이스(기기 내 처리)** 원칙으로 동작합니다.

### 1. 기기 내에서 처리하는 정보 및 이용 목적
앱은 별도의 계정을 생성하지 않으며, 사용자의 화면 사용시간·센서·건강 기록을 외부 서버로 전송하지 않습니다. 아래 정보는 사용자가 해당 기능을 허용한 경우에만 오직 기기 내부에서 처리됩니다.

- **화면 사용 시간 (`UsageStatsManager` / 선택 권한):** 사용자가 '사용 정보 접근 허용'을 동의한 경우, 오늘의 화면 사용 시간 통계를 기기 내에서 조회해 눈 휴식 습관 참고 지표(눈 건강 배터리 추정치)를 표시합니다. 앱별 상세 사용 이력을 외부로 전송하거나 별도 서버에 저장하지 않습니다.
- **기기 자세 및 환경 센서 (가속도계, 자이로스코프, 근접, 조도):** 사용 중 기기 자세를 참고하기 위해 메모리 내에서만 일시 처리하며, 원시 센서 값을 저장하거나 외부로 전송하지 않습니다.
- **Health Connect 건강 데이터 (`READ_SLEEP`, `READ_STEPS` 2종 한정 / 선택 권한):** 기본값은 꺼져 있으며, 사용자가 설정에서 직접 연동에 동의한 경우에만 **수면 시간(`READ_SLEEP`)**과 **걸음 수(`READ_STEPS`)**를 기기 내에서 읽어 휴식 회복 참고 지표로 표시합니다. **Health Connect 데이터는 어떠한 경우에도 기기 외부로 전송되거나 제3자에게 제공·판매되지 않으며, 광고 목적으로 절대 사용되지 않습니다.**
- **로컬 습관 기록 및 설정:** 휴식·안구 운동 완료 기록, 앱 설정 및 설치 후 90일 인앱 웰컴 체험 시작일 정보는 기기 내 앱 전용 저장소(`AtomicFile`, `SharedPreferences`)에만 보관됩니다.
- **온디바이스 AI 코치 (Beta / 지원 기기 한정):** 지원 기기에서는 Android AICore 및 Google ML Kit GenAI Prompt API(Gemini Nano)를 통해 기기 내부에서 습관 가이드를 생성하며, 당사의 외부 AI 서버를 운영하지 않습니다.

### 2. 인앱 정기구독 결제 (Google Play Billing)
월간·연간 Pro 구독 결제는 Google Play 결제 시스템을 통해 Google Play가 직접 처리합니다. 앱 개발자는 사용자의 신용카드 번호나 금융 계좌 정보를 수집·저장하지 않습니다.

### 3. 제3자 제공 및 광고
- IrisFit은 **광고를 포함하지 않으며** 제3자 광고 SDK를 사용하지 않습니다.
- 당사는 사용자 데이터를 외부 서버에 저장하거나 제3자에게 판매·공유하지 않습니다.

### 4. 데이터 보관 및 파기
모든 기록은 사용자 기기 내부에만 저장됩니다. 앱 내 **설정 > 모든 데이터 삭제** 기능을 실행하거나 앱을 삭제(제거)하면 기기에 저장된 모든 앱 데이터가 즉시 영구 파기됩니다. 또한 Android 시스템 설정에서 언제든지 권한을 철회할 수 있습니다.

### 5. 아동의 개인정보 보호
IrisFit은 만 13세 이상 사용자를 대상으로 하며, 만 13세 미만 아동의 개인정보를 고의로 수집하지 않습니다.

### 6. 비의료 서비스 고지
IrisFit은 건강한 화면 휴식 습관 형성을 돕는 웰니스 소프트웨어이며 의료기기가 아닙니다. 질병이나 안과 질환의 진단, 치료, 예방 목적으로 사용할 수 없습니다.

### 7. 방침 변경 및 문의처
본 방침이 변경될 경우 본 공개 페이지를 통해 시행일과 함께 안내합니다. 문의 사항은 아래 이메일로 연락해 주세요.
- **이메일:** support@irisfit.app
```

* **예외 처리 및 엣지 케이스:**
  - 기기에 기본 브라우저가 없거나 오프라인인 경우 URL 실행 예외(`ActivityNotFoundException`)를 잡아 앱 내 요약 다이얼로그 또는 안내 토스트로 안전하게 대체합니다.
* **Google Play 정책 체크포인트:**
  - User Data Policy: 로그인·인증 없이 열람 가능한 유효한 개인정보처리방침 URL 필수, 데이터 처리 실태와 100% 일치.
* **완료 기준 (DoD):**
  - Notion URL(`https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec`)이 로그아웃된 시크릿 브라우저에서 정상 열람됨.
  - `PRIVACY_POLICY.md` 및 Notion 페이지 내 작업자 메모 0건, 패키지명 `com.irisfit.app`, 연락처 `support@irisfit.app`, Health Connect 2종(`READ_SLEEP`, `READ_STEPS`) 일치.
  - 앱 설정 및 Paywall에서 공식 Notion URL 클릭 시 브라우저 정상 실행(또는 미설치 시 안전 안내) 확인.

---

### 📋 [IRIS-REQ-LAUNCH-010] 클린 기준선 커밋, 자동 검증 게이트 및 실기기 QA 증거 패키지 (P0 / P1)
* **무엇을 왜 (What & Why):**
  - 현재 저장소에는 미커밋 변경 23건과 `.scratch` 임시 스크립트가 섞여 있으며, 이전 보고서 기준 `NOT VERIFIED` 항목(결제 흐름, 접근성 200% 글자 확대·TalkBack, 실기기 센서 해제)이 남아 있습니다. 출시 제출용 AAB는 재현 가능한 클린 커밋에서 빌드·검증되어야 합니다.
* **상세 요구사항 (What):**
  1. `IRIS-REQ-LAUNCH-001` ~ `009` 완료 후 `.scratch` 등 임시 파일을 정리하고 단일 클린 커밋(및 태그 `v1.0.0-rc1`)을 생성합니다.
  2. 아래 **4대 Gradle 검증 게이트**를 해당 커밋에서 실행해 모두 통과시킵니다:
     - `./gradlew app:testDebugUnitTest --rerun-tasks`
     - `./gradlew app:lintRelease`
     - `./gradlew app:verifyReleaseBoundary --rerun-tasks`
     - `./gradlew app:bundleRelease app:verifyReleaseBundleNativeAlignment`
  3. 실기기(또는 에뮬레이터)에서 아래 **필수 QA 테스트 케이스**를 검증하고 스크린샷·로그 증거를 제출합니다:
     - **TC-01 (오프라인 & 권한 거부)**: 비행기 모드 최초 실행 → 홈 진입(`--% / 미측정` 표시) → Usage Access 사전 고지 다이얼로그 확인.
     - **TC-02 (핵심 휴식·운동 & 센서 해제)**: 30초 휴식, 원근 조절 루틴, 3D 위성 궤도 운동 각 1회 완주 → 로컬 원장(`guided_sessions_v1.txt`) 기록 및 종료 시 자세 센서 리스너 해제 확인.
     - **TC-03 (90일 웰컴 체험 & 구독/복원)**: 90일 체험(`D-90`) 배지 확인 → 체험 만료 상태 전환 시 Pro 잠금 + Paywall 동적 가격(또는 오프라인 안내) + 구매 복원 버튼 확인 → 라이선스 테스터로 월간/연간 결제·취소·복원 테스트.
     - **TC-04 (다국어 & 접근성 P1)**: 영어(`en-US`) + 글자 크기 200% 확대 + TalkBack 탐색 시 4개 탭·Paywall·설정 화면에서 텍스트 잘림·버튼 겹침·한글 노출 없음 확인.
     - **TC-05 (재부팅 알림 복구 P1)**: 케어 알림 활성화 → 기기 재부팅 후 `CareReminderReceiver` 복구 동작 확인.
* **완료 기준 (DoD):**
  - 4대 Gradle 명령 모두 `BUILD SUCCESSFUL` (실패·스킵 0건).
  - Release AAB(`com.irisfit.app`) 업로드 키 서명 및 16KB ELF 정렬 검증 통과.
  - TC-01 ~ TC-05 결과표(`PASS` 및 스크린샷 증거) PM에게 제출 완료.

---

## 4. Play Console 제출용 정책 신고 정답표 및 테스트 일정 (v1.0 확정 기준)

개발 지시서(`001~010`) 완료 후 Google Play Console에 등록할 공식 답변 및 운영 일정입니다.

### 4.1 데이터 보안 (Data Safety) 및 개인정보처리방침 등록 기준
* **원칙**: Google Play는 기기 외부로 전송되지 않고 기기 내에만 저장·처리되는 데이터는 Data Safety 상 '수집(Collected)'으로 분류하지 않습니다. `IRIS-REQ-LAUNCH-003`으로 Firebase와 `INTERNET` 권한이 제거되므로 아래 기준을 적용합니다.

| 항목 | Play Console 입력 기준 | 근거 |
|---|---|---|
| 개인정보처리방침 URL | `https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec` | 공식 Notion 공개 페이지 (시크릿 창 비로그인 열람 확인 필수) |
| 데이터 수집 여부 | 아니오 (화면 사용시간·센서·Health Connect·운동 기록 100% 기기 내 처리) ※ 단, 인앱 구독 결제는 Google Play 결제 시스템이 직접 처리하므로 Console 안내에 따라 구분 | `INTERNET` 권한 및 외부 서버 SDK 0개 |
| 제3자 공유 | 아니오 | 광고·분석·외부 전송 SDK 0개 |
| 계정 생성 / 삭제 | **"앱에서 계정 생성을 지원하지 않음"** | Firebase Auth 및 닉네임 온보딩 제거 |

### 4.2 건강 앱 신고 & Health Connect 심사 소명서
* **건강 앱 카테고리**: `건강 및 피트니스 > 웰니스 / 휴식 습관 관리` (비의료 고지 포함)
* **Health Connect 권한 소명 문안 (`READ_SLEEP`, `READ_STEPS`)**:
  > "IrisFit uses `READ_SLEEP` and `READ_STEPS` only when the user explicitly opts in via Settings. Sleep duration and daily step count are processed 100% locally on the device to display a daily wellness recovery indicator alongside the user's screen-time rest habits. No Health Connect data ever leaves the device or is used for advertising."

### 4.3 개인 개발자 계정 12명 × 14일 비공개 테스트 운영 일정표 (D5 대응)
2023년 11월 이후 생성된 개인 개발자 계정이므로, 아래 단계를 거쳐 프로덕션 출시를 진행합니다.

| 단계 | 일정 | 수행 내용 | 통과 조건 |
|---|---|---|---|
| **1단계** | 개발·QA 완료일 | `com.irisfit.app` Release AAB를 **비공개 테스트(Closed Testing)** 트랙에 업로드 + 구독 상품(`irisfit_pro_monthly` ₩2,900/$1.99, `irisfit_pro_yearly` ₩19,000/$14.99) 활성화 + 개인정보처리방침 URL(`https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec`) 등록 | 비공개 테스트 심사 승인, Notion URL 비로그인 열람 확인 및 사전 출시 보고서(Pre-launch report) 크래시 0건 |
| **2단계** | Day 1 | 테스터 **최소 15명**(이탈 대비, 요건 12명 이상)을 이메일 목록에 등록하고 옵트인(Opt-in) 링크로 앱 설치 완료 | 12명 이상 실제 기기 설치 확인 |
| **3단계** | Day 1 ~ Day 14 | 14일 연속 옵트인 유지 + 라이선스 테스터로 월/년 구독 구매·해지·복원 테스트 + 피드백 수집·패치 반영 | 14일 연속 12명 이상 유지 달성 |
| **4단계** | Day 15 이후 | `[프로덕션 액세스 신청]` 설문 작성(테스트 기간 피드백·개선 사항·앱 핵심 가치) → 승인 후 프로덕션(한국·미국 등 13세 이상) 출시 | Google Play 프로덕션 액세스 승인 |

---

## 5. 오픈 후 리뷰 및 지표 분석 체계 (PM Post-Launch Playbook)

비공개 테스트(14일) 및 정식 출시 이후 유입되는 사용자 리뷰와 스토어 지표를 분석해 즉시 차기 개선(`IRIS-CR-*`)으로 연결하기 위한 기준표입니다.

| 관찰 리뷰 / 이상 지표 | 핵심 원인 진단 | PM 차기 개선 아이디어 (`v1.1` 백로그) |
|---|---|---|
| **"눈 배터리가 계속 `--%`로만 떠요"** | Android 설정 > 사용 정보 접근 허용(`PACKAGE_USAGE_STATS`) 화면에서 사용자가 IrisFit을 찾지 못해 중도 이탈 | 사전 고지 다이얼로그에 3단계 시각 가이드 추가 및 권한 미허용 상태에서도 '오늘 완료한 휴식/운동 횟수'를 핵심 링으로 강조 |
| **"알림이 정시에 안 와요"** | Doze 모드(`setAndAllowWhileIdle`) 최대 9분 스로틀링 및 제조사 배터리 절전 자동 제한 | 알림 설정 화면에 Doze 지연 특성 안내 문구 명확화 |
| **"AI 코치가 내 폰에서는 안 된다고 나와요"** | Gemini Nano(AICore) 지원 기기 한계 대비 사용자 기대치 차이 | 스토어 상세 설명 내 지원 기기 조건 명확화 + 미지원 기기용 규칙 기반 코칭 시나리오 고도화 |
| **"무료체험 90일 끝나고 갑자기 잠겼어요"** | 체험 잔여일 알림 부족 또는 유료 구독 전환 혜택 체감 부족 | 체험 종료 D-14, D-7, D-1 인앱 리마인드 배너 추가 및 v1.1에서 **'1회 구매 평생권(INAPP)'** 추가 A/B 테스트 검토 |
| **구독 결제 실패 / 복원 누락 리뷰** | 스토어 네트워크 지연 또는 `onResume` 시 `queryPurchases()` 미갱신 | 앱 포그라운드 복귀 시 자동 구매 동기화 점검 및 설정 내 '결제 문제 해결' FAQ 추가 |
