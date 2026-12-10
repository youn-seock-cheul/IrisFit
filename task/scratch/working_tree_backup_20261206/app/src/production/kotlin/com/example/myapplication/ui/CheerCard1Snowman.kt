package com.example.myapplication.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerCard1Snowman(
    sessionModel: GuidedSessionViewModel,
    snowmanStage: Int,
    collectionSize: Int,
    recentFriends: List<String>,
    onShowGallery: () -> Unit,
    onShowGuide: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
    val liveTag by GlobalCheerManager.myTagCodeState.collectAsState()
    val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { "눈동자" } }
    val myTag = liveTag.ifBlank { prefs.userTagCode.ifBlank { "4821" } }
    val myHandle = "${myNick}#${myTag}"

    // 1. 헤더 영역 (아이콘 + 타이틀 + 갤러리/안내 뱃지)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IrisCardHeader(
            icon = R.drawable.ic_ms_snowflake,
            title = sessionModel.tr("cheer_card1_title")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                onClick = onShowGallery,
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
                        text = sessionModel.tr("gallery_badge_fmt").format(collectionSize),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Surface(
                onClick = onShowGuide,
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

    // 2. 본문 영역: 3D 눈사람 Canvas + 우측 가이드 & 테마 뱃지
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

            // 테마 뱃지 (이모지 제거, Icons.Rounded.Palette 벡터 적용)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = currentThemeTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }

    // 3. 하단 액션 버튼
    if (snowmanStage == 5) {
        IrisPrimaryButton(
            text = sessionModel.tr("gallery_archive_btn"),
            icon = R.drawable.ic_ms_star,
            onClick = {
                com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                GlobalCheerManager.resetSentCountForTesting(context)
                GlobalCheerManager.consumePendingCheerAfterArchive(context)
            }
        )
    } else {
        IrisPrimaryButton(
            text = sessionModel.tr("cheer_viral_share_btn"),
            icon = R.drawable.ic_ms_share,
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
                } catch (_: Exception) {}
            }
        )
    }
}
