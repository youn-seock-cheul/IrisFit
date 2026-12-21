# 시스템 연동 및 외출 모드 자동 복원 / 카메라 권한 상세 설계서

## 1. 개요 (Overview)
본 문서는 안드로이드 OS 이벤트(앱 배포/업데이트 및 재부팅) 시에도 사용자의 **눈먼지 외출 모드(오버레이)**가 중단 없이 자동으로 복원되는 **자동 복원 브로드캐스트 수신기(`IrisOutingRestoreReceiver`)**와, 시각 자가 점검 시 카메라 미연동 상태를 즉시 감지하여 런타임 권한을 요청하는 **스마트 카메라 권한 연동 프로세스**의 상세 설계를 정의합니다.

---

## 2. 눈먼지 외출 모드 자동 복원 수신기 (`IrisOutingRestoreReceiver`)

### 2.1 개요 및 필요성
안드로이드 OS 정책상 앱 업데이트(`package replaced`) 및 재부팅 시 백그라운드 서비스가 강제 종료됩니다. 사용자가 켜둔 외출 모드 상태(`isLumiOutingEnabled = true`)를 감지하여 서비스가 자동으로 재시작되도록 보장합니다.

### 2.2 시스템 흐름 및 동작 로직
```mermaid
sequenceDiagram
    autonumber
    participant OS as 안드로이드 OS (Android OS)
    participant Receiver as 복원 수신기 (IrisOutingRestoreReceiver)
    participant Prefs as 환경 설정 (PreferencesManager)
    participant Service as 외출 모드 서비스 (IrisBuddyOverlayService)

    OS->>Receiver: MY_PACKAGE_REPLACED 또는 BOOT_COMPLETED 이벤트 발행
    Receiver->>Prefs: isLumiOutingEnabled 및 오버레이 권한(canDrawOverlays) 검증
    alt 외출 모드 활성화 & 오버레이 권한 보유
        Receiver->>Service: ContextCompat.startForegroundService() 호출
        Service-->>OS: 포그라운드 서비스 시작 및 반딧불이 눈먼지 오비 복원
    else 비활성화 또는 권한 없음
        Receiver-->>OS: 무동작 (No-op)
    end
```

### 2.3 매니페스트 등록
```xml
<receiver
    android:name="com.example.myapplication.receiver.IrisOutingRestoreReceiver"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
        <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
    </intent-filter>
</receiver>
```

---

## 3. 스마트 40cm 카메라 권한 연동 및 스마트 캘리브레이션 (`EyeExamScreen.kt`)

### 3.1 권한 감지 및 런타임 연동
- **`ContextCompat.checkSelfPermission`**: `Manifest.permission.CAMERA` 권한 보유 여부를 실시간 검증.
- **`rememberLauncherForActivityResult`**: 카메라 미연동 시 경고 카드와 함께 **`[ 📷 카메라 권한 허용 및 연결하기 ]`** 버튼을 노출하여 클릭 즉시 런타임 권한 요청 수행.
- **카메라 프리뷰 상한 조정**: 뷰포트 몰입감 향상을 위해 스마트 카메라 캘리브레이션 박스 높이를 **240dp**로 최적화.

---

## 4. 훈련 완료 네비게이션 개선 (`EyeGymGameScreen`, `SmoothPursuitGameScreen`)
- **[이전으로 돌아가기] 연동**: 훈련 완료 시 나타나는 하단 버튼을 `leaveTraining(false)`로 구성하여 홈 탭으로 강제 이동하지 않고, 진입 전 화면인 **눈동자 훈련 탭으로 부드럽게 복귀**합니다.
