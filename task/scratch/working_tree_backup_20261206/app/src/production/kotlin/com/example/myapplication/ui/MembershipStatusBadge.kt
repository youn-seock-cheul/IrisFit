package com.example.myapplication.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.model.PlanType
import com.example.myapplication.model.SubscriptionState
import com.example.myapplication.session.GuidedSessionViewModel

/**
 * 4-Tier Membership Status Badge Component (DES-SUB-POLICY-03)
 * Uses Material Design rounded vector icons (Icons.Rounded) exclusively.
 */
@Composable
fun MembershipStatusBadge(
    sessionModel: GuidedSessionViewModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val badgeData = computeBadgeData(state, sessionModel)

    Surface(
        color = badgeData.containerColor,
        contentColor = badgeData.contentColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = badgeData.icon,
                contentDescription = badgeData.label,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badgeData.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class BadgeData(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector
)

private fun computeBadgeData(state: SubscriptionState, sessionModel: GuidedSessionViewModel): BadgeData {
    return when (state.planType) {
        PlanType.FAMILY_HOST -> BadgeData(
            label = sessionModel.tr("badge_host_fmt").format(state.memberEmails.size + 1),
            containerColor = Color(0xFFF59E0B), // Warm Gold
            contentColor = Color.White,
            icon = Icons.Rounded.WorkspacePremium
        )
        PlanType.FAMILY_MEMBER -> BadgeData(
            label = sessionModel.tr("badge_member"),
            containerColor = Color(0xFF0288D1), // Deep Cyan
            contentColor = Color.White,
            icon = Icons.Rounded.Group
        )
        PlanType.FREE_TRIAL -> {
            val days = state.trialDaysRemaining
            val isAmber = days <= 10
            BadgeData(
                label = sessionModel.tr("badge_trial_fmt").format(days),
                containerColor = if (isAmber) Color(0xFFD97706) else Color(0xFF10B981), // Amber warning or Emerald
                contentColor = Color.White,
                icon = Icons.Rounded.HourglassTop
            )
        }
        PlanType.EXPIRED, PlanType.FREE -> BadgeData(
            label = sessionModel.tr("badge_free"),
            containerColor = Color(0xFF64748B), // Slate Grey
            contentColor = Color.White,
            icon = Icons.Rounded.LockOpen
        )
    }
}
