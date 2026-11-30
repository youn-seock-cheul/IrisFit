package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.session.GuidedSessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(
    sessionModel: GuidedSessionViewModel,
    subscriptionState: SubscriptionState,
    onSubscribeClicked: (String) -> Unit,
    onOpenCompanionGroupClicked: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPlanIsAnnual by remember { mutableStateOf(true) } // 연간 플랜 기본 선택 (Default Selected)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(sessionModel.tr("pro_tab_title"), fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "닫기")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ① HEADER: Value Proposition (가치 제안)
            Text(
                text = sessionModel.tr("paywall_headline_title"),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = sessionModel.tr("paywall_headline_sub"),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ② 3 BIO-IMPACT HIGHLIGHTS (체감 효과 중심)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_light_mode,
                    title = "🌙 ${sessionModel.tr("paywall_effect_1_title")}",
                    description = sessionModel.tr("paywall_effect_1_sub")
                )
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_show_chart,
                    title = "🧬 ${sessionModel.tr("paywall_effect_2_title")}",
                    description = sessionModel.tr("paywall_effect_2_sub")
                )
                PaywallBioImpactRow(
                    icon = R.drawable.ic_ms_public,
                    title = "👨‍👩‍👧‍👦 ${sessionModel.tr("paywall_effect_3_title")}",
                    description = sessionModel.tr("paywall_effect_3_sub")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ③ PRICING CARDS (연간 $39.99 패스 기본 선택 강조 + 월간 $3.99 패스)
            Text(
                text = sessionModel.tr("paywall_select_plan_header"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            // [추천 카드 - 기본 선택] Annual Pass ($39.99 / year)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlanIsAnnual = true },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedPlanIsAnnual) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = if (selectedPlanIsAnnual) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("paywall_annual_badge"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        RadioButton(
                            selected = selectedPlanIsAnnual,
                            onClick = { selectedPlanIsAnnual = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = sessionModel.tr("paywall_annual_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = sessionModel.tr("paywall_annual_price"),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = sessionModel.tr("paywall_annual_sub"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "✨ ${sessionModel.tr("paywall_annual_benefit")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // [비교용 카드] Monthly Pass ($3.99 / month)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPlanIsAnnual = false },
                colors = CardDefaults.cardColors(
                    containerColor = if (!selectedPlanIsAnnual) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = if (!selectedPlanIsAnnual) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sessionModel.tr("paywall_monthly_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = sessionModel.tr("paywall_monthly_price"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sessionModel.tr("paywall_monthly_sub"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(
                        selected = !selectedPlanIsAnnual,
                        onClick = { selectedPlanIsAnnual = false }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ④ CTA BUTTON & REASSURANCE NOTE
            Button(
                onClick = {
                    val sku = if (selectedPlanIsAnnual) "family_pass_yearly" else "family_pass_monthly"
                    onSubscribeClicked(sku)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Star, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedPlanIsAnnual) sessionModel.tr("paywall_cta_btn") else sessionModel.tr("paywall_cta_monthly_btn"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = sessionModel.tr("paywall_reassurance"),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Companion Group Action Link
            OutlinedButton(
                onClick = onOpenCompanionGroupClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_ms_public), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "동반자 3명 초대 / 멤버 초대 코드 입력",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PaywallBioImpactRow(
    icon: Int,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text = description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
