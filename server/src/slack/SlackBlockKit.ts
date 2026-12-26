export interface TriageCardParams {
  ticketId: string;
  source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS';
  userContact?: string;
  rawFeedback: string;
  matchedCrashLog?: string;
  rootCauseAnalysis: string;
  proposedFix: string;
  affectedComponent: string;
}

export interface ReleaseCardParams {
  ticketId: string;
  versionName: string;
  versionCode: number;
  prNumber: number;
  prUrl: string;
  internalTestUrl: string;
  testSummary: string;
  verificationGuide: string;
}

export class SlackBlockKit {

  static buildTriageApprovalCard(params: TriageCardParams) {
    return {
      blocks: [
        {
          type: "header",
          text: {
            type: "plain_text",
            text: `🚨 [피드백 접수 & 1차 분석] 티켓 #${params.ticketId}`,
            emoji: true
          }
        },
        {
          type: "section",
          fields: [
            {
              type: "mrkdwn",
              text: `*접수 채널:*\n${params.source}`
            },
            {
              type: "mrkdwn",
              text: `*사용자/신고자:*\n${params.userContact || '익명/신고자 미상'}`
            },
            {
              type: "mrkdwn",
              text: `*영향 컴포넌트:*\n\`${params.affectedComponent}\``
            },
            {
              type: "mrkdwn",
              text: `*Crashlytics 매칭:*\n${params.matchedCrashLog ? '✅ 매칭 로그 있음' : 'ℹ️ 로그 없음 (기능 개선/문의)'}`
            }
          ]
        },
        {
          type: "divider"
        },
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*📩 접수 내용 요약:*\n> ${params.rawFeedback.replace(/\n/g, '\n> ')}`
          }
        },
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*🔍 AI 원인 분석 (Triage Agent):*\n${params.rootCauseAnalysis}`
          }
        },
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*🛠️ 권장 조치 방안:*\n${params.proposedFix}`
          }
        },
        {
          type: "divider"
        },
        {
          type: "actions",
          block_id: `triage_actions_${params.ticketId}`,
          elements: [
            {
              type: "button",
              text: {
                type: "plain_text",
                text: "✅ 수정 착수 승인",
                emoji: true
              },
              style: "primary",
              value: params.ticketId,
              action_id: "approve_fix"
            },
            {
              type: "button",
              text: {
                type: "plain_text",
                text: "⏸️ 보류",
                emoji: true
              },
              value: params.ticketId,
              action_id: "hold_ticket"
            },
            {
              type: "button",
              text: {
                type: "plain_text",
                text: "✉️ 답변만 발송하고 종료",
                emoji: true
              },
              value: params.ticketId,
              action_id: "reply_only"
            }
          ]
        }
      ]
    };
  }

  static buildReleaseApprovalCard(params: ReleaseCardParams) {
    return {
      blocks: [
        {
          type: "header",
          text: {
            type: "plain_text",
            text: `🚀 [내부 테스트 완료 & 2차 배포 승인] v${params.versionName} (${params.versionCode})`,
            emoji: true
          }
        },
        {
          type: "section",
          fields: [
            {
              type: "mrkdwn",
              text: `*관련 티켓:*\n#${params.ticketId}`
            },
            {
              type: "mrkdwn",
              text: `*Pull Request:*\n<${params.prUrl}|#${params.prNumber}>`
            },
            {
              type: "mrkdwn",
              text: `*자체 검수 결과:*\n${params.testSummary}`
            },
            {
              type: "mrkdwn",
              text: `*Play 내부 테스트 링크:*\n<${params.internalTestUrl}|Google Play Internal Test>`
            }
          ]
        },
        {
          type: "divider"
        },
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*📱 개발앱 직접 검수 가이드:*\n${params.verificationGuide}`
          }
        },
        {
          type: "divider"
        },
        {
          type: "actions",
          block_id: `release_actions_${params.ticketId}`,
          elements: [
            {
              type: "button",
              text: {
                type: "plain_text",
                text: "🚀 프로덕션 배포 승인",
                emoji: true
              },
              style: "primary",
              value: params.ticketId,
              action_id: "approve_release"
            },
            {
              type: "button",
              text: {
                type: "plain_text",
                text: "🔄 재수정 요청",
                emoji: true
              },
              style: "danger",
              value: params.ticketId,
              action_id: "request_rework"
            }
          ]
        }
      ]
    };
  }

  static buildCompletionReportCard(ticketId: string, summary: string) {
    return {
      blocks: [
        {
          type: "header",
          text: {
            type: "plain_text",
            text: `🎉 [운영 완료] 티켓 #${ticketId} 조치 완료 보고`,
            emoji: true
          }
        },
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: summary
          }
        }
      ]
    };
  }
}
