package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    autoAdvance: Boolean,
    onStart: () -> Unit,
    onSkip: () -> Unit
) {
    LaunchedEffect(autoAdvance) {
        if (autoAdvance) {
            delay(1700)
            onSkip()
        }
    }
    Backdrop(BackdropKind.EARTH) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(22.dp))
                ZoharyMark(size = 128.dp)
                Spacer(Modifier.height(14.dp))
                Text("Zohary", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.k230), style = MaterialTheme.typography.headlineMedium, color = Zc.text)
                Text("Zohary", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.k189),
                    style = MaterialTheme.typography.titleLarge,
                    color = Zc.text
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.k282),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zc.textDim,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
            }
            // pinned block: always fully on screen, never under the content above
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
            ) {
                Dots(count = 3, active = 0)
                Spacer(Modifier.height(16.dp))
                GradientButton(stringResource(R.string.k041), Modifier.fillMaxWidth()) { onStart() }
                Spacer(Modifier.height(10.dp))
                OutlineButton(stringResource(R.string.k140), Modifier.fillMaxWidth()) { onSkip() }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.k146),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private data class Feature(val title: Int, val body: Int, val icon: Int, val accent: Int)

private val features = listOf(
    Feature(R.string.k177, R.string.k147, com.mohamed.salih.zoharybrowser.R.drawable.ic_bolt, 0),
    Feature(R.string.k168, R.string.k167, com.mohamed.salih.zoharybrowser.R.drawable.ic_shield, 1),
    Feature(R.string.k149, R.string.k279, com.mohamed.salih.zoharybrowser.R.drawable.ic_star, 2)
)

@Composable
private fun accentOf(kind: Int): Color = when (kind) {
    0 -> Zc.cyan
    1 -> Zc.mint
    else -> Zc.gold
}

/**
 * The three cards are laid out at their natural height, so they can never run under the
 * controls or the button. Only the illustration gives up space when the screen is short;
 * the button stays pinned at the bottom with its own gap.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState(pageCount = { features.size })
    val scope = rememberCoroutineScope()

    fun goNext() {
        if (pager.currentPage == features.lastIndex) onFinish()
        else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
    }

    Backdrop(BackdropKind.EARTH) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
                    .clipToBounds()
            ) {
                Canvas(Modifier.fillMaxSize()) { drawRocket() }
            }
            // one card per page, swiped or paged: the pager is the only source of truth for
            // which card is on screen, so the dots and the arrow can never disagree with it
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.30f),
                pageSpacing = 12.dp
            ) { i ->
                val f = features[i]
                FeatureCard(
                    icon = androidx.compose.ui.graphics.vector.ImageVector.vectorResource(f.icon),
                    color = accentOf(f.accent),
                    title = stringResource(f.title),
                    body = stringResource(f.body),
                    modifier = Modifier.padding(horizontal = 22.dp),
                    highlighted = true,
                    onClick = null
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dots(
                        count = features.size,
                        active = pager.currentPage,
                        onPick = { i -> scope.launch { pager.animateScrollToPage(i) } }
                    )
                    Spacer(Modifier.weight(1f))
                    // the arrow moves forward and finishes on the last card
                    CircleIconButton(Zi.ChevronRight, size = 46.dp) { goNext() }
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = if (pager.currentPage == features.lastIndex) stringResource(R.string.k042) else stringResource(R.string.k074),
                    modifier = Modifier.fillMaxWidth()
                ) { goNext() }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/** Stylised rocket + exhaust, standing in for the 3D render in the reference. */
private fun DrawScope.drawRocket() {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.52f
    val scale = minOf(w, h)

    // engine glow
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0x99FF9A3C), Color(0x33FF5E3A), Color.Transparent),
            center = Offset(cx, cy + scale * 0.30f),
            radius = scale * 0.30f
        ),
        radius = scale * 0.30f,
        center = Offset(cx, cy + scale * 0.30f)
    )

    rotate(degrees = -14f, pivot = Offset(cx, cy)) {
        // flame
        val flame = Path().apply {
            moveTo(cx - scale * 0.055f, cy + scale * 0.20f)
            quadraticTo(cx, cy + scale * 0.55f, cx + scale * 0.055f, cy + scale * 0.20f)
            close()
        }
        drawPath(
            flame,
            Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Color(0xFFFFA13C), Color(0x00FF5E3A))),
            style = Stroke(width = 0f)
        )
        drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFF4CC), Color(0xFFFFB347), Color(0x00FF7A00))))

        // fins
        val finL = Path().apply {
            moveTo(cx - scale * 0.055f, cy + scale * 0.02f)
            lineTo(cx - scale * 0.16f, cy + scale * 0.20f)
            lineTo(cx - scale * 0.05f, cy + scale * 0.16f)
            close()
        }
        val finR = Path().apply {
            moveTo(cx + scale * 0.055f, cy + scale * 0.02f)
            lineTo(cx + scale * 0.16f, cy + scale * 0.20f)
            lineTo(cx + scale * 0.05f, cy + scale * 0.16f)
            close()
        }
        val finBrush = Brush.verticalGradient(listOf(Color(0xFF7C4DFF), Color(0xFF3B2A9E)))
        drawPath(finL, finBrush)
        drawPath(finR, finBrush)

        // body
        val body = Path().apply {
            moveTo(cx, cy - scale * 0.34f)
            cubicTo(
                cx + scale * 0.12f, cy - scale * 0.16f,
                cx + scale * 0.075f, cy + scale * 0.14f,
                cx + scale * 0.05f, cy + scale * 0.21f
            )
            lineTo(cx - scale * 0.05f, cy + scale * 0.21f)
            cubicTo(
                cx - scale * 0.075f, cy + scale * 0.14f,
                cx - scale * 0.12f, cy - scale * 0.16f,
                cx, cy - scale * 0.34f
            )
            close()
        }
        drawPath(
            body,
            Brush.linearGradient(
                listOf(Color(0xFF9FB4FF), Color(0xFF4E6BFF), Color(0xFF2A3DA8)),
                start = Offset(cx - scale * 0.1f, cy - scale * 0.3f),
                end = Offset(cx + scale * 0.1f, cy + scale * 0.2f)
            )
        )
        // nose cone
        val nose = Path().apply {
            moveTo(cx, cy - scale * 0.34f)
            lineTo(cx + scale * 0.055f, cy - scale * 0.18f)
            lineTo(cx - scale * 0.055f, cy - scale * 0.18f)
            close()
        }
        drawPath(nose, Brush.verticalGradient(listOf(Color(0xFFE040FB), Color(0xFF8B1FB0))))

        // window
        drawCircle(Color(0xFF0B1030), radius = scale * 0.062f, center = Offset(cx, cy - scale * 0.02f))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF9BF6FF), Color(0xFF1BA3D6)),
                center = Offset(cx - scale * 0.012f, cy - scale * 0.035f),
                radius = scale * 0.055f
            ),
            radius = scale * 0.05f,
            center = Offset(cx, cy - scale * 0.02f)
        )
        drawCircle(
            Color(0xFF6E8BFF),
            radius = scale * 0.062f,
            center = Offset(cx, cy - scale * 0.02f),
            style = Stroke(width = scale * 0.012f)
        )
        // stripe
        drawLine(
            Color(0xFF2A3DA8),
            start = Offset(cx - scale * 0.045f, cy + scale * 0.10f),
            end = Offset(cx + scale * 0.045f, cy + scale * 0.10f),
            strokeWidth = scale * 0.012f,
            cap = StrokeCap.Round
        )
    }
}
