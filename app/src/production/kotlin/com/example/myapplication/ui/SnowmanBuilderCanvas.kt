package com.example.myapplication.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.SnowmanSoundManager
import kotlinx.coroutines.launch

@Composable
fun SnowmanBuilderCanvas(
    progressStage: Int, // 0 to 5 (0: 빈 눈밭 시작, 1~4: 성장 단계, 5: 100% 완전체)
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val stage = progressStage.coerceIn(0, 5)
    val coroutineScope = rememberCoroutineScope()

    // 3D 클레이 Squash & Stretch (스프링 탄성 바운스) 애니메이션
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }
    val tiltAnim = remember { Animatable(0f) }
    val eruptionAnim = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "snowman_anim")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    val sparklePulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_pulse"
    )

    fun triggerTouchBounce() {
        SnowmanSoundManager.playStageTouchSound(context, stage)
        onTap?.invoke()

        coroutineScope.launch {
            scaleXAnim.animateTo(1.15f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            scaleXAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium))
        }
        coroutineScope.launch {
            scaleYAnim.animateTo(0.85f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            scaleYAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium))
        }
        coroutineScope.launch {
            tiltAnim.animateTo(-7f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            tiltAnim.animateTo(7f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            tiltAnim.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
        }
        if (stage == 5) {
            coroutineScope.launch {
                eruptionAnim.snapTo(0f)
                eruptionAnim.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(
        modifier = modifier
            .size(108.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { triggerTouchBounce() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            translate(top = floatOffset) {
                val centerX = size.width / 2f

                // 1. 고정 바닥 입체 접촉 그림자 (Ambient Occlusion Drop Shadow - 바닥 고정)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0F172A).copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(centerX, size.height - 2f),
                        radius = size.width * 0.45f
                    ),
                    topLeft = Offset(size.width * 0.1f, size.height - 12f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.8f, 12f)
                )

                // 2. 고정 3D 소프트 언덕 (Stage 0 - 바닥 고정, 바운스 미적용)
                drawPath(
                    path = Path().apply {
                        moveTo(centerX - size.width * 0.45f, size.height * 0.90f)
                        quadraticTo(centerX, size.height * 0.80f, centerX + size.width * 0.45f, size.height * 0.90f)
                        lineTo(centerX + size.width * 0.45f, size.height * 1.02f)
                        lineTo(centerX - size.width * 0.45f, size.height * 1.02f)
                        close()
                    },
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1))
                    )
                )

                // 3D Squash & Stretch + Tilt 회전 스케일 변환 적용 (눈사람 본체만 움직임)
                scale(scaleX = scaleXAnim.value, scaleY = scaleYAnim.value, pivot = Offset(centerX, size.height * 0.92f)) {
                    rotate(degrees = tiltAnim.value, pivot = Offset(centerX, size.height * 0.72f)) {

                        val frostGlow = Color(0xFF38BDF8).copy(alpha = 0.55f)
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                        // 상단 미완성 실루엣 가이드라인 (조금 더 내려진 위치)
                        if (stage < 3) {
                            drawCircle(
                                color = frostGlow,
                                radius = size.width * 0.15f,
                                center = Offset(centerX, size.height * 0.29f),
                                style = Stroke(width = 2.5f, pathEffect = dashEffect)
                            )
                        }
                        if (stage < 2) {
                            drawCircle(
                                color = frostGlow,
                                radius = size.width * 0.21f,
                                center = Offset(centerX, size.height * 0.55f),
                                style = Stroke(width = 2.5f, pathEffect = dashEffect)
                            )
                        }
                        if (stage < 1) {
                            drawCircle(
                                color = frostGlow,
                                radius = size.width * 0.28f,
                                center = Offset(centerX, size.height * 0.81f),
                                style = Stroke(width = 2.5f, pathEffect = dashEffect)
                            )
                        }

                        // 3D Claymorphism 눈덩이 렌더링 (위치를 조금 더 내려서 정돈)
                        // 1단계 (하단 대형 3D 눈덩이)
                        if (stage >= 1) {
                            draw3DClaySphere(
                                center = Offset(centerX, size.height * 0.81f),
                                radius = size.width * 0.28f
                            )
                        }

                        // 2단계 (중간 3D 눈덩이)
                        if (stage >= 2) {
                            draw3DClaySphere(
                                center = Offset(centerX, size.height * 0.55f),
                                radius = size.width * 0.21f
                            )
                        }

                        // 3단계 (상단 머리 3D 눈덩이)
                        if (stage >= 3) {
                            draw3DClaySphere(
                                center = Offset(centerX, size.height * 0.29f),
                                radius = size.width * 0.15f
                            )
                        }

                        // 4단계: 입체 나뭇가지 팔, 3D 조약돌 눈 & 당근 코
                        if (stage >= 4) {
                            drawLine(
                                color = Color(0xFF78350F),
                                start = Offset(centerX - size.width * 0.18f, size.height * 0.55f),
                                end = Offset(centerX - size.width * 0.36f, size.height * 0.46f),
                                strokeWidth = 3.5f
                            )
                            drawLine(
                                color = Color(0xFF451A03),
                                start = Offset(centerX - size.width * 0.26f, size.height * 0.51f),
                                end = Offset(centerX - size.width * 0.32f, size.height * 0.42f),
                                strokeWidth = 2f
                            )

                            drawLine(
                                color = Color(0xFF78350F),
                                start = Offset(centerX + size.width * 0.18f, size.height * 0.55f),
                                end = Offset(centerX + size.width * 0.36f, size.height * 0.46f),
                                strokeWidth = 3.5f
                            )
                            drawLine(
                                color = Color(0xFF451A03),
                                start = Offset(centerX + size.width * 0.26f, size.height * 0.51f),
                                end = Offset(centerX + size.width * 0.32f, size.height * 0.42f),
                                strokeWidth = 2f
                            )

                            drawCircle(Color(0xFF0F172A), radius = 3.2f, center = Offset(centerX - 5f, size.height * 0.27f))
                            drawCircle(Color.White, radius = 1.0f, center = Offset(centerX - 6f, size.height * 0.262f))
                            drawCircle(Color(0xFF0F172A), radius = 3.2f, center = Offset(centerX + 5f, size.height * 0.27f))
                            drawCircle(Color.White, radius = 1.0f, center = Offset(centerX + 4f, size.height * 0.262f))

                            drawPath(
                                path = Path().apply {
                                    moveTo(centerX, size.height * 0.29f)
                                    lineTo(centerX + 13f, size.height * 0.31f)
                                    lineTo(centerX, size.height * 0.34f)
                                    close()
                                },
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFFFB923C), Color(0xFFC2410C)),
                                    start = Offset(centerX, size.height * 0.29f),
                                    end = Offset(centerX + 13f, size.height * 0.34f)
                                )
                            )
                        }

                        // 5단계: 완전체 장식 (솔방울, 열매, 단추, 파티클 분출)
                        if (stage >= 5) {
                            drawCircle(Color(0xFF78350F), radius = 4.5f, center = Offset(centerX, size.height * 0.13f))
                            drawCircle(Color(0xFFEF4444), radius = 3.5f, center = Offset(centerX - 7f, size.height * 0.15f))
                            drawCircle(Color.White, radius = 1f, center = Offset(centerX - 8f, size.height * 0.145f))
                            drawCircle(Color(0xFFEF4444), radius = 3.5f, center = Offset(centerX + 7f, size.height * 0.15f))
                            drawCircle(Color.White, radius = 1f, center = Offset(centerX + 6f, size.height * 0.145f))

                            listOf(0.47f, 0.55f, 0.63f).forEach { yRatio ->
                                drawCircle(Color(0xFF1E293B), radius = 2.5f, center = Offset(centerX, size.height * yRatio))
                                drawCircle(Color.White, radius = 0.8f, center = Offset(centerX - 0.8f, size.height * yRatio - 0.8f))
                            }

                            val erProgress = eruptionAnim.value
                            val burstDist = erProgress * 22f

                            val p1 = Color(0xFF00E676).copy(alpha = sparklePulse * (1f - erProgress * 0.5f))
                            val p2 = Color(0xFF38BDF8).copy(alpha = (1f - sparklePulse) * (1f - erProgress * 0.5f))
                            val p3 = Color(0xFFFFD700).copy(alpha = sparklePulse * (1f - erProgress * 0.5f))

                            drawCircle(p1, radius = 4f + erProgress * 3f, center = Offset(centerX - 32f - burstDist, size.height * 0.21f - burstDist))
                            drawCircle(p2, radius = 3.5f + erProgress * 3f, center = Offset(centerX + 34f + burstDist, size.height * 0.41f - burstDist))
                            drawCircle(p3, radius = 4.5f + erProgress * 3f, center = Offset(centerX - 28f - burstDist, size.height * 0.65f + burstDist * 0.5f))
                            drawCircle(p1, radius = 3.5f + erProgress * 3f, center = Offset(centerX + 28f + burstDist, size.height * 0.17f - burstDist))
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.draw3DClaySphere(
    center: Offset,
    radius: Float,
    baseColor: Color = Color(0xFFFAFAFA),
    shadeColor: Color = Color(0xFFCBD5E1),
    ambientGlow: Color = Color(0xFFE0F2FE)
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0F172A).copy(alpha = 0.18f), Color.Transparent),
            center = Offset(center.x + radius * 0.1f, center.y + radius * 0.2f),
            radius = radius * 1.12f
        ),
        radius = radius * 1.03f,
        center = Offset(center.x, center.y + radius * 0.04f)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                baseColor,
                Color(0xFFE2E8F0),
                shadeColor
            ),
            center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ambientGlow.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(center.x + radius * 0.35f, center.y + radius * 0.35f),
            radius = radius * 0.75f
        ),
        radius = radius,
        center = center
    )

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.0f)),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 0.4f
        ),
        topLeft = Offset(center.x - radius * 0.5f, center.y - radius * 0.5f),
        size = androidx.compose.ui.geometry.Size(radius * 0.42f, radius * 0.28f)
    )
}
