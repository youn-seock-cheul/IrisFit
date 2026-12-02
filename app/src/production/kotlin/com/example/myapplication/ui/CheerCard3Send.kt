package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerCard3Send(
    sessionModel: GuidedSessionViewModel,
    recentFriends: List<String>,
    localizedSendMessages: List<String>,
    isPro: Boolean
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedHashtag by remember { mutableStateOf<String?>(null) }
    var selectedMessageIndex by remember { mutableIntStateOf(0) }

    val currentTarget = selectedHashtag ?: searchQuery.takeIf { it.isNotBlank() }

    IrisCard {
        Text(
            text = sessionModel.tr("cheer_card3_title"),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 최근 친구 칩
            if (recentFriends.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = sessionModel.tr("cheer_recent_friends_header"), fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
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

            // 닉네임 부분 검색 (#태그 없이 2자 이상 검색) - 타이핑 중일 때는 ✕ 지우기, 확정 시에는 ✓ 뱃지 표시
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isNotBlank()) selectedHashtag = null
                },
                placeholder = { Text(sessionModel.tr("cheer_search_prefix_hint"), fontSize = 11.5.sp) },
                trailingIcon = {
                    if (selectedHashtag != null) {
                        // 대상 최종 확정 시: ✓ 선택됨 뱃지 및 X 해제 버튼
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "✓ $selectedHashtag",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            IconButton(onClick = { selectedHashtag = null }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                            }
                        }
                    } else if (searchQuery.isNotBlank()) {
                        // 타이핑 중일 때: ✕ 지우기 아이콘
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(14.dp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            val prefixMatches = GlobalCheerManager.searchUsersByPrefix(searchQuery)
            if (searchQuery.trim().length >= 2 && prefixMatches.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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

            // 응원 메시지 선택 칩 (가로 스크롤 1줄 컴팩트 배치)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                localizedSendMessages.forEachIndexed { index, msg ->
                    FilterChip(
                        selected = selectedMessageIndex == index,
                        onClick = { selectedMessageIndex = index },
                        label = { Text(text = msg, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            // 10초 쿨타임 감성 버튼 연출 (프로그레스 바 팝업 제거)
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
                            in 7..10L -> sessionModel.tr("cooldown_step_1")
                            in 3..6L -> sessionModel.tr("cooldown_step_2")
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
            }
        }
    }
}
