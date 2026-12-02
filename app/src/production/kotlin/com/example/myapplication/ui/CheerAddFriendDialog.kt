package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerAddFriendDialog(
    sessionModel: GuidedSessionViewModel,
    newFriendName: String,
    onNameChange: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sessionModel.tr("실제 친구 직접 추가")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newFriendName,
                    onValueChange = onNameChange,
                    label = { Text(sessionModel.tr("친구 닉네임 / 이메일 입력")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (newFriendName.isNotBlank()) {
                    onAddFriend()
                    Toast.makeText(context, sessionModel.tr("새로운 친구가 정상적으로 추가되었습니다! \uD83D\uDC65"), Toast.LENGTH_SHORT).show()
                }
            }) {
                Text(sessionModel.tr("친구 추가"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(sessionModel.tr("btn_cancel")) }
        }
    )
}
