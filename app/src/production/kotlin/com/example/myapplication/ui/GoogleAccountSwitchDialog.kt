package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

/**
 * Confirmation dialog shown before switching away from an already-linked Google account.
 * Explains what stays on this device and what is partitioned in the cloud by uid
 * before the existing sign-out / sign-in flow is launched.
 */
@Composable
internal fun GoogleAccountSwitchDialog(
    sessionModel: GuidedSessionViewModel,
    googleEmail: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = sessionModel.tr("google_switch_dialog_title"),
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!googleEmail.isNullOrBlank()) {
                    Text(
                        text = sessionModel.tr("google_switch_dialog_current_fmt").format(googleEmail),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                GoogleAccountSwitchSection(
                    title = sessionModel.tr("google_switch_dialog_keep_title"),
                    body = sessionModel.tr("google_switch_dialog_keep_body")
                )
                GoogleAccountSwitchSection(
                    title = sessionModel.tr("google_switch_dialog_cloud_title"),
                    body = sessionModel.tr("google_switch_dialog_cloud_body")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = sessionModel.tr("google_switch_dialog_confirm"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(sessionModel.tr("btn_cancel"))
            }
        }
    )
}

@Composable
private fun GoogleAccountSwitchSection(
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
