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
import com.mohamed.salih.zoharybrowser.core.Names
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
                    val label = name?.let { raw ->
                        comps.firstOrNull { it.name == raw }?.let { Names.competition(it.name, it.country) } ?: raw
                    } ?: stringResource(R.string.k301)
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
                    Text(
                        Names.competition(comp.name, comp.country),
                        style = MaterialTheme.typography.titleSmall,
                        color = Zc.cyan
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        Names.country(comp.country) + " · " + comp.matches.size,
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                comp.matches.forEach { match ->
                    var open by remember { mutableStateOf(false) }
                    MatchCard(match = match) { open = true }
                    Spacer(Modifier.height(10.dp))
                    if (open) {
                        MatchDetailSheet(
                            match = match,
                            competition = Names.competition(comp.name, comp.country),
                            onDismiss = { open = false }
                        )
                    }
                }
            }
        }
    }
}

/** One match as a card: both crests, both names, the score or the time, and the state. */
@Composable
private fun MatchCard(match: Sports.Match, onClick: () -> Unit) {
    val live = Sports.isLive(match.status)
    val done = Sports.isDone(match.status)
    // home first: bidi puts the first number on the side the home team is on, in both directions
    val score = if (match.homeScore != null && match.awayScore != null)
        match.homeScore.toString() + " - " + match.awayScore else match.kickoff
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Zc.cardTop)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TeamSide(name = match.home, logo = match.homeLogo, alignEnd = false, modifier = Modifier.weight(1f))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(76.dp)
            ) {
                Text(
                    score,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        live -> Zc.red
                        done -> Zc.mint
                        else -> Zc.gold
                    }
                )
                Text(
                    when {
                        live && match.minute != null -> match.minute.toString() + "'"
                        live -> stringResource(R.string.k306)
                        done -> stringResource(R.string.k307)
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (live) Zc.red else Zc.textMuted
                )
            }
            TeamSide(name = match.away, logo = match.awayLogo, alignEnd = true, modifier = Modifier.weight(1f))
        }
        if (match.scorers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.k305) + " " + match.scorers.joinToString(" — "),
                style = MaterialTheme.typography.labelSmall,
                color = Zc.textDim,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TeamSide(
    name: String,
    logo: String,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        if (!alignEnd) {
            Crest(logo)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            Names.team(name),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Zc.text,
            maxLines = 2,
            textAlign = if (alignEnd) androidx.compose.ui.text.style.TextAlign.End
            else androidx.compose.ui.text.style.TextAlign.Start
        )
        if (alignEnd) {
            Spacer(Modifier.width(8.dp))
            Crest(logo)
        }
    }
}

@Composable
private fun Crest(url: String) {
    if (url.isBlank()) {
        Box(Modifier.size(28.dp))
        return
    }
    coil.compose.AsyncImage(
        model = url,
        contentDescription = null,
        modifier = Modifier.size(28.dp)
    )
}
