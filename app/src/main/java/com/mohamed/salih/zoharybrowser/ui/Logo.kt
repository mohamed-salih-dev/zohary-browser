package com.mohamed.salih.zoharybrowser.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The Zohary mark: a neon Z drawn as one thick rounded ribbon, wrapped by an orbit ring.
 * Same geometry family as the reference "N" monogram, re-cut so it reads as a Z.
 */
@Composable
fun ZoharyMark(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    ring: Boolean = true,
    glow: Boolean = true
) {
    Canvas(modifier.size(size)) {
        if (this.size.width < 2f || this.size.height < 2f) return@Canvas
        try {
            drawMark(ring = ring, glow = glow)
        } catch (t: Throwable) {
            drawCircle(Color(0xFF8B3DFF), radius = this.size.minDimension / 2f)
        }
    }
}

private fun DrawScope.zPath(): Path {
    val w = size.width
    val h = size.height
    return Path().apply {
        moveTo(w * 0.26f, h * 0.27f)
        lineTo(w * 0.74f, h * 0.27f)
        lineTo(w * 0.26f, h * 0.73f)
        lineTo(w * 0.76f, h * 0.73f)
    }
}

fun DrawScope.drawMark(ring: Boolean = true, glow: Boolean = true) {
    val w = size.width
    val h = size.height
    val path = zPath()
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFFC44BFF), Color(0xFF8B3DFF), Color(0xFF3FB8FF), Color(0xFF5FE8FF)),
        start = Offset(w * 0.1f, h * 0.1f),
        end = Offset(w * 0.9f, h * 0.9f)
    )

    if (glow) {
        // layered wide strokes stand in for a blur
        listOf(0.42f to 0.10f, 0.34f to 0.16f, 0.28f to 0.24f).forEach { (sw, a) ->
            drawPath(
                path,
                Color(0xFF9B4DFF).copy(alpha = a),
                style = Stroke(width = w * sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0x556B2BE0), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.5f, h * 0.5f)
        )
    }

    drawPath(
        path,
        brush,
        style = Stroke(width = w * 0.235f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // inner highlight along the top edge of the ribbon
    drawPath(
        path,
        Brush.linearGradient(
            listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)),
            start = Offset(w * 0.2f, h * 0.2f),
            end = Offset(w * 0.8f, h * 0.8f)
        ),
        style = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    if (ring) {
        rotate(degrees = -18f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            val ringBrush = Brush.linearGradient(
                listOf(Color(0xFF8B3DFF), Color(0xFF35D6F5), Color(0xFFB06BFF)),
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f)
            )
            drawOval(
                brush = ringBrush,
                topLeft = Offset(w * -0.02f, h * 0.31f),
                size = Size(w * 1.04f, h * 0.38f),
                style = Stroke(width = w * 0.035f, cap = StrokeCap.Round)
            )
            drawOval(
                brush = Brush.linearGradient(
                    listOf(Color(0x00FFFFFF), Color(0x55FFFFFF), Color(0x00FFFFFF)),
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.5f)
                ),
                topLeft = Offset(w * -0.02f, h * 0.31f),
                size = Size(w * 1.04f, h * 0.38f),
                style = Stroke(width = w * 0.012f)
            )
        }
    }
}
