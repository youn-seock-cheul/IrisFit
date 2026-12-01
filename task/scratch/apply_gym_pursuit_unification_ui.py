import re

# 1. Update GymTab.kt
path_gym = "app/src/production/kotlin/com/example/myapplication/ui/GymTab.kt"
with open(path_gym, "r", encoding="utf-8") as f:
    text_gym = f.read()

# Focus Shift Card updates
text_gym = text_gym.replace('IrisBodyText(sessionModel.tr("gym_focus_sub"))', 'IrisBodyText(sessionModel.tr("gym_focus_guide"))')

old_focus_modes = """            val focusModes = listOf(
                R.drawable.ic_ms_all_inclusive to "focus_mode_pulsating_zoom",
                R.drawable.ic_ms_bolt to "focus_mode_rapid_blink",
                R.drawable.ic_ms_radio_button_unchecked to "focus_mode_wave_ripple",
                R.drawable.ic_ms_target to "focus_mode_cross_target"
            )"""

new_focus_modes = """            val focusModes = listOf(
                R.drawable.ic_ms_all_inclusive to "gym_focus_btn_1",
                R.drawable.ic_ms_bolt to "gym_focus_btn_2",
                R.drawable.ic_ms_radio_button_unchecked to "gym_focus_btn_3",
                R.drawable.ic_ms_target to "gym_focus_btn_4"
            )"""
text_gym = text_gym.replace(old_focus_modes, new_focus_modes)

# Smooth Pursuit Card updates to 2x2 TonalButtons like Focus Shift
old_pursuit_card = """        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_all_inclusive,
                title = sessionModel.tr("gym_pursuit_title"),
                subtitle = sessionModel.tr("gym_pursuit_meta"),
                badge = if (!isPursuitUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("pursuit_prescription_guide"))

            data class GymRxMode(val iconRes: Int, val titleKey: String, val descKey: String, val badgeKey: String)
            val modes = listOf(
                GymRxMode(R.drawable.ic_ms_all_inclusive, "pursuit_rx_1_title", "pursuit_rx_1_desc", "pursuit_rx_1_badge"),
                GymRxMode(R.drawable.ic_ms_gesture, "pursuit_rx_2_title", "pursuit_rx_2_desc", "pursuit_rx_2_badge"),
                GymRxMode(R.drawable.ic_ms_radio_button_unchecked, "pursuit_rx_3_title", "pursuit_rx_3_desc", "pursuit_rx_3_badge"),
                GymRxMode(R.drawable.ic_ms_show_chart, "pursuit_rx_4_title", "pursuit_rx_4_desc", "pursuit_rx_4_badge")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modes.forEachIndexed { mode, modeItem ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isPursuitUnlocked) onNavigateToPursuitMode(mode) else onOpenPaywall()
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = modeItem.iconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr(modeItem.titleKey),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr(modeItem.badgeKey),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = sessionModel.tr(modeItem.descKey),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 26.dp)
                            )
                        }
                    }
                }
            }
        }"""

new_pursuit_card = """        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_all_inclusive,
                title = sessionModel.tr("gym_pursuit_title"),
                subtitle = sessionModel.tr("gym_pursuit_meta"),
                badge = if (!isPursuitUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("pursuit_guide_sub"))
            val pursuitModes = listOf(
                R.drawable.ic_ms_all_inclusive to "pursuit_btn_1",
                R.drawable.ic_ms_gesture to "pursuit_btn_2",
                R.drawable.ic_ms_radio_button_unchecked to "pursuit_btn_3",
                R.drawable.ic_ms_show_chart to "pursuit_btn_4"
            )
            pursuitModes.chunked(2).forEachIndexed { rowIndex, pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { colIndex, (icon, key) ->
                        val mode = rowIndex * 2 + colIndex
                        IrisTonalButton(
                            text = sessionModel.tr(key),
                            icon = icon,
                            onClick = {
                                if (isPursuitUnlocked) onNavigateToPursuitMode(mode) else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }"""

if old_pursuit_card in text_gym:
    text_gym = text_gym.replace(old_pursuit_card, new_pursuit_card)
else:
    print("Warning: old_pursuit_card not found in GymTab.kt")

with open(path_gym, "w", encoding="utf-8") as out:
    out.write(text_gym)


# 2. Update PursuitOrbitSelectScreen.kt to use pursuit_guide_sub and pursuit_btn_1..4
path_pos = "app/src/production/kotlin/com/example/myapplication/ui/PursuitOrbitSelectScreen.kt"
with open(path_pos, "r", encoding="utf-8") as f:
    text_pos = f.read()

text_pos = text_pos.replace('sessionModel.tr("pursuit_prescription_guide")', 'sessionModel.tr("pursuit_guide_sub")')

old_modes_pos = """    val modes = listOf(
        PursuitRxMode(R.drawable.ic_ms_all_inclusive, "pursuit_rx_1_title", "pursuit_rx_1_desc", "pursuit_rx_1_badge"),
        PursuitRxMode(R.drawable.ic_ms_gesture, "pursuit_rx_2_title", "pursuit_rx_2_desc", "pursuit_rx_2_badge"),
        PursuitRxMode(R.drawable.ic_ms_radio_button_unchecked, "pursuit_rx_3_title", "pursuit_rx_3_desc", "pursuit_rx_3_badge"),
        PursuitRxMode(R.drawable.ic_ms_show_chart, "pursuit_rx_4_title", "pursuit_rx_4_desc", "pursuit_rx_4_badge")
    )"""

new_modes_pos = """    val modes = listOf(
        PursuitRxMode(R.drawable.ic_ms_all_inclusive, "pursuit_btn_1", "pursuit_rx_1_desc", "pursuit_rx_1_badge"),
        PursuitRxMode(R.drawable.ic_ms_gesture, "pursuit_btn_2", "pursuit_rx_2_desc", "pursuit_rx_2_badge"),
        PursuitRxMode(R.drawable.ic_ms_radio_button_unchecked, "pursuit_btn_3", "pursuit_rx_3_desc", "pursuit_rx_3_badge"),
        PursuitRxMode(R.drawable.ic_ms_show_chart, "pursuit_btn_4", "pursuit_rx_4_desc", "pursuit_rx_4_badge")
    )"""

text_pos = text_pos.replace(old_modes_pos, new_modes_pos)

with open(path_pos, "w", encoding="utf-8") as out:
    out.write(text_pos)

print("GymTab and PursuitOrbitSelectScreen updated successfully!")
