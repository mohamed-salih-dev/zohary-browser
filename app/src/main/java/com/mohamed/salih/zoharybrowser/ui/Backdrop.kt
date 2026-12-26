package com.mohamed.salih.zoharybrowser.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Every screen background goes through here, in both themes.
 *
 * If a drawable named [BackdropKind.assetName] exists in res/drawable it is drawn instead of the
 * generated art, so a real image can be dropped in without touching any layout code.
 */
enum class BackdropKind(val assetName: String) {
    NEBULA("bg_splash"),
    EARTH("bg_onboarding"),
    CITY("bg_home"),
    AURORA("bg_about")
}

/** Set when the previous launch crashed, so the generated art is skipped and the app still runs. */
object SafeMode {
    @Volatile
    var enabled: Boolean = false
}

@Composable
fun Backdrop(
    kind: BackdropKind,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val ctx = LocalContext.current
    val light = Zc.light
    val resId = remember(kind) {
        ctx.resources.getIdentifier(kind.assetName, "drawable", ctx.packageName)
    }
    Box(modifier.fillMaxSize().clipToBounds()) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                if (size.width < 2f || size.height < 2f) return@Canvas
                if (SafeMode.enabled) {
                    drawRect(flatGradient(light))
                    return@Canvas
                }
                try {
                    when (kind) {
                        BackdropKind.NEBULA -> drawNebula(0f, light)
                        BackdropKind.EARTH -> drawNebula(0.35f, light)
                        BackdropKind.CITY -> drawCity(light)
                        BackdropKind.AURORA -> drawAurora(light)
                    }
                } catch (t: Throwable) {
                    drawRect(flatGradient(light))
                }
            }
        }
        content()
    }
}

private fun flatGradient(light: Boolean): Brush = if (light) {
    Brush.verticalGradient(listOf(Color(0xFFFDFCFF), Color(0xFFF1EDFF), Color(0xFFF7F5FF)))
} else {
    Brush.verticalGradient(listOf(Color(0xFF07031F), Color(0xFF0B0633), Color(0xFF03040F)))
}

/* ---------------------------------------------------------------- helpers */

private fun DrawScope.stars(count: Int, seed: Int, topBand: Float, maxAlpha: Float, light: Boolean) {
    val rnd = Random(seed)
    val tint = if (light) Color(0xFF8B7BB8) else Color.White
    val cap = if (light) minOf(maxAlpha, 0.28f) else maxAlpha
    repeat(count) {
        val x = rnd.nextFloat() * size.width
        val y = rnd.nextFloat() * size.height * topBand
        val r = 0.7f + rnd.nextFloat() * 1.6f
        val a = 0.10f + rnd.nextFloat() * (cap - 0.10f)
        drawCircle(tint.copy(alpha = a), radius = r, center = Offset(x, y))
    }
    if (light) return
    repeat(9) {
        val x = rnd.nextFloat() * size.width
        val y = rnd.nextFloat() * size.height * topBand * 0.8f
        drawCircle(
            Brush.radialGradient(listOf(Color(0x99BFE9FF), Color.Transparent), center = Offset(x, y), radius = 26f),
            radius = 26f,
            center = Offset(x, y)
        )
        drawCircle(Color.White, radius = 1.7f, center = Offset(x, y))
    }
}

private fun DrawScope.softBlob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
}

/* ---------------------------------------------------------------- nebula */

private fun DrawScope.drawNebula(earthFrom: Float, light: Boolean) {
    drawRect(
        if (light) {
            Brush.verticalGradient(
                0f to Color(0xFFFDFCFF),
                0.35f to Color(0xFFF0EBFF),
                0.72f to Color(0xFFF6F2FF),
                1f to Color(0xFFEFEAFA)
            )
        } else {
            Brush.verticalGradient(
                0f to Color(0xFF07031F),
                0.35f to Color(0xFF0B0633),
                0.7f to Color(0xFF07051F),
                1f to Color(0xFF03040F)
            )
        }
    )
    val purple = if (light) Color(0xFF9B6BFF) else Color(0xFF7B2FF7)
    val blue = if (light) Color(0xFF6E8BFF) else Color(0xFF1E3FFF)
    softBlob(size.width * 0.92f, size.height * 0.05f, size.width * 0.95f, purple, if (light) 0.26f else 0.55f)
    softBlob(size.width * 0.05f, size.height * 0.32f, size.width * 0.75f, blue, if (light) 0.16f else 0.32f)
    softBlob(size.width * 0.55f, size.height * 0.55f, size.width * 0.9f, purple, if (light) 0.12f else 0.22f)

    val ribbon = Path().apply {
        moveTo(-size.width * 0.1f, size.height * 0.30f)
        cubicTo(
            size.width * 0.28f, size.height * 0.02f,
            size.width * 0.62f, size.height * 0.22f,
            size.width * 1.1f, size.height * -0.02f
        )
    }
    drawPath(
        ribbon,
        Brush.linearGradient(
            if (light) listOf(Color.Transparent, Color(0x559B6BFF), Color(0x4466C8E8), Color.Transparent)
            else listOf(Color.Transparent, Color(0x66B06BFF), Color(0x5540E0FF), Color.Transparent),
            start = Offset(0f, size.height * 0.3f),
            end = Offset(size.width, 0f)
        ),
        style = Stroke(width = size.width * 0.10f, cap = StrokeCap.Round)
    )

    stars(150, 7, topBand = if (earthFrom > 0f) earthFrom else 0.85f, maxAlpha = 0.9f, light = light)

    if (earthFrom > 0f) drawEarth(earthFrom, light)
}

private fun DrawScope.drawEarth(topFraction: Float, light: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * (1.02f + topFraction * 0.1f)
    val r = size.width * 0.78f

    drawCircle(
        Brush.radialGradient(
            if (light) listOf(Color(0x558FD8FF), Color(0x22307BFF), Color.Transparent)
            else listOf(Color(0x8840C8FF), Color(0x332B7BFF), Color.Transparent),
            center = Offset(cx, cy - r * 0.92f),
            radius = r * 0.85f
        ),
        radius = r * 0.85f,
        center = Offset(cx, cy - r * 0.92f)
    )

    drawCircle(
        Brush.radialGradient(
            colors = if (light) {
                listOf(Color(0xFFBBD9FF), Color(0xFF9CC0F5), Color(0xFF7FA8E8), Color(0xFF6B93D6))
            } else {
                listOf(Color(0xFF2E6BD6), Color(0xFF123A82), Color(0xFF08183C), Color(0xFF040A20))
            },
            center = Offset(cx, cy - r * 0.75f),
            radius = r * 1.15f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    drawCircle(
        brush = Brush.verticalGradient(
            0f to Color(0x00000000),
            0.12f to Color(0x00FFFFFF),
            0.2f to Color(if (light) 0xFFFFFFFF.toInt() else 0xCC9BE8FF.toInt()),
            0.26f to Color(0x00000000)
        ),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = r * 0.02f)
    )

    val rnd = Random(21)
    repeat(16) {
        val ang = rnd.nextFloat() * (PI.toFloat() * 2f)
        val dist = rnd.nextFloat() * r * 0.85f
        val x = cx + cos(ang) * dist
        val y = cy + sin(ang) * dist
        if (y < cy - r * 0.15f) return@repeat
        val rr = r * (0.05f + rnd.nextFloat() * 0.12f)
        drawCircle(
            (if (light) Color(0xFF7FC9A8) else Color(0xFF2F7A5C)).copy(alpha = 0.18f + rnd.nextFloat() * 0.15f),
            radius = rr,
            center = Offset(x, y)
        )
    }

    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.55f to Color(0x14000000),
            1f to Color(if (light) 0x33000000 else 0x99000000)
        ),
        topLeft = Offset(0f, cy - r * 0.2f),
        size = Size(size.width, size.height - (cy - r * 0.2f))
    )
}

/* ---------------------------------------------------------------- city */

private fun DrawScope.drawCity(light: Boolean) {
    drawRect(
        if (light) {
            Brush.verticalGradient(
                0f to Color(0xFFFBF9FF),
                0.30f to Color(0xFFF0E9FF),
                0.55f to Color(0xFFE9E2FB),
                0.78f to Color(0xFFF2EDFD),
                1f to Color(0xFFFDFBFF)
            )
        } else {
            Brush.verticalGradient(
                0f to Color(0xFF0A0526),
                0.30f to Color(0xFF160A3C),
                0.55f to Color(0xFF23104A),
                0.78f to Color(0xFF120A2E),
                1f to Color(0xFF080516)
            )
        }
    )
    softBlob(size.width * 0.5f, size.height * 0.12f, size.width * 0.95f, if (light) Color(0xFF9B6BFF) else Color(0xFF6B2BE0), if (light) 0.22f else 0.5f)
    softBlob(size.width * 0.85f, size.height * 0.42f, size.width * 0.6f, if (light) Color(0xFF6E8BFF) else Color(0xFF3B1BB5), if (light) 0.14f else 0.28f)
    stars(90, 33, topBand = 0.42f, maxAlpha = 0.75f, light = light)

    val horizon = size.height * 0.72f

    val far = Path().apply {
        moveTo(0f, horizon)
        lineTo(size.width * 0.08f, horizon - size.height * 0.07f)
        lineTo(size.width * 0.16f, horizon - size.height * 0.02f)
        lineTo(size.width * 0.26f, horizon - size.height * 0.10f)
        lineTo(size.width * 0.36f, horizon - size.height * 0.03f)
        lineTo(size.width * 0.47f, horizon - size.height * 0.11f)
        lineTo(size.width * 0.58f, horizon - size.height * 0.04f)
        lineTo(size.width * 0.70f, horizon - size.height * 0.12f)
        lineTo(size.width * 0.82f, horizon - size.height * 0.03f)
        lineTo(size.width * 0.93f, horizon - size.height * 0.09f)
        lineTo(size.width, horizon - size.height * 0.02f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(
        far,
        if (light) Brush.verticalGradient(listOf(Color(0xFFEDE7FB), Color(0xFFE0D8F5)))
        else Brush.verticalGradient(listOf(Color(0xFF2A1352), Color(0xFF150A32)))
    )

    val rnd = Random(11)
    var x = -10f
    val buildings = Path()
    val windows = mutableListOf<Triple<Float, Float, Float>>()
    while (x < size.width + 20f) {
        val w = size.width * (0.035f + rnd.nextFloat() * 0.05f)
        val h = size.height * (0.035f + rnd.nextFloat() * 0.12f)
        val top = horizon + size.height * 0.02f - h
        buildings.addRect(Rect(x, top, x + w, size.height))
        var wy = top + 6f
        while (wy < horizon + size.height * 0.03f) {
            var wx = x + 4f
            while (wx < x + w - 4f) {
                if (rnd.nextFloat() > 0.55f) {
                    windows.add(Triple(wx, wy, if (rnd.nextFloat() > 0.35f) 1f else 0f))
                }
                wx += 6f
            }
            wy += 8f
        }
        x += w + size.width * 0.008f
    }
    drawPath(buildings, if (light) Color(0xFFD3C9EE) else Color(0xFF080418))
    windows.forEach { (wx, wy, warm) ->
        drawRect(
            if (light) {
                if (warm > 0.5f) Color(0xFFFFD9A0).copy(alpha = 0.55f) else Color(0xFFB9C8F0).copy(alpha = 0.55f)
            } else {
                if (warm > 0.5f) Color(0xFFFFC46B).copy(alpha = 0.9f) else Color(0xFF8FE4FF).copy(alpha = 0.7f)
            },
            topLeft = Offset(wx, wy),
            size = Size(2.2f, 2.6f)
        )
    }

    val waterTop = size.height * 0.90f
    drawRect(
        if (light) Brush.verticalGradient(listOf(Color(0xFFF2EEFC), Color(0xFFEAE4F8), Color(0xFFF7F4FE)))
        else Brush.verticalGradient(listOf(Color(0xFF1B0F3E), Color(0xFF0E0A28), Color(0xFF070517))),
        topLeft = Offset(0f, waterTop),
        size = Size(size.width, size.height - waterTop)
    )
    val rnd2 = Random(5)
    repeat(70) {
        val lx = rnd2.nextFloat() * size.width
        val ly = waterTop + rnd2.nextFloat() * (size.height - waterTop)
        val len = 6f + rnd2.nextFloat() * 34f
        val warm = rnd2.nextFloat() > 0.45f
        drawLine(
            if (light) {
                if (warm) Color(0x66E8A23C) else Color(0x55489BC0)
            } else {
                if (warm) Color(0x66FFC978) else Color(0x5533D6FF)
            },
            start = Offset(lx, ly),
            end = Offset(lx, ly + len),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }
}

/* ---------------------------------------------------------------- aurora */

private fun DrawScope.drawAurora(light: Boolean) {
    drawRect(
        if (light) {
            Brush.verticalGradient(0f to Color(0xFFFFFFFF), 0.45f to Color(0xFFF3EDFF), 1f to Color(0xFFF9F6FF))
        } else {
            Brush.verticalGradient(0f to Color(0xFF0B0830), 0.45f to Color(0xFF120A38), 1f to Color(0xFF08061C))
        }
    )
    softBlob(size.width * 0.2f, size.height * 0.18f, size.width * 0.8f, if (light) Color(0xFF9B6BFF) else Color(0xFF5B1BD6), if (light) 0.20f else 0.5f)
    softBlob(size.width * 0.85f, size.height * 0.3f, size.width * 0.7f, if (light) Color(0xFF6E8BFF) else Color(0xFF2A3BFF), if (light) 0.14f else 0.35f)
    stars(60, 99, topBand = 0.55f, maxAlpha = 0.7f, light = light)

    val ribbons = listOf(
        Triple(0.10f, 0.42f, 0.55f),
        Triple(0.30f, 0.62f, 0.35f),
        Triple(0.02f, 0.75f, 0.25f)
    )
    ribbons.forEachIndexed { i, (y0, y1, alpha) ->
        val a = if (light) alpha * 0.45f else alpha
        val p = Path().apply {
            moveTo(-size.width * 0.05f, size.height * y0)
            cubicTo(
                size.width * 0.3f, size.height * (y0 - 0.18f),
                size.width * 0.6f, size.height * (y1 + 0.12f),
                size.width * 1.05f, size.height * y1
            )
        }
        drawPath(
            p,
            Brush.linearGradient(
                listOf(
                    Color.Transparent,
                    Color(0xFF9B4DFF).copy(alpha = a),
                    Color(0xFF35D6F5).copy(alpha = a * 0.6f),
                    Color.Transparent
                ),
                start = Offset(0f, size.height * y0),
                end = Offset(size.width, size.height * y1)
            ),
            style = Stroke(width = size.height * (0.045f - i * 0.01f), cap = StrokeCap.Round)
        )
    }
}
