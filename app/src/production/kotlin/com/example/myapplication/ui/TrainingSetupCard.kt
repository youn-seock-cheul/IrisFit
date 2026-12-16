package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R

@Composable
fun TrainingSetupCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    modeNames: List<String>,
    modeIcons: List<Int>,
    selectedMode: Int,
    onModeSelected: (Int) -> Unit,
    startButtonText: String,
    isUnlocked: Boolean = true,
    enabled: Boolean = true,
    onStartClick: () -> Unit
) {
    IrisCard {
        IrisCardHeader(
            icon = iconRes,
            title = title,
            subtitle = subtitle
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val lang = com.example.myapplication.data.LanguageManager.effectiveLanguage(androidx.compose.ui.platform.LocalContext.current)
            Text(
                text = com.example.myapplication.session.AppLocalization.get(lang, "training_mode_select_20s"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                modeNames.zip(modeIcons).forEachIndexed { idx, (name, icon) ->
                    val isSelected = selectedMode == idx
                    Surface(
                        onClick = { onModeSelected(idx) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = icon),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = name,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            IrisPrimaryButton(
                text = startButtonText,
                icon = if (isUnlocked) R.drawable.ic_ms_play_arrow else R.drawable.ic_ms_lock,
                enabled = enabled,
                onClick = onStartClick
            )
        }
    }
}
