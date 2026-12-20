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
                Text(
                    text = message.message,
                    fontSize = 14.sp,
                    color = contentColor,
                    lineHeight = 20.sp
                )

                if (hasInlineCta) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isHelpGuide) {
                            // Rich 3x3 Compact Grid of All 9 IrisFit App Functions
                            // Row 1: 30s Rest | Live Briefing | Focus Shift
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.StartRest30s) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_self_improvement),
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_rest"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.ShowLiveBriefing) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_description),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_briefing"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.StartFocusShift(-1)) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_center_focus_strong),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_focus"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                            }

                            // Row 2: Smooth Pursuit | Eye Clarity Check | Outing Mode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.StartSmoothPursuit(-1)) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_all_inclusive),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_pursuit"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.OpenEyeClarityCheck) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_visibility),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_clarity"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.ToggleOutingMode(true)) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_smartphone),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_outing"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                            }

                            // Row 3: Font Scale UP | Profile Color Tone | Cheer Tab
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.ChangeFontScale(com.example.myapplication.ai.LumiAction.FontDirection.UP)) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_settings),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_font"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.OpenQuickProfile) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_light_mode),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_profile"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onExplainRequested(com.example.myapplication.ai.LumiAction.OpenCheerTab) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(30.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_star),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(AppLocalization.get(lang, "lumi_act_cheer"), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                }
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
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            ) {
                                Icon(
                                    painter = androidx.compose.ui.res.painterResource(id = com.example.myapplication.R.drawable.ic_ms_arrow_forward),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = AppLocalization.get(lang, "lumi_btn_launch_fmt").format(targetLabel),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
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
