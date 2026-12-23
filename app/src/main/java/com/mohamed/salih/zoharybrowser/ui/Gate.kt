package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.AppUpdate

/** Shown when a newer release is published: no way into the browser until he updates. */
@Composable
fun ForceUpdateScreen(update: AppUpdate, onDownload: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Zc.bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Zc.purple.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Download, null, tint = Zc.purpleLight, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.k211),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Zc.text,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.k198) + update.versionName.ifBlank { update.versionCode.toString() } + stringResource(R.string.k008),
                style = MaterialTheme.typography.bodyMedium,
                color = Zc.textDim,
                textAlign = TextAlign.Center
            )
            if (update.notes.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    update.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Zc.purpleDeep, Zc.purple)))
                    .clickable { onDownload() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.k139),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Zc.text
                )
            }
        }
    }
}

/** Shown when he stops the app from the dashboard. Nothing else works until he turns it back on. */
@Composable
fun StopScreen(message: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Zc.bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Zc.gold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Pause, null, tint = Zc.gold, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.k080),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Zc.text,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                message.ifBlank { stringResource(R.string.k156) },
                style = MaterialTheme.typography.bodyMedium,
                color = Zc.textDim,
                textAlign = TextAlign.Center
            )
        }
    }
}
