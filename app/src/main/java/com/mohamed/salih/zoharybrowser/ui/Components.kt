package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(Zc.primaryGradient)
            .border(1.dp, Color(0x55D9B6FF), RoundedCornerShape(height / 2))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
fun OutlineButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(Zc.card)
            .border(1.dp, Zc.cardBorder, RoundedCornerShape(height / 2))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Zc.text, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge, color = Zc.text)
        }
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = Zc.text,
    background: Color = Zc.card,
    border: Color = Zc.cardBorder,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.54f))
    }
}

/** Soft rounded panel used by cards, rows and sheets. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    fill: Color = Zc.card,
    borderColor: Color = Zc.cardBorder,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(fill)
            .border(1.dp, borderColor, RoundedCornerShape(radius))
    ) { content() }
}

@Composable
fun FeatureCard(
    icon: ImageVector,
    color: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        radius = 24.dp,
        fill = if (highlighted) Zc.panelSoft else Zc.card,
        borderColor = if (highlighted) Zc.purpleLight else Zc.cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon, color, size = 54.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    body,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = Zc.textDim
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        trailing?.invoke()
    }
}

@Composable
fun Dots(
    count: Int,
    active: Int,
    modifier: Modifier = Modifier,
    onPick: ((Int) -> Unit)? = null
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(count) { i ->
            val isActive = i == active
            // the dot is small but the tap target is not: 40dp around each one
            Box(
                Modifier
                    .size(40.dp)
                    .then(if (onPick != null) Modifier.clickable { onPick(i) } else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(if (isActive) 11.dp else 9.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) Zc.primaryGradient else Brush.horizontalGradient(
                                listOf(Zc.cardBorder, Zc.cardBorder)
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            CircleIconButton(Zi.ChevronRight, size = 40.dp, background = Color.Transparent, border = Color.Transparent) { onBack() }
        } else {
            Spacer(Modifier.width(40.dp))
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium
        )
        Box(Modifier.width(40.dp), contentAlignment = Alignment.CenterEnd) { actions() }
    }
}

@Composable
fun EmptyState(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = Zc.textMuted, modifier = Modifier.size(46.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text,
            color = Zc.textMuted,
            textAlign = TextAlign.Center,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Zc.cardBorder)
    )
}

@Composable
fun Label(text: String, color: Color = Zc.textDim, weight: FontWeight = FontWeight.Normal) {
    Text(text, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = color, fontWeight = weight)
}


/** News-style ad card: image, title, one line. Tapping opens the link in the browser. */
@Composable
fun NewsAdCard(
    title: String,
    body: String,
    image: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = modifier
            .width(232.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Zc.card)
            .border(1.dp, Zc.cardBorder, RoundedCornerShape(20.dp))
            .clickable { onClick() }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Zc.purple.copy(alpha = 0.35f), Zc.cyan.copy(alpha = 0.22f))
                    )
                )
        ) {
            if (image.isNotBlank()) {
                coil.compose.AsyncImage(
                    model = coil.request.ImageRequest.Builder(ctx).data(image).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(104.dp)
                )
            }
            Box(
                Modifier
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x99000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(stringResource(R.string.k033), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
        Column(Modifier.padding(12.dp)) {
            Text(
                title,
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    body,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** His own ad slot. Reads from ads.json in the repo, so the text and link change without a rebuild. */
@Composable
fun HouseAdCard(
    title: String,
    body: String,
    cta: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        radius = 20.dp,
        fill = Zc.card,
        borderColor = Color(0x66B06BFF)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Zc.cardTop)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(stringResource(R.string.k033), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = Zc.purpleLight)
                }
                Spacer(Modifier.width(8.dp))
                Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleSmall, maxLines = 1)
            }
            if (body.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    body,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Zc.textDim
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Zc.primaryGradient)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(cta, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}
