package com.example.myapplication.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val PRIVACY_POLICY_URL =
    "https://brazen-honeycup-fef.notion.site/IrisFit-Privacy-Policy-424dfc1dc96780a38e84edea73131dec"

private const val SUPPORT_EMAIL = "support@irisfit.app"

fun openPrivacyPolicyUrl(context: Context, fallbackMessage: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

fun openAiReportEmail(
    context: Context,
    reason: String,
    excerpt: String,
    fallbackMessage: String
) {
    try {
        val body = "Reason: $reason\nModel: ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE})\n\nExcerpt:\n${excerpt.take(300)}"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$SUPPORT_EMAIL")
            putExtra(Intent.EXTRA_SUBJECT, "[IrisFit AI Beta Report] $reason")
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

@Composable
fun AiResponseReportDialog(
    tr: (String) -> String,
    onHideOnly: () -> Unit,
    onSendEmail: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val reasonKeys = listOf(
        "ai_report_reason_inaccurate",
        "ai_report_reason_medical",
        "ai_report_reason_inappropriate",
        "ai_report_reason_other"
    )
    var selectedIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("ai_report_dialog_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("ai_report_dialog_desc"),
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reasonKeys.forEachIndexed { idx, key ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedIdx = idx },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedIdx == idx,
                            onClick = { selectedIdx = idx }
                        )
                        Text(text = tr(key), fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onHideOnly()
                onSendEmail(tr(reasonKeys[selectedIdx]))
            }) {
                Text(tr("ai_report_submit_email_btn"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onHideOnly) {
                    Text(tr("ai_report_hide_btn"))
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("btn_cancel"))
                }
            }
        }
    )
}
