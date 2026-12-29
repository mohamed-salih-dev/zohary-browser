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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
            // the seven he asked to see first, in his order; a league with no match today is not there
            val head = ArrayList<Sports.Comp>()
            val used = HashSet<String>()
            priorityOrder.forEach { want ->
                comps.firstOrNull { it.name == want.first && it.country == want.second && compKey(it) !in used }
                    ?.let { head.add(it); used.add(compKey(it)) }
            }
            val tail = comps.filter { compKey(it) !in used }
            val chosen = comps.firstOrNull { compKey(it) == selected }
            var pickerOpen by remember { mutableStateOf(false) }

            // one control that shows the current choice; the list opens in a sheet, no sideways scroll
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Zc.cardTop)
                    .border(1.dp, Zc.cardBorder, RoundedCornerShape(14.dp))
                    .clickable { pickerOpen = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    chosen?.let { Names.competition(it.name, it.country) }
                        ?: stringResource(R.string.k324),
                    style = MaterialTheme.typography.labelMedium,
                    color = Zc.text,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text("\u2304", style = MaterialTheme.typography.titleMedium, color = Zc.purpleLight)
            }

            if (pickerOpen) {
                CompetitionPicker(
                    head = head,
                    tail = tail,
                    selected = selected,
                    onPick = { key ->
                        Sports.selected = key
                        pickerOpen = false
                    },
                    onDismiss = { pickerOpen = false }
                )
            }

            // the card opens on the two leagues he asked for, four matches each; the rest of the
            // day sits behind one «اظهر المزيد» under them, and nothing is dropped
            val ordered = head + tail
            var sheetFor by remember { mutableStateOf<Int?>(null) }
            val egypt = ordered.firstOrNull { it.name == "Premier League" && it.country == "Egypt" }
            val england = ordered.firstOrNull { it.name == "Premier League" && it.country == "England" }
            val restAll = ordered.filter {
                compKey(it) != compKeyOrEmpty(egypt) && compKey(it) != compKeyOrEmpty(england)
            }
            val restKey = "__rest"
            val restOpen = Sports.expanded[restKey] == true

            @Composable
            fun section(comp: Sports.Comp, onSheet: (Int?) -> Unit) {
                val key = compKey(comp)
                val open = Sports.expanded[key] == true
                val visible = if (open) comp.matches else comp.matches.take(4)
                visible.forEach { match ->
                    MatchCard(match = match) { onSheet(match.id) }
                    Spacer(Modifier.height(10.dp))
                    if (sheetFor == match.id) {
                        MatchDetailSheet(
                            match = match,
                            competition = Names.competition(comp.name, comp.country),
                            onDismiss = { onSheet(null) }
                        )
                    }
                }
                if (comp.matches.size > 4) {
                    MoreRow(
                        label = stringResource(if (open) R.string.k329 else R.string.k328),
                        onClick = { Sports.expanded[key] = !open }
                    )
                }
            }

            @Composable
            fun header(name: String, country: String, count: Int) {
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
                        Names.competition(name, country),
                        style = MaterialTheme.typography.titleSmall,
                        color = Zc.cyan
                    )
                    Spacer(Modifier.weight(1f))
                    if (count > 0) {
                        Text(
                            Names.country(country) + " · " + count,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (selected != null) {
                // one competition, its four, and its own way deeper
                val only = ordered.firstOrNull { compKey(it) == selected }
                if (only != null) {
                    header(only.name, only.country, only.matches.size)
                    section(only) { sheetFor = it }
                }
            } else {
                // the two leagues always hold their place, even on a day with no match in them
                header("Premier League", "Egypt", egypt?.matches?.size ?: 0)
                if (egypt == null || egypt.matches.isEmpty()) {
                    Text(
                        stringResource(R.string.k331),
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                } else {
                    section(egypt) { sheetFor = it }
                }

                header("Premier League", "England", england?.matches?.size ?: 0)
                if (england == null || england.matches.isEmpty()) {
                    Text(
                        stringResource(R.string.k331),
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textMuted
                    )
                } else {
                    section(england) { sheetFor = it }
                }

                if (restAll.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    MoreRow(
                        label = stringResource(if (restOpen) R.string.k329 else R.string.k332),
                        onClick = { Sports.expanded[restKey] = !restOpen }
                    )
                    if (restOpen) {
                        restAll.forEach { comp ->
                            header(comp.name, comp.country, comp.matches.size)
                            section(comp) { sheetFor = it }
                        }
                        // and the same way back at the very bottom, so the end of the list is not a dead end
                        Spacer(Modifier.height(6.dp))
                        MoreRow(
                            label = stringResource(R.string.k329),
                            onClick = { Sports.expanded[restKey] = false }
                        )
                    }
                }
            }
        }
    }
}

/** One competition, identified by name and country: "Premier League" is Egypt and England both. */
private fun compKey(c: Sports.Comp): String = c.name + "|" + c.country

private fun compKeyOrEmpty(c: Sports.Comp?): String = if (c == null) "" else compKey(c)

/** The one line that opens a section further, or closes it again. */
@Composable
private fun MoreRow(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Zc.cardTop)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = Zc.purpleLight
        )
    }
}

/** Egyptian league, Saudi league, then the big five, in that order. */
private val priorityOrder = listOf(
    "Premier League" to "Egypt",
    "Pro League" to "Saudi-Arabia",
    "Saudi Pro League" to "Saudi-Arabia",
    "Premier League" to "England",
    "LaLiga" to "Spain",
    "La Liga" to "Spain",
    "Primera Division" to "Spain",
    "Serie A" to "Italy",
    "Bundesliga" to "Germany",
    "Ligue 1" to "France"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompetitionPicker(
    head: List<Sports.Comp>,
    tail: List<Sports.Comp>,
    selected: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            PickerRow(
                label = stringResource(R.string.k324),
                on = selected == null,
                onClick = { onPick(null) }
            )
            head.forEach { c ->
                PickerRow(
                    label = Names.competition(c.name, c.country),
                    on = selected == compKey(c),
                    onClick = { onPick(compKey(c)) }
                )
            }
            if (tail.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Zc.cardBorder)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.k323),
                    style = MaterialTheme.typography.labelMedium,
                    color = Zc.cyan
                )
                Spacer(Modifier.height(4.dp))
                tail.forEach { c ->
                    PickerRow(
                        label = Names.competition(c.name, c.country),
                        on = selected == compKey(c),
                        onClick = { onPick(compKey(c)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(label: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (on) Zc.purpleLight else Zc.text,
            modifier = Modifier.weight(1f)
        )
        if (on) Text("\u2713", style = MaterialTheme.typography.bodyMedium, color = Zc.mint)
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
                stringResource(R.string.k305) + " " + match.scorers.joinToString(" — ") { Names.player(it) },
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
