package com.example.myapplication.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun PlanStatusBadge(
    sessionModel: GuidedSessionViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val (label, containerColor, contentColor, icon) = when (state.planType) {
        com.example.myapplication.model.PlanType.FAMILY_HOST ->
            BadgeInfo(sessionModel.tr("badge_plan_host"), Color(0xFFFBC02D), Color(0xFF212121), Icons.Default.Star)
        com.example.myapplication.model.PlanType.FAMILY_MEMBER ->
            BadgeInfo(sessionModel.tr("badge_plan_member"), Color(0xFF0288D1), Color.White, Icons.Default.Group)
        com.example.myapplication.model.PlanType.FREE_TRIAL ->
            BadgeInfo(sessionModel.tr("badge_plan_trial").format(state.trialDaysRemaining), Color(0xFF2E7D32), Color.White, Icons.Default.Schedule)
        com.example.myapplication.model.PlanType.EXPIRED, com.example.myapplication.model.PlanType.FREE ->
            BadgeInfo(sessionModel.tr("badge_plan_free"), Color(0xFF616161), Color.White, Icons.Default.Lock)
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private data class BadgeInfo(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
