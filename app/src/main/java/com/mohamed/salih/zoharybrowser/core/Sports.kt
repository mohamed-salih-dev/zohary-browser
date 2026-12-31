package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import com.mohamed.salih.zoharybrowser.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Today's matches from API-Football, every competition, in one call for the whole day.
 *
 * The key is not in the app: it is read at runtime from the row `zohary_config.football_key` in
 * his own database, so rotating it needs no rebuild. The free plan allows today, yesterday and
 * tomorrow only, so the last good day is kept on disk and shown when the network or the key is
 * not there.
 *
 * Requests: one call for the day, refreshed at most once an hour, plus at most six calls for
 * goal details on Egyptian and in-progress matches. That is about thirty a day at the worst,
 * against a free limit of a hundred.
 */
object Sports {

    data class Match(
        val id: Int,
        val home: String,
        val away: String,
        val homeScore: Int?,
        val awayScore: Int?,
        val kickoff: String,
        val status: String,
        val minute: Int?,
        val scorers: List<String>,
        val venue: String = "",
        val city: String = "",
        val homeLogo: String = "",
        val awayLogo: String = ""
    )

    data class Comp(val name: String, val country: String, val matches: List<Match>)

    var comps by mutableStateOf<List<Comp>>(emptyList())

    /**
     * Which sections he opened with «شاهد المزيد». It lives here, not in the card, so scrolling
     * the list does not close it; a refresh clears it, which is what he asked for.
     */
    val expanded = mutableStateMapOf<String, Boolean>()

    var day by mutableStateOf("")
        private set
    var cached by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var noKey by mutableStateOf(false)
        private set

    /** null means every competition; otherwise the competition name that was picked. */
    var selected by mutableStateOf<String?>(null)

    private const val PREFS = "zohary_sports"
    private const val CACHE = "day_json"
    private const val KEY_CACHE = "config_key"
    private const val MIN_INTERVAL = 60 * 60 * 1000L
    /** Goal details are a luxury: a hard daily budget, not per refresh, so the quota is safe. */
    private const val EVENTS_PER_DAY = 12
    private const val EVENTS_DAY = "events_day"
    private const val EVENTS_USED = "events_used"
    private var lastFetch = 0L
    private var key: String? = null

    fun today(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("Africa/Cairo")
        return fmt.format(Date())
    }

    fun loadIfStale(ctx: Context) {
        if (comps.isEmpty()) restore(ctx)
        if (loading) return
        if (System.currentTimeMillis() - lastFetch < MIN_INTERVAL) return
        loading = true
        Thread {
            runCatching { refresh(ctx) }
            loading = false
        }.start()
    }

    fun refresh(ctx: Context) {
        expanded.clear()
        val k = key ?: fetchKey(ctx).also { key = it }
        if (k.isNullOrBlank()) {
            noKey = true
            AdLog.add("sport", "no key in zohary_config")
            return
        }
        noKey = false
        val date = today()
        val body = get("https://v3.football.api-sports.io/fixtures?date=" + date, k)
        if (body.isBlank()) {
            AdLog.add("sport", "no answer for " + date + "; keeping the saved day")
            return
        }
        val parsed = parse(body)
        if (parsed.isEmpty()) {
            AdLog.add("sport", "answer had no fixtures")
            return
        }
        val withGoals = addGoals(ctx, parsed, k)
        lastFetch = System.currentTimeMillis()
        comps = withGoals
        day = date
        cached = false
        runCatching {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(CACHE, encode(date, withGoals)).apply()
        }
        AdLog.add("sport", "fixtures=" + withGoals.sumOf { it.matches.size } + " comps=" + withGoals.size)
    }

    /** Goal details are a second call per match, so only where a fan looks: Egypt, and live games. */
    private fun addGoals(ctx: Context, day: List<Comp>, k: String): List<Comp> {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = today()
        var used = if (prefs.getString(EVENTS_DAY, "") == today) prefs.getInt(EVENTS_USED, 0) else 0
        var budget = (EVENTS_PER_DAY - used).coerceAtLeast(0)
        val result = day.map { comp ->
            val egypt = comp.country == "Egypt"
            comp.copy(
                matches = comp.matches.map { m ->
                    val wants = m.scorers.isEmpty() && (egypt || isLive(m.status) || isDone(m.status))
                    if (!wants || budget <= 0) m else {
                        budget--
                        used++
                        val body = get("https://v3.football.api-sports.io/fixtures/events?fixture=" + m.id, k)
                        if (body.isBlank()) m else m.copy(scorers = goals(body))
                    }
                }
            )
        }
        runCatching {
            prefs.edit().putString(EVENTS_DAY, today).putInt(EVENTS_USED, used).apply()
        }
        return result
    }

    private fun get(url: String, k: String): String = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("x-apisports-key", k)
            setRequestProperty("Accept", "application/json")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
            )
        }
        if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
    }.getOrElse { "" }

    /** The key lives in his database, one row, one column, and nowhere else. */
    private fun fetchKey(ctx: Context): String? {
        val cachedKey = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CACHE, null)
        val fresh = runCatching {
            val url = "https://fqtuamaznpdxrlygkodd.supabase.co/rest/v1/zohary_config?select=football_key&limit=1"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("apikey", UpdatesConfig.ANON_PUBLIC)
                setRequestProperty("Authorization", "Bearer " + UpdatesConfig.ANON_PUBLIC)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode == 200) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                JSONArray(text).optJSONObject(0)?.optString("football_key").orEmpty()
            } else ""
        }.getOrElse { "" }
        val chosen = fresh.ifBlank { cachedKey.orEmpty() }
        if (chosen.isNotBlank()) {
            runCatching {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_CACHE, chosen).apply()
            }
        }
        return chosen.ifBlank { null }
    }

    /** Non-null when what is on screen was saved on an earlier day, so the screen can say so. */
    fun staleLabel(): String? {
        val d = day
        if (d.isBlank() || d == today()) return null
        return d
    }

    fun isLive(status: String) = status in setOf("1H", "HT", "2H", "ET", "BT", "P", "LIVE")
    fun isDone(status: String) = status in setOf("FT", "AET", "PEN", "AWD", "WO")

    private fun parse(body: String): List<Comp> {
        val groups = LinkedHashMap<String, Pair<String, ArrayList<Match>>>()
        runCatching {
            val response = JSONObject(body).optJSONArray("response") ?: return emptyList()
            for (i in 0 until response.length()) {
                val item = response.optJSONObject(i) ?: continue
                val fixture = item.optJSONObject("fixture") ?: continue
                val league = item.optJSONObject("league") ?: continue
                val teams = item.optJSONObject("teams") ?: continue
                val goals = item.optJSONObject("goals")
                val statusObj = fixture.optJSONObject("status")
                val status = statusObj?.optString("short").orEmpty()
                val minute = statusObj?.let { if (it.has("elapsed") && !it.isNull("elapsed")) it.optInt("elapsed") else null }
                val name = league.optString("name").ifBlank { "بطولة" }
                val country = league.optString("country")
                val key = country + "|" + name
                val bucket = groups.getOrPut(key) { country to ArrayList() }.second
                bucket.add(
                    Match(
                        id = fixture.optInt("id"),
                        home = teams.optJSONObject("home")?.optString("name").orEmpty(),
                        away = teams.optJSONObject("away")?.optString("name").orEmpty(),
                        homeScore = if (goals != null && goals.has("home") && !goals.isNull("home")) goals.optInt("home") else null,
                        awayScore = if (goals != null && goals.has("away") && !goals.isNull("away")) goals.optInt("away") else null,
                        kickoff = clock(fixture.optString("date")),
                        status = status,
                        minute = minute,
                        scorers = emptyList(),
                        venue = fixture.optJSONObject("venue")?.optString("name").orEmpty(),
                        city = fixture.optJSONObject("venue")?.optString("city").orEmpty(),
                        homeLogo = teams.optJSONObject("home")?.optString("logo").orEmpty(),
                        awayLogo = teams.optJSONObject("away")?.optString("logo").orEmpty()
                    )
                )
            }
        }
        return groups.map { (key, pair) ->
            val name = key.substringAfter("|")
            Comp(name, pair.first, pair.second.sortedBy { it.kickoff })
        }.sortedWith(compareByDescending<Comp> { c -> c.matches.count { isLive(it.status) } }
            .thenByDescending { c -> c.matches.count { isDone(it.status) } }
            .thenByDescending { it.matches.size })
    }

    private fun goals(body: String): List<String> {
        val out = ArrayList<String>()
        runCatching {
            val arr = JSONObject(body).optJSONArray("response") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                if (e.optString("type") != "Goal") continue
                val player = e.optJSONObject("player")?.optString("name").orEmpty()
                val minute = e.optJSONObject("time")?.optInt("elapsed", 0) ?: 0
                if (player.isNotBlank()) out.add(player + " " + minute + "'")
            }
        }
        return out
    }

    private fun clock(iso: String): String = runCatching {
        val inFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        val outFmt = SimpleDateFormat("h:mm a", Locale.US)
        outFmt.timeZone = TimeZone.getTimeZone("Africa/Cairo")
        val raw = outFmt.format(inFmt.parse(iso)!!)
        // same digits as the score and the minute, only the meridiem follows the app language
        if (Locale.getDefault().language == "ar") raw.replace("AM", "\u0635").replace("PM", "\u0645") else raw
    }.getOrElse { "" }

    private fun encode(date: String, comps: List<Comp>): String {
        val arr = JSONArray()
        comps.forEach { c ->
            val matches = JSONArray()
            c.matches.forEach { m ->
                matches.put(
                    JSONObject().put("id", m.id).put("h", m.home).put("a", m.away)
                        .put("hs", m.homeScore ?: JSONObject.NULL).put("as", m.awayScore ?: JSONObject.NULL)
                        .put("k", m.kickoff).put("s", m.status)
                        .put("m", m.minute ?: JSONObject.NULL)
                        .put("sc", JSONArray(m.scorers))
                        .put("v", m.venue).put("ci", m.city)
                        .put("hl", m.homeLogo).put("al", m.awayLogo)
                )
            }
            arr.put(JSONObject().put("n", c.name).put("c", c.country).put("m", matches))
        }
        return JSONObject().put("d", date).put("c", arr).toString()
    }


    // ---- one match, opened by hand -------------------------------------------------------
    // Three calls, only when he taps a match, and the answer is kept per fixture so opening it
    // again costs nothing. Nothing here is pre-fetched for the day list.

    data class Lineup(val team: String, val formation: String, val coach: String, val players: List<String>)
    data class Event(val minute: Int, val team: String, val player: String, val type: String, val detail: String)
    data class Stat(val type: String, val home: String, val away: String)

    /**
     * The label for one statistics type from the API, as a string resource. One place, so a raw
     * English key can never reach the screen: anything unrecognised falls back to a generic
     * label instead of the key itself.
     */
    fun statLabelRes(raw: String): Int {
        val key = raw.trim().lowercase()
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
        return when (key) {
            "expected goals" -> R.string.k344
            "goals prevented" -> R.string.k345
            "ball possession" -> R.string.k346
            "total shots" -> R.string.k347
            "shots on goal" -> R.string.k348
            "shots off goal" -> R.string.k349
            "blocked shots" -> R.string.k350
            "shots insidebox" -> R.string.k351
            "shots outsidebox" -> R.string.k352
            "fouls" -> R.string.k353
            "corner kicks" -> R.string.k354
            "offsides" -> R.string.k355
            "yellow cards" -> R.string.k356
            "red cards" -> R.string.k357
            "yellow red cards" -> R.string.k358
            "goalkeeper saves" -> R.string.k359
            "total passes" -> R.string.k360
            "passes accurate" -> R.string.k361
            "passes %" -> R.string.k362
            "free kicks" -> R.string.k363
            "throw ins" -> R.string.k364
            "goal kicks" -> R.string.k365
            "expected goal" -> R.string.k344
            "possession" -> R.string.k346
            "shots" -> R.string.k347
            "shots on target" -> R.string.k348
            "shots off target" -> R.string.k349
            "shots inside box" -> R.string.k351
            "shots outside box" -> R.string.k352
            "corners" -> R.string.k354
            "saves" -> R.string.k359
            "passes" -> R.string.k360
            "accurate passes" -> R.string.k361
            "passes percent" -> R.string.k362
            "pass accuracy" -> R.string.k362
            else -> R.string.k366
        }
    }

    data class Detail(
        val id: Int,
        val venue: String,
        val city: String,
        val lineups: List<Lineup>,
        val events: List<Event>,
        val stats: List<Stat>,
        val loading: Boolean,
        val note: String
    )

    var detail by mutableStateOf<Detail?>(null)
        private set

    fun openMatch(ctx: Context, match: Match, venue: String, city: String, competition: String) {
        detail = Detail(match.id, venue, city, emptyList(), emptyList(), emptyList(), true, "")
        val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("detail_" + match.id, null)
        if (saved != null) {
            runCatching { detail = decodeDetail(saved) }
            return
        }
        Thread {
            val k = key ?: fetchKey(ctx).also { key = it }
            if (k.isNullOrBlank()) {
                detail = detail?.copy(loading = false, note = "no_key")
                return@Thread
            }
            val lBody = get("https://v3.football.api-sports.io/fixtures/lineups?fixture=" + match.id, k)
            val eBody = get("https://v3.football.api-sports.io/fixtures/events?fixture=" + match.id, k)
            val sBody = get("https://v3.football.api-sports.io/fixtures/statistics?fixture=" + match.id, k)
            val d = Detail(
                id = match.id,
                venue = venue,
                city = city,
                lineups = parseLineups(lBody),
                events = parseEvents(eBody),
                stats = parseStats(sBody),
                loading = false,
                note = if (lBody.isBlank() && eBody.isBlank() && sBody.isBlank()) "empty" else ""
            )
            detail = d
            runCatching {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("detail_" + match.id, encodeDetail(d)).apply()
            }
            AdLog.add("sport", "detail " + match.id + " lineups=" + d.lineups.size + " events=" + d.events.size)
        }.start()
    }

    /**
     * Re-reads the open match from the API without clearing what is already on screen:
     * the old lineups, events and stats stay until the new ones arrive. A failed refresh keeps
     * them too and only sets a note, so the page never goes blank.
     */
    fun refreshMatch(ctx: Context, match: Match) {
        val current = detail ?: return
        if (current.loading) return
        detail = current.copy(loading = true, note = "")
        Thread {
            val k = key ?: fetchKey(ctx).also { key = it }
            if (k.isNullOrBlank()) {
                detail = current.copy(loading = false, note = "no_key")
                return@Thread
            }
            val lBody = get("https://v3.football.api-sports.io/fixtures/lineups?fixture=" + match.id, k)
            val eBody = get("https://v3.football.api-sports.io/fixtures/events?fixture=" + match.id, k)
            val sBody = get("https://v3.football.api-sports.io/fixtures/statistics?fixture=" + match.id, k)
            if (lBody.isBlank() && eBody.isBlank() && sBody.isBlank()) {
                detail = current.copy(loading = false, note = "refresh_failed")
                AdLog.add("sport", "refresh failed " + match.id)
                return@Thread
            }
            val d = Detail(
                id = match.id,
                venue = current.venue,
                city = current.city,
                lineups = parseLineups(lBody),
                events = parseEvents(eBody),
                stats = parseStats(sBody),
                loading = false,
                note = ""
            )
            detail = d
            runCatching {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("detail_" + match.id, encodeDetail(d)).apply()
            }
            AdLog.add("sport", "refresh " + match.id + " events=" + d.events.size + " stats=" + d.stats.size)
        }.start()
    }

    fun closeDetail() {
        detail = null
    }

    private fun parseLineups(body: String): List<Lineup> {
        val out = ArrayList<Lineup>()
        runCatching {
            val arr = JSONObject(body).optJSONArray("response") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val players = ArrayList<String>()
                o.optJSONArray("startXI")?.let { xi ->
                    for (j in 0 until xi.length()) {
                        val nm = xi.optJSONObject(j)?.optJSONObject("player")?.optString("name").orEmpty()
                        if (nm.isNotBlank()) players.add(nm)
                    }
                }
                out.add(
                    Lineup(
                        team = o.optJSONObject("team")?.optString("name").orEmpty(),
                        formation = o.optString("formation"),
                        coach = o.optJSONObject("coach")?.optString("name").orEmpty(),
                        players = players
                    )
                )
            }
        }
        return out
    }

    private fun parseEvents(body: String): List<Event> {
        val out = ArrayList<Event>()
        runCatching {
            val arr = JSONObject(body).optJSONArray("response") ?: return emptyList()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = o.optString("type")
                if (type != "Goal" && type != "Card") continue
                out.add(
                    Event(
                        minute = o.optJSONObject("time")?.optInt("elapsed", 0) ?: 0,
                        team = o.optJSONObject("team")?.optString("name").orEmpty(),
                        player = o.optJSONObject("player")?.optString("name").orEmpty(),
                        type = type,
                        detail = o.optString("detail")
                    )
                )
            }
        }
        return out.sortedBy { it.minute }
    }

    private fun parseStats(body: String): List<Stat> {
        val out = ArrayList<Stat>()
        runCatching {
            val arr = JSONObject(body).optJSONArray("response") ?: return emptyList()
            if (arr.length() < 2) return emptyList()
            val home = arr.optJSONObject(0)?.optJSONArray("statistics") ?: return emptyList()
            val away = arr.optJSONObject(1)?.optJSONArray("statistics") ?: return emptyList()
            for (i in 0 until home.length()) {
                val h = home.optJSONObject(i) ?: continue
                val type = h.optString("type")
                val hv = h.opt("value")?.toString().orEmpty().replace("null", "-")
                val av = away.optJSONObject(i)?.opt("value")?.toString().orEmpty().replace("null", "-")
                if (type.isNotBlank() && (hv != "-" || av != "-")) out.add(Stat(type, hv, av))
            }
        }
        return out
    }

    private fun encodeDetail(d: Detail): String {
        fun arr(list: List<String>) = JSONArray().also { a -> list.forEach { a.put(it) } }
        val l = JSONArray(); d.lineups.forEach { x ->
            l.put(JSONObject().put("t", x.team).put("f", x.formation).put("c", x.coach).put("p", arr(x.players)))
        }
        val e = JSONArray(); d.events.forEach { x ->
            e.put(JSONObject().put("m", x.minute).put("t", x.team).put("p", x.player).put("y", x.type).put("d", x.detail))
        }
        val s = JSONArray(); d.stats.forEach { x ->
            s.put(JSONObject().put("t", x.type).put("h", x.home).put("a", x.away))
        }
        return JSONObject().put("id", d.id).put("v", d.venue).put("c", d.city)
            .put("l", l).put("e", e).put("s", s).put("n", d.note).toString()
    }

    private fun decodeDetail(raw: String): Detail {
        val root = JSONObject(raw)
        val lineups = ArrayList<Lineup>()
        root.optJSONArray("l")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                val players = ArrayList<String>()
                o.optJSONArray("p")?.let { p -> for (j in 0 until p.length()) players.add(p.optString(j)) }
                lineups.add(Lineup(o.optString("t"), o.optString("f"), o.optString("c"), players))
            }
        }
        val events = ArrayList<Event>()
        root.optJSONArray("e")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                events.add(Event(o.optInt("m"), o.optString("t"), o.optString("p"), o.optString("y"), o.optString("d")))
            }
        }
        val stats = ArrayList<Stat>()
        root.optJSONArray("s")?.let { a ->
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                stats.add(Stat(o.optString("t"), o.optString("h"), o.optString("a")))
            }
        }
        return Detail(root.optInt("id"), root.optString("v"), root.optString("c"), lineups, events, stats, false, root.optString("n"))
    }

    private fun restore(ctx: Context) {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CACHE, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("c") ?: return
            val list = ArrayList<Comp>()
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                val ms = ArrayList<Match>()
                val marr = c.optJSONArray("m") ?: JSONArray()
                for (j in 0 until marr.length()) {
                    val m = marr.optJSONObject(j) ?: continue
                    val sc = ArrayList<String>()
                    m.optJSONArray("sc")?.let { a -> for (x in 0 until a.length()) sc.add(a.optString(x)) }
                    ms.add(
                        Match(
                            m.optInt("id"), m.optString("h"), m.optString("a"),
                            if (m.isNull("hs")) null else m.optInt("hs"),
                            if (m.isNull("as")) null else m.optInt("as"),
                            m.optString("k"), m.optString("s"),
                            if (m.isNull("m")) null else m.optInt("m"), sc,
                            m.optString("v"), m.optString("ci"),
                            m.optString("hl"), m.optString("al")
                        )
                    )
                }
                list.add(Comp(c.optString("n"), c.optString("c"), ms))
            }
            day = root.optString("d")
            comps = list
            cached = true
        }
    }
}
