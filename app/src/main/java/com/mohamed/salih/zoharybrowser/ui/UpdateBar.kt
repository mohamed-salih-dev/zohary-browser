package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.AppUpdate

/**
 * The update bar the site publishes. Sits above everything else, takes no space at all when there
 * is no newer version, and carries its own close button so it can be put away for that version.
 */
@Composable
fun UpdateBar(update: AppUpdate?, onOpen: () -> Unit, onClose: () -> Unit) {
    if (update == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Zc.purpleDeep, Zc.purple)
                )
            )
            .clickable { onOpen() }
            .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Zc.overlay),
            contentAlignment = Alignment.Center
        ) {
            Icon(Zi.Download, null, tint = Zc.mint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.k136) + update.versionName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Zc.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                stringResource(R.string.k055),
                style = MaterialTheme.typography.labelSmall,
                color = Zc.textDim,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Zi.Close, stringResource(R.string.k034), tint = Zc.textDim, modifier = Modifier.size(16.dp))
        }
    }
}

/** What the bar opens: the notes he wrote in the panel, and one button to download. */
@Composable
fun UpdateSheetContent(update: AppUpdate?, onDownload: () -> Unit, onClose: () -> Unit) {
    if (update == null) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp)
    ) {
        Text(
            if (update.title.isBlank()) stringResource(R.string.k136) + update.versionName else update.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Zc.text
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.k065) + update.versionName,
            style = MaterialTheme.typography.labelSmall,
            color = Zc.textDim
        )
        if (update.notes.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                update.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = Zc.textDim
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Zc.purpleDeep, Zc.purple)))
                .clickable { onDownload() }
                .padding(vertical = 13.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Zi.Download, null, tint = Zc.text, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.k139),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Zc.text
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.k210),
            style = MaterialTheme.typography.bodyMedium,
            color = Zc.textDim,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onClose() }
                .padding(vertical = 12.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
