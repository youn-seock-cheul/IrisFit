package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.billing.FirebaseSubscriptionRepository
import com.example.myapplication.session.GuidedSessionViewModel
import java.util.Locale

data class ChurnReasonOption(
    val code: String,
    val labelKey: String
)

val DefaultChurnReasonOptions = listOf(
    ChurnReasonOption("PRICE", "churn_reason_price"),
    ChurnReasonOption("LOW_USAGE", "churn_reason_low_usage"),
    ChurnReasonOption("MISSING_FEATURE", "churn_reason_missing_feature"),
    ChurnReasonOption("BUG_OR_UX", "churn_reason_bug_ux"),
    ChurnReasonOption("OTHER", "churn_reason_other")
)

/**
 * Optional 1-Tap churn feedback dialog shown before opening Google Play subscription management.
 * Google Play Policy compliant: NEVER blocks cancellation — users can always tap "Skip & Continue"
 * immediately, or pick a reason and tap "Send & Continue" which fires asynchronously without waiting.
 */
@Composable
fun ChurnFeedbackDialog(
    sessionModel: GuidedSessionViewModel,
    eventType: String,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    var selectedReason by remember { mutableStateOf<String?>(null) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            AppScaledDensity {
                Text(
                    text = sessionModel.tr("churn_dialog_title"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            AppScaledDensity {
                ChurnReasonPickerContent(
                    sessionModel = sessionModel,
                    selectedReason = selectedReason,
                    onSelectReason = { selectedReason = if (selectedReason == it) null else it },
                    comment = comment,
                    onCommentChange = { if (it.length <= 300) comment = it }
                )
            }
        },
        confirmButton = {
            AppScaledDensity {
                Button(
                    onClick = {
                        if (selectedReason != null || comment.isNotBlank()) {
                            submitChurnFeedbackFromSession(
                                sessionModel = sessionModel,
                                eventType = eventType,
                                reasonCode = selectedReason ?: "OTHER",
                                comment = comment
                            )
                        }
                        onContinue()
                    }
                ) {
                    Text(
                        text = if (selectedReason != null || comment.isNotBlank()) {
                            sessionModel.tr("churn_submit_continue")
                        } else {
                            sessionModel.tr("churn_skip_continue")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            AppScaledDensity {
                TextButton(onClick = onContinue) {
                    Text(sessionModel.tr("churn_skip_continue"))
                }
            }
        }
    )
}

@Composable
fun ChurnReasonPickerContent(
    sessionModel: GuidedSessionViewModel,
    selectedReason: String?,
    onSelectReason: (String) -> Unit,
    comment: String,
    onCommentChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true
) {
    val colModifier = if (scrollable) {
        modifier.fillMaxWidth().verticalScroll(rememberScrollState())
    } else {
        modifier.fillMaxWidth()
    }
    Column(
        modifier = colModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = sessionModel.tr("churn_dialog_sub"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        DefaultChurnReasonOptions.forEach { option ->
            val selected = selectedReason == option.code
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectReason(option.code) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = sessionModel.tr(option.labelKey),
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        OutlinedTextField(
            value = comment,
            onValueChange = onCommentChange,
            placeholder = {
                Text(
                    text = sessionModel.tr("churn_comment_hint"),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            },
            maxLines = 3,
            singleLine = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

fun submitChurnFeedbackFromSession(
    sessionModel: GuidedSessionViewModel,
    eventType: String,
    reasonCode: String,
    comment: String
) {
    val subState = sessionModel.entitlementManager.subscriptionState.value
    val totalRests = sessionModel.records.count { it.routineId == "screen_rest" }
    val totalGym = sessionModel.records.count { it.routineId == "eye_gym" || it.routineId == "smooth_pursuit" }
    val distinctDays = sessionModel.records.map { it.completedLocalDate }.distinct().size
    val country = Locale.getDefault().country.ifBlank { "ZZ" }

    FirebaseSubscriptionRepository.submitChurnReason(
        eventType = eventType,
        reasonCode = reasonCode,
        comment = comment,
        appLang = sessionModel.currentLang,
        countryCode = country,
        subscriptionStatus = subState.status.name,
        activeBasePlanId = subState.activeBasePlanId ?: "none",
        daysUsed = distinctDays,
        eyeBatteryScore = sessionModel.eyeBatteryStats.eyeHealthScore,
        totalRests = totalRests,
        totalGymSessions = totalGym
    )
}
