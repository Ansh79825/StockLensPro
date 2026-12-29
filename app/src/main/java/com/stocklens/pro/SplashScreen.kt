package com.stocklens.pro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stocklens.pro.core.designsystem.StockLensUi
import kotlinx.coroutines.delay

@Composable
fun StockLensSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val c = StockLensUi.colors
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        scale.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        delay(1250L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF06090F),
                            c.background,
                            Color(0xFF0A141D)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .scale(scale.value)
                    .alpha(alpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Brand Mark Canvas (bars + trendline)
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0E1624))
                        .border(1.dp, c.primary.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val w = size.width
                        val h = size.height
                        val barColor = Color(0xFF10B981)
                        val barW = w * 0.14f
                        val heights = listOf(0.28f, 0.48f, 0.66f, 0.86f)
                        heights.forEachIndexed { idx, frac ->
                            val x = w * (0.08f + idx * 0.23f)
                            val bh = h * frac
                            drawRoundRect(
                                color = if (idx == 3) Color(0xFF38BDF8) else barColor,
                                topLeft = Offset(x, h - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                        val linePath = Path().apply {
                            moveTo(w * 0.08f, h * 0.60f)
                            lineTo(w * 0.36f, h * 0.38f)
                            lineTo(w * 0.60f, h * 0.47f)
                            lineTo(w * 0.90f, h * 0.10f)
                        }
                        drawPath(
                            path = linePath,
                            color = Color(0xFFF8FAFC),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "StockLens Pro",
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF1F5F9),
                    letterSpacing = (-0.5).sp
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "STOCK MARKET INTELLIGENCE PLATFORM",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primary,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "NSE · BSE · Research · Screener · Analytics",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF8E9DB5)
                )
            }

            // Bottom Creator Credit
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp)
                    .alpha(alpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Created by",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6B7C93),
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Ansh Gupta",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFF1F5F9),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}
