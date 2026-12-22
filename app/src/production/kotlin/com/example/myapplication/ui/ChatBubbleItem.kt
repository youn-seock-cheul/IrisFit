package com.example.myapplication.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.session.AppLocalization

@Composable
fun ChatBubbleItem(
    message: ChatMessage,
    lang: String,
    partnerThemeId: Int = 0,
    onInlineTrainingClick: () -> Unit = {},
    onInlinePursuitClick: () -> Unit = {},
    onOpenClarityCheckClick: () -> Unit = {},
    onOpenCheerClick: () -> Unit = {},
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

    val hasInlineCta = !isUser && (message.targetAction != null || isHelpGuide || listOf(
        "훈련", "스트레칭", "휴식", "깜빡",
        "training", "stretch", "rest", "blink", "exercise",
        "トレーニング", "ストレッチ", "休憩", "まばたき",
        "entrenamiento", "estira", "descans", "parpadeo",
        "训练", "拉伸", "休息", "眨眼",
        "entraînement", "étirement", "repos", "clign"
    ).any(lower::contains))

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
                                            minFontSizeSp = 12f,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onExplainRequested(action) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 34.dp)
                                    ) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = iconRes),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        IrisAdaptiveButtonLabel(
                                            text = label,
                                            baseFontSize = 12.sp,
                                            minFontSizeSp = 12f,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }

                            // Rich 3x3 Compact Grid of All 9 IrisFit App Functions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HelpGridItem(com.example.myapplication.ai.LumiAction.StartRest30s, com.example.myapplication.R.drawable.ic_ms_self_improvement, "lumi_act_rest", primaryFilled = true)
                                HelpGridItem(com.example.myapplication.ai.LumiAction.ShowLiveBriefing, com.example.myapplication.R.drawable.ic_ms_description, "lumi_act_briefing")
                                HelpGridItem(com.example.myapplication.ai.LumiAction.StartFocusShift(-1), com.example.myapplication.R.drawable.ic_ms_center_focus_strong, "lumi_act_focus")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HelpGridItem(com.example.myapplication.ai.LumiAction.StartSmoothPursuit(-1), com.example.myapplication.R.drawable.ic_ms_all_inclusive, "lumi_act_pursuit")
                                HelpGridItem(com.example.myapplication.ai.LumiAction.OpenEyeClarityCheck, com.example.myapplication.R.drawable.ic_ms_visibility, "lumi_act_clarity")
                                HelpGridItem(com.example.myapplication.ai.LumiAction.ToggleOutingMode(true), com.example.myapplication.R.drawable.ic_ms_smartphone, "lumi_act_outing")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HelpGridItem(com.example.myapplication.ai.LumiAction.ChangeFontScale(com.example.myapplication.ai.LumiAction.FontDirection.UP), com.example.myapplication.R.drawable.ic_ms_settings, "lumi_act_font")
                                HelpGridItem(com.example.myapplication.ai.LumiAction.OpenQuickProfile, com.example.myapplication.R.drawable.ic_ms_light_mode, "lumi_act_profile")
                                HelpGridItem(com.example.myapplication.ai.LumiAction.OpenCheerTab, com.example.myapplication.R.drawable.ic_ms_star, "lumi_act_cheer")
                            }
                        }

                        val targetAction = message.targetAction ?: com.example.myapplication.ai.GeminiNanoCoachManager.parseTargetAction(message.message)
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
            }
        }
    }
}
