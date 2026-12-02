package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel
import kotlinx.coroutines.delay

@Composable
fun CommunityCheerWidget(sessionModel: GuidedSessionViewModel) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val liveNick by com.example.myapplication.data.GlobalCheerManager.myNicknameState.collectAsState()

    var cheerCount by remember { mutableIntStateOf(prefs.cheerCount) }
    var userCheered by remember { mutableStateOf(false) }
    val userNickname = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
    var editNicknameInput by remember(userNickname) { mutableStateOf(userNickname) }
    var userEmoji by remember { mutableStateOf(prefs.userEmoji) }
    var userOneLineGoal by remember { mutableStateOf(prefs.userOneLineGoal) }

    var isMyTurn by remember { mutableStateOf(true) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showRelayDialog by remember { mutableStateOf(false) }
    var showCreateRelayDialog by remember { mutableStateOf(false) }
    var showBatonPassDialog by remember { mutableStateOf(false) }
    var showFullGuestBookDialog by remember { mutableStateOf(false) }
    var showAddFriendDialog by remember { mutableStateOf(false) }

    var newFriendName by remember { mutableStateOf("") }
    var newRelayTopic by remember { mutableStateOf("") }
    var selectedFirstFriend by remember { mutableStateOf("🍓 체리공주") }
    var batonMessage by remember { mutableStateOf("") }
    var selectedSticker by remember { mutableStateOf("❤️ 파이팅") }

    val mascotEmojis = remember {
        listOf("🐰", "🐱", "🐻", "🦄", "🌸", "🧸", "🎀", "💖", "🍓", "🍒", "🌷", "🐥", "🐬", "🦊", "🐶", "🐼", "✨", "👑", "🔮", "🥑")
    }

    var friendsList = remember {
        mutableStateListOf("🍓 체리공주", "🌸 벚꽃요정", "🧸 곰돌이버디", "🦊 민트여우")
    }
    val stickersList = listOf("❤️ 파이팅", "✨ 수고했어", "🎉 우승예감", "🍀 행운")

    var activeRelays = remember {
        mutableStateListOf(
            Triple("🏆 [주간공식] 7일 연속 눈 휴식 스트릭 릴레이", mutableListOf("🐰 $userNickname", "🍓 체리공주", "🌸 벚꽃요정"), "진행 중 (+200P)"),
            Triple("👁️ [주간공식] 1시간 사용 후 30초 눈 감기 릴레이", mutableListOf("🦊 민트여우", "🧸 곰돌이버디"), "진행 중 (+300P)")
        )
    }

    var guestBookCards = remember {
        mutableStateListOf(
            "🍓 체리공주: “오늘도 맑은 눈 피로 싹 날리고 함께 파이팅! 💖” [❤️ 파이팅]",
            "🌸 벚꽃요정: “작은 30초 휴식이 눈 건강을 지켜줘요 🌷” [✨ 수고했어]",
            "🧸 곰돌이버디: “눈동자 굴리기 미니게임 진짜 시원해요! 💪” [🎉 우승예감]",
            "🦊 민트여우: “휴식 릴레이 바통 넘겨받고 눈 휴식 완료! ✨” [🍀 행운]"
        )
    }

    // 3.5s AUTO-SLIDING ROLLING INDEX
    var rollingIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(guestBookCards.size) {
        while (true) {
            delay(3500L)
            if (guestBookCards.isNotEmpty()) {
                rollingIndex = (rollingIndex + 1) % guestBookCards.size
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // LAYER 1: MY PROFILE HEADER (CLEAN STYLING)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(userEmoji, fontSize = 22.sp)
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(sessionModel.tr(userNickname), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Icon(painter = painterResource(id = R.drawable.ic_card_trophy), contentDescription = "Edit Profile", modifier = Modifier.size(14.dp).clickable { showProfileDialog = true }, tint = Color.Gray)
                        }
                        Text(sessionModel.tr(userOneLineGoal), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(sessionModel.tr("${cheerCount}개"), modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            // FRONT ACTIVE RELAY CARD (CLEAN DECLUTTERED TWO-ROW LAYOUT)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr("${sessionModel.tr("relay_title")} (${activeRelays.size}개)"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9800)
                        )
                        Text(
                            text = sessionModel.tr("relay_explore"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { showRelayDialog = true }
                        )
                    }

                    if (activeRelays.isNotEmpty()) {
                        val (topTopic, topRunners, _) = activeRelays.first()
                        val currentHolder = topRunners.lastOrNull() ?: userNickname
                        Text(sessionModel.tr(topTopic), fontWeight = FontWeight.Bold, fontSize = 13.sp)

                        // ROW 2: BATON HOLDER PATH (CLEAN SEPARATE LINE)
                        val localizedRunners = topRunners.map { sessionModel.tr(it) }.joinToString(" ➔ ")
                        Text(
                            text = sessionModel.tr("${sessionModel.tr("relay_baton")}: [${sessionModel.tr(currentHolder)}] ($localizedRunners)"),
                            fontSize = 11.sp,
                            color = Color.Gray,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // ROW 3: UNIFORM FULL-WIDTH ACTION BUTTON OR WAITING BADGE
                        if (isMyTurn) {
                            Button(
                                onClick = { showBatonPassDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(painter = painterResource(id = R.drawable.ic_relay_baton), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text(sessionModel.tr("1초 바통 터치 (+50 눈 걸음)"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Surface(
                                color = Color.Gray.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = sessionModel.tr("대기 중 (${sessionModel.tr(currentHolder)} 차례)"),
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // GUESTBOOK 3.5s AUTO-SLIDING ROLLING BANNER WITH EXPLICIT TARGET CHEER BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sessionModel.tr("guestbook_title"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Text(
                    text = "${sessionModel.tr("guestbook_more")} (${guestBookCards.size}개) ➔",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { showFullGuestBookDialog = true }
                )
            }

            if (guestBookCards.isNotEmpty()) {
                val currentRollingText = guestBookCards[rollingIndex % guestBookCards.size]
                val targetFriendName = currentRollingText.substringBefore(":").ifEmpty { "친구" }
                val localizedTarget = sessionModel.tr(targetFriendName)

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr(currentRollingText),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Button(
                            onClick = {
                                cheerCount++
                                prefs.cheerCount = cheerCount
                                userCheered = true
                                val newCard = "$userEmoji ${sessionModel.tr(userNickname)}: “$localizedTarget 님 오늘도 눈 피로 싹 날리고 파이팅! ✨” [❤️ 파이팅]"
                                guestBookCards.add(0, newCard)
                                Toast.makeText(context, sessionModel.tr("$localizedTarget 님에게 응원을 전달했습니다! ❤️ (+10P)"), Toast.LENGTH_SHORT).show()
                            },
                            enabled = !userCheered,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (userCheered) sessionModel.tr("cheer_done") else sessionModel.tr("❤️ $localizedTarget 응원"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // FULL GUESTBOOK DIALOG
    if (showFullGuestBookDialog) {
        CheerGuestBookDialog(
            sessionModel = sessionModel,
            guestBookCards = guestBookCards,
            onDismiss = { showFullGuestBookDialog = false }
        )
    }

    // LAYER 2: RELAY EXPLORER & CREATOR DIALOG
    if (showRelayDialog) {
        CheerRelayExplorerDialog(
            sessionModel = sessionModel,
            friendsList = friendsList,
            activeRelays = activeRelays,
            onAddFriendClick = { showAddFriendDialog = true },
            onCreateRelayClick = { showCreateRelayDialog = true },
            onDismiss = { showRelayDialog = false }
        )
    }

    // ADD REAL FRIEND DIALOG
    if (showAddFriendDialog) {
        CheerAddFriendDialog(
            sessionModel = sessionModel,
            newFriendName = newFriendName,
            onNameChange = { newFriendName = it },
            onAddFriend = {
                friendsList.add("🧑 $newFriendName")
                selectedFirstFriend = "🧑 $newFriendName"
                newFriendName = ""
                showAddFriendDialog = false
            },
            onDismiss = { showAddFriendDialog = false }
        )
    }

    // CREATE NEW RELAY DIALOG
    if (showCreateRelayDialog) {
        CheerCreateRelayDialog(
            sessionModel = sessionModel,
            newRelayTopic = newRelayTopic,
            onTopicChange = { newRelayTopic = it },
            friendsList = friendsList,
            selectedFirstFriend = selectedFirstFriend,
            onFriendSelected = { selectedFirstFriend = it },
            canCreate = activeRelays.size < 5,
            onCreate = {
                activeRelays.add(0, Triple("🏆 $newRelayTopic", mutableListOf("🐰 $userNickname", selectedFirstFriend), "진행 중 (+150P)"))
                showCreateRelayDialog = false
                newRelayTopic = ""
            },
            onDismiss = { showCreateRelayDialog = false }
        )
    }

    // BATON PASS DIALOG
    if (showBatonPassDialog) {
        CheerBatonPassDialog(
            sessionModel = sessionModel,
            batonMessage = batonMessage,
            onMessageChange = { batonMessage = it },
            stickersList = stickersList,
            selectedSticker = selectedSticker,
            onStickerSelected = { selectedSticker = it },
            friendsList = friendsList,
            selectedFirstFriend = selectedFirstFriend,
            onFriendSelected = { selectedFirstFriend = it },
            onConfirm = {
                showBatonPassDialog = false
                if (activeRelays.isNotEmpty()) {
                    val (topTopic, topRunners, status) = activeRelays[0]
                    topRunners.add(selectedFirstFriend)
                    activeRelays[0] = Triple(topTopic, topRunners, status)
                }
                val newCard = "$userEmoji ${sessionModel.tr(userNickname)}: “${batonMessage.ifEmpty { sessionModel.tr("오늘도 함께 눈 건강 지켜요!") }}” [${sessionModel.tr(selectedSticker)}]"
                guestBookCards.add(0, newCard)
                isMyTurn = false
                batonMessage = ""
            },
            onDismiss = { showBatonPassDialog = false }
        )
    }

    // EDIT PROFILE DIALOG
    if (showProfileDialog) {
        CheerProfileEditDialog(
            sessionModel = sessionModel,
            mascotEmojis = mascotEmojis,
            userEmoji = userEmoji,
            onEmojiSelected = { userEmoji = it },
            editNicknameInput = editNicknameInput,
            onNicknameChange = { editNicknameInput = it },
            userOneLineGoal = userOneLineGoal,
            onGoalChange = { userOneLineGoal = it },
            onDismiss = { showProfileDialog = false },
            onSave = {
                showProfileDialog = false
                prefs.userEmoji = userEmoji
                prefs.userOneLineGoal = userOneLineGoal
                com.example.myapplication.data.GlobalCheerManager.updateMyProfile(context, editNicknameInput, prefs.userTagCode)
            }
        )
    }
}
