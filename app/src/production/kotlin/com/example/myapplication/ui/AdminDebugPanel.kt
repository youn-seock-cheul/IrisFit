package com.example.myapplication.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.billing.BillingManager
import com.example.myapplication.model.SubscriptionStatus
import com.example.myapplication.session.GuidedSessionViewModel

/**
 * Admin Debug Panel for Real-Time 7-State Subscription QA Mocking (billing.md §4-2 & §7).
 */
@Composable
fun AdminDebugPanel(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier
) {
    val entitlementManager = sessionModel.entitlementManager
    val state by entitlementManager.subscriptionState.collectAsState()

    var trialDaysSlider by remember {
        mutableStateOf(state.trialDaysRemaining.toFloat().coerceIn(1f, 60f))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "QA 7상태 구독 시뮬레이터 (60일 체험 / $3.99 / $24.99)",
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "현재 상태: ${state.status.name} · BasePlan=${state.activeBasePlanId ?: "-"} · D-${state.trialDaysRemaining}",
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp
            )

            val options = listOf(
                Triple("NONE (미가입 게이트)", SubscriptionStatus.NONE, BillingManager.BASE_PLAN_MONTHLY),
                Triple("TRIAL (60일 무료 체험)", SubscriptionStatus.TRIAL, BillingManager.BASE_PLAN_MONTHLY),
                Triple("ACTIVE (월간 $3.99)", SubscriptionStatus.ACTIVE, BillingManager.BASE_PLAN_MONTHLY),
                Triple("ACTIVE (연간 $24.99)", SubscriptionStatus.ACTIVE, BillingManager.BASE_PLAN_YEARLY),
                Triple("CANCELED (만료일까지 이용)", SubscriptionStatus.CANCELED, BillingManager.BASE_PLAN_MONTHLY),
                Triple("BILLING_RETRY (결제 유예)", SubscriptionStatus.BILLING_RETRY, BillingManager.BASE_PLAN_MONTHLY),
                Triple("EXPIRED (만료 게이트)", SubscriptionStatus.EXPIRED, BillingManager.BASE_PLAN_MONTHLY),
                Triple("REFUNDED (환불 게이트)", SubscriptionStatus.REFUNDED, BillingManager.BASE_PLAN_MONTHLY)
            )

            options.forEach { (label, targetStatus, basePlan) ->
                val isSelected = state.status == targetStatus &&
                    (targetStatus != SubscriptionStatus.ACTIVE || state.activeBasePlanId == basePlan)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            val days = when (targetStatus) {
                                SubscriptionStatus.TRIAL -> trialDaysSlider.toInt()
                                SubscriptionStatus.ACTIVE -> if (basePlan == BillingManager.BASE_PLAN_YEARLY) 365 else 30
                                SubscriptionStatus.CANCELED -> 14
                                SubscriptionStatus.BILLING_RETRY -> 3
                                else -> 0
                            }
                            entitlementManager.setDebugSubscriptionStatus(
                                status = targetStatus,
                                basePlanId = basePlan,
                                daysRemaining = days,
                                isAutoRenewing = (targetStatus == SubscriptionStatus.TRIAL || targetStatus == SubscriptionStatus.ACTIVE)
                            )
                        }
                    )
                    Text(label, color = Color.White, fontSize = 13.sp)
                }
            }

            if (state.status == SubscriptionStatus.TRIAL) {
                Column(modifier = Modifier.padding(start = 32.dp, end = 8.dp)) {
                    Text("체험 잔여일: ${trialDaysSlider.toInt()}일 / 60일", color = Color(0xFF38BDF8), fontSize = 12.sp)
                    Slider(
                        value = trialDaysSlider,
                        onValueChange = {
                            trialDaysSlider = it
                            entitlementManager.setDebugTrialDaysRemaining(it.toInt())
                        },
                        valueRange = 1f..60f
                    )
                }
            }
        }
    }
}
