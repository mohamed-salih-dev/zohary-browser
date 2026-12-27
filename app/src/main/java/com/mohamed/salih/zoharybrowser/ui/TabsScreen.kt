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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.TabState

@Composable
fun TabsScreen(
    tabs: List<TabState>,
    currentId: Int,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onCloseAll: () -> Unit,
    onNewTab: () -> Unit,
    onBack: () -> Unit
) {
    Backdrop(BackdropKind.NEBULA) {
        Column(Modifier.fillMaxSize().background(Zc.overlay)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.k190),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Zi.Close,
                    null,
                    tint = Zc.text,
                    modifier = Modifier.size(22.dp).clickable { onBack() }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tabs) { tab ->
                    TabCard(
                        tab = tab,
                        active = tab.id == currentId,
                        onClick = { onSelect(tab.id) },
                        onClose = { onClose(tab.id) }
                    )
                }
            }

            TopBannerSlot("tabs-top")
            BannerSlot(slot = "tabs")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlineButton(stringResource(R.string.k035), Modifier.weight(1f), height = 52.dp) { onCloseAll() }
                GradientButton(stringResource(R.string.k135), Modifier.weight(1f), height = 52.dp, icon = Zi.Add) { onNewTab() }
            }
        }
    }
}

@Composable
private fun TabCard(tab: TabState, active: Boolean, onClick: () -> Unit, onClose: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Zc.card)
            .border(
                1.dp,
                if (active) Color(0xFF8B3DFF) else Zc.cardBorder,
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Zc.cardTop)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SiteIcon(tab.url.ifBlank { "https://www.google.com" }, size = 18.dp, radius = 5.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                tab.title.ifBlank { stringResource(R.string.k135) },
                style = MaterialTheme.typography.labelSmall,
                color = Zc.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Zi.Close,
                null,
                tint = Zc.textDim,
                modifier = Modifier.size(16.dp).clickable { onClose() }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(listOf(Zc.panelSoft, Zc.card))
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SiteIcon(tab.url.ifBlank { "https://www.google.com" }, size = 46.dp, radius = 12.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    tab.url.ifBlank { stringResource(R.string.k209) },
                    style = MaterialTheme.typography.labelSmall,
                    color = Zc.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}
