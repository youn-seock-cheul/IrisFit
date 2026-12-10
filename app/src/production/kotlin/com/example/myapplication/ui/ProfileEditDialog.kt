package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun ProfileEditDialog(
    sessionModel: GuidedSessionViewModel,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val prefs = remember { PreferencesManager(context) }

    val currentTagCode = remember { prefs.userTagCode.ifBlank { (1000..9999).random().toString().also { prefs.userTagCode = it } } }
    var inputNickname by remember { mutableStateOf(prefs.userNickname.ifBlank { "눈동자" }) }
    val cleanNickname = inputNickname.trim()
    val isValid = cleanNickname.length in 2..12

    val fullUserId = "${cleanNickname}#${currentTagCode}"

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f).wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_person_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = sessionModel.tr("profile_dialog_title"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // 📋 내 ID 복사 (태그 포함 1탭 복사)
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(fullUserId))
                        Toast.makeText(context, sessionModel.tr("profile_copied_toast").format(fullUserId), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_description),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sessionModel.tr("profile_copy_code_btn").format(fullUserId),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = inputNickname,
                    onValueChange = { if (it.length <= 12) inputNickname = it },
                    label = { Text("닉네임 변경 (2~12자)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                if (inputNickname.isNotEmpty() && !isValid) {
                    Text(
                        text = sessionModel.tr("onboarding_error_length"),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // 🔋 내 눈 배터리 상태 친구에게 공유 스위치 토글
                var shareBattery by remember { mutableStateOf(prefs.shareBattery) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sessionModel.tr("battery_share_toggle"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = shareBattery,
                        onCheckedChange = {
                            shareBattery = it
                            prefs.shareBattery = it
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(sessionModel.tr("btn_cancel"), fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            prefs.userNickname = cleanNickname
                            prefs.userTagCode = currentTagCode
                            com.example.myapplication.data.GlobalCheerManager.updateMyProfile(context, cleanNickname, currentTagCode)
                            Toast.makeText(context, "프로필이 수정되었습니다: ${fullUserId}", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        },
                        enabled = isValid,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(sessionModel.tr("profile_btn_save"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
