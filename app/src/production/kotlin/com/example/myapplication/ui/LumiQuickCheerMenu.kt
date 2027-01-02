package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

/** Play Store link used by every IrisFit share message. */
const val LUMI_QUICK_PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.irisfit.app"

/**
 * Phase 1 — Floating Dust-Mode Lumi Quick Cheer Menu.
 * A compact card that opens next to the floating dust orb when it is tapped:
 * 1) AI Lumi chat (the orb's original main action, always kept first)
 * 2) 눈송이 카드 공유 — cross-phone snowflake cheer card (handle/tag + "오늘 눈 좀 쉬어!" + store link)
 * 3) 1탭 응원 요청 — share a friendly cheer request carrying the current eye battery % and status
 *
 * Rendered in the same window as the orb, and still wrapped in [AppScaledDensity] by the caller
 * so the in-app font scale (100% / 115% / 130%) applies identically.
 */
@Composable
fun LumiQuickCheerMenuCard(
    sessionModel: GuidedSessionViewModel,
    accentColor: Color,
    batteryScore: Int,
    statusLabel: String,
    onOpenChat: () -> Unit,
    onShareSnowflakeCard: () -> Unit,
    onRequestCheer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // Same airy pastel mint -> cyan CTA palette used by other IrisFit pastel CTAs.
    val chatStart = if (isDark) Color(0xFF123A32) else Color(0xFFA7F3D0)
    val chatEnd = if (isDark) Color(0xFF0E3542) else Color(0xFFA5F3FC)
    val chatText = if (isDark) Color(0xFFC7F9EC) else Color(0xFF065F46)
    val chatIcon = if (isDark) Color(0xFF5EEAD4) else Color(0xFF059669)
    val chatBorder = if (isDark) {
        Color(0xFF5EEAD4).copy(alpha = 0.30f)
    } else {
        Color(0xFF059669).copy(alpha = 0.28f)
    }
    val rowShape = RoundedCornerShape(14.dp)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.55f else 0.42f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Header: title + live eye battery readout (context for the 1-tap cheer request)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = sessionModel.tr("lumi_quick_title"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
                Text(
                    text = if (batteryScore < 0 || statusLabel.isBlank()) {
                        sessionModel.tr("lumi_quick_status_unmeasured")
                    } else {
                        sessionModel.tr("lumi_quick_status_fmt").format(batteryScore, statusLabel)
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
            }

            // 1. AI Lumi chat — the orb's original tap action stays first and primary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(Brush.horizontalGradient(listOf(chatStart, chatEnd)))
                    .border(BorderStroke(1.dp, chatBorder), rowShape)
                    .clickable { onOpenChat() }
                    .padding(horizontal = 11.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = chatIcon,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sessionModel.tr("lumi_quick_chat"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = chatText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = sessionModel.tr("lumi_quick_chat_sub"),
                        fontSize = 10.5.sp,
                        color = chatText.copy(alpha = 0.80f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 13.sp
                    )
                }
            }

            // 2. Snowflake card share (cross-phone cheer card)
            LumiQuickMenuActionRow(
                iconRes = R.drawable.ic_ms_snowflake,
                accentColor = accentColor,
                title = sessionModel.tr("lumi_quick_snowflake_share"),
                subtitle = sessionModel.tr("lumi_quick_snowflake_share_sub"),
                onClick = onShareSnowflakeCard
            )

            // 3. 1-tap cheer request (eye battery % + status)
            LumiQuickMenuActionRow(
                iconRes = R.drawable.ic_ms_favorite,
                accentColor = accentColor,
                title = sessionModel.tr("lumi_quick_cheer_request"),
                subtitle = sessionModel.tr("lumi_quick_cheer_request_sub"),
                onClick = onRequestCheer
            )
        }
    }
}

@Composable
private fun LumiQuickMenuActionRow(
    @DrawableRes iconRes: Int,
    accentColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
        }
    }
}

/**
 * Builds the "눈송이 카드" share body, mirroring CheerTab's shareCrossPhoneCheer card:
 * [nick]의 눈 휴식 응원 card (message + irisfit://cheer deep link), then the sender's cheer
 * handle/tag when set, then the Play Store link so it works even if the friend has no app yet.
 */
internal fun buildLumiSnowflakeCardBody(
    shareBodyTemplate: String,
    myNick: String,
    snowflakeMessage: String,
    deepLink: String,
    handleLine: String?,
    downloadLabel: String,
    playStoreUrl: String = LUMI_QUICK_PLAY_STORE_URL
): String {
    val card = shareBodyTemplate.format(myNick, snowflakeMessage, deepLink)
    val withHandle = if (!handleLine.isNullOrBlank()) "$card\n$handleLine" else card
    return "$withHandle\n$downloadLabel: $playStoreUrl"
}

/**
 * Builds the "1탭 응원 요청" share body: the eye battery request line, an optional how-to line
 * pointing to the sender's cheer handle, then the Play Store link.
 */
internal fun buildLumiCheerRequestBody(
    requestMessage: String,
    howToLine: String?,
    downloadLabel: String,
    playStoreUrl: String = LUMI_QUICK_PLAY_STORE_URL
): String {
    val withHowTo = if (!howToLine.isNullOrBlank()) "$requestMessage\n$howToLine" else requestMessage
    return "$withHowTo\n$downloadLabel: $playStoreUrl"
}
