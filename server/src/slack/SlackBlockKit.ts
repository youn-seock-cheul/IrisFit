export interface TriageCardParams {
  ticketId: string;
  category: 'DEV' | 'NON_DEV';
  source: 'GMAIL' | 'PLAY_STORE' | 'CRASHLYTICS';
  userContact?: string;
  rawFeedback: string;
  matchedCrashLog?: string;
  requirementAnalysis: string;
  rootCauseAnalysis: string;
  proposedFix: string;
  affectedComponent: string;
  suggestedUserReply?: string;
  isReopenedFromHold?: boolean;
  groupedCount?: number;
  groupedBreakdown?: string;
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
    const isDev = params.category === 'DEV';
    const headerTitle = params.isReopenedFromHold
      ? `🔓 [보류 해제 · 재분석 요청] 티켓 #${params.ticketId}`
      : isDev
        ? `🛠️ [개발 요청 · 1차 승인] 티켓 #${params.ticketId}`
        : `💬 [비개발 문의 · 답변 승인 요청] 티켓 #${params.ticketId}`;

    const actionElements: any[] = isDev
      ? [
          {
            type: "button",
            text: { type: "plain_text", text: "✅ 승인 (개발 착수)", emoji: true },
            style: "primary",
            value: params.ticketId,
            action_id: "approve_fix"
          },
          {
            type: "button",
            text: { type: "plain_text", text: "⏸️ 보류", emoji: true },
            value: params.ticketId,
            action_id: "hold_ticket"
          },
          {
            type: "button",
            text: { type: "plain_text", text: "❌ 반려 (개발 안 함)", emoji: true },
            style: "danger",
            value: params.ticketId,
            action_id: "reject_ticket"
          }
        ]
      : [
          {
            type: "button",
            text: { type: "plain_text", text: "✅ 승인 (답변 자동 발송)", emoji: true },
            style: "primary",
            value: params.ticketId,
            action_id: "reply_only"
          },
          {
            type: "button",
            text: { type: "plain_text", text: "⏸️ 보류", emoji: true },
            value: params.ticketId,
            action_id: "hold_ticket"
          },
          {
            type: "button",
            text: { type: "plain_text", text: "❌ 반려 (발송 안 함)", emoji: true },
            style: "danger",
            value: params.ticketId,
            action_id: "reject_ticket"
          }
        ];

    const detailSection = isDev
      ? {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*🔍 원인 분석 / 🛠️ 조치 방안:*\n${params.rootCauseAnalysis}\n• *조치:* ${params.proposedFix}`
          }
        }
      : {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*✉️ AI 작성 답변 초안:*\n> ${(params.suggestedUserReply || '안녕하세요, IrisFit 팀입니다. 문의해 주셔서 감사합니다.').replace(/\n/g, '\n> ')}`
          }
        };

    return {
      blocks: [
        {
          type: "header",
          text: {
            type: "plain_text",
            text: headerTitle,
            emoji: true
          }
        },
        {
          type: "section",
          fields: [
            {
              type: "mrkdwn",
              text: `*분류:*\n${isDev ? '🛠️ 개발 (DEV)' : '💬 비개발 (NON_DEV)'}`
            },
            {
              type: "mrkdwn",
              text: `*접수 채널 / 신고자:*\n${params.source} · ${params.userContact || '익명'}`
            },
            {
              type: "mrkdwn",
              text: `*영향 컴포넌트:*\n\`${params.affectedComponent}\``
            },
            {
              type: "mrkdwn",
              text: `*Crashlytics 매칭:*\n${params.matchedCrashLog ? '✅ 매칭 로그 있음' : 'ℹ️ 로그 없음 (개선/문의)'}`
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
        ...(params.groupedCount && params.groupedCount > 1
          ? [
              {
                type: "section",
                text: {
                  type: "mrkdwn",
                  text: `*📦 동일 요청 묶음:* 총 *${params.groupedCount}건* (${params.groupedBreakdown || '다중 채널'}) — 승인/완료 시 Gmail·Play 리뷰에 동일 답변이 일괄 발송됩니다.`
                }
              }
            ]
          : []),
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `*📋 요구사항 분석 및 개선 방향:*\n${params.requirementAnalysis}`
          }
        },
        detailSection,
        {
          type: "divider"
        },
        {
          type: "actions",
          block_id: `triage_actions_${params.ticketId}`,
          elements: actionElements
        }
      ]
    };
  }

  static buildHoldNoticeCard(ticketId: string, summary: string) {
    return {
      blocks: [
        {
          type: "section",
          text: {
            type: "mrkdwn",
            text: `⏸️ *티켓 #${ticketId}가 보류(ON_HOLD) 상태로 저장되었습니다.*\n개발을 진행하지 않고 대기하며, 아래 버튼으로 보류 해제 시 재분석 후 승인을 다시 요청합니다.\n> ${summary}`
          }
        },
        {
          type: "actions",
          block_id: `hold_actions_${ticketId}`,
          elements: [
            {
              type: "button",
              text: { type: "plain_text", text: "🔓 보류 해제 (재분석·승인 요청)", emoji: true },
              style: "primary",
              value: ticketId,
              action_id: "release_hold"
            },
            {
              type: "button",
              text: { type: "plain_text", text: "❌ 반려 처리", emoji: true },
              style: "danger",
              value: ticketId,
              action_id: "reject_ticket"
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
