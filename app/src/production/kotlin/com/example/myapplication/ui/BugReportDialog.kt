package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.AppErrorReportBuffer
import com.example.myapplication.data.AppReportSender
import com.example.myapplication.data.GoogleAuthManager
import kotlinx.coroutines.launch

@Composable
fun BugReportDialog(
    currentScreen: String,
    initialFeedback: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var feedbackText by remember { mutableStateOf(initialFeedback) }
    var contactEmail by remember { mutableStateOf(GoogleAuthManager.currentGoogleEmail().orEmpty()) }
    var includeErrorLogs by remember { mutableStateOf(true) }
    var includeDeviceMeta by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }

    val hasLogs = remember { AppErrorReportBuffer.dumpRecentLogs().isNotBlank() }

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = {
            Text(
                text = "오류 / 의견 보내기",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "발생한 문제나 불편한 점을 간단히 적어주세요. 개인정보가 제거된 앱 진단 로그가 함께 전달됩니다.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    label = { Text("문제 내용 (한 줄 메모)") },
                    placeholder = { Text("예: 구글 계정 연결 시 오류가 납니다") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSending,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("답변 받을 이메일 (선택)") },
                    placeholder = { Text("example@gmail.com") },
                    singleLine = true,
                    enabled = !isSending,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = includeErrorLogs,
                        onCheckedChange = { includeErrorLogs = it },
                        enabled = !isSending
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (hasLogs) "최근 오류 로그 포함 (개인정보 자동 제거)" else "오류 로그 포함 (현재 기록된 오류 없음)",
                        fontSize = 12.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = includeDeviceMeta,
                        onCheckedChange = { includeDeviceMeta = it },
                        enabled = !isSending
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "기기 · 앱 버전 정보 포함",
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSending && (feedbackText.isNotBlank() || (includeErrorLogs && hasLogs)),
                onClick = {
                    isSending = true
                    scope.launch {
                        val result = AppReportSender.sendReport(
                            context = context,
                            userFeedback = feedbackText.ifBlank { "앱 오류 로그 전송" },
                            userContact = contactEmail,
                            currentScreen = currentScreen,
                            includeErrorLogs = includeErrorLogs,
                            includeDeviceMeta = includeDeviceMeta
                        )
                        isSending = false
                        val toastMsg = if (result.sentViaServer) {
                            if (result.ackSent) {
                                "접수되었습니다 (${result.ticketId ?: "완료"}). 입력하신 이메일로 안내 회신을 보냈습니다."
                            } else {
                                "개발팀에 오류 내용이 전달되었습니다 (${result.ticketId ?: "완료"})."
                            }
                        } else {
                            "오프라인 상태여서 이메일 앱으로 전환했습니다."
                        }
                        Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
                        onDismiss()
                    }
                }
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("개발팀에 보내기")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSending,
                onClick = onDismiss
            ) {
                Text("취소")
            }
        }
    )
}
