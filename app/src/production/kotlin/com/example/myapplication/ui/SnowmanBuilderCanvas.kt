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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.SnowmanSoundManager
import kotlinx.coroutines.launch

/**
 * Refined Minimalist Art-Toy Snowman Builder Canvas (0..5 Stages, 6 Collector Themes).
 * Uses layered radial gradients, matte highlights, and spring touch-bounce + PCM audio.
 */
@Composable
fun SnowmanBuilderCanvas(
    progressStage: Int,
    themeId: Int = 1,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stage = progressStage.coerceIn(0, 5)

    val accentColor = when (((themeId - 1) % 6) + 1) {
        1 -> Color(0xFF10B981) // Forest Berry
        2 -> Color(0xFFD97706) // Cozy Cashmere
        3 -> Color(0xFF38BDF8) // Moonlight Pearl
        4 -> Color(0xFFA855F7) // Misty Lavender
        5 -> Color(0xFF6366F1) // Deep Sleep Edition
        else -> Color(0xFF06B6D4) // Aurora Crystal
    }

    val scaleAnim = remember { Animatable(1f) }
    val infiniteTransition = rememberInfiniteTransition(label = "snowman_float")
    val floatY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (stage >= 2) -3.5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                SnowmanSoundManager.playStageTouchSound(context, stage)
                scope.launch {
                    scaleAnim.animateTo(1.12f, animationSpec = tween(120))
                    scaleAnim.animateTo(1f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 400f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f

            // Ground shadow
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0F172A).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, h * 0.91f),
                    radius = w * 0.42f
                ),
                topLeft = Offset(w * 0.14f, h * 0.85f),
                size = Size(w * 0.72f, h * 0.12f)
            )

            // Soft snow mound (always visible from stage 0)
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.10f, h * 0.90f)
                    quadraticTo(cx, h * 0.78f, w * 0.90f, h * 0.90f)
                    lineTo(w * 0.90f, h * 0.95f)
                    lineTo(w * 0.10f, h * 0.95f)
                    close()
                },
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1))
                )
            )

            // Stage 0..1 Dotted guide silhouette
            if (stage <= 1) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.45f),
                    radius = w * 0.22f,
                    center = Offset(cx, h * 0.65f),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = w * 0.15f,
                    center = Offset(cx, h * 0.36f),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                )
            }

            scale(scaleAnim.value, pivot = Offset(cx, h * 0.65f)) {
                translate(top = floatY) {
                    // Stage 5 Ambient Collector Aura
                    if (stage >= 5) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.28f * glowPulse), Color.Transparent),
                                center = Offset(cx, h * 0.48f),
                                radius = w * 0.48f
                            ),
                            radius = w * 0.48f,
                            center = Offset(cx, h * 0.48f)
                        )
                    }

                    // Stage 1+: Base snowball
                    if (stage >= 1) {
                        val baseR = w * (if (stage == 1) 0.16f else 0.23f)
                        val baseCenter = Offset(cx, h * 0.67f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFCBD5E1)),
                                center = Offset(baseCenter.x - baseR * 0.28f, baseCenter.y - baseR * 0.28f),
                                radius = baseR * 1.25f
                            ),
                            radius = baseR,
                            center = baseCenter
                        )
                    }

                    // Stage 2+: Stacked head snowball + theme scarf
                    if (stage >= 2) {
                        val headR = w * 0.165f
                        val headCenter = Offset(cx, h * 0.37f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFCBD5E1)),
                                center = Offset(headCenter.x - headR * 0.28f, headCenter.y - headR * 0.28f),
                                radius = headR * 1.25f
                            ),
                            radius = headR,
                            center = headCenter
                        )
                        // Minimalist Theme Scarf
                        drawLine(
                            color = accentColor,
                            start = Offset(cx - w * 0.14f, h * 0.50f),
                            end = Offset(cx + w * 0.14f, h * 0.50f),
                            strokeWidth = 5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accentColor.copy(alpha = 0.85f),
                            start = Offset(cx + w * 0.08f, h * 0.50f),
                            end = Offset(cx + w * 0.12f, h * 0.61f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Stage 3+: Twig arms & matte buttons
                    if (stage >= 3) {
                        val twigColor = Color(0xFF78350F)
                        drawLine(
                            color = twigColor,
                            start = Offset(cx - w * 0.21f, h * 0.62f),
                            end = Offset(cx - w * 0.36f, h * 0.52f),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = twigColor,
                            start = Offset(cx + w * 0.21f, h * 0.62f),
                            end = Offset(cx + w * 0.36f, h * 0.52f),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        listOf(0.59f, 0.67f, 0.75f).forEach { yr ->
                            drawCircle(Color(0xFF1E293B), radius = 2.4.dp.toPx(), center = Offset(cx, h * yr))
                        }
                    }

                    // Stage 4+: Glossy pebble eyes, carrot nose, smile
                    if (stage >= 4) {
                        val eyeY = h * 0.34f
                        drawCircle(Color(0xFF0F172A), radius = 2.6.dp.toPx(), center = Offset(cx - w * 0.06f, eyeY))
                        drawCircle(Color.White, radius = 0.9.dp.toPx(), center = Offset(cx - w * 0.068f, eyeY - 0.9.dp.toPx()))
                        drawCircle(Color(0xFF0F172A), radius = 2.6.dp.toPx(), center = Offset(cx + w * 0.06f, eyeY))
                        drawCircle(Color.White, radius = 0.9.dp.toPx(), center = Offset(cx + w * 0.052f, eyeY - 0.9.dp.toPx()))

                        // Minimalist nose
                        drawPath(
                            path = Path().apply {
                                moveTo(cx, h * 0.38f)
                                lineTo(cx + w * 0.085f, h * 0.405f)
                                lineTo(cx, h * 0.42f)
                                close()
                            },
                            color = Color(0xFFF97316)
                        )
                    }

                    // Stage 5: Collector crown & sparkling nodes
                    if (stage >= 5) {
                        drawPath(
                            path = Path().apply {
                                moveTo(cx - w * 0.09f, h * 0.23f)
                                lineTo(cx - w * 0.05f, h * 0.14f)
                                lineTo(cx, h * 0.20f)
                                lineTo(cx + w * 0.05f, h * 0.14f)
                                lineTo(cx + w * 0.09f, h * 0.23f)
                                close()
                            },
                            color = accentColor
                        )
                        drawCircle(
                            color = accentColor.copy(alpha = glowPulse),
                            radius = 3.dp.toPx(),
                            center = Offset(cx - w * 0.34f, h * 0.26f)
                        )
                        drawCircle(
                            color = Color(0xFFFBBF24).copy(alpha = glowPulse),
                            radius = 2.6.dp.toPx(),
                            center = Offset(cx + w * 0.34f, h * 0.28f)
                        )
                    }
                }
            }
        }
    }
}
