package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R

@Composable
private fun AdaptiveFormFactorPreviewSample(enlargedFont: Boolean = false) {
    val baseDensity = LocalDensity.current
    val previewDensity = if (enlargedFont) {
        Density(baseDensity.density, fontScale = 1.30f)
    } else {
        baseDensity
    }
    CompositionLocalProvider(LocalDensity provides previewDensity) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                IrisAdaptiveScrollContainer(bottomExtraPadding = 24.dp) {
                    IrisScreenHeader(
                        title = "눈동자 훈련",
                        subtitle = "폴더블 · S시리즈 일관 Look & Feel",
                        showProfileAvatar = false
                    )
                    IrisCard {
                        IrisCardHeader(
                            icon = R.drawable.ic_ms_center_focus_strong,
                            title = "원근 조절 훈련",
                            subtitle = "20초 · 40초 · 60초 맞춤 루틴"
                        )
                        IrisBodyText("가까운 곳과 먼 곳을 교대로 응시하며 조절 긴장을 완화합니다.")
                        IrisPrimaryButton(
                            text = "원근 조절 훈련 시작하기",
                            shortText = "원근 훈련",
                            icon = R.drawable.ic_ms_play_arrow,
                            onClick = {}
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {},
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(painterResource(R.drawable.ic_ms_snowflake), contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                IrisAdaptiveButtonLabel(
                                    text = "따뜻한 응원 보내기",
                                    shortText = "응원 보내기",
                                    baseFontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = {},
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                IrisAdaptiveButtonLabel(
                                    text = "받은 응원함 열기 (2)",
                                    shortText = "받은 응원(2)",
                                    baseFontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                    repeat(4) { idx ->
                        IrisCard {
                            IrisCardHeader(
                                icon = R.drawable.ic_ms_visibility,
                                title = "하단 스크롤 확인 카드 ${idx + 1}",
                                subtitle = "스크롤 가능 시 하단 흐림 + 더 보기 표시"
                            )
                            IrisTonalButton(
                                text = "시선 추적 훈련 시작하기",
                                shortText = "시선 추적",
                                icon = R.drawable.ic_ms_all_inclusive,
                                onClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Fold Cover (344dp)", device = "spec:width=344dp,height=820dp,dpi=420", locale = "ko")
@Composable
fun FoldCoverAdaptivePreview() {
    AdaptiveFormFactorPreviewSample()
}

@Preview(name = "Galaxy S24 (411dp)", device = "spec:width=411dp,height=915dp,dpi=420", locale = "ko")
@Composable
fun GalaxyS24AdaptivePreview() {
    AdaptiveFormFactorPreviewSample()
}

@Preview(name = "Fold Unfolded Portrait (674dp)", device = "spec:width=674dp,height=841dp,dpi=380", locale = "ko")
@Composable
fun FoldUnfoldedPortraitAdaptivePreview() {
    AdaptiveFormFactorPreviewSample()
}

@Preview(name = "Fold Unfolded Landscape (841dp)", device = "spec:width=841dp,height=674dp,dpi=380", locale = "ko")
@Composable
fun FoldUnfoldedLandscapeAdaptivePreview() {
    AdaptiveFormFactorPreviewSample()
}

@Preview(name = "Fold Cover Large Font 130%", device = "spec:width=344dp,height=820dp,dpi=420", locale = "ko")
@Composable
fun FoldCoverLargeFontAdaptivePreview() {
    AdaptiveFormFactorPreviewSample(enlargedFont = true)
}
