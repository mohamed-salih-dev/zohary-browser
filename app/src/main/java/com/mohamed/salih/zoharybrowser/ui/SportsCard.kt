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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.Sports

/**
 * Today's matches, every competition, grouped under its league with a filter strip on top.
 *
 * The strip is built from the answer itself: a league with no match today does not appear. The
 * score is green when the match is over, red with the minute while it is being played, and the
 * kick-off time when it has not started.
 */
@Composable
fun SportsCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Sports.loadIfStale(ctx) }
    val comps = Sports.comps
    val selected = Sports.selected

    GlassCard(modifier.fillMaxWidth(), radius = 26.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.k300), style = MaterialTheme.typography.titleLarge)
                    val stale = Sports.staleLabel()
                    when {
                        Sports.noKey -> Text(
                            stringResource(R.string.k299),
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.gold
                        )
                        stale != null -> Text(
                            stringResource(R.string.k303) + " " + stale,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.gold
                        )
                    }
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Zc.cardBorder)
                        .clickable(enabled = !Sports.loading) { Sports.refresh(ctx) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (Sports.loading) stringResource(R.string.k134) else stringResource(R.string.k158),
                        style = MaterialTheme.typography.labelMedium,
                        color = Zc.purpleLight
                    )
                }
            }

            if (comps.isEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (Sports.noKey) stringResource(R.string.k299) else stringResource(R.string.k302),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim
                )
                return@Column
            }

            Spacer(Modifier.height(12.dp))
            val names = listOf<String?>(null) + comps.map { it.name }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(names) { name ->
                    val on = selected == name
                    val label = name ?: stringResource(R.string.k301)
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (on) Zc.primaryGradient else Brush.horizontalGradient(
                                    listOf(Zc.cardTop, Zc.cardTop)
                                )
                            )
                            .border(
                                1.dp,
                                if (on) Zc.purpleLight else Zc.cardBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { Sports.selected = name }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (on) Zc.text else Zc.textDim,
                            maxLines = 1
                        )
                    }
                }
            }

            val shown = comps.filter { selected == null || it.name == selected }
            shown.forEach { comp ->
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(width = 4.dp, height = 16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Zc.primaryGradient)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(comp.name, style = MaterialTheme.typography.titleSmall, color = Zc.cyan)
                    Spacer(Modifier.weight(1f))
                    Text(
                        comp.country + " · " + comp.matches.size,
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                comp.matches.forEach { match ->
                    var open by remember { mutableStateOf(false) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Zc.cardTop)
                            .clickable { open = true }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                match.home + " × " + match.away,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Zc.text
                            )
                            if (match.scorers.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.k305) + " " + match.scorers.joinToString(" — "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Zc.textDim
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        val live = Sports.isLive(match.status)
                        val done = Sports.isDone(match.status)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val label = when {
                                match.homeScore != null && match.awayScore != null ->
                                    match.homeScore.toString() + " - " + match.awayScore
                                else -> match.kickoff
                            }
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    live -> Zc.red
                                    done -> Zc.mint
                                    else -> Zc.gold
                                }
                            )
                            if (live && match.minute != null) {
                                Text(
                                    match.minute.toString() + "'",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Zc.red
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (open) {
                        MatchDetailSheet(
                            match = match,
                            competition = comp.name,
                            onDismiss = { open = false }
                        )
                    }
                }
            }
        }
    }
}
