package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InvenseLogo(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    Box(
        modifier = modifier.size(size)
    ) {
        val copperColor = Color(0xFFC59F74)
        val tealColor = Color(0xFF2D6F6B)
        val centerLightColor = Color(0xFFFFF6E0)
        
        Canvas(modifier = Modifier.size(size)) {
            val width = this.size.width
            val height = this.size.height
            val center = Offset(width / 2f, height / 2f)
            val outerRadius = width * 0.45f
            val baseRadius = width * 0.38f
            val innerSwirlRadius = width * 0.32f
            
            // 1. Draw the outer bronze/gold gear notches (12 teeth)
            val teethCount = 12
            val toothWidthAngle = 15f // degrees
            for (i in 0 until teethCount) {
                val startAngleDeg = (360f / teethCount) * i
                rotate(degrees = startAngleDeg, pivot = center) {
                    val path = Path().apply {
                        val angleRad1 = Math.toRadians(-toothWidthAngle.toDouble())
                        val angleRad2 = Math.toRadians(toothWidthAngle.toDouble())
                        
                        moveTo(
                            (center.x + baseRadius * cos(angleRad1)).toFloat(),
                            (center.y + baseRadius * sin(angleRad1)).toFloat()
                        )
                        lineTo(
                            (center.x + outerRadius * cos(angleRad1)).toFloat(),
                            (center.y + outerRadius * sin(angleRad1)).toFloat()
                        )
                        lineTo(
                            (center.x + outerRadius * cos(angleRad2)).toFloat(),
                            (center.y + outerRadius * sin(angleRad2)).toFloat()
                        )
                        lineTo(
                            (center.x + baseRadius * cos(angleRad2)).toFloat(),
                            (center.y + baseRadius * sin(angleRad2)).toFloat()
                        )
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE5C199), Color(0xFF9E774F)),
                            center = center,
                            radius = outerRadius
                        )
                    )
                }
            }
            
            // 2. Draw the base bronze circular gear ring
            drawCircle(
                color = copperColor,
                radius = baseRadius,
                center = center,
                style = Stroke(width = width * 0.05f)
            )
            
            // Draw secondary dark gap ring inside gear border for contrast depth
            drawCircle(
                color = Color(0xFF141615),
                radius = baseRadius - (width * 0.03f),
                center = center,
                style = Stroke(width = width * 0.02f)
            )
            
            // 3. Draw premium swirling metallic curves/blades (overlapping fan swirl)
            val bladeCount = 6
            for (j in 0 until bladeCount) {
                val bladeAngleDeg = (360f / bladeCount) * j
                rotate(degrees = bladeAngleDeg + 12f, pivot = center) {
                    val swirlPath = Path().apply {
                        // Sweep spiraling teal ribbon path
                        val startR = width * 0.08f
                        val endR = innerSwirlRadius
                        
                        moveTo(center.x, center.y - startR)
                        // Quadratic bezier spiral
                        cubicTo(
                            center.x + (width * 0.15f), center.y - (width * 0.05f),
                            center.x + (width * 0.25f), center.y - (width * 0.28f),
                            center.x + (width * 0.08f), center.y - endR
                        )
                        lineTo(center.x - (width * 0.02f), center.y - endR)
                        cubicTo(
                            center.x + (width * 0.18f), center.y - (width * 0.25f),
                            center.x + (width * 0.10f), center.y - (width * 0.05f),
                            center.x, center.y - startR
                        )
                        close()
                    }
                    
                    val gradient = Brush.linearGradient(
                        colors = if (j % 2 == 0) {
                            listOf(tealColor, Color(0xFF5AB6AC))
                        } else {
                            listOf(copperColor, Color(0xFFFFF6E0))
                        },
                        start = Offset(center.x, center.y - (width * 0.1f)),
                        end = Offset(center.x + (width * 0.2f), center.y - innerSwirlRadius)
                    )
                    
                    drawPath(
                        path = swirlPath,
                        brush = gradient
                    )
                }
            }
            
            // 4. Draw central core shining spot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(centerLightColor, Color(0xFF947D5E)),
                    center = center,
                    radius = width * 0.07f
                ),
                radius = width * 0.06f,
                center = center
            )
            
            // Core central dot
            drawCircle(
                color = centerLightColor,
                radius = width * 0.025f,
                center = center
            )
        }
    }
}
