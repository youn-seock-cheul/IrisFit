package com.example.myapplication.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val isPro = subscriptionState.isUnlocked

    val sentCount by GlobalCheerManager.sentCheersCount.collectAsState()
    val receivedCheersList by GlobalCheerManager.receivedCheersList.collectAsState()
    val recentFriends by GlobalCheerManager.recentCheerFriends.collectAsState()
    val localizedSendMessages = GlobalCheerManager.getFixedSendMessages(sessionModel.currentLang)

    var showSnowmanGuide by remember { mutableStateOf(false) }
    var showSnowmanGalleryDialog by remember { mutableStateOf(false) }
    val collectionList by com.example.myapplication.data.SnowmanGalleryManager.collectionList.collectAsState()
    LaunchedEffect(Unit) {
        com.example.myapplication.data.SnowmanGalleryManager.init(context)
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedHashtag by remember { mutableStateOf<String?>(null) }
    var selectedMessageIndex by remember { mutableIntStateOf(0) }

    val snowmanStage = sentCount % 6
    var lastNotifiedStage by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        val prefs = PreferencesManager(context)
        val myNickname = prefs.userNickname.ifBlank { "눈동자" }
        GlobalCheerManager.startListeningForUserCheers(context, myNickname)
    }

    LaunchedEffect(snowmanStage, sentCount) {
        if (snowmanStage == 5 && lastNotifiedStage != sentCount && sentCount > 0) {
            lastNotifiedStage = sentCount
            val rewardMsg = sessionModel.tr("cheer_mutual_reward_toast")
            Toast.makeText(context, rewardMsg, Toast.LENGTH_LONG).show()
            GlobalCheerManager.showCheerNotification(context, "쌍방 보상", "🎉", rewardMsg)
        }
    }

    val currentTarget = selectedHashtag ?: searchQuery.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IrisScreenHeader(
            title = sessionModel.tr("nav_cheer"),
            subtitle = sessionModel.tr("cheer_card_sub")
        )

        // =========================================================================
        // CARD 1: [눈사람 성장 카드] + [ℹ️ 5단계 안내] + [🔗 내 눈사람에 눈 보태주기 공유] (길게 누르면 0단 초기화)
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
            // 1. 카드 상단 헤더 영역 (Header Row): 라벨 (좌) + [⛄ N개 수집] & [ℹ️ 5단계 안내] 버튼 그룹 (우)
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

            // 2. 중앙 본문 영역 (Content Row): 좌측 3D 눈사람 Canvas + 우측 넓은 공간 (타이틀/보너스설명/테마뱃지)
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
                        Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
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
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg ❄️\n\n링크를 눌러 눈사람 완성하기:\n$inviteUrl")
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

        // =========================================================================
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

                                // 1탭 이모지 빠른 답장 버튼 3종 (❤️ 고마워, ☕ 눈 쉴게, 💪 힘내자)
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
            }
        }

        // =========================================================================
        // CARD 3: [따뜻한 응원 보내기 카드] (팝업 없이 즉시 발송)
        // =========================================================================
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

                // 닉네임 부분 검색 (#태그 없이 2자 이상 검색)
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
                }
            }
        }
    }

    if (showSnowmanGuide) {
        SnowmanGuideDialog(
            sessionModel = sessionModel,
            onDismissRequest = { showSnowmanGuide = false }
        )
    }

    if (showSnowmanGalleryDialog) {
        SnowmanGalleryDialog(
            lang = sessionModel.currentLang,
            onDismissRequest = { showSnowmanGalleryDialog = false }
        )
    }
}
}
