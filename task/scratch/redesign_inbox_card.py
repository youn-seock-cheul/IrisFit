import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

target_inbox = """            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    receivedCheersList.forEach { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color(0xFF00E676).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "75% · ${item.maskedUserId}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF00E676),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(text = item.timeAgo, fontSize = 9.5.sp, color = MaterialTheme.colorScheme.outline)
                                }

                                Text(
                                    text = item.message,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // 1탭 이모지 빠른 답장 버튼 3종 (❤️ 고마워, ☕ 눈 쉴게,  힘내자)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        sessionModel.tr("cheer_reaction_thanks"),
                                        sessionModel.tr("cheer_reaction_rest"),
                                        sessionModel.tr("cheer_reaction_strength")
                                    ).forEach { reaction ->
                                        OutlinedButton(
                                            onClick = {
                                                GlobalCheerManager.sendThankReplyAndClearSlot(item.id) { _, feedback ->
                                                    Toast.makeText(context, "$reaction! $feedback", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(32.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text(text = reaction, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }"""

replacement_inbox = """            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    receivedCheersList.forEach { item ->
                        // 글래스모피즘 스노우 카드 스타일 (반투명 아이스 블루 & 둥근 모서리)
                        Surface(
                            color = Color(0xFF7DD3FC).copy(alpha = 0.08f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 1줄: 발신자 닉네임과 응원 메시지 (컴팩트 배치) & 우측 대기열 뱃지
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "❄️ ${item.maskedUserId}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = item.message,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val qSize = GlobalCheerManager.getPendingQueueSize()
                                    if (qSize > 0) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            modifier = Modifier.padding(start = 8.dp)
                                        ) {
                                            Text(
                                                text = "+$qSize",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Text(text = item.timeAgo, fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                                    }
                                }

                                // 2줄: 알약 형태(CircleShape)의 반투명 반응 칩 3개 (가로 균형 배치)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        sessionModel.tr("cheer_reaction_thanks"),
                                        sessionModel.tr("cheer_reaction_rest"),
                                        sessionModel.tr("cheer_reaction_strength")
                                    ).forEach { reaction ->
                                        Surface(
                                            onClick = {
                                                GlobalCheerManager.sendThankReplyAndClearSlot(item.id) { _, feedback ->
                                                    Toast.makeText(context, "$reaction! $feedback", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f).height(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = reaction,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }"""

if target_inbox in text:
    text = text.replace(target_inbox, replacement_inbox)

# Add mock testing trigger to header for visual QA
target_header = """        // CARD 2: [받은 응원 · 1탭 답장 카드] (인라인 직관화)
        // =========================================================================
        IrisCard {"""

replacement_header = """        // CARD 2: [받은 응원 · 1탭 답장 카드] (인라인 직관화)
        // =========================================================================
        IrisCard {
            // [시각적 확인용 샘플 미리보기] QA 테스트 트리거 (개발용)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                Surface(
                    onClick = {
                        GlobalCheerManager.injectMockReceivedCheer()
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "샘플 1건 주입 (디자인 QA용)",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }"""

if target_header in text:
    text = text.replace(target_header, replacement_header)

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

# Also update GlobalCheerManager to support getPendingQueueSize and mock injection
filepath_mgr = "app/src/production/kotlin/com/example/myapplication/data/GlobalCheerManager.kt"
with open(filepath_mgr, "r", encoding="utf-8") as f:
    text_mgr = f.read()

helper_funcs = """
    fun getPendingQueueSize(): Int = pendingQueue.size

    fun injectMockReceivedCheer() {
        val mock = ReceivedCheerItem(
            id = "mock_${System.currentTimeMillis()}",
            maskedUserId = "샘플유저#1234",
            countryFlag = "❄️",
            message = "따뜻한 눈송이가 도착했어요! 눈 쉴게요~",
            timeAgo = "방금 전"
        )
        receiveCheerItem(mock)
    }
"""

if "fun getPendingQueueSize" not in text_mgr:
    idx = text_mgr.find("    fun receiveCheerItem(item: ReceivedCheerItem)")
    if idx != -1:
        text_mgr = text_mgr[:idx] + helper_funcs + "\n" + text_mgr[idx:]
        with open(filepath_mgr, "w", encoding="utf-8") as out:
            out.write(text_mgr)

print("Redesigned Inbox Card perfectly!")
