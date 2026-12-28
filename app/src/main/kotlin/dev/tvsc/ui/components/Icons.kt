package dev.tvsc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.tvsc.ui.theme.Tv

/** Ícones nativos (estilo Material, desenhados com Canvas) conforme docs/02-ux-ui.md. */

@Composable
fun SunIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.accent) {
    Canvas(modifier.size(14.dp)) {
        val c = size.width / 2
        drawCircle(color, radius = c * 0.35f, center = Offset(c, c))
        val rIn = c * 0.55f
        val rOut = c * 0.95f
        for (a in 0 until 4) {
            val ang = a * Math.PI / 2
            drawLine(
                color,
                Offset(c + rIn * Math.cos(ang).toFloat(), c + rIn * Math.sin(ang).toFloat()),
                Offset(c + rOut * Math.cos(ang).toFloat(), c + rOut * Math.sin(ang).toFloat()),
                strokeWidth = c * 0.16f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MoonIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.accent, carve: androidx.compose.ui.graphics.Color = Tv.raised) {
    Canvas(modifier.size(14.dp)) {
        val w = size.width
        drawCircle(color, radius = w * 0.45f, center = Offset(w * 0.5f, w * 0.55f))
        // crescente: recorte com a cor do cartão (o ícone vive sobre surface-raised)
        drawCircle(carve, radius = w * 0.4f, center = Offset(w * 0.68f, w * 0.32f))
    }
}

@Composable
fun ClockIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.accent) {
    Canvas(modifier.size(14.dp)) {
        val w = size.width
        val c = w / 2
        drawCircle(color, radius = c * 0.85f, center = Offset(c, c), style = Stroke(width = c * 0.14f))
        drawLine(color, Offset(c, c), Offset(c, c * 0.45f), strokeWidth = c * 0.14f, cap = StrokeCap.Round)
        drawLine(color, Offset(c, c), Offset(c * 1.4f, c), strokeWidth = c * 0.14f, cap = StrokeCap.Round)
    }
}

@Composable
fun AlertIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.danger) {
    Canvas(modifier.size(14.dp)) {
        val w = size.width
        val c = w / 2
        drawCircle(color, radius = c * 0.85f, center = Offset(c, c), style = Stroke(width = c * 0.14f))
        drawLine(color, Offset(c, c * 0.45f), Offset(c, c * 0.75f), strokeWidth = c * 0.16f, cap = StrokeCap.Round)
        drawCircle(color, radius = c * 0.1f, center = Offset(c, c * 1.05f))
    }
}

@Composable
fun LockIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.accent) {
    Canvas(modifier.size(14.dp)) {
        val w = size.width
        drawArc(color, 180f, 180f, useCenter = false, topLeft = Offset(w * 0.28f, w * 0.1f), size = Size(w * 0.44f, w * 0.5f), style = Stroke(width = w * 0.1f))
        drawRoundRect(color, topLeft = Offset(w * 0.2f, w * 0.45f), size = Size(w * 0.6f, w * 0.45f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, w * 0.08f))
    }
}

@Composable
fun InfoIcon(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Tv.accent) {
    Canvas(modifier.size(14.dp)) {
        val c = size.width / 2
        drawCircle(color, radius = c * 0.85f, center = Offset(c, c), style = Stroke(width = c * 0.14f))
        drawCircle(color, radius = c * 0.1f, center = Offset(c, c * 0.62f))
        drawLine(color, Offset(c, c * 0.9f), Offset(c, c * 1.35f), strokeWidth = c * 0.14f, cap = StrokeCap.Round)
    }
}