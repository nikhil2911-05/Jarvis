package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorHud(
    isSpeaking: Boolean,
    isThinking: Boolean,
    powerCoreLevel: Int,
    modifier: Modifier = Modifier
) {
    // Infinite rotations for high-tech HUD feel
    val infiniteTransition = rememberInfiniteTransition(label = "ArcReactorHUD")
    
    // Slow outer rotation
    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OuterRotation"
    )

    // Reverse fast inner rotation
    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "InnerRotation"
    )

    // Pulsating radius according to state
    val pulseTweenDuration = if (isSpeaking) 400 else if (isThinking) 200 else 1800
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseTweenDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    val neonColor = Color(0xFF00E5FF) // Hologram Cyan
    val coreGlowColor = Color(0xFFE0F7FA) // Pure high energy white-blue
    val darkMetalColor = Color(0xFF102027)

    Canvas(modifier = modifier.size(180.dp)) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2, height / 2)
        val maxRadius = (width / 2) * 0.9f
        val pulseRadius = maxRadius * pulseScale

        // Background sci-fi circular grid
        drawCircle(
            color = neonColor.copy(alpha = 0.08f),
            radius = maxRadius,
            style = Stroke(width = 1f)
        )

        drawCircle(
            color = neonColor.copy(alpha = 0.15f),
            radius = pulseRadius * 0.85f,
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
        )

        // 1. Draw Slow Rotating Outer Vanes Circle
        rotate(outerRotation, center) {
            val numVanes = 10
            val angleStep = 360f / numVanes
            for (i in 0 until numVanes) {
                val currentAngle = i * angleStep
                val angleRad = Math.toRadians(currentAngle.toDouble())
                
                // Outer ring node points
                val startX = center.x + (pulseRadius * 0.72f) * cos(angleRad).toFloat()
                val startY = center.y + (pulseRadius * 0.72f) * sin(angleRad).toFloat()
                val endX = center.x + (pulseRadius * 0.9f) * cos(angleRad).toFloat()
                val endY = center.y + (pulseRadius * 0.9f) * sin(angleRad).toFloat()

                // Draw thick metallic/glowing coils
                drawLine(
                    color = neonColor.copy(alpha = 0.85f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                
                // Overlay high energy core lines in Center of coils
                drawLine(
                    color = coreGlowColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Draw Fast Reverse Rotating Intermediate Grid
        rotate(innerRotation, center) {
            // Draw a dashboard-like telemetry ticks arc
            drawArc(
                color = neonColor.copy(alpha = 0.4f),
                startAngle = 45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - pulseRadius * 0.65f, center.y - pulseRadius * 0.65f),
                size = Size(pulseRadius * 1.3f, pulseRadius * 1.3f),
                style = Stroke(width = 4f)
            )

            drawArc(
                color = neonColor.copy(alpha = 0.4f),
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(center.x - pulseRadius * 0.65f, center.y - pulseRadius * 0.65f),
                size = Size(pulseRadius * 1.3f, pulseRadius * 1.3f),
                style = Stroke(width = 4f)
            )
        }

        // 3. Central Reactor Power Core
        val coreRadius = pulseRadius * 0.38f
        
        // Inner core glow radial gradient representation
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreGlowColor,
                    neonColor.copy(alpha = 0.8f),
                    neonColor.copy(alpha = 0.2f),
                    Color.Transparent
                ),
                center = center,
                radius = coreRadius
            )
        )

        // Draw geometric core boundary structure
        drawCircle(
            color = neonColor,
            radius = coreRadius,
            style = Stroke(width = 3.5f)
        )

        // Inner core copper containment circle
        drawCircle(
            color = neonColor.copy(alpha = 0.3f),
            radius = coreRadius * 0.68f,
            style = Stroke(width = 2f)
        )

        // Floating core triangle/square grid detailing
        val numCoreSpokes = 3
        val coreStep = 360f / numCoreSpokes
        val coreRotationOffset = if (isThinking) innerRotation * 1.5f else outerRotation * 0.5f
        rotate(coreRotationOffset, center) {
            for (j in 0 until numCoreSpokes) {
                val angleRad = Math.toRadians((j * coreStep).toDouble())
                val endX = center.x + (coreRadius * 0.9f) * cos(angleRad).toFloat()
                val endY = center.y + (coreRadius * 0.9f) * sin(angleRad).toFloat()
                
                drawLine(
                    color = coreGlowColor.copy(alpha = 0.9f),
                    start = center,
                    end = Offset(endX, endY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    isSpeaking: Boolean,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Waveform")
    
    // Animate several waves for depth
    val waveOffsets = (0..5).map { index ->
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 2f * Math.PI.toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(600 + (index * 120), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "WaveOffset_$index"
        )
    }

    val baseHeightScale by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HeightScale"
    )

    Canvas(modifier = modifier.height(35.dp).fillMaxWidth()) {
        val width = size.width
        val height = size.height
        val centerY = height / 2

        if (isSpeaking || isListening) {
            val baseColor = if (isListening) Color(0xFFFF5252) else Color(0xFF00FFCC)
            val numPoints = 80
            val pointStep = width / numPoints

            for (waveIdx in waveOffsets.indices) {
                val offset = waveOffsets[waveIdx].value
                val alpha = 0.9f - (waveIdx * 0.15f)
                val waveAmplitude = if (isListening) {
                    (height * 0.35f) * (0.6f + (waveIdx * 0.08f)) * baseHeightScale
                } else {
                    (height * 0.45f) * (0.5f + (waveIdx * 0.1f)) * baseHeightScale
                }

                for (i in 0 until numPoints - 1) {
                    val x1 = i * pointStep
                    val angle1 = (i.toFloat() / numPoints) * 4f * Math.PI.toFloat() + offset + (waveIdx * 0.5f)
                    // Apply windowing envelope to taper edges of the wave to 0 nicely
                    val envelope1 = sin((i.toFloat() / numPoints) * Math.PI).toFloat()
                    val y1 = centerY + (sin(angle1).toFloat() * waveAmplitude * envelope1)

                    val x2 = (i + 1) * pointStep
                    val angle2 = ((i + 1).toFloat() / numPoints) * 4f * Math.PI.toFloat() + offset + (waveIdx * 0.5f)
                    val envelope2 = sin(((i + 1).toFloat() / numPoints) * Math.PI).toFloat()
                    val y2 = centerY + (sin(angle2).toFloat() * waveAmplitude * envelope2)

                    drawLine(
                        color = baseColor.copy(alpha = alpha),
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                        strokeWidth = (2.5f - waveIdx * 0.3f).coerceAtLeast(1f),
                        cap = StrokeCap.Round
                    )
                }
            }
        } else {
            // Draw a clean steady rest-line representing passive state
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.3f),
                start = Offset(20f, centerY),
                end = Offset(width - 20f, centerY),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
    }
}
