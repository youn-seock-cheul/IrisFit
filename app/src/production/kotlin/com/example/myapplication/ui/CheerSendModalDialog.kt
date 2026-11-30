package com.example.myapplication.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerSendModalDialog(
    sessionModel: GuidedSessionViewModel,
    isPro: Boolean,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val recentFriends by GlobalCheerManager.recentCheerFriends.collectAsState()
    val localizedSendMessages = GlobalCheerManager.getFixedSendMessages(sessionModel.currentLang)

    var searchQuery by remember { mutableStateOf("") }
    var selectedHashtag by remember { mutableStateOf<String?>(null) }
    var selectedMessageIndex by remember { mutableIntStateOf(0) }

    val currentTarget = selectedHashtag ?: searchQuery.takeIf { it.isNotBlank() }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_snowflake),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = sessionModel.tr("cheer_dialog_send_title"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // 1. 원클릭 초대 딥링크 공유 버튼
                val prefs = remember { PreferencesManager(context) }
                val myHandle = "${prefs.userNickname.ifBlank { "눈동자" }}#${prefs.userTagCode.ifBlank { "4821" }}"
                OutlinedButton(
                    onClick = {
                        val shareTitle = sessionModel.tr("cheer_share_my_link_btn")
                        val inviteUrl = "https://irisfit.app/cheer?handle=${java.net.URLEncoder.encode(myHandle, "UTF-8")}"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "익명의 친구로부터 따뜻한 눈송이 응원이 도착했어요! ❄️\n\n링크를 누르면 저(${myHandle})와 바로 연결됩니다:\n$inviteUrl"
                            )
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
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sessionModel.tr("cheer_share_my_link_btn"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 2. 최근 응원한 친구 칩
                if (recentFriends.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("cheer_recent_friends_header"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            recentFriends.forEach { friend ->
                                FilterChip(
                                    selected = selectedHashtag == friend,
                                    onClick = {
                                        searchQuery = ""
                                        selectedHashtag = friend
                                    },
                                    label = { Text(text = friend, fontSize = 10.5.sp) }
                                )
                            }
                        }
                    }
                }

                // 3. 닉네임 검색창 (#태그 없이 2자 이상 검색)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) selectedHashtag = null
                    },
                    placeholder = { Text(sessionModel.tr("cheer_search_prefix_hint"), fontSize = 11.5.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                // 부분 일치 검색 결과 칩
                val prefixMatches = GlobalCheerManager.searchUsersByPrefix(searchQuery)
                if (searchQuery.trim().length >= 2 && prefixMatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        prefixMatches.forEach { match ->
                            SuggestionChip(
                                onClick = {
                                    selectedHashtag = match
                                    searchQuery = ""
                                },
                                label = { Text(text = match, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }

                // 선택된 수신 대상 뱃지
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
                }

                // 4. 응원 메시지 선택 칩
                Text(
                    text = sessionModel.tr("cheer_select_msg_header"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    localizedSendMessages.forEachIndexed { index, msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMessageIndex = index },
                            color = if (selectedMessageIndex == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selectedMessageIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selectedMessageIndex == index) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedMessageIndex == index) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selectedMessageIndex == index) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_check_circle),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. 전송 버튼 (10초 쿨타임 감성 버튼 연출)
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
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onDismissRequest) {
                        Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
