package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun OnboardingScreen(
    sessionModel: GuidedSessionViewModel,
    onOnboardingFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputNickname by remember { mutableStateOf("") }
    var isSavingProfile by remember { mutableStateOf(false) }
    val cleanNickname = inputNickname.trim()
    val isValid = cleanNickname.length in 2..12

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_ms_visibility),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = sessionModel.tr("onboarding_title"),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = sessionModel.tr("onboarding_sub"),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            OutlinedTextField(
                value = inputNickname,
                onValueChange = { if (it.length <= 12) inputNickname = it },
                placeholder = { Text(sessionModel.tr("onboarding_input_hint"), fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(0.9f),
                shape = RoundedCornerShape(12.dp)
            )

            if (inputNickname.isNotEmpty() && !isValid) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = sessionModel.tr("onboarding_error_length"),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (isSavingProfile) return@Button
                    isSavingProfile = true
                    val tagCode = (1000..9999).random().toString()
                    com.example.myapplication.data.GlobalCheerManager.updateMyProfile(
                        context,
                        cleanNickname,
                        tagCode
                    ) { success, errorCode ->
                        isSavingProfile = false
                        if (success) {
                            val prefs = PreferencesManager(context)
                            prefs.userNickname = cleanNickname
                            prefs.userTagCode = tagCode
                            prefs.isOnboardingCompleted = true

                            Toast.makeText(
                                context,
                                sessionModel.tr("onboarding_welcome_toast_fmt").format(cleanNickname, tagCode),
                                Toast.LENGTH_SHORT
                            ).show()
                            onOnboardingFinished()
                        } else {
                            val errorText = if (errorCode == "handle_taken") {
                                sessionModel.tr("cheer_profile_handle_taken")
                            } else {
                                sessionModel.tr("cheer_firebase_unavailable")
                            }
                            Toast.makeText(context, errorText, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = isValid && !isSavingProfile,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isSavingProfile) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isSavingProfile) {
                        sessionModel.tr("cheer_checking_handle")
                    } else {
                        sessionModel.tr("onboarding_btn_start")
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
