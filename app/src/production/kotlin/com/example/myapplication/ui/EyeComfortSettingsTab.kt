package com.example.myapplication.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

@Composable
fun EyeComfortSettingsTab(sessionModel: GuidedSessionViewModel, modifier: Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IrisScreenHeader(sessionModel.tr("eye_comfort_title"), sessionModel.tr("eye_comfort_desc"))

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_light_mode,
                title = sessionModel.tr("eye_comfort_card_title")
            )
            IrisBodyText(sessionModel.tr("eye_comfort_card_desc"))
            IrisPrimaryButton(
                text = sessionModel.tr("eye_comfort_open_settings"),
                icon = R.drawable.ic_ms_arrow_forward,
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            sessionModel.tr("eye_comfort_open_failed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    }
}
