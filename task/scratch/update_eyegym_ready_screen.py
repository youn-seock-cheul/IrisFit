import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/EyeGymGameScreen.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

# Add Material Icons imports if not present
if "import androidx.compose.material.icons.rounded.DesktopWindows" not in text:
    imports = """import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.BorderStroke"""
    text = text.replace("import androidx.activity.compose.BackHandler", "import androidx.activity.compose.BackHandler\n" + imports)

# Replace "READY" block in EyeGymGameScreen.kt to use the exact same prescription cards as PursuitOrbitSelectScreen
old_ready_block = """                "READY" -> {
                    IrisCard {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IrisCardHeader(
                                icon = R.drawable.ic_ms_center_focus_strong,
                                title = sessionModel.tr("gym_ready_title"),
                                subtitle = sessionModel.tr("gym_focus_meta")
                            )
                            IrisBodyText(sessionModel.tr("gym_ready_desc"))

                            Text(sessionModel.tr("training_mode_select"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                modeNames.forEachIndexed { idx, name ->
                                    IrisModeOption(
                                        icon = modeIcons[idx],
                                        label = name,
                                        selected = selectedMode == idx,
                                        onClick = { selectedMode = idx }
                                    )
                                }
                            }
                            if (selectedMode == 1 || selectedMode == 2) {
                                IrisBodyText(sessionModel.tr(if (selectedMode == 1) "focus_mode_flash_desc" else "focus_mode_wave_desc"))
                            }

                            IrisPrimaryButton(
                                text = if (isUnlocked) sessionModel.tr("gym_start") else "${sessionModel.tr("gym_start")} 🔒",
                                icon = R.drawable.ic_ms_play_arrow,
                                enabled = sessionModel.recordsReady && !sessionModel.busy,
                                onClick = {
                                    if (isUnlocked) {
                                        workoutId = sessionModel.prepareWorkoutSession("eye_gym")
                                        remainingSeconds = 20
                                        gameState = "PLAYING"
                                    } else {
                                        onOpenPaywall()
                                    }
                                }
                            )
                        }
                    }
                }"""

new_ready_block = """                "READY" -> {
                    data class GymRxReadyItem(val iconRes: Int, val titleKey: String, val descKey: String, val badgeKey: String, val badgeVector: ImageVector)
                    val rxModes = listOf(
                        GymRxReadyItem(R.drawable.ic_ms_all_inclusive, "gym_focus_rx_1_title", "gym_focus_rx_1_desc", "gym_focus_rx_1_badge", Icons.Rounded.DesktopWindows),
                        GymRxReadyItem(R.drawable.ic_ms_bolt, "gym_focus_rx_2_title", "gym_focus_rx_2_desc", "gym_focus_rx_2_badge", Icons.Rounded.CenterFocusStrong),
                        GymRxReadyItem(R.drawable.ic_ms_radio_button_unchecked, "gym_focus_rx_3_title", "gym_focus_rx_3_desc", "gym_focus_rx_3_badge", Icons.Rounded.Spa),
                        GymRxReadyItem(R.drawable.ic_ms_target, "gym_focus_rx_4_title", "gym_focus_rx_4_desc", "gym_focus_rx_4_badge", Icons.Rounded.Smartphone)
                    )

                    IrisCard {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IrisCardHeader(
                                icon = R.drawable.ic_ms_center_focus_strong,
                                title = sessionModel.tr("gym_ready_title"),
                                subtitle = sessionModel.tr("gym_focus_meta")
                            )
                            IrisBodyText(sessionModel.tr("gym_focus_prescription_guide"))

                            Text(sessionModel.tr("training_mode_select"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rxModes.forEachIndexed { index, modeItem ->
                                    val isSelected = selectedMode == index
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedMode = index },
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = modeItem.iconRes),
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = sessionModel.tr(modeItem.titleKey),
                                                        fontSize = 14.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = modeItem.badgeVector,
                                                                contentDescription = null,
                                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = sessionModel.tr(modeItem.badgeKey),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }

                                                    if (isSelected) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_ms_check_circle),
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = sessionModel.tr(modeItem.descKey),
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 30.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (isUnlocked) {
                                        workoutId = sessionModel.prepareWorkoutSession("eye_gym")
                                        remainingSeconds = 20
                                        gameState = "PLAYING"
                                    } else {
                                        onOpenPaywall()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                enabled = sessionModel.recordsReady && !sessionModel.busy
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_play_arrow),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isUnlocked) "▷ " + sessionModel.tr("gym_start") else "▷ ${sessionModel.tr("gym_start")} 🔒",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }"""

if old_ready_block in text:
    text = text.replace(old_ready_block, new_ready_block)
    with open(filepath, "w", encoding="utf-8") as out:
        out.write(text)
    print("EyeGymGameScreen READY block successfully updated with prescription cards!")
else:
    print("Warning: old_ready_block not found in EyeGymGameScreen.kt")
