import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# 1. 상단 '3D 눈사람' 영역 슬림화 & 2. 디버그 버튼 제거
# Removing the huge share button and placing a slim one, and removing the debug button box.

target_card1 = """            // 5단계 완성 시 [✨ 갤러리에 보관하고 새 눈사람 시작] 수동 보관 버튼
            if (snowmanStage == 5) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 하단 액션 버튼 그룹 (완성 상태에 따라 동적 전환)
            val prefs = remember { PreferencesManager(context) }
            val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
            val liveTag by GlobalCheerManager.myTagCodeState.collectAsState()
            val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
            val myTag = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }
            val myHandle = "${myNick}#${myTag}"

            if (snowmanStage == 5) {
                // 완성 시: 수동 보관 전용 버튼 (더욱 돋보이게 앰비언트 그라데이션)
                Button(
                    onClick = {
                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            } else {
                // 미완성 시: 바이럴 공유 버튼 ([⛄ 내 눈사람 함께 만들기 공유])
                Button(
                    onClick = {
                        val shareTitle = sessionModel.tr("cheer_viral_share_btn")
                        val shareMsg = sessionModel.tr("cheer_viral_share_msg").format(myNick, snowmanStage * 20)
                        val inviteUrl = "https://irisfit.app/cheer?handle=${java.net.URLEncoder.encode(myHandle, "UTF-8")}"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg ❄️\\n\\n링크를 눌러 눈사람 완성하기:\\n$inviteUrl")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, shareTitle).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(shareIntent)
                            GlobalCheerManager.recordShareCooldown(context)
                        } catch (_: Exception) {
                            Toast.makeText(context, "공유하기를 실행할 수 없습니다.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sessionModel.tr("cheer_viral_share_btn"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }"""

replacement_card1_bottom = """            // 5단계 완성 시 [✨ 갤러리에 보관하고 새 눈사람 시작] 수동 보관 버튼
            val prefs = remember { PreferencesManager(context) }
            val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
            val liveTag by GlobalCheerManager.myTagCodeState.collectAsState()
            val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
            val myTag = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }
            val myHandle = "${myNick}#${myTag}"

            if (snowmanStage == 5) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_star),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                // 미완성 시: 슬림한 캡슐형 초대 칩버튼 (공간 절약)
                OutlinedButton(
                    onClick = {
                        val shareTitle = sessionModel.tr("cheer_viral_share_btn")
                        val shareMsg = sessionModel.tr("cheer_viral_share_msg").format(myNick, snowmanStage * 20)
                        val inviteUrl = "https://irisfit.app/cheer?handle=${java.net.URLEncoder.encode(myHandle, "UTF-8")}"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg ❄️\\n\\n링크를 눌러 눈사람 완성하기:\\n$inviteUrl")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, shareTitle).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(shareIntent)
                            GlobalCheerManager.recordShareCooldown(context)
                        } catch (_: Exception) {
                            Toast.makeText(context, "공유하기를 실행할 수 없습니다.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sessionModel.tr("cheer_viral_share_btn"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }"""
if target_card1 in text:
    text = text.replace(target_card1, replacement_card1_bottom)
else:
    print("Warning: target_card1 not found")

# Remove Debug Button and Redesign Inbox Card (Slender 2-line layout)
target_inbox_full = """        // =========================================================================
        // CARD 2: [받은 응원 · 1탭 답장 카드] (인라인 직관화)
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
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionModel.tr("cheer_card2_title"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (receivedCheersList.isNotEmpty()) {
                    Surface(
                        color = Color(0xFF00E676),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("cheer_badge_unread").format(receivedCheersList.size),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (receivedCheersList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sessionModel.tr("inbox_empty"),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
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
            }
        }"""

replacement_inbox_full = """        // =========================================================================
        // CARD 2: [받은 응원 · 1탭 답장 카드] (1줄 슬림 베너 or 2단 글래스모피즘)
        // =========================================================================
        if (receivedCheersList.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sessionModel.tr("inbox_empty"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            IrisCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sessionModel.tr("cheer_card2_title"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val qSize = com.example.myapplication.data.GlobalCheerManager.getPendingQueueSize()
                    if (qSize > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = androidx.compose.foundation.shape.CircleShape
                        ) {
                            Text(
                                text = "+$qSize 대기중",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    receivedCheersList.forEach { item ->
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
                                // 1단: 발신자 & 메시지 한 줄(2줄) 합침
                                Text(
                                    text = "❄️ ${item.maskedUserId} · ${item.message}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 18.sp
                                )

                                // 2단: 알약형 반투명 3칩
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
                                                com.example.myapplication.data.GlobalCheerManager.sendThankReplyAndClearSlot(item.id) { _, feedback ->
                                                    android.widget.Toast.makeText(context, "$reaction! $feedback", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f).height(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = reaction,
                                                    fontSize = 11.sp,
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
            }
        }"""
if target_inbox_full in text:
    text = text.replace(target_inbox_full, replacement_inbox_full)
else:
    print("Warning: target_inbox_full not found")

# 3. 따뜻한 응원 보내기 중복 줄 제거
target_send = """                // 선택된 수신 대상 뱃지
                Surface(
                    color = if (currentTarget != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = if (currentTarget != null) R.drawable.ic_ms_check_circle else R.drawable.ic_ms_info),
                            contentDescription = null,
                            tint = if (currentTarget != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${sessionModel.tr("cheer_target_label")}: ${currentTarget ?: sessionModel.tr("cheer_target_none")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentTarget != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }"""

replacement_send = """                // 대상 뱃지 제거하고 입력창 내부 trailing으로 처리하거나 슬림화 할 수 있으나
                // 현재 구조상 입력창 텍스트 우측 뱃지보다 TextField 위/아래 힌트로 간결화하는게 나음.
                // -> 완전 삭제 요청이므로 그냥 삭제합니다."""
if target_send in text:
    text = text.replace(target_send, "")
else:
    print("Warning: target_send not found")

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("CheerTab completely redesigned according to PM specs.")
