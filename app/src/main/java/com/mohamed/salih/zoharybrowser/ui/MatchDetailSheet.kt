package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.Names
import com.mohamed.salih.zoharybrowser.core.Sports

/**
 * One match in full: the state, the venue and kick-off, every goal and card with its minute,
 * both lineups with the formation and the coach, and the statistics the API actually carries.
 *
 * Nothing is fetched for the day list: this opens on a tap, makes three calls, and keeps the
 * answer so reopening the same match costs nothing. There is no commentator line, because the
 * API has no such field.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailSheet(
    match: Sports.Match,
    competition: String,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    LaunchedEffect(match.id) { Sports.openMatch(ctx, match, match.venue, match.city, competition) }
    val detail = Sports.detail

    ModalBottomSheet(
        onDismissRequest = {
            Sports.closeDetail()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Zc.panel,
        contentColor = Zc.text
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    competition,
                    style = MaterialTheme.typography.labelMedium,
                    color = Zc.cyan,
                    modifier = Modifier.weight(1f)
                )
                RefreshChip(
                    loading = detail?.loading == true,
                    onRefresh = { Sports.refreshMatch(ctx, match) }
                )
            }
            Spacer(Modifier.height(8.dp))
            val live = Sports.isLive(match.status)
            // On a live match the score is recounted from the events the refresh just brought in,
            // so a goal shows up in the header too and not only in the events list.
            val liveEvents = detail?.events ?: emptyList()
            val recount = live && liveEvents.isNotEmpty()
            val homeNow = if (recount) liveEvents.count { e ->
                e.type == "Goal" && !e.detail.contains("Missed", true) &&
                    (if (e.detail.contains("Own", true)) e.team != match.home else e.team == match.home)
            } else match.homeScore
            val awayNow = if (recount) liveEvents.count { e ->
                e.type == "Goal" && !e.detail.contains("Missed", true) &&
                    (if (e.detail.contains("Own", true)) e.team != match.away else e.team == match.away)
            } else match.awayScore
            val hasScore = homeNow != null && awayNow != null
            val state = when {
                live -> stringResource(R.string.k306) + (match.minute?.let { " · " + it + "'" } ?: "")
                Sports.isDone(match.status) -> stringResource(R.string.k307)
                else -> match.kickoff
            }
            // One block: team, the score or the kick-off time, team. Everything lines up on the middle.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Names.team(match.home),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    modifier = Modifier.weight(1f)
                )
                Column(
                    Modifier.width(112.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (hasScore) homeNow.toString() + " - " + awayNow else match.kickoff,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (live) Zc.red else Zc.text
                    )
                    Text(
                        state,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (live) Zc.red else Zc.textDim,
                        maxLines = 1
                    )
                }
                Text(
                    Names.team(match.away),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            val place = listOf(Names.venue(match.venue), Names.city(match.city)).filter { it.isNotBlank() }.joinToString(" · ")
            if (place.isNotBlank()) {
                Text(place, style = MaterialTheme.typography.labelSmall, color = Zc.textMuted)
            }

            Spacer(Modifier.height(16.dp))
            val hasData = detail != null && (detail.events.isNotEmpty() || detail.lineups.isNotEmpty() || detail.stats.isNotEmpty())
            if (detail == null || (detail.loading && !hasData)) {
                Text(stringResource(R.string.k134), style = MaterialTheme.typography.bodySmall, color = Zc.textDim)
            }
            if (detail?.note == "refresh_failed") {
                Text(
                    stringResource(R.string.k368),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.gold
                )
            }
            if (detail?.note == "no_key") {
                Text(stringResource(R.string.k299), style = MaterialTheme.typography.bodySmall, color = Zc.gold)
            }

            // goals and cards, each one on its own team's side, once, with its minute
            if (detail != null && !detail.loading) {
                SectionTitle(stringResource(R.string.k308))
                if (detail.events.isEmpty()) {
                    Text(
                        stringResource(R.string.k320),
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                }
                val homeEvents = detail.events.filter { it.team == match.home }
                val awayEvents = detail.events.filter { it.team != match.home }
                Row(Modifier.fillMaxWidth()) {
                    EventColumn(
                        team = Names.team(match.home),
                        events = homeEvents,
                        alignEnd = false,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    EventColumn(
                        team = Names.team(match.away),
                        events = awayEvents,
                        alignEnd = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // lineups
            if (detail != null && (hasData || !detail.loading)) {
                SectionTitle(stringResource(R.string.k309))
                if (detail.lineups.isEmpty()) {
                    Text(
                        stringResource(R.string.k321),
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                }
                detail.lineups.forEach { team ->
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Names.team(team.team),
                            style = MaterialTheme.typography.titleSmall,
                            color = Zc.text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            team.formation,
                            style = MaterialTheme.typography.labelMedium,
                            color = Zc.purpleLight
                        )
                    }
                    if (team.coach.isNotBlank()) {
                        Text(
                            stringResource(R.string.k310) + " " + Names.player(team.coach),
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.textMuted
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        team.players.joinToString(" · ") { Names.player(it) },
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim,
                        maxLines = 2
                    )
                }
            }

            // statistics
            if (detail != null && (hasData || !detail.loading)) {
                SectionTitle(stringResource(R.string.k311))
                if (detail.stats.isEmpty()) {
                    Text(
                        stringResource(R.string.k322),
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                }
                detail.stats.forEach { st ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Zc.cardTop)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(st.home, style = MaterialTheme.typography.labelMedium, color = Zc.text, modifier = Modifier.width(46.dp))
                        Text(stringResource(Sports.statLabelRes(st.type)), style = MaterialTheme.typography.labelSmall, color = Zc.textDim, modifier = Modifier.weight(1f))
                        Text(st.away, style = MaterialTheme.typography.labelMedium, color = Zc.text)
                    }
                }
            }


        }
    }
}

/** One team's goals and cards: minute, player, and what it was, in Arabic. */
@Composable
private fun EventColumn(
    team: String,
    events: List<Sports.Event>,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            team,
            style = MaterialTheme.typography.labelMedium,
            color = Zc.cyan,
            maxLines = 1,
            textAlign = if (alignEnd) androidx.compose.ui.text.style.TextAlign.End
            else androidx.compose.ui.text.style.TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        if (events.isEmpty()) {
            Text(
                stringResource(R.string.k317),
                style = MaterialTheme.typography.labelSmall,
                color = Zc.textMuted,
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }
        events.forEach { e ->
            val (label, colour) = when {
                e.type == "Goal" && e.detail.contains("Own", true) -> stringResource(R.string.k318) to Zc.gold
                e.type == "Goal" && e.detail.contains("Penalty", true) -> stringResource(R.string.k319) to Zc.mint
                e.type == "Goal" -> stringResource(R.string.k313) to Zc.mint
                e.detail.contains("Second", true) -> stringResource(R.string.k316) to Zc.red
                e.detail.contains("Red", true) -> stringResource(R.string.k315) to Zc.red
                else -> stringResource(R.string.k314) to Zc.gold
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
            ) {
                Text(
                    e.minute.toString() + "'",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zc.textMuted,
                    modifier = Modifier.width(30.dp)
                )
                Column {
                    Text(Names.player(e.player), style = MaterialTheme.typography.bodySmall, color = Zc.text)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colour)
                }
            }
        }
    }
}


/** The refresh control in the header: a chip that shows a spinner while the match reloads. */
@Composable
private fun RefreshChip(loading: Boolean, onRefresh: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Zc.cardTop)
            .clickable(enabled = !loading) { onRefresh() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = Zc.purpleLight
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            stringResource(R.string.k367),
            style = MaterialTheme.typography.labelSmall,
            color = if (loading) Zc.textMuted else Zc.purpleLight
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Zc.primaryGradient)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = Zc.text)
    }
    Spacer(Modifier.height(6.dp))
}
