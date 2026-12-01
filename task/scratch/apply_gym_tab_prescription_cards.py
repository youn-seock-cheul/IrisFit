import re

path_gym = "app/src/production/kotlin/com/example/myapplication/ui/GymTab.kt"
with open(path_gym, "r", encoding="utf-8") as f:
    text_gym = f.read()

# Add necessary material icons imports
if "import androidx.compose.material.icons.rounded.DesktopWindows" not in text_gym:
    imports_add = """import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector"""
    text_gym = text_gym.replace("import android.Manifest", "import android.Manifest\n" + imports_add)

# Replace Focus Shift and Smooth Pursuit cards in GymTab.kt
old_gym_cards = """        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_center_focus_strong,
                title = sessionModel.tr("gym_focus_title"),
                subtitle = sessionModel.tr("gym_focus_meta"),
                badge = if (!isFocusUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("gym_focus_sub"))
            val focusModes = listOf(
                R.drawable.ic_ms_all_inclusive to "gym_focus_btn_1",
                R.drawable.ic_ms_bolt to "gym_focus_btn_2",
                R.drawable.ic_ms_radio_button_unchecked to "gym_focus_btn_3",
                R.drawable.ic_ms_target to "gym_focus_btn_4"
            )
            focusModes.chunked(2).forEachIndexed { rowIndex, pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEachIndexed { colIndex, (icon, key) ->
                        val mode = rowIndex * 2 + colIndex
                        IrisTonalButton(
                            text = sessionModel.tr(key),
                            icon = icon,
                            onClick = {
                                if (isFocusUnlocked || mode == 0) onNavigateToGym(mode) else onOpenPaywall()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        IrisCard {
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

new_gym_cards = """        data class GymRxCardItem(val iconRes: Int, val titleKey: String, val descKey: String, val badgeKey: String, val badgeVector: ImageVector)

        // 1. Focus Shift Prescription Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_center_focus_strong,
                title = sessionModel.tr("gym_focus_title"),
                subtitle = sessionModel.tr("gym_focus_meta"),
                badge = if (!isFocusUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("gym_focus_prescription_guide"))

            val focusRxModes = listOf(
                GymRxCardItem(R.drawable.ic_ms_all_inclusive, "gym_focus_rx_1_title", "gym_focus_rx_1_desc", "gym_focus_rx_1_badge", Icons.Rounded.DesktopWindows),
                GymRxCardItem(R.drawable.ic_ms_bolt, "gym_focus_rx_2_title", "gym_focus_rx_2_desc", "gym_focus_rx_2_badge", Icons.Rounded.CenterFocusStrong),
                GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "gym_focus_rx_3_title", "gym_focus_rx_3_desc", "gym_focus_rx_3_badge", Icons.Rounded.Spa),
                GymRxCardItem(R.drawable.ic_ms_target, "gym_focus_rx_4_title", "gym_focus_rx_4_desc", "gym_focus_rx_4_badge", Icons.Rounded.Smartphone)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                focusRxModes.forEachIndexed { mode, modeItem ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isFocusUnlocked || mode == 0) onNavigateToGym(mode) else onOpenPaywall()
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr(modeItem.titleKey),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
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
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sessionModel.tr(modeItem.badgeKey),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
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
        }

        // 2. Smooth Pursuit Prescription Card
        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_all_inclusive,
                title = sessionModel.tr("gym_pursuit_title"),
                subtitle = sessionModel.tr("gym_pursuit_meta"),
                badge = if (!isPursuitUnlocked) "PRO" else null
            )
            IrisBodyText(sessionModel.tr("pursuit_guide_sub"))

            val pursuitRxModes = listOf(
                GymRxCardItem(R.drawable.ic_ms_all_inclusive, "pursuit_btn_1", "pursuit_rx_1_desc", "pursuit_rx_1_badge", Icons.Rounded.DesktopWindows),
                GymRxCardItem(R.drawable.ic_ms_gesture, "pursuit_btn_2", "pursuit_rx_2_desc", "pursuit_rx_2_badge", Icons.Rounded.Smartphone),
                GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "pursuit_btn_3", "pursuit_rx_3_desc", "pursuit_rx_3_badge", Icons.Rounded.Visibility),
                GymRxCardItem(R.drawable.ic_ms_show_chart, "pursuit_btn_4", "pursuit_rx_4_desc", "pursuit_rx_4_badge", Icons.Rounded.Bedtime)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pursuitRxModes.forEachIndexed { mode, modeItem ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isPursuitUnlocked) onNavigateToPursuitMode(mode) else onOpenPaywall()
                            },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = sessionModel.tr(modeItem.titleKey),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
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
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = sessionModel.tr(modeItem.badgeKey),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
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
        }"""

if old_gym_cards in text_gym:
    text_gym = text_gym.replace(old_gym_cards, new_gym_cards)
else:
    print("Warning: old_gym_cards not found in GymTab.kt")

with open(path_gym, "w", encoding="utf-8") as out:
    out.write(text_gym)

print("GymTab successfully updated with unified prescription cards and vector icons!")
