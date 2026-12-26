package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * A reason the reading could not start or had to stop, with the one tap that fixes it: the
 * system's own text-to-speech settings, where a voice is installed. It never appears without
 * a way out of it.
 */
@Composable
fun SpeechNoticeBar(text: String, onSettings: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Zc.panel)
            .border(1.dp, Zc.gold, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = Zc.text)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.k297),
                style = MaterialTheme.typography.labelMedium,
                color = Zc.purpleLight,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSettings() }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Zi.Close,
            null,
            tint = Zc.textDim,
            modifier = Modifier
                .size(20.dp)
                .clickable { onDismiss() }
        )
    }
}

/** Shown while the page is being read aloud, so there is always a way to stop it. */
@Composable
fun SpeechStopBar(onStop: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Zc.panel)
            .border(1.dp, Zc.purpleLight, RoundedCornerShape(22.dp))
            .clickable { onStop() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Zi.Close, null, tint = Zc.text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.k291),
            style = MaterialTheme.typography.bodyMedium,
            color = Zc.text
        )
    }
}
