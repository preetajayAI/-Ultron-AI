package com.ultron.ai.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ultron.ai.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun Reactor(size: Dp, active: Boolean, level: Float, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "reactor")
    val angle by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(if (active) 2500 else 9000, easing = LinearEasing)), label = "angle"
    )
    val pulse by transition.animateFloat(
        0.85f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse"
    )
    val voice by animateFloatAsState(level, label = "voice")

    Box(
        Modifier.size(size).clip(CircleShape).clickable(onClickLabel = "Speak", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val glow = (0.55f * pulse + 0.4f * voice).coerceAtMost(1f)
            drawCircle(Brush.radialGradient(listOf(UltronRed.copy(alpha = glow), Color.Transparent), radius = r), r)

            fun arcs(fraction: Float, width: Float, count: Int, sweep: Float, rotation: Float) {
                val radius = r * fraction
                val topLeft = Offset(center.x - radius, center.y - radius)
                val box = Size(radius * 2, radius * 2)
                repeat(count) {
                    drawArc(
                        UltronRed, rotation + it * 360f / count, sweep, false, topLeft, box,
                        style = Stroke(width, cap = StrokeCap.Round)
                    )
                }
            }
            arcs(0.92f, 3.dp.toPx(), 3, 80f, angle)
            arcs(0.78f, 6.dp.toPx(), 8, 24f, -angle * 1.5f)
            arcs(0.64f, 2.dp.toPx(), 2, 150f, angle * 2)
            drawCircle(UltronDeepRed, r * (0.42f + 0.1f * voice))
            drawCircle(UltronRed, r * (0.42f + 0.1f * voice), style = Stroke(2.dp.toPx()))
        }
        Icon(painterResource(R.drawable.ic_mic), "Microphone", Modifier.size(size / 4), tint = Color.White)
    }
}

@Composable
fun Waveform(level: Float) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(700, easing = LinearEasing)), label = "phase"
    )
    Canvas(Modifier.fillMaxWidth().height(32.dp)) {
        val bars = 32
        val step = size.width / bars
        repeat(bars) {
            val h = size.height * (0.12f + level * abs(sin(phase + it * 0.55f)) * 0.88f)
            val x = step * it + step / 2
            drawLine(
                UltronRed, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2),
                strokeWidth = step * 0.45f, cap = StrokeCap.Round
            )
        }
    }
}
