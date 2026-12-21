package com.chucky795.archangelmichael

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MichaelState(val label: String) { IDLE("At Peace"), LISTENING("Listening…"), THINKING("Thinking…"), SPEAKING("Speaking…") }

val NavyDeep = Color(0xFF080C1A)
val Navy = Color(0xFF10172D)
val NavyCard = Color(0xFF17203D)
val Gold = Color(0xFFE6B95C)
val GoldLight = Color(0xFFF8DC94)
val Ivory = Color(0xFFF5F2EA)

/** Animated golden-winged Archangel Michael avatar drawn on a Compose Canvas. */
@Composable
fun MichaelAvatar(state: MichaelState, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "michael")
    val flap by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "flap")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "drift")
    val haloSpin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart), label = "halo")
    Canvas(modifier) { drawMichael(state, flap, pulse, drift, haloSpin) }
}

private fun DrawScope.drawMichael(state: MichaelState, flap: Float, pulse: Float, drift: Float, haloSpin: Float) {
    val w = size.width
    val h = size.height
    val u = minOf(w, h)
    val cx = w / 2f
    val cy = h * 0.54f

    // Animation parameters per state
    val flapAmp = when (state) { MichaelState.IDLE -> 0.06f; MichaelState.LISTENING -> 0.10f; MichaelState.THINKING -> 0.07f; MichaelState.SPEAKING -> 0.15f }
    val flapSpeed = when (state) { MichaelState.SPEAKING -> 2f; MichaelState.LISTENING -> 1.5f; else -> 1f }
    val wingAngle = sin(flap * flapSpeed * 2f * PI.toFloat()) * flapAmp * 60f // degrees
    val pulseAmp = when (state) { MichaelState.IDLE -> 0.05f; MichaelState.LISTENING -> 0.12f; MichaelState.THINKING -> 0.08f; MichaelState.SPEAKING -> 0.18f }
    val aura = 1f + sin(pulse * 2f * PI.toFloat()) * pulseAmp
    val auraColor = when (state) {
        MichaelState.LISTENING -> Color(0xFF9FD8FF)
        MichaelState.THINKING -> GoldLight
        MichaelState.SPEAKING -> Color(0xFFFFE7A3)
        MichaelState.IDLE -> Gold
    }

    // Aura glow
    drawCircle(
        brush = Brush.radialGradient(
            listOf(auraColor.copy(alpha = 0.38f), Gold.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(cx, cy), radius = u * 0.55f * aura
        ),
        radius = u * 0.55f * aura, center = Offset(cx, cy)
    )
    // Reactive rings while listening / speaking
    if (state == MichaelState.LISTENING || state == MichaelState.SPEAKING) {
        for (k in 0..2) {
            val ph = (pulse + k / 3f) % 1f
            drawCircle(
                color = auraColor.copy(alpha = (1f - ph) * 0.45f),
                radius = u * (0.30f + ph * 0.24f), center = Offset(cx, cy),
                style = Stroke(width = u * 0.006f)
            )
        }
    }

    // Wings (mirrored)
    for (side in listOf(-1f, 1f)) {
        rotate(degrees = side * -wingAngle, pivot = Offset(cx + side * u * 0.08f, cy - u * 0.02f)) {
            scale(scaleX = side, scaleY = 1f, pivot = Offset(cx, cy)) {
                drawWing(cx, cy, u, auraColor)
            }
        }
    }

    // Robe / body
    val body = Path().apply {
        moveTo(cx - u * 0.07f, cy - u * 0.06f)
        cubicTo(cx - u * 0.16f, cy + u * 0.06f, cx - u * 0.20f, cy + u * 0.30f, cx - u * 0.17f, cy + u * 0.40f)
        lineTo(cx + u * 0.17f, cy + u * 0.40f)
        cubicTo(cx + u * 0.20f, cy + u * 0.30f, cx + u * 0.16f, cy + u * 0.06f, cx + u * 0.07f, cy - u * 0.06f)
        close()
    }
    drawPath(body, Brush.verticalGradient(listOf(Ivory, Color(0xFFD9D2BF)), startY = cy - u * 0.06f, endY = cy + u * 0.40f))
    // Gold sash
    val sash = Path().apply {
        moveTo(cx - u * 0.06f, cy - u * 0.05f)
        lineTo(cx + u * 0.10f, cy + u * 0.26f)
        lineTo(cx + u * 0.05f, cy + u * 0.28f)
        lineTo(cx - u * 0.10f, cy - u * 0.03f)
        close()
    }
    drawPath(sash, Gold)
    // Shield emblem on chest
    val sh = Path().apply {
        moveTo(cx, cy + u * 0.08f)
        lineTo(cx + u * 0.05f, cy + u * 0.10f)
        lineTo(cx + u * 0.045f, cy + u * 0.17f)
        quadraticTo(cx, cy + u * 0.22f, cx - u * 0.045f, cy + u * 0.17f)
        lineTo(cx - u * 0.05f, cy + u * 0.10f)
        close()
    }
    drawPath(sh, Navy)
    drawPath(sh, Gold, style = Stroke(u * 0.006f))
    drawLine(GoldLight, Offset(cx, cy + u * 0.10f), Offset(cx, cy + u * 0.19f), u * 0.006f, StrokeCap.Round)
    drawLine(GoldLight, Offset(cx - u * 0.025f, cy + u * 0.13f), Offset(cx + u * 0.025f, cy + u * 0.13f), u * 0.006f, StrokeCap.Round)

    // Head
    val headC = Offset(cx, cy - u * 0.14f)
    drawCircle(Brush.radialGradient(listOf(GoldLight.copy(alpha = 0.9f), Gold.copy(alpha = 0.0f)), headC, u * 0.13f), u * 0.13f, headC)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6DC), Color(0xFFE9C98A)), headC - Offset(u * 0.02f, u * 0.02f), u * 0.09f), u * 0.065f, headC)

    // Halo ring (tilted ellipse with rotating sparkle)
    val haloC = Offset(cx, cy - u * 0.25f)
    drawOval(
        brush = Brush.horizontalGradient(listOf(Gold, GoldLight, Gold)),
        topLeft = Offset(haloC.x - u * 0.10f, haloC.y - u * 0.03f), size = Size(u * 0.20f, u * 0.06f),
        style = Stroke(u * 0.012f)
    )
    drawOval(
        color = GoldLight.copy(alpha = 0.35f + 0.25f * sin(pulse * 2f * PI.toFloat()).let { (it + 1f) / 2f }),
        topLeft = Offset(haloC.x - u * 0.115f, haloC.y - u * 0.04f), size = Size(u * 0.23f, u * 0.08f),
        style = Stroke(u * 0.02f)
    )
    val sparkA = haloSpin * PI.toFloat() / 180f
    drawCircle(Color.White.copy(alpha = 0.9f), u * 0.008f, Offset(haloC.x + cos(sparkA) * u * 0.10f, haloC.y + sin(sparkA) * u * 0.03f))

    // Floating golden light motes
    val motes = 18
    for (i in 0 until motes) {
        val seed = i * 0.61803f
        val x = cx + (((seed * 7.3f) % 1f) - 0.5f) * u * 0.95f + sin((drift + seed) * 2f * PI.toFloat()) * u * 0.02f
        val yBase = ((seed * 3.7f + drift) % 1f)
        val y = h * (1.02f - yBase * 1.04f)
        val tw = ((sin((drift * 3f + seed) * 2f * PI.toFloat()) + 1f) / 2f)
        val r = u * (0.004f + 0.006f * ((seed * 5f) % 1f))
        drawCircle(GoldLight.copy(alpha = 0.25f + 0.6f * tw), r * 2.2f, Offset(x, y))
        drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.5f + 0.5f * tw), r, Offset(x, y))
    }
}

/** Draws the right wing in local coordinates; mirrored for the left by the caller. */
private fun DrawScope.drawWing(cx: Float, cy: Float, u: Float, glow: Color) {
    val root = Offset(cx + u * 0.05f, cy - u * 0.04f)
    val wing = Path().apply {
        moveTo(root.x, root.y)
        cubicTo(cx + u * 0.18f, cy - u * 0.30f, cx + u * 0.36f, cy - u * 0.36f, cx + u * 0.48f, cy - u * 0.26f)
        cubicTo(cx + u * 0.44f, cy - u * 0.16f, cx + u * 0.46f, cy - u * 0.06f, cx + u * 0.40f, cy + u * 0.02f)
        cubicTo(cx + u * 0.38f, cy + u * 0.12f, cx + u * 0.32f, cy + u * 0.20f, cx + u * 0.24f, cy + u * 0.24f)
        cubicTo(cx + u * 0.18f, cy + u * 0.14f, cx + u * 0.10f, cy + u * 0.06f, root.x, root.y + u * 0.06f)
        close()
    }
    drawPath(wing, Brush.linearGradient(listOf(glow.copy(alpha = 0.55f), GoldLight, Gold, Color(0xFFB8862E)), start = root, end = Offset(cx + u * 0.48f, cy - u * 0.1f)))
    drawPath(wing, GoldLight.copy(alpha = 0.8f), style = Stroke(u * 0.005f))
    // Feather layers
    val feather = Color(0xFF8A6420).copy(alpha = 0.55f)
    for (i in 0..5) {
        val f = i / 5f
        val sx = cx + u * (0.12f + 0.30f * f)
        val sy = cy - u * (0.22f - 0.02f * f) + u * 0.10f * f
        val ex = cx + u * (0.10f + 0.30f * f)
        val ey = cy + u * (0.02f + 0.20f * f)
        drawLine(feather, Offset(sx, sy), Offset(ex, ey), u * 0.005f, StrokeCap.Round)
    }
    // Upper feather tips
    for (i in 0..4) {
        val f = i / 4f
        drawLine(
            GoldLight.copy(alpha = 0.6f),
            Offset(cx + u * (0.16f + 0.28f * f), cy - u * (0.27f + 0.02f * (1 - f))),
            Offset(cx + u * (0.20f + 0.26f * f), cy - u * (0.18f - 0.02f * f)),
            u * 0.004f, StrokeCap.Round
        )
    }
}
