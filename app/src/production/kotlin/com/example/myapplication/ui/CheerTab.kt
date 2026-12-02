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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
        // =========================================================================
        // =========================================================================
        // CARD 1: [눈사람 성장 카드] + [ℹ️ 5단계 안내] (길게 누르면 0단 초기화)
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
            CheerCard1Snowman(
                sessionModel = sessionModel,
                snowmanStage = snowmanStage,
                collectionSize = collectionList.size,
                recentFriends = recentFriends,
                onShowGallery = { showSnowmanGalleryDialog = true },
                onShowGuide = { showSnowmanGuide = true }
            )
        }

        // =========================================================================
        // CARD 2: [받은 응원 · 1탭 답장 카드] (1줄 슬림 배너 or 2단 글래스모피즘 압축)
        // =========================================================================
        if (receivedCheersList.isEmpty()) {
            CheerCard2Empty(sessionModel = sessionModel)
        } else {
            CheerCard2Inbox(
                sessionModel = sessionModel,
                receivedCheersList = receivedCheersList
            )
        }

        // =========================================================================
        // CARD 3: [따뜻한 응원 보내기 카드] (팝업 없이 즉시 발송)
        // =========================================================================
        CheerCard3Send(
            sessionModel = sessionModel,
            recentFriends = recentFriends,
            localizedSendMessages = localizedSendMessages,
            isPro = isPro
        )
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
