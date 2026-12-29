package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Locale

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
        Column(Modifier.weight(1f)) {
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

/**
 * Shown while the page is being read aloud: the way to stop it, and the language it is reading
 * in, which he can change there and then.
 */
@Composable
fun SpeechStopBar(
    languageLabel: String,
    onLanguage: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Zc.panel)
            .border(1.dp, Zc.purpleLight, RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onStop() }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Zi.Close, null, tint = Zc.text, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.k291),
                style = MaterialTheme.typography.bodyMedium,
                color = Zc.text
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Zc.cardBorder)
                .clickable { onLanguage() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Zi.Language, null, tint = Zc.purpleLight, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                languageLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Zc.purpleLight
            )
        }
    }
}

/** The languages the phone actually has, Arabic first, with the one in use ticked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeechLanguageSheet(
    languages: List<Locale>,
    current: Locale?,
    autoOn: Boolean,
    onAuto: () -> Unit,
    onPick: (Locale) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Zc.panel,
        contentColor = Zc.text
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                stringResource(R.string.k325),
                style = MaterialTheme.typography.titleSmall,
                color = Zc.cyan
            )
            Spacer(Modifier.height(8.dp))
            // automatic is the default: the page decides, and this clears a hand choice
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAuto() }
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.k326),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (autoOn) Zc.purpleLight else Zc.text,
                    modifier = Modifier.weight(1f)
                )
                if (autoOn) {
                    Text("\u2713", style = MaterialTheme.typography.bodyMedium, color = Zc.mint)
                }
            }
            if (languages.isEmpty()) {
                Text(
                    stringResource(R.string.k295),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim
                )
            }
            languages.forEach { loc ->
                val on = current != null &&
                    loc.language == current.language && loc.country == current.country
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(loc) }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        loc.getDisplayName(Locale.forLanguageTag("ar")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (on) Zc.purpleLight else Zc.text,
                        modifier = Modifier.weight(1f)
                    )
                    if (on) {
                        Text("\u2713", style = MaterialTheme.typography.bodyMedium, color = Zc.mint)
                    }
                }
            }
        }
    }
}
