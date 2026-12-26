package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AcidLime
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OrbVisualState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

@Composable
fun JarvisOrb(
    state: OrbVisualState,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    audioLevel: Float = 0f,
    contentDescriptionText: String = "HRIDOY AI Voice Orb",
    onClick: (() -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_transition")

    val rotationSlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbVisualState.THINKING -> 2600
                    OrbVisualState.LISTENING -> 5200
                    OrbVisualState.SPEAKING -> 6000
                    OrbVisualState.IDLE -> 14000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation_slow"
    )

    val rotationReverse by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbVisualState.THINKING -> 1900
                    OrbVisualState.LISTENING -> 3800
                    OrbVisualState.SPEAKING -> 4400
                    OrbVisualState.IDLE -> 10000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation_reverse"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbVisualState.LISTENING -> 650
                    OrbVisualState.SPEAKING -> 480
                    OrbVisualState.THINKING -> 900
                    OrbVisualState.IDLE -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    val pulseExpand by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_pulse_expand"
    )

    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.65f),
        label = "orb_audio_level"
    )

    val accentColor = when (state) {
        OrbVisualState.IDLE -> NeonGreen
        OrbVisualState.LISTENING -> AcidLime
        OrbVisualState.THINKING -> CyberTeal
        OrbVisualState.SPEAKING -> NeonGreenSoft
    }

    val coreBaseColor = MaterialTheme.colorScheme.primary

    val clickableModifier = if (onClick != null) {
        Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionText }
            .then(clickableModifier)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = this.size.width
            val canvasHeight = this.size.height
            val center = Offset(canvasWidth / 2f, canvasHeight / 2f)
            val maxR = minOf(canvasWidth, canvasHeight) / 2f
            val levelBoost = if (state == OrbVisualState.LISTENING) smoothLevel * 0.14f else 0f
            val effectiveBreathe = breathe + levelBoost

            // 1. Deep atmospheric radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = when (state) {
                            OrbVisualState.IDLE -> 0.24f
                            OrbVisualState.LISTENING -> 0.42f
                            OrbVisualState.THINKING -> 0.36f
                            OrbVisualState.SPEAKING -> 0.40f
                        }),
                        NeonEmerald.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 0.98f * effectiveBreathe.coerceAtMost(1.12f)
                ),
                radius = maxR,
                center = center
            )

            // 2. Expanding radar pulse rings when active
            if (state != OrbVisualState.IDLE) {
                val waveRadius = maxR * (0.48f + pulseExpand * 0.48f)
                val waveAlpha = (1f - pulseExpand) * 0.48f
                drawCircle(
                    color = accentColor.copy(alpha = waveAlpha),
                    radius = waveRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                val secondPhase = (pulseExpand + 0.5f) % 1f
                drawCircle(
                    color = coreBaseColor.copy(alpha = (1f - secondPhase) * 0.28f),
                    radius = maxR * (0.45f + secondPhase * 0.48f),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // 3. Outer subtle tick dial
            val tickRadius = maxR * 0.86f
            val tickCount = 36
            rotate(degrees = rotationSlow * 0.35f, pivot = center) {
                for (i in 0 until tickCount) {
                    val angle = (i * (360f / tickCount)) * (PI / 180.0)
                    val isMajor = i % 3 == 0
                    val innerR = tickRadius - if (isMajor) maxR * 0.06f else maxR * 0.03f
                    val start = Offset(
                        x = center.x + (cos(angle) * innerR).toFloat(),
                        y = center.y + (sin(angle) * innerR).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (cos(angle) * tickRadius).toFloat(),
                        y = center.y + (sin(angle) * tickRadius).toFloat()
                    )
                    val spike = if (state == OrbVisualState.LISTENING || state == OrbVisualState.SPEAKING) {
                        val wave = sin(angle * 4 + rotationSlow * 0.08).toFloat()
                        val amp = if (state == OrbVisualState.LISTENING) (0.35f + smoothLevel * 0.85f) else 0.65f
                        maxR * 0.055f * amp * ((wave + 1f) / 2f)
                    } else 0f
                    val spikedEnd = Offset(
                        x = center.x + (cos(angle) * (tickRadius + spike)).toFloat(),
                        y = center.y + (sin(angle) * (tickRadius + spike)).toFloat()
                    )
                    drawLine(
                        color = accentColor.copy(alpha = if (isMajor) 0.72f else 0.28f),
                        start = start,
                        end = spikedEnd.takeIf { spike > 0f } ?: end,
                        strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 4. Outer segmented holographic arc ring
            val outerArcRadius = maxR * 0.74f
            val outerTopLeft = Offset(center.x - outerArcRadius, center.y - outerArcRadius)
            val outerSize = Size(outerArcRadius * 2f, outerArcRadius * 2f)
            rotate(degrees = rotationSlow, pivot = center) {
                val sweeps = listOf(58f, 38f, 70f, 44f)
                val starts = listOf(0f, 88f, 162f, 272f)
                starts.zip(sweeps).forEachIndexed { idx, (start, sweep) ->
                    drawArc(
                        color = if (idx % 2 == 0) accentColor.copy(alpha = 0.85f) else NeonEmerald.copy(alpha = 0.55f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 5. Inner counter-rotating arc ring
            val innerArcRadius = maxR * 0.59f
            val innerTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
            val innerSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
            rotate(degrees = rotationReverse, pivot = center) {
                listOf(15f to 85f, 130f to 65f, 235f to 95f).forEach { (start, sweep) ->
                    drawArc(
                        color = CyberTeal.copy(
                            alpha = if (state == OrbVisualState.THINKING) 0.90f else 0.42f
                        ),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 6. Glowing holographic core sphere
            val coreRadius = maxR * 0.36f * effectiveBreathe.coerceIn(0.84f, 1.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        accentColor.copy(alpha = 0.95f),
                        NeonEmerald.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = Offset(center.x - coreRadius * 0.14f, center.y - coreRadius * 0.18f),
                    radius = coreRadius * 1.28f
                ),
                radius = coreRadius * 1.15f,
                center = center
            )

            // Crisp specular energy ring around core
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = coreRadius * 0.92f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // 7. Orbiting neural nodes
            val nodeCount = 5
            for (i in 0 until nodeCount) {
                val baseAngle = (i * (360f / nodeCount)) + rotationSlow * (if (i % 2 == 0) 1.3f else -1.1f)
                val rad = baseAngle * (PI / 180.0)
                val orbitR = maxR * (0.48f + (i % 2) * 0.18f)
                val nodeCenter = Offset(
                    x = center.x + (cos(rad) * orbitR).toFloat(),
                    y = center.y + (sin(rad) * orbitR).toFloat()
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.9f),
                    radius = (if (i % 2 == 0) 3.2.dp else 2.2.dp).toPx(),
                    center = nodeCenter
                )
            }
        }
    }
}
