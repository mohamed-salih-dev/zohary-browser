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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** The app menu, shown as a designed bottom sheet: header card, tile grid, wide rows. */
@Composable
fun MenuSheetContent(
    version: String,
    darkMode: Boolean,
    onToggleDark: (Boolean) -> Unit,
    desktop: Boolean,
    onToggleDesktop: () -> Unit,
    onFavorites: () -> Unit,
    onHistory: () -> Unit,
    onDownloads: () -> Unit,
    onIncognito: () -> Unit,
    onPrivacy: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onTranslate: () -> Unit,
    onTranslateText: () -> Unit,
    onFindInPage: () -> Unit,
    dataSaver: Boolean,
    onToggleDataSaver: () -> Unit,
    onReader: () -> Unit,
    onSpeakPage: () -> Unit,
    blockedTotal: Int
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
    ) {
        // header card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Zc.purple.copy(alpha = 0.22f), Zc.cyan.copy(alpha = 0.12f))
                    )
                )
                .border(1.dp, Zc.purpleLight.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Zc.panel),
                contentAlignment = Alignment.Center
            ) {
                ZoharyMark(size = 40.dp, glow = false)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Zohary", style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.k066, version), style = MaterialTheme.typography.bodySmall, color = Zc.textDim)
            }
        }

        Spacer(Modifier.height(14.dp))

        // tile grid
        val tiles = listOf(
            Tile(Zi.Star, stringResource(R.string.k111), Zc.gold, onFavorites),
            Tile(Zi.History, stringResource(R.string.k175), Zc.cyan, onHistory),
            Tile(Zi.Download, stringResource(R.string.k083), Zc.mint, onDownloads),
            Tile(Zi.Incognito, stringResource(R.string.k079), Zc.purpleLight, onIncognito),
            Tile(Zi.Shield, stringResource(R.string.k091), Zc.mint, onPrivacy),
            Tile(Zi.Settings, stringResource(R.string.k069), Zc.textDim, onSettings)
        )
        tiles.chunked(3).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { tile ->
                    MenuTile(tile, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // two buttons side by side: dark mode and desktop view
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeButton(
                icon = if (darkMode) Zi.Moon else Zi.Sun,
                label = if (darkMode) stringResource(R.string.k120) else stringResource(R.string.k121),
                on = darkMode,
                modifier = Modifier.weight(1f)
            ) { onToggleDark(!darkMode) }
            ModeButton(
                icon = if (desktop) Zi.DesktopMode else Zi.Phone,
                label = if (desktop) stringResource(R.string.k178) else stringResource(R.string.k183),
                on = desktop,
                modifier = Modifier.weight(1f)
            ) { onToggleDesktop() }
        }
        Spacer(Modifier.height(10.dp))

        // data saver and the reader, side by side under the theme buttons
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeButton(
                icon = Zi.Bolt,
                label = stringResource(R.string.k152),
                on = dataSaver,
                modifier = Modifier.weight(1f)
            ) { onToggleDataSaver() }
            ModeButton(
                icon = Zi.Bookmark,
                label = stringResource(R.string.k199),
                on = false,
                modifier = Modifier.weight(1f)
            ) { onReader() }
            // reads the page aloud with the phone's own voice
            ModeButton(
                icon = Zi.Volume,
                label = stringResource(R.string.k289),
                on = com.mohamed.salih.zoharybrowser.core.PageSpeech.speaking,
                modifier = Modifier.weight(1f)
            ) { onSpeakPage() }
        }
        Spacer(Modifier.height(10.dp))

        // wide rows
        WideRow(
            icon = Zi.Search,
            label = stringResource(R.string.k127),
            tint = Zc.purpleLight,
            onClick = onFindInPage
        )
        Spacer(Modifier.height(10.dp))
        WideRow(
            icon = Zi.Language,
            label = stringResource(R.string.k077),
            tint = Zc.cyan,
            onClick = onTranslateText
        )
        Spacer(Modifier.height(10.dp))
        WideRow(
            icon = Zi.Globe,
            label = stringResource(R.string.k142),
            tint = Zc.purpleLight,
            onClick = onTranslate
        )
        Spacer(Modifier.height(10.dp))
        WideRow(
            icon = Zi.Info,
            label = stringResource(R.string.k266),
            tint = Zc.cyan,
            onClick = onAbout
        )
        if (blockedTotal > 0) {
            Spacer(Modifier.height(10.dp))
            WideRow(
                icon = Zi.Shield,
                label = stringResource(R.string.k188),
                tint = Zc.mint,
                trailing = {
                    Text("$blockedTotal", style = MaterialTheme.typography.titleMedium, color = Zc.mint)
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        BannerSlot(slot = "menu")
        Spacer(Modifier.height(6.dp))
    }
}

private data class Tile(val icon: ImageVector, val label: String, val tint: Color, val onClick: () -> Unit)

@Composable
private fun MenuTile(tile: Tile, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Zc.card)
            .border(1.dp, Zc.cardBorder, RoundedCornerShape(20.dp))
            .clickable { tile.onClick() }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tile.tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(tile.icon, null, tint = tile.tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tile.label,
            style = MaterialTheme.typography.labelMedium,
            color = Zc.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ModeButton(
    icon: ImageVector,
    label: String,
    on: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(86.dp)
            .shadow(if (on) 8.dp else 4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (on) Brush.horizontalGradient(
                    listOf(Zc.purple.copy(alpha = 0.55f), Zc.purpleDeep.copy(alpha = 0.45f))
                ) else Brush.horizontalGradient(listOf(Zc.card, Zc.card))
            )
            .border(
                1.dp,
                if (on) Zc.purpleLight else Zc.cardBorder,
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (on) Zc.purpleLight.copy(alpha = 0.30f) else Zc.panelSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                null,
                tint = if (on) Color.White else Zc.textDim,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (on) Zc.text else Zc.textDim,
            maxLines = 1
        )
    }
}

@Composable
private fun WideRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Zc.card)
            .border(1.dp, Zc.cardBorder, RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}
