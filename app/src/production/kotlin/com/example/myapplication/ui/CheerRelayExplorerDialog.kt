package com.example.myapplication.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerRelayExplorerDialog(
    sessionModel: GuidedSessionViewModel,
    friendsList: List<String>,
    activeRelays: List<Triple<String, MutableList<String>, String>>,
    onAddFriendClick: () -> Unit,
    onCreateRelayClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sessionModel.tr("친구 응원 릴레이 탐색 & 생성")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = onAddFriendClick,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(sessionModel.tr("실제 친구 추가"), fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "👁️ IrisFit 눈 건강 응원 릴레이에 초대합니다! '오늘도 맑은 눈 파이팅!' 함께 바통을 이어주세요 🏃✨\n\n다운로드: https://play.google.com/store/apps/details?id=com.eyeoverlay.app")
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "친구에게 릴레이 초대하기")
                            context.startActivity(shareIntent)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(sessionModel.tr("릴레이 링크 공유"), fontSize = 11.sp)
                    }
                }

                Text(sessionModel.tr("현재 등록된 친구 목록 (${friendsList.size}명):"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                friendsList.forEach { f ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("👤 ${sessionModel.tr(f)}", modifier = Modifier.padding(8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sessionModel.tr("주간 공식 & 친구 릴레이 목록 (${activeRelays.size}개):"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onCreateRelayClick) {
                        Text(sessionModel.tr("새 릴레이 만들기"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                activeRelays.forEach { (topic, runners, status) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(sessionModel.tr(topic), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(sessionModel.tr(status), fontSize = 11.sp, color = Color(0xFF00E676), fontWeight = FontWeight.Bold)
                            }
                            Text(sessionModel.tr("순서: ${runners.map { sessionModel.tr(it) }.joinToString(" ➔ ")}"), fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(sessionModel.tr("btn_close")) }
        }
    )
}
