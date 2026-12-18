# IrisFit Privacy Policy / 개인정보처리방침

**Effective Date / 시행일:** December 15, 2026 (2026년 12월 15일)
**App Name / 앱 이름:** IrisFit
**Package Name / 패키지명:** com.irisfit.app
**Public URL / 공개 링크:** https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec
**Contact / 문의처:** support@irisfit.app

---

## [English] Privacy Policy for IrisFit

IrisFit ("we", "our", or "us") respects your privacy. IrisFit provides eye-rest and digital wellness habit features primarily processed locally on your device, while selectively using Google Firebase services to support community cheering features and anonymous authentication.

### 1. Information Processed Locally on Your Device
IrisFit processes the following data strictly locally on your device only when you choose to use the corresponding features. We do not transmit this specific data to our servers:

- **Screen Usage Statistics (`UsageStatsManager` / `PACKAGE_USAGE_STATS`, Optional):** If you grant Usage Access permission, IrisFit reads daily foreground app-usage totals locally on your device to calculate an estimated screen-time wellness indicator ("Eye Health Battery"). Raw per-app browsing or usage history is never uploaded off your device.
- **Device Posture & Environment Sensors (Accelerometer, Gyroscope, Proximity, Light):** Sensor values are processed transiently in device memory while the app is active to estimate viewing posture. Raw sensor telemetry is not stored permanently or sent to external servers.
- **Health Connect Data (`READ_SLEEP`, `READ_STEPS` Only, Optional):** Health Connect integration is turned off by default. Only if you explicitly enable it and grant permission, IrisFit reads your sleep duration (`READ_SLEEP`) and daily step count (`READ_STEPS`) solely on-device to display a daily wellness recovery indicator. **We never transmit Health Connect data off your device, never share or sell it to third parties, and never use it for advertising.**
- **Local Habit Records & Preferences:** Rest and eye-exercise session logs, app preferences, and the install timestamp for the optional 90-day no-charge in-app welcome trial are stored locally in app-private storage (`AtomicFile` and `SharedPreferences`).
- **On-Device AI Coach (Beta, Supported Devices Only):** On supported devices, habit coaching uses Google ML Kit GenAI Prompt API via Android AICore (Gemini Nano) locally on the device without developer-operated cloud inference servers.

### 2. Social Features and Backend Services (Firebase)
To support the optional "Cheer" social features and push notifications, IrisFit integrates with Google Firebase (Authentication, Firestore, Cloud Messaging, and Functions). When these features are enabled, we may process:
- **Anonymous Device Identity:** Anonymous Firebase Authentication profiles are generated to manage your Cheer data. You do not need to provide a name or email address.
- **Cheer Activity Data:** User interactions, such as sending or receiving a Cheer, are stored securely on Google Firestore.
- **Cloud Messaging Tokens:** Firebase Cloud Messaging (FCM) tokens are used to deliver push notifications for cheers.

These Firebase services are governed by Google's Privacy Policy, and data is transmitted and stored securely using standard encryption.

### 3. In-App Subscriptions (Google Play Billing)
IrisFit offers optional monthly and annual Pro subscriptions processed directly by Google Play Billing. All payment transactions, billing details, renewals, and cancellations are handled by Google Play. We do not collect, process, or store your credit card numbers or financial account information.

### 4. Data Sharing, Ads, and Third-Party Analytics
- IrisFit contains **no advertisements** and no third-party ad networks.
- We do not sell, rent, or share your personal data with third parties outside of the essential cloud infrastructure mentioned above.

### 5. Data Retention and Deletion
Local app data can be deleted at any time via **Settings > Delete All Data** inside the app, or by uninstalling IrisFit. You may also revoke permissions through your Android system settings. Any cloud data linked to your anonymous profile can be managed or deleted through in-app settings (if applicable) or will naturally age out according to our database retention rules.

### 5. Children's Privacy
IrisFit is intended for users aged 13 and older and does not knowingly collect personal information from children under 13.

### 6. Non-Medical Disclaimer
IrisFit is a general wellness and screen-rest habit application, not a medical device. It does not diagnose, treat, cure, or prevent any medical or ophthalmic condition.

### 7. Changes and Contact Us
We may update this Privacy Policy from time to time and post the updated version at this URL. For privacy questions or support, contact: **support@irisfit.app**

---

## [한국어] IrisFit 개인정보처리방침

IrisFit(이하 '앱')은 사용자의 개인정보를 중요하게 생각합니다. 본 앱은 로컬 온디바이스(기기 내 처리) 기능을 중심으로 동작하며, 선택적인 응원 기능 등 일부 소셜 기능을 위해 Google Firebase 서비스를 제한적으로 사용합니다.

### 1. 기기 내에서 처리하는 정보
아래 정보는 사용자가 해당 기능을 허용한 경우에만 오직 기기 내부에서 국지적으로 처리되며, 당사의 클라우드 서버로 전송되지 않습니다.

- **화면 사용 시간 (`UsageStatsManager` / 선택 권한):** 사용자가 '사용 정보 접근 허용'을 동의한 경우, 오늘의 화면 사용 시간 통계를 기기 내에서 조회해 눈 휴식 습관 참고 지표(눈 건강 배터리 추정치)를 표시합니다. 앱별 상세 사용 이력을 외부로 전송하거나 별도 서버에 저장하지 않습니다.
- **기기 자세 및 환경 센서 (가속도계, 자이로스코프, 근접, 조도):** 사용 중 기기 자세를 참고하기 위해 메모리 내에서만 일시 처리하며, 원시 센서 값을 저장하거나 외부로 전송하지 않습니다.
- **Health Connect 건강 데이터 (`READ_SLEEP`, `READ_STEPS` 2종 한정 / 선택 권한):** 기본값은 꺼져 있으며, 사용자가 설정에서 직접 연동에 동의한 경우에만 **수면 시간(`READ_SLEEP`)**과 **걸음 수(`READ_STEPS`)**를 기기 내에서 읽어 휴식 회복 참고 지표로 표시합니다. **Health Connect 데이터는 어떠한 경우에도 기기 외부로 전송되거나 제3자에게 제공·판매되지 않으며, 광고 목적으로 절대 사용되지 않습니다.**
- **로컬 습관 기록 및 설정:** 휴식·안구 운동 완료 기록, 앱 설정 및 설치 후 90일 인앱 웰컴 체험 시작일 정보는 기기 내 앱 전용 저장소(`AtomicFile`, `SharedPreferences`)에만 보관됩니다.
- **온디바이스 AI 코치 (Beta / 지원 기기 한정):** 지원 기기에서는 Android AICore 및 Google ML Kit GenAI Prompt API(Gemini Nano)를 통해 기기 내부에서 습관 가이드를 생성하며, 당사의 외부 AI 서버를 운영하지 않습니다.

### 2. 소셜 기능 및 클라우드 서버 (Firebase)
앱 내 선택 기능인 '응원(Cheer)' 기능과 푸시 알림을 지원하기 위해 Google Firebase(Authentication, Firestore, Cloud Messaging, Functions) 서비스를 사용합니다. 해당 기능 활성화 시 아래 정보가 수집/처리될 수 있습니다:
- **익명 기기 식별 정보:** 사용자의 이름이나 이메일 없이 Firebase 익명 인증 프로필이 생성되어 사용됩니다.
- **응원 활동 데이터:** 응원을 보내거나 받는 활동 내역은 Google Firestore 보안 데이터베이스에 저장됩니다.
- **클라우드 메시징 토큰:** 응원 알림 전송을 위해 Firebase Cloud Messaging(FCM) 토큰이 사용됩니다.

수집된 정보는 Google의 보안 규정을 따르며 암호화되어 안전하게 전송 및 보관됩니다.

### 3. 인앱 정기구독 결제 (Google Play Billing)
월간·연간 Pro 구독 결제는 Google Play 결제 시스템을 통해 Google Play가 직접 처리합니다. 앱 개발자는 사용자의 신용카드 번호나 금융 계좌 정보를 수집·저장하지 않습니다.

### 4. 제3자 제공 및 광고
- IrisFit은 **광고를 포함하지 않으며** 제3자 광고 SDK를 사용하지 않습니다.
- 당사는 필수 클라우드 인프라 제공자(Google) 외의 제3자에게 사용자 데이터를 판매하거나 공유하지 않습니다.

### 5. 데이터 보관 및 파기
기기 내 기록은 언제든지 앱 내 **설정 > 모든 데이터 삭제** 기능을 실행하거나 앱을 삭제(제거)하여 영구 파기할 수 있습니다. 시스템 설정에서 권한을 철회할 수도 있습니다. 익명 프로필에 연동된 클라우드 응원 데이터는 앱 내 설정(지원 시)을 통해 삭제할 수 있으며, 당사 데이터베이스 보관 주기에 따라 파기됩니다.

### 5. 아동의 개인정보 보호
IrisFit은 만 13세 이상 사용자를 대상으로 하며, 만 13세 미만 아동의 개인정보를 고의로 수집하지 않습니다.

### 6. 비의료 서비스 고지
IrisFit은 건강한 화면 휴식 습관 형성을 돕는 웰니스 소프트웨어이며 의료기기가 아닙니다. 질병이나 안과 질환의 진단, 치료, 예방 목적으로 사용할 수 없습니다.

### 7. 방침 변경 및 문의처
본 방침이 변경될 경우 본 공개 페이지를 통해 시행일과 함께 안내합니다. 문의 사항은 아래 이메일로 연락해 주세요.
- **이메일:** support@irisfit.app
