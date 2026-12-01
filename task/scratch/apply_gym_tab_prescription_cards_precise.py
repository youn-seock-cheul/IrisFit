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

# Replace Focus Shift and Smooth Pursuit cards in GymTab.kt using regex for safety
pattern_cards = re.compile(r'IrisCard\s*\{\s*IrisCardHeader\(\s*icon = R\.drawable\.ic_ms_center_focus_strong,.*?(?=var showCameraExamDialog)', re.DOTALL)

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
            IrisBodyText(sessionModel.tr("pursuit_prescription_guide"))

            val pursuitRxModes = listOf(
                GymRxCardItem(R.drawable.ic_ms_all_inclusive, "pursuit_rx_1_title", "pursuit_rx_1_desc", "pursuit_rx_1_badge", Icons.Rounded.DesktopWindows),
                GymRxCardItem(R.drawable.ic_ms_gesture, "pursuit_rx_2_title", "pursuit_rx_2_desc", "pursuit_rx_2_badge", Icons.Rounded.Smartphone),
                GymRxCardItem(R.drawable.ic_ms_radio_button_unchecked, "pursuit_rx_3_title", "pursuit_rx_3_desc", "pursuit_rx_3_badge", Icons.Rounded.Visibility),
                GymRxCardItem(R.drawable.ic_ms_show_chart, "pursuit_rx_4_title", "pursuit_rx_4_desc", "pursuit_rx_4_badge", Icons.Rounded.Bedtime)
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
        }

        """
if pattern_cards.search(text_gym):
    text_gym = pattern_cards.sub(new_gym_cards, text_gym)
else:
    print("Warning: regex pattern not found in GymTab.kt")

with open(path_gym, "w", encoding="utf-8") as out:
    out.write(text_gym)

print("GymTab successfully updated with precise regex!")
