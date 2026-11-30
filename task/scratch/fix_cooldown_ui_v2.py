import re

# 1. CheerTab.kt
filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"
with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

target_ui = """                // 10초 쿨타임 프로그레스 바 & 발송 버튼
                val cooldownSec by GlobalCheerManager.cooldownSeconds.collectAsState()

                if (cooldownSec > 0) {
                    LinearProgressIndicator(
                        progress = { cooldownSec / 10f },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Button(
                    onClick = {
                        val recipient = currentTarget
                        if (recipient == null) {
                            Toast.makeText(context, "응원 보낼 지인이나 추천 친구를 먼저 선택해 주세요!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val selectedMsg = localizedSendMessages.getOrElse(selectedMessageIndex) { localizedSendMessages.first() }
                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { _, feedback ->
                            com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            searchQuery = ""
                            selectedHashtag = null
                        }
                    },
                    enabled = cooldownSec == 0L,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    if (cooldownSec > 0) {
                        Text(
                            text = "⏳ 10초 대기 중... (${cooldownSec}초)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_snowflake),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = sessionModel.tr("cheer_inline_send_btn"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }"""

replacement_ui = """                // 10초 쿨타임 감성 버튼 연출 (프로그레스 바 팝업 제거)
                val cooldownSec by GlobalCheerManager.cooldownSeconds.collectAsState()

                Box(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                    Button(
                        onClick = {
                            val recipient = currentTarget
                            if (recipient == null) {
                                Toast.makeText(context, "응원 보낼 지인이나 추천 친구를 먼저 선택해 주세요!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val selectedMsg = localizedSendMessages.getOrElse(selectedMessageIndex) { localizedSendMessages.first() }
                            GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { _, feedback ->
                                com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                                searchQuery = ""
                                selectedHashtag = null
                            }
                        },
                        enabled = cooldownSec == 0L,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cooldownSec > 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        if (cooldownSec > 0) {
                            val cooldownText = when (cooldownSec) {
                                in 7..10 -> sessionModel.tr("cooldown_step_1")
                                in 3..6 -> sessionModel.tr("cooldown_step_2")
                                else -> sessionModel.tr("cooldown_step_3")
                            }
                            Text(
                                text = cooldownText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_snowflake),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = sessionModel.tr("cheer_inline_send_btn"),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    // 배경 차오르는 아이스 블루 프로그레스 연출 (버튼 내부에 배치)
                    if (cooldownSec > 0) {
                        val progressFraction = (10f - cooldownSec) / 10f
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressFraction)
                                .background(
                                    color = Color(0xFF7DD3FC).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                                )
                        )
                    }
                }"""
if target_ui in text:
    text = text.replace(target_ui, replacement_ui)
with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

# 2. CheerSendModalDialog.kt
filepath_dialog = "app/src/production/kotlin/com/example/myapplication/ui/CheerSendModalDialog.kt"
with open(filepath_dialog, "r", encoding="utf-8") as f:
    text2 = f.read()

target_ui_2 = """                // 5. 전송 버튼 (10초 쿨타임 프로그레스 바 & 중복 클릭 방지)
                var isSending by remember { mutableStateOf(false) }
                val cooldownSec by GlobalCheerManager.cooldownSeconds.collectAsState()

                if (cooldownSec > 0) {
                    LinearProgressIndicator(
                        progress = { cooldownSec / 10f },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Button(
                    onClick = {
                        if (isSending) return@Button
                        isSending = true
                        val recipient = currentTarget
                        if (recipient == null) {
                            isSending = false
                            Toast.makeText(context, "응원 보낼 지인이나 추천 친구를 먼저 선택해 주세요!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val selectedMsg = localizedSendMessages.getOrElse(selectedMessageIndex) { localizedSendMessages.first() }
                        GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { success, feedback ->
                            isSending = false
                            if (success) {
                                com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                            }
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                            if (success) onDismissRequest()
                        }
                    },
                    enabled = !isSending && cooldownSec == 0L,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (cooldownSec > 0) {
                        Text(
                            text = "⏳ 10초 대기 중... (${cooldownSec}초)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_snowflake),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = sessionModel.tr("cheer_btn_send_snowflake"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }"""

replacement_ui_2 = """                // 5. 전송 버튼 (10초 쿨타임 감성 버튼 연출)
                var isSending by remember { mutableStateOf(false) }
                val cooldownSec by GlobalCheerManager.cooldownSeconds.collectAsState()

                Box(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                    Button(
                        onClick = {
                            if (isSending) return@Button
                            isSending = true
                            val recipient = currentTarget
                            if (recipient == null) {
                                isSending = false
                                Toast.makeText(context, "응원 보낼 지인이나 추천 친구를 먼저 선택해 주세요!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val selectedMsg = localizedSendMessages.getOrElse(selectedMessageIndex) { localizedSendMessages.first() }
                            GlobalCheerManager.sendSelectedCheer(context, selectedMsg, targetUserId = recipient, isPro = isPro) { success, feedback ->
                                isSending = false
                                if (success) {
                                    com.example.myapplication.data.SnowmanSoundManager.playSendCheerSound(context)
                                }
                                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                                if (success) onDismissRequest()
                            }
                        },
                        enabled = !isSending && cooldownSec == 0L,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cooldownSec > 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        if (cooldownSec > 0) {
                            val cooldownText = when (cooldownSec) {
                                in 7..10 -> sessionModel.tr("cooldown_step_1")
                                in 3..6 -> sessionModel.tr("cooldown_step_2")
                                else -> sessionModel.tr("cooldown_step_3")
                            }
                            Text(
                                text = cooldownText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_snowflake),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = sessionModel.tr("cheer_btn_send_snowflake"),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    // 배경 차오르는 아이스 블루 프로그레스 연출 (버튼 내부에 배치)
                    if (cooldownSec > 0) {
                        val progressFraction = (10f - cooldownSec) / 10f
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressFraction)
                                .background(
                                    color = Color(0xFF7DD3FC).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                                )
                        )
                    }
                }"""

if target_ui_2 in text2:
    text2 = text2.replace(target_ui_2, replacement_ui_2)
with open(filepath_dialog, "w", encoding="utf-8") as out:
    out.write(text2)

print("Progress UI updated beautifully!")
