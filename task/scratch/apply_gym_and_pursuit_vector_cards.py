import re

# 1. Update PursuitOrbitSelectScreen.kt with Icons.Rounded vector icons
path_pos = "app/src/production/kotlin/com/example/myapplication/ui/PursuitOrbitSelectScreen.kt"
with open(path_pos, "r", encoding="utf-8") as f:
    text_pos = f.read()

# Make sure material icons extended / rounded are imported
if "import androidx.compose.material.icons.icons" not in text_pos and "import androidx.compose.material.icons.Icons" not in text_pos:
    text_pos = text_pos.replace("import androidx.compose.ui.Modifier", "import androidx.compose.ui.Modifier\nimport androidx.compose.material.icons.Icons\nimport androidx.compose.material.icons.rounded.*")

# Replace icons in PursuitOrbitSelectScreen
old_modes_pos = """    val modes = listOf(
        PursuitRxMode(R.drawable.ic_ms_all_inclusive, "pursuit_btn_1", "pursuit_rx_1_desc", "pursuit_rx_1_badge"),
        PursuitRxMode(R.drawable.ic_ms_gesture, "pursuit_btn_2", "pursuit_rx_2_desc", "pursuit_rx_2_badge"),
        PursuitRxMode(R.drawable.ic_ms_radio_button_unchecked, "pursuit_btn_3", "pursuit_rx_3_desc", "pursuit_rx_3_badge"),
        PursuitRxMode(R.drawable.ic_ms_show_chart, "pursuit_btn_4", "pursuit_rx_4_desc", "pursuit_rx_4_badge")
    )"""

# Instead of R.drawable, let's use Composable ImageVector or keep Icon with ImageVector for badges, and R.drawable for the main mode icon if needed, or Icons.Rounded
# The prompt says: "추천 상황 뱃지에서 이모지를 모두 제거하고, 깔끔한 단색 벡터 아이콘으로 교체해 주세요. 뱃지 내부 벡터 아이콘 크기는 13dp ~ 14dp, 색상은 뱃지 텍스트 색상과 동일하게 맞추고, 하단 CTA 버튼은 두 화면 모두 ▷ 시작하기로 통일해 주세요."
# Let's update `PursuitOrbitSelectScreen.kt` to render badge with Vector Icon:
# - 모니터 집중 후: Icons.Rounded.DesktopWindows
# - 스마트폰 사용 후: Icons.Rounded.Smartphone
# - 눈이 뻑뻑할 때: Icons.Rounded.Visibility
# - 취침 전 힐링: Icons.Rounded.Bedtime

# Let's rewrite PursuitOrbitSelectScreen.kt mode data class to support ImageVector for badge icon
new_pos_code = """package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Bedtime
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

data class PursuitRxMode(
    val iconRes: Int,
    val titleKey: String,
    val descKey: String,
    val badgeKey: String,
    val badgeVector: ImageVector
)

@Composable
fun PursuitOrbitSelectScreen(
    sessionModel: GuidedSessionViewModel,
    onSelectMode: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedModeIndex by remember { mutableIntStateOf(0) }

    val modes = listOf(
        PursuitRxMode(R.drawable.ic_ms_all_inclusive, "pursuit_btn_1", "pursuit_rx_1_desc", "pursuit_rx_1_badge", Icons.Rounded.DesktopWindows),
        PursuitRxMode(R.drawable.ic_ms_gesture, "pursuit_btn_2", "pursuit_rx_2_desc", "pursuit_rx_2_badge", Icons.Rounded.Smartphone),
        PursuitRxMode(R.drawable.ic_ms_radio_button_unchecked, "pursuit_btn_3", "pursuit_rx_3_desc", "pursuit_rx_3_badge", Icons.Rounded.Visibility),
        PursuitRxMode(R.drawable.ic_ms_show_chart, "pursuit_btn_4", "pursuit_rx_4_desc", "pursuit_rx_4_badge", Icons.Rounded.Bedtime)
    )

    Scaffold(
        topBar = { IrisTopBar(sessionModel.tr("gym_pursuit_title"), sessionModel.tr("gym_back"), onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IrisCard {
                Column(
                    modifier = Modifier.padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. 헤더 영역
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_all_inclusive),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = sessionModel.tr("gym_pursuit_title"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Smooth Pursuit · 20초",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 2. 새로운 상단 가이드 문구
                    Text(
                        text = sessionModel.tr("pursuit_guide_sub"),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    // 3. 섹션 라벨: 훈련 모드 선택
                    Text(
                        text = sessionModel.tr("training_mode_select"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 4. 4가지 증상별 처방 모드 카드
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        modes.forEachIndexed { index, mode ->
                            val isSelected = selectedModeIndex == index
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedModeIndex = index },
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
                                                painter = painterResource(id = mode.iconRes),
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = sessionModel.tr(mode.titleKey),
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
                                                        imageVector = mode.badgeVector,
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = sessionModel.tr(mode.badgeKey),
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
                                        text = sessionModel.tr(mode.descKey),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 30.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 5. 하단 CTA 버튼: [ ▷ 시작하기 ] (통일)
                    Button(
                        onClick = {
                            onSelectMode(selectedModeIndex)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "▷ " + sessionModel.tr("session_start_btn"),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
"""

with open(path_pos, "w", encoding="utf-8") as out:
    out.write(new_pos_code)

print("PursuitOrbitSelectScreen updated with rounded vector icons and unified CTA!")
