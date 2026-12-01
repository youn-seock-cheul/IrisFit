import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Fix Card 1
start_card1 = text.find("        // CARD 1:")
end_card1 = text.find("        // CARD 2:")

card1_new = """        // =========================================================================
        // CARD 1: [눈사람 성장 카드]
        // =========================================================================
        IrisCard(
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        GlobalCheerManager.resetSentCountForTesting(context)
                        Toast.makeText(context, "🛠️ 테스트용: 눈사람 스테이지가 0단(시작 상태)으로 초기화되었습니다!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        ) {
            val prefs = remember { PreferencesManager(context) }
            val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
            val liveTag by GlobalCheerManager.myTagCodeState.collectAsState()
            val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
            val myTag = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }
            val myHandle = "${myNick}#${myTag}"

            // 1. 헤더 영역 (히어로 스테이지화)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionModel.tr("cheer_card1_title"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { showSnowmanGalleryDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_star),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = sessionModel.tr("gallery_badge_fmt").format(collectionList.size),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Surface(
                        onClick = { showSnowmanGuide = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_info),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = sessionModel.tr("cheer_card1_guide_btn"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. 중앙 영역
            val currentCycle = com.example.myapplication.data.SnowmanGalleryManager.getCompletedCycleCount(context) + 1
            val currentThemeIdx = ((currentCycle - 1) % 6) + 1
            val currentThemeTitle = sessionModel.tr("snowman_theme_0${currentThemeIdx}_title")

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SnowmanBuilderCanvas(progressStage = snowmanStage)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = sessionModel.tr("cheer_compact_progress").format(snowmanStage),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (snowmanStage == 5) "🎉 쌍방 보상 충전 완료! (+15%)" else "5단계 완성 시 배터리 +15% 보너스",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "🎨 $currentThemeTitle",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    if (snowmanStage < 5) {
                        Spacer(modifier = Modifier.height(4.dp))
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
                                } catch (_: Exception) {}
                            },
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_share),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "친구 초대",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (snowmanStage == 5) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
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
            }
        }

"""

if start_card1 != -1 and end_card1 != -1:
    text = text[:start_card1] + card1_new + text[end_card1:]

start_card2 = text.find("        // CARD 2:")
end_card2 = text.find("        // CARD 3:")

card2_new = """        // =========================================================================
        // CARD 2: [받은 응원 · 1탭 답장 카드]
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
                    val qSize = GlobalCheerManager.getPendingQueueSize()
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
                                Text(
                                    text = "❄️ ${item.maskedUserId} · ${item.message}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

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
        }

"""

if start_card2 != -1 and end_card2 != -1:
    text = text[:start_card2] + card2_new + text[end_card2:]

start_card3 = text.find("        // CARD 3:")
if start_card3 != -1:
    target_send_badge = """                // 선택된 수신 대상 뱃지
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
    text = text.replace(target_send_badge, "")

    search_field_target = """                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) selectedHashtag = null
                    },
                    placeholder = { Text(sessionModel.tr("cheer_search_prefix_hint"), fontSize = 11.5.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )"""
    search_field_replacement = """                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) selectedHashtag = null
                    },
                    placeholder = { Text(sessionModel.tr("cheer_search_prefix_hint"), fontSize = 11.5.sp) },
                    trailingIcon = {
                        if (currentTarget != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Text(
                                    text = currentTarget,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )"""
    text = text.replace(search_field_target, search_field_replacement)


with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("CheerTab design fully updated with exact script logic")
