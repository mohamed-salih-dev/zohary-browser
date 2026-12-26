package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
            Text(competition, style = MaterialTheme.typography.labelMedium, color = Zc.cyan)
            Spacer(Modifier.height(8.dp))
            val live = Sports.isLive(match.status)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    match.home,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                val label = if (match.homeScore != null && match.awayScore != null)
                    match.homeScore.toString() + " - " + match.awayScore else match.kickoff
                Text(
                    label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (live) Zc.red else Zc.mint
                )
                Text(
                    match.away,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
            Spacer(Modifier.height(6.dp))
            val state = when {
                live -> stringResource(R.string.k306) + (match.minute?.let { " · " + it + "'" } ?: "")
                Sports.isDone(match.status) -> stringResource(R.string.k307)
                else -> match.kickoff
            }
            Text(state, style = MaterialTheme.typography.labelMedium, color = if (live) Zc.red else Zc.textDim)
            val place = listOf(match.venue, match.city).filter { it.isNotBlank() }.joinToString(" · ")
            if (place.isNotBlank()) {
                Text(place, style = MaterialTheme.typography.labelSmall, color = Zc.textMuted)
            }

            Spacer(Modifier.height(16.dp))
            if (detail == null || detail.loading) {
                Text(stringResource(R.string.k134), style = MaterialTheme.typography.bodySmall, color = Zc.textDim)
                return@Column
            }
            if (detail.note == "no_key") {
                Text(stringResource(R.string.k299), style = MaterialTheme.typography.bodySmall, color = Zc.gold)
                return@Column
            }

            // goals and cards
            if (detail.events.isNotEmpty()) {
                SectionTitle(stringResource(R.string.k308))
                detail.events.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(
                            e.minute.toString() + "'",
                            style = MaterialTheme.typography.labelMedium,
                            color = Zc.textMuted,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            e.player,
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (e.type == "Goal") "⚽ " + e.detail else "🟨 " + e.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (e.type == "Goal") Zc.mint else Zc.gold
                        )
                    }
                }
            }

            // lineups
            if (detail.lineups.isNotEmpty()) {
                SectionTitle(stringResource(R.string.k309))
                detail.lineups.forEach { team ->
                    Spacer(Modifier.height(10.dp))
                    val live = Sports.isLive(match.status)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(team.team, style = MaterialTheme.typography.titleSmall, color = Zc.text, modifier = Modifier.weight(1f))
                        Text(
                            team.formation,
                            style = MaterialTheme.typography.labelMedium,
                            color = Zc.purpleLight
                        )
                    }
                    if (team.coach.isNotBlank()) {
                        Text(
                            stringResource(R.string.k310) + " " + team.coach,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.textMuted
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        team.players.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                }
            }

            // statistics
            if (detail.stats.isNotEmpty()) {
                SectionTitle(stringResource(R.string.k311))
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
                        Text(st.type, style = MaterialTheme.typography.labelSmall, color = Zc.textDim, modifier = Modifier.weight(1f))
                        Text(st.away, style = MaterialTheme.typography.labelMedium, color = Zc.text)
                    }
                }
            }

            if (detail.lineups.isEmpty() && detail.events.isEmpty() && detail.stats.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.k312), style = MaterialTheme.typography.bodySmall, color = Zc.textDim)
            }
        }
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
