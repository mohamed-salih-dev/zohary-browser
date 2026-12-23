package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.AboutContent

fun openUrl(ctx: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** Mirrors the About page of the Zohary Share app: same sections, same fields, same order. */
@Composable
fun AboutScreen(
    content: AboutContent,
    version: String,
    packageName: String,
    onBack: () -> Unit,
    onOpenLog: () -> Unit = {}
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Backdrop(BackdropKind.AURORA) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.k266), onBack = onBack)
            TopBannerSlot("about-top")
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ZoharyMark(size = 104.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Zohary",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    stringResource(R.string.k220),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zc.textDim
                )
                Spacer(Modifier.height(16.dp))

                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.k191),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Zc.purpleLight
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(content.about, style = MaterialTheme.typography.bodyMedium, color = Zc.textDim)
                    }
                }

                Spacer(Modifier.height(12.dp))

                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.k192),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Zc.purpleLight
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(content.aboutDev, style = MaterialTheme.typography.bodyMedium, color = Zc.textDim)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinkChip(stringResource(R.string.k197), Modifier.weight(1f)) { openUrl(ctx, content.facebook) }
                            LinkChip(stringResource(R.string.k150), Modifier.weight(1f)) { openUrl(ctx, content.telegram) }
                            LinkChip(stringResource(R.string.k115), Modifier.weight(1f)) { openUrl(ctx, content.portfolio) }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        if (content.privacy.isNotBlank()) {
                            Text(
                                stringResource(R.string.k181),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Zc.purpleLight,
                                modifier = Modifier
                                    .clickable { openUrl(ctx, content.privacy) }
                                    .padding(bottom = 10.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.k068, version),
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.textDim
                        )
                        Text(
                            stringResource(R.string.k052, packageName),
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.textDim
                        )
                        if (content.updated.isNotBlank()) {
                            Text(
                                "آخر تحديث: ${content.updated}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textDim
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlineButton(stringResource(R.string.k173), Modifier.fillMaxWidth(), height = 48.dp) { onOpenLog() }
                Spacer(Modifier.height(12.dp))
                BannerSlot(slot = "about")
                Spacer(Modifier.height(8.dp))
                Text(
                    "© ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} Zohary — جميع الحقوق محفوظة.",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textMuted
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LinkChip(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Zc.cardTop)
            .border(1.dp, Zc.purpleLight, RoundedCornerShape(19.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Zc.text)
    }
}
