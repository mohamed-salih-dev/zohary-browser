package com.mohamed.salih.zoharybrowser.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext

/** Live site icon from the site's own favicon, with a letter tile as the offline fallback. */
@Composable
fun SiteIcon(
    url: String,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = size * 0.30f,
    fallbackColor: Color = Zc.cardBorder
) {
    val ctx = LocalContext.current
    val host = remember(url) {
        runCatching { java.net.URI(url).host?.removePrefix("www.") ?: url }.getOrElse { url }
    }
    val letter = host.firstOrNull()?.uppercase() ?: "?"
    val model = remember(host) { "https://www.google.com/s2/favicons?domain=$host&sz=128" }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(Color(0xFFF7F8FC)),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(ctx).data(model).crossfade(true).build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size * 0.62f),
            loading = { LetterTile(letter, fallbackColor, size) },
            error = { LetterTile(letter, fallbackColor, size) }
        )
    }
}

@Composable
private fun LetterTile(letter: String, color: Color, size: Dp) {
    Box(
        Modifier
            .size(size * 0.62f)
            .clip(RoundedCornerShape(size * 0.18f))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = Color.White, fontSize = (size.value * 0.30f).sp, fontWeight = FontWeight.Bold)
    }
}
