package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun CheerProfileEditDialog(
    sessionModel: GuidedSessionViewModel,
    mascotEmojis: List<String>,
    userEmoji: String,
    onEmojiSelected: (String) -> Unit,
    editNicknameInput: String,
    onNicknameChange: (String) -> Unit,
    userOneLineGoal: String,
    onGoalChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sessionModel.tr("마이 프로필 설정 & 캐릭터 선택")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(sessionModel.tr("마스코트 캐릭터 선택 (20종):"), fontSize = 12.sp, color = Color.Gray)

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(mascotEmojis.size, key = { mascotEmojis[it] }) { idx ->
                        val emoji = mascotEmojis[idx]
                        Surface(
                            color = if (userEmoji == emoji) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { onEmojiSelected(emoji) }
                        ) {
                            Box(modifier = Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = editNicknameInput,
                    onValueChange = onNicknameChange,
                    label = { Text(sessionModel.tr("닉네임 입력")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = userOneLineGoal,
                    onValueChange = onGoalChange,
                    label = { Text(sessionModel.tr("한 줄 목표 / 관심사 설정")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave()
                Toast.makeText(context, sessionModel.tr("프로필이 성공적으로 저장되었습니다! ✨"), Toast.LENGTH_SHORT).show()
            }) {
                Text(sessionModel.tr("프로필 저장"))
            }
        }
    )
}
