package com.example.myapplication.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.session.AppLocalization

@Composable
fun ChatBubbleItem(
    message: ChatMessage,
    lang: String,
    partnerThemeId: Int = 0,
    onActionClick: (com.example.myapplication.ai.LumiAction) -> Unit = {},
    onExplainRequested: (com.example.myapplication.ai.LumiAction) -> Unit = {}
) {
    val isUser = message.sender == "user"

    val containerColor = if (isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isUser) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }

    val lower = message.message.lowercase()
    val isHelpGuide = !isUser && listOf(
        "가이드", "guide", "도움말", "기능", "指南", "ガイド", "guía"
    ).any(lower::contains)
    val targetAction = if (!isUser) {
        message.targetAction ?: com.example.myapplication.ai.GeminiNanoCoachManager.parseTargetAction(message.message)
    } else null

    val hasInlineCta = !isUser && (isHelpGuide || targetAction != null)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isUser) {
            ZodiacFaceAvatar(
                themeId = partnerThemeId,
                size = 30.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            color = containerColor,
            shape = shape,
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val displayText = message.message.replace(Regex("\\[ACTION:[A-Z_]+]"), "").trim()
                Text(
                    text = displayText,
                    fontSize = 14.sp,
                    color = contentColor,
                    lineHeight = 20.sp
                )

                if (hasInlineCta) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isHelpGuide) {
                            @Composable
                            fun RowScope.HelpGridItem(
                                action: com.example.myapplication.ai.LumiAction,
                                @androidx.annotation.DrawableRes iconRes: Int,
                                labelKey: String,
                                primaryFilled: Boolean = false
                            ) {
                                val label = AppLocalization.get(lang, labelKey)
                                if (primaryFilled) {
                                    Button(
                                        onClick = { onExplainRequested(action) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 34.dp)
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = iconRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        IrisAdaptiveButtonLabel(
                                            text = label,
                                            baseFontSize = 12.sp,
                                            minFontSizeSp = 10f,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onExplainRequested(action) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = iconRes),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IrisAdaptiveButtonLabel(
                                            text = label,
                                            baseFontSize = 12.sp,
                                            minFontSizeSp = 10f,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }

                            // Comfortable 2-column grid for all 9 IrisFit functions
                            val helpItems = listOf(
                                Triple(com.example.myapplication.ai.LumiAction.OpenEyeClarityCheck, com.example.myapplication.R.drawable.ic_ms_visibility, "lumi_act_clarity" to true),
                                Triple(com.example.myapplication.ai.LumiAction.StartFocusShift(-1), com.example.myapplication.R.drawable.ic_ms_center_focus_strong, "lumi_act_focus" to false),
                                Triple(com.example.myapplication.ai.LumiAction.StartSmoothPursuit(-1), com.example.myapplication.R.drawable.ic_ms_all_inclusive, "lumi_act_pursuit" to false),
                                Triple(com.example.myapplication.ai.LumiAction.ShowLiveBriefing, com.example.myapplication.R.drawable.ic_ms_description, "lumi_act_briefing" to false),
                                Triple(com.example.myapplication.ai.LumiAction.ToggleOutingMode(true), com.example.myapplication.R.drawable.ic_ms_smartphone, "lumi_act_outing" to false),
                                Triple(com.example.myapplication.ai.LumiAction.ChangeFontScale(com.example.myapplication.ai.LumiAction.FontDirection.UP), com.example.myapplication.R.drawable.ic_ms_settings, "lumi_act_font" to false),
                                Triple(com.example.myapplication.ai.LumiAction.OpenQuickProfile, com.example.myapplication.R.drawable.ic_ms_light_mode, "lumi_act_profile" to false),
                                Triple(com.example.myapplication.ai.LumiAction.OpenCheerTab, com.example.myapplication.R.drawable.ic_ms_star, "lumi_act_cheer" to false)
                            )
                            helpItems.chunked(2).forEach { rowPair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowPair.forEach { (action, iconRes, labelMeta) ->
                                        HelpGridItem(action, iconRes, labelMeta.first, primaryFilled = labelMeta.second)
                                    }
                                    if (rowPair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (targetAction != null) {
                            val targetLabel = when (targetAction) {
                                com.example.myapplication.ai.LumiAction.StartRest30s -> AppLocalization.get(lang, "lumi_act_rest")
                                com.example.myapplication.ai.LumiAction.ShowLiveBriefing -> AppLocalization.get(lang, "lumi_act_briefing")
                                is com.example.myapplication.ai.LumiAction.StartFocusShift -> AppLocalization.get(lang, "lumi_act_focus")
                                is com.example.myapplication.ai.LumiAction.StartSmoothPursuit -> AppLocalization.get(lang, "lumi_act_pursuit")
                                com.example.myapplication.ai.LumiAction.OpenEyeClarityCheck -> AppLocalization.get(lang, "lumi_act_clarity")
                                is com.example.myapplication.ai.LumiAction.ToggleOutingMode -> AppLocalization.get(lang, "lumi_act_outing")
                                is com.example.myapplication.ai.LumiAction.ChangeFontScale -> AppLocalization.get(lang, "lumi_act_font")
                                com.example.myapplication.ai.LumiAction.OpenQuickProfile -> AppLocalization.get(lang, "lumi_act_profile")
                                com.example.myapplication.ai.LumiAction.OpenCheerTab -> AppLocalization.get(lang, "lumi_act_cheer")
                                else -> AppLocalization.get(lang, "lumi_act_rest")
                            }
                            Button(
                                onClick = { onActionClick(targetAction) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp)
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_arrow_forward),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IrisAdaptiveButtonLabel(
                                    text = AppLocalization.get(lang, "lumi_btn_launch_fmt").format(targetLabel),
                                    baseFontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                if (message.timestampMs > 0L) {
                    Text(
                        text = formatChatTime(message.timestampMs, lang),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = contentColor.copy(alpha = 0.62f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

internal fun formatChatTime(timestampMs: Long, lang: String): String {
    val locale = when (lang) {
        "ko" -> java.util.Locale.KOREAN
        "ja" -> java.util.Locale.JAPANESE
        "zh" -> java.util.Locale.SIMPLIFIED_CHINESE
        "es" -> java.util.Locale.forLanguageTag("es")
        "fr" -> java.util.Locale.FRENCH
        else -> java.util.Locale.ENGLISH
    }
    val pattern = when (lang) {
        "ko" -> "a h:mm"
        "ja", "zh" -> "HH:mm"
        "es", "fr" -> "HH:mm"
        else -> "h:mm a"
    }
    return java.text.SimpleDateFormat(pattern, locale).format(java.util.Date(timestampMs))
}

internal fun formatChatDateHeader(timestampMs: Long, lang: String): String {
    val locale = when (lang) {
        "ko" -> java.util.Locale.KOREAN
        "ja" -> java.util.Locale.JAPANESE
        "zh" -> java.util.Locale.SIMPLIFIED_CHINESE
        "es" -> java.util.Locale.forLanguageTag("es")
        "fr" -> java.util.Locale.FRENCH
        else -> java.util.Locale.ENGLISH
    }
    val pattern = when (lang) {
        "ko" -> "yyyy년 M월 d일 (E)"
        "ja" -> "yyyy年M月d日 (E)"
        "zh" -> "yyyy年M月d日 E"
        "es" -> "d MMM yyyy"
        "fr" -> "d MMM yyyy"
        else -> "MMM d, yyyy"
    }
    return java.text.SimpleDateFormat(pattern, locale).format(java.util.Date(timestampMs))
}

internal fun chatDateDayKey(timestampMs: Long): String {
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(timestampMs))
}

