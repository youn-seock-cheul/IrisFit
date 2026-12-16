package com.example.myapplication.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.session.AppLocalization

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val lang = LanguageManager.effectiveLanguage(context)
    val tr: (String) -> String = { key -> AppLocalization.get(lang, key) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("privacy_policy_title")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    listOf(
                        tr("privacy_usage"),
                        tr("privacy_sensor"),
                        tr("privacy_storage"),
                        tr("privacy_ai"),
                        tr("privacy_contact")
                    ).joinToString("\n\n")
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("btn_close")) } }
    )
}
