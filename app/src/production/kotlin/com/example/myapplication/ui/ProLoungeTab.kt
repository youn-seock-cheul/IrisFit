package com.example.myapplication.ui

import android.Manifest
import androidx.compose.foundation.layout.RowScope
import androidx.annotation.DrawableRes
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.HealthConnectManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.EyeBatteryCalculator
import com.example.myapplication.ui.theme.LegacyBatteryTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ProSubscriptionTab(
    sessionModel: GuidedSessionViewModel,
    modifier: Modifier = Modifier,
    onOpenPaywall: () -> Unit,
    onOpenCompanionGroup: () -> Unit
) {
    val subscriptionState by sessionModel.entitlementManager.subscriptionState.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = sessionModel.tr("pro_tab_title"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = sessionModel.tr("pro_status_header"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = when (subscriptionState.planType) {
                        com.example.myapplication.model.PlanType.FAMILY_HOST -> sessionModel.tr("pro_host_active")
                        com.example.myapplication.model.PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_member_active")
                        com.example.myapplication.model.PlanType.FREE_TRIAL -> sessionModel.tr("pro_tab_sub").format(subscriptionState.trialDaysRemaining)
                        com.example.myapplication.model.PlanType.EXPIRED, com.example.myapplication.model.PlanType.FREE -> sessionModel.tr("pro_demo_status")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (subscriptionState.planType) {
                        com.example.myapplication.model.PlanType.FAMILY_HOST -> sessionModel.tr("pro_sub_desc_host")
                        com.example.myapplication.model.PlanType.FAMILY_MEMBER -> sessionModel.tr("pro_sub_desc_member").format(subscriptionState.hostEmail ?: "Host")
                        com.example.myapplication.model.PlanType.FREE_TRIAL -> sessionModel.tr("pro_sub_desc_trial").format(subscriptionState.trialDaysRemaining)
                        com.example.myapplication.model.PlanType.EXPIRED, com.example.myapplication.model.PlanType.FREE -> sessionModel.tr("pro_sub_desc_expired")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        IrisSectionLabel(sessionModel.tr("pro_features_title"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_center_focus_strong,
                title = sessionModel.tr("pro_feat_focus_title"),
                subtitle = sessionModel.tr("pro_feat_focus_sub"),
                onClick = onOpenPaywall
            )
            IrisSettingsRow(
                icon = R.drawable.ic_ms_self_improvement,
                title = sessionModel.tr("pro_feat_pursuit_title"),
                subtitle = sessionModel.tr("pro_feat_pursuit_sub"),
                onClick = onOpenPaywall
            )
            IrisSettingsRow(
                icon = R.drawable.ic_ms_battery_saver,
                title = sessionModel.tr("pro_feat_health_title"),
                subtitle = sessionModel.tr("pro_feat_health_sub"),
                onClick = onOpenPaywall
            )
            IrisSettingsRow(
                icon = R.drawable.ic_ms_light_mode,
                title = sessionModel.tr("pro_feat_tone_title"),
                subtitle = sessionModel.tr("pro_feat_tone_sub"),
                onClick = onOpenPaywall
            )
        }

        IrisSectionLabel(sessionModel.tr("pro_share_system_title"))
        IrisSettingsGroup {
            IrisSettingsRow(
                icon = R.drawable.ic_ms_public,
                title = sessionModel.tr("pro_share_card_title"),
                subtitle = sessionModel.tr("pro_share_card_sub"),
                onClick = onOpenCompanionGroup
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onOpenPaywall,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(imageVector = Icons.Default.Star, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(sessionModel.tr("pro_btn_view_details"), fontWeight = FontWeight.Bold)
        }
    }
}
