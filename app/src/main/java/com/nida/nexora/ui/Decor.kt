package com.nida.nexora.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

private fun DrawScope.sparkle(x: Float, y: Float, r: Float, color: Color) = drawPath(Path().apply {
    moveTo(x, y - r)
    quadraticTo(x, y, x + r, y); quadraticTo(x, y, x, y + r)
    quadraticTo(x, y, x - r, y); quadraticTo(x, y, x, y - r)
    close()
}, color)

@Composable
fun Diamond(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier) { sparkle(size.width / 2, size.height / 2, size.minDimension / 2, color) }
}

@Composable
fun NightSky() = Canvas(Modifier.fillMaxSize()) {
    val glow = Color(0xFFA27CF5)
    drawCircle(glow.copy(alpha = 0.10f), size.width * 0.65f, Offset(0f, 0f))
    drawCircle(glow.copy(alpha = 0.08f), size.width * 0.75f, Offset(size.width, size.height))
    listOf(0.86f to 0.09f, 0.12f to 0.22f, 0.92f to 0.55f, 0.08f to 0.72f, 0.20f to 0.88f).forEach { (x, y) ->
        sparkle(size.width * x, size.height * y, size.width * 0.03f, glow.copy(alpha = 0.45f))
    }
}
