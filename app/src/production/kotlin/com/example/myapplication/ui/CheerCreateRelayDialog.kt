package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerCreateRelayDialog(
    sessionModel: GuidedSessionViewModel,
    newRelayTopic: String,
    onTopicChange: (String) -> Unit,
    friendsList: List<String>,
    selectedFirstFriend: String,
    onFriendSelected: (String) -> Unit,
    canCreate: Boolean,
    onCreate: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sessionModel.tr("새 응원 릴레이 만들기")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newRelayTopic,
                    onValueChange = onTopicChange,
                    label = { Text(sessionModel.tr("릴레이 주제 직접 입력/수정")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(sessionModel.tr("첫 번째 바통 주자 선택:"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                friendsList.forEach { friend ->
                    Surface(
                        color = if (selectedFirstFriend == friend) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onFriendSelected(friend) }
                    ) {
                        Text(sessionModel.tr(friend), modifier = Modifier.padding(8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (!canCreate) {
                    Toast.makeText(context, sessionModel.tr("릴레이 집중을 위해 최대 5개로 제한됩니다."), Toast.LENGTH_SHORT).show()
                } else if (newRelayTopic.isNotBlank()) {
                    onCreate()
                    Toast.makeText(context, sessionModel.tr("릴레이를 시작했습니다!"), Toast.LENGTH_SHORT).show()
                }
            }) {
                Text(sessionModel.tr("릴레이 시작"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(sessionModel.tr("btn_cancel")) }
        }
    )
}
