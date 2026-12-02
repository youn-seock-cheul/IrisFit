package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerBatonPassDialog(
    sessionModel: GuidedSessionViewModel,
    batonMessage: String,
    onMessageChange: (String) -> Unit,
    stickersList: List<String>,
    selectedSticker: String,
    onStickerSelected: (String) -> Unit,
    friendsList: List<String>,
    selectedFirstFriend: String,
    onFriendSelected: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sessionModel.tr("응원 바통 터치 (인계)")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(sessionModel.tr("응원 한마디와 스티커를 남기고 다음 주자에게 바통을 넘기세요:"), fontSize = 12.sp, color = Color.Gray)

                OutlinedTextField(
                    value = batonMessage,
                    onValueChange = onMessageChange,
                    label = { Text(sessionModel.tr("응원 한마디 입력")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(sessionModel.tr("응원 스티커 선택:"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stickersList.forEach { sticker ->
                        Surface(
                            color = if (selectedSticker == sticker) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { onStickerSelected(sticker) }
                        ) {
                            Text(sessionModel.tr(sticker), modifier = Modifier.padding(8.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(sessionModel.tr("다음 바통 주자 지목:"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                friendsList.forEach { friend ->
                    Surface(
                        color = if (selectedFirstFriend == friend) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onFriendSelected(friend) }
                    ) {
                        Text(sessionModel.tr(friend), modifier = Modifier.padding(10.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm()
                Toast.makeText(context, sessionModel.tr("바통 전달 완료!"), Toast.LENGTH_SHORT).show()
            }) {
                Text(sessionModel.tr("바통 터치 완료"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(sessionModel.tr("btn_cancel")) }
        }
    )
}
