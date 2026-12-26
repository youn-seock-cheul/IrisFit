# IrisFit 자율 운영 AI 서버 & Slack 관제 봇 (Server)

IrisFit Android 앱의 사용자 피드백(이메일, Play 스토어 리뷰, Crashlytics)을 수집하고 AI Triage 분석을 거쳐 Slack 인터랙티브 카드로 승인을 관리하는 VS Code 기반 24/7 운영 서버입니다.

---

## 1. 주요 기능

- **실시간 Webhook 엔드포인트**:
  - `POST /webhook/gmail`: 이메일 버그/개선 요청 수신
  - `POST /webhook/play-reviews`: 구글 플레이 스토어 리뷰 수신
  - `POST /webhook/crashlytics`: Crashlytics 알림 수신
- **AI Triage Agent**:
  - 외부 피드백 텍스트의 프롬프트 인젝션 정화(Sanitization)
  - 장애 원인 분석 및 영항 컴포넌트 자동 매핑
  - `SlackBlockKit`을 통한 대화형 알림 카드 생성
- **Human-in-the-Loop Slack 승인 처리**:
  - `[수정 착수 승인]` (`approve_fix`): GitHub Workflow(`deploy_internal.yml`) 트리거
  - `[프로덕션 배포 승인]` (`approve_release`): Play Console 단계적 배포 승인
- **GitHub API 연동 (`GitHubClient`)**:
  - 이슈 생성, Workflow Dispatch 및 PR 상태 추적

---

## 2. 환경 변수 설정 (`.env`)

`server/` 디렉토리에 `.env` 파일을 작성하고 아래 항목을 설정합니다:

```env
PORT=3000

# Slack App Credentials
SLACK_BOT_TOKEN=xoxb-your-bot-token
SLACK_SIGNING_SECRET=your-signing-secret
SLACK_CHANNEL_INTAKE=C0123456789

# GitHub Integration
GITHUB_TOKEN=ghp_your_personal_access_token
GITHUB_OWNER=irisfit
GITHUB_REPO=IrisFit_LabA

# AI / LLM Engine Key
GEMINI_API_KEY=your_gemini_api_key
```

---

## 3. 실행 방법

```bash
# 1. server 디렉터리로 이동
cd server

# 2. 패키지 설치
npm install

# 3. 개발 모드 실행 (TypeScript 즉시 실행 & Hot Reload)
npm run dev

# 4. 프로덕션 빌드 & 실행
npm run build
npm start
```

---

## 4. Webhook 테스트 예시 (`curl`)

### 이메일 피드백 웹훅 테스트
```bash
curl -X POST http://localhost:3000/webhook/gmail \
  -H "Content-Type: application/json" \
  -d '{
    "feedback": "구독 결제 후 PRO 화면으로 전환되지 않고 앱이 튕깁니다.",
    "userContact": "user@example.com"
  }'
```

### Play 스토어 리뷰 웹훅 테스트
```bash
curl -X POST http://localhost:3000/webhook/play-reviews \
  -H "Content-Type: application/json" \
  -d '{
    "reviewText": "눈 운동 가이드 실행 시 화면 잔상이 남네요. 확인해주세요.",
    "rating": 2,
    "user": "스토어사용자"
  }'
```
