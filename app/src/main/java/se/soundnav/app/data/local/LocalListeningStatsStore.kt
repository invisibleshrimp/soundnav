package se.soundnav.app.data.local

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class LocalListeningKind {
    Music,
    Audiobook,
    Local,
}

data class LocalListeningItemStat(
    val id: String,
    val title: String,
    val subtitle: String?,
    val kind: LocalListeningKind,
    val timeListeningSeconds: Long,
    val playCount: Int,
    val lastPlayedAt: Long,
)

data class LocalListeningSessionStat(
    val id: String,
    val title: String,
    val subtitle: String?,
    val kind: LocalListeningKind,
    val date: String,
    val timeListeningSeconds: Long,
    val endedAt: Long,
)

data class LocalListeningStats(
    val totalTimeSeconds: Long,
    val todaySeconds: Long,
    val daysSeconds: Map<String, Long>,
    /** Typical (median) listening seconds for each hour of day 0–23 across stored days. */
    val hourOfDayMedianSeconds: List<Long>,
    val topItems: List<LocalListeningItemStat>,
    val recentSessions: List<LocalListeningSessionStat>,
)

/**
 * Device-local listening history recorded by Soundnav itself.
 * Independent of Audiobookshelf / Navidrome APIs so stats still work for local files later.
 */
class LocalListeningStatsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private val zone: ZoneId = ZoneId.systemDefault()

    fun snapshot(): LocalListeningStats {
        synchronized(lock) {
            val state = loadState()
            val today = LocalDate.now(zone).toString()
            val topItems = state.items.values
                .sortedWith(
                    compareByDescending<ItemAggregate> { it.timeListeningSeconds }
                        .thenByDescending { it.lastPlayedAt },
                )
                .take(MAX_TOP_ITEMS)
                .map { it.toStat() }
            val recentSessions = state.sessions
                .sortedByDescending { it.endedAt }
                .take(MAX_RECENT_SESSIONS)
                .map { it.toStat() }
            return LocalListeningStats(
                totalTimeSeconds = state.items.values.sumOf { it.timeListeningSeconds },
                todaySeconds = state.days[today] ?: 0L,
                daysSeconds = state.days.toMap(),
                hourOfDayMedianSeconds = medianHourOfDayProfile(state.hourDays),
                topItems = topItems,
                recentSessions = recentSessions,
            )
        }
    }

    fun musicLastPlayedAt(): Map<String, Long> = synchronized(lock) {
        loadState().items.values.filter { it.kind == LocalListeningKind.Music }
            .associate { it.id to it.lastPlayedAt }
    }

    fun hasAnyData(): Boolean {
        synchronized(lock) {
            val state = loadState()
            return state.items.isNotEmpty() ||
                state.sessions.isNotEmpty() ||
                state.days.isNotEmpty() ||
                state.hourDays.isNotEmpty()
        }
    }

    fun clear() {
        synchronized(lock) {
            prefs.edit().remove(KEY_STATE).apply()
        }
    }

    /**
     * Accrue [seconds] of listening for [itemId]. Safe to call frequently from the player.
     * [countPlay] should be true once per continuous playback segment that reached a meaningful length.
     */
    fun recordListening(
        itemId: String,
        title: String,
        subtitle: String?,
        kind: LocalListeningKind,
        seconds: Long,
        atMillis: Long = System.currentTimeMillis(),
        countPlay: Boolean = false,
    ) {
        if (itemId.isBlank() || seconds <= 0L) return
        synchronized(lock) {
            val state = loadState()
            val date = Instant.ofEpochMilli(atMillis)
                .atZone(zone)
                .toLocalDate()
                .toString()

            val existing = state.items[itemId]
            state.items[itemId] = ItemAggregate(
                id = itemId,
                title = title.ifBlank { existing?.title.orEmpty().ifBlank { "Unknown" } },
                subtitle = subtitle?.takeIf { it.isNotBlank() } ?: existing?.subtitle,
                kind = kind,
                timeListeningSeconds = (existing?.timeListeningSeconds ?: 0L) + seconds,
                playCount = (existing?.playCount ?: 0) + if (countPlay) 1 else 0,
                lastPlayedAt = atMillis,
            )

            state.days[date] = (state.days[date] ?: 0L) + seconds
            pruneDays(state.days)
            distributeSecondsAcrossHours(state.hourDays, seconds, atMillis)
            pruneHourDays(state.hourDays)

            val session = state.sessions.firstOrNull {
                it.itemId == itemId && it.date == date && atMillis - it.endedAt <= SESSION_MERGE_WINDOW_MS
            }
            if (session != null) {
                session.timeListeningSeconds += seconds
                session.endedAt = atMillis
                session.title = title.ifBlank { session.title }
                session.subtitle = subtitle?.takeIf { it.isNotBlank() } ?: session.subtitle
                session.kind = kind
            } else {
                state.sessions.add(
                    0,
                    SessionAggregate(
                        itemId = itemId,
                        title = title.ifBlank { "Unknown" },
                        subtitle = subtitle?.takeIf { it.isNotBlank() },
                        kind = kind,
                        date = date,
                        timeListeningSeconds = seconds,
                        endedAt = atMillis,
                    ),
                )
            }
            while (state.sessions.size > MAX_STORED_SESSIONS) {
                state.sessions.removeAt(state.sessions.lastIndex)
            }
            if (state.items.size > MAX_STORED_ITEMS) {
                val keep = state.items.values
                    .sortedByDescending { it.lastPlayedAt }
                    .take(MAX_STORED_ITEMS)
                    .associateBy { it.id }
                state.items.clear()
                state.items.putAll(keep)
            }
            saveState(state)
        }
    }

    /**
     * Walk backward from [atMillis] and attribute listening seconds to each hour bucket they cover.
     */
    private fun distributeSecondsAcrossHours(
        hourDays: MutableMap<String, LongArray>,
        seconds: Long,
        atMillis: Long,
    ) {
        var remaining = seconds
        var cursor = atMillis
        var guard = 0
        while (remaining > 0L && guard < 48) {
            guard++
            val zoned = Instant.ofEpochMilli(cursor).atZone(zone)
            val hourStart = zoned
                .withMinute(0)
                .withSecond(0)
                .withNano(0)
            val secondsIntoHour =
                ((cursor - hourStart.toInstant().toEpochMilli()) / 1_000L).coerceAtLeast(0L)
            if (secondsIntoHour == 0L) {
                // Exactly on the hour boundary — attribute to the previous hour.
                cursor -= 1L
                continue
            }
            val take = minOf(remaining, secondsIntoHour)
            val dayKey = hourStart.toLocalDate().toString()
            val hours = hourDays.getOrPut(dayKey) { LongArray(24) }
            hours[hourStart.hour] = hours[hourStart.hour] + take
            remaining -= take
            cursor -= take * 1_000L
        }
        if (remaining > 0L) {
            // Fallback: dump leftovers into the hour of [atMillis].
            val zoned = Instant.ofEpochMilli(atMillis).atZone(zone)
            val dayKey = zoned.toLocalDate().toString()
            val hours = hourDays.getOrPut(dayKey) { LongArray(24) }
            hours[zoned.hour] = hours[zoned.hour] + remaining
        }
    }

    private fun medianHourOfDayProfile(hourDays: Map<String, LongArray>): List<Long> {
        if (hourDays.isEmpty()) return List(24) { 0L }
        return (0 until 24).map { hour ->
            val samples = hourDays.values.map { dayHours -> dayHours.getOrElse(hour) { 0L } }
            medianOf(samples)
        }
    }

    private fun medianOf(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2L
        } else {
            sorted[mid]
        }
    }

    private fun pruneDays(days: MutableMap<String, Long>) {
        if (days.size <= MAX_DAY_KEYS) return
        val cutoff = LocalDate.now(zone).minusDays((MAX_DAY_KEYS - 1).toLong())
        val iterator = days.entries.iterator()
        while (iterator.hasNext()) {
            val key = iterator.next().key
            val date = runCatching { LocalDate.parse(key) }.getOrNull()
            if (date == null || date.isBefore(cutoff)) {
                iterator.remove()
            }
        }
    }

    private fun pruneHourDays(hourDays: MutableMap<String, LongArray>) {
        if (hourDays.size <= MAX_DAY_KEYS) return
        val cutoff = LocalDate.now(zone).minusDays((MAX_DAY_KEYS - 1).toLong())
        val iterator = hourDays.entries.iterator()
        while (iterator.hasNext()) {
            val key = iterator.next().key
            val date = runCatching { LocalDate.parse(key) }.getOrNull()
            if (date == null || date.isBefore(cutoff)) {
                iterator.remove()
            }
        }
    }

    private fun loadState(): MutableState {
        val raw = prefs.getString(KEY_STATE, null) ?: return MutableState()
        return runCatching {
            val root = JSONObject(raw)
            val items = mutableMapOf<String, ItemAggregate>()
            val itemsObj = root.optJSONObject(KEY_ITEMS) ?: JSONObject()
            itemsObj.keys().forEach { id ->
                val obj = itemsObj.getJSONObject(id)
                items[id] = ItemAggregate(
                    id = id,
                    title = obj.optString(KEY_TITLE, "Unknown"),
                    subtitle = obj.optString(KEY_SUBTITLE).ifBlank { null },
                    kind = parseKind(obj.optString(KEY_KIND)),
                    timeListeningSeconds = obj.optLong(KEY_SECONDS, 0L),
                    playCount = obj.optInt(KEY_PLAY_COUNT, 0),
                    lastPlayedAt = obj.optLong(KEY_LAST_PLAYED_AT, 0L),
                )
            }
            val days = mutableMapOf<String, Long>()
            val daysObj = root.optJSONObject(KEY_DAYS) ?: JSONObject()
            daysObj.keys().forEach { day ->
                days[day] = daysObj.optLong(day, 0L)
            }
            val hourDays = mutableMapOf<String, LongArray>()
            val hourDaysObj = root.optJSONObject(KEY_HOUR_DAYS) ?: JSONObject()
            hourDaysObj.keys().forEach { day ->
                val arr = hourDaysObj.optJSONArray(day) ?: return@forEach
                val hours = LongArray(24)
                for (i in 0 until minOf(24, arr.length())) {
                    hours[i] = arr.optLong(i, 0L)
                }
                hourDays[day] = hours
            }
            val sessions = mutableListOf<SessionAggregate>()
            val sessionsArr = root.optJSONArray(KEY_SESSIONS) ?: JSONArray()
            for (i in 0 until sessionsArr.length()) {
                val obj = sessionsArr.getJSONObject(i)
                sessions.add(
                    SessionAggregate(
                        itemId = obj.optString(KEY_ID),
                        title = obj.optString(KEY_TITLE, "Unknown"),
                        subtitle = obj.optString(KEY_SUBTITLE).ifBlank { null },
                        kind = parseKind(obj.optString(KEY_KIND)),
                        date = obj.optString(KEY_DATE),
                        timeListeningSeconds = obj.optLong(KEY_SECONDS, 0L),
                        endedAt = obj.optLong(KEY_ENDED_AT, 0L),
                    ),
                )
            }
            MutableState(items = items, days = days, hourDays = hourDays, sessions = sessions)
        }.getOrDefault(MutableState())
    }

    private fun saveState(state: MutableState) {
        val itemsObj = JSONObject()
        state.items.values.forEach { item ->
            itemsObj.put(
                item.id,
                JSONObject().apply {
                    put(KEY_TITLE, item.title)
                    item.subtitle?.let { put(KEY_SUBTITLE, it) }
                    put(KEY_KIND, item.kind.name)
                    put(KEY_SECONDS, item.timeListeningSeconds)
                    put(KEY_PLAY_COUNT, item.playCount)
                    put(KEY_LAST_PLAYED_AT, item.lastPlayedAt)
                },
            )
        }
        val daysObj = JSONObject()
        state.days.forEach { (day, seconds) -> daysObj.put(day, seconds) }
        val hourDaysObj = JSONObject()
        state.hourDays.forEach { (day, hours) ->
            hourDaysObj.put(
                day,
                JSONArray().apply {
                    hours.forEach { put(it) }
                },
            )
        }
        val sessionsArr = JSONArray()
        state.sessions.forEach { session ->
            sessionsArr.put(
                JSONObject().apply {
                    put(KEY_ID, session.itemId)
                    put(KEY_TITLE, session.title)
                    session.subtitle?.let { put(KEY_SUBTITLE, it) }
                    put(KEY_KIND, session.kind.name)
                    put(KEY_DATE, session.date)
                    put(KEY_SECONDS, session.timeListeningSeconds)
                    put(KEY_ENDED_AT, session.endedAt)
                },
            )
        }
        val root = JSONObject()
            .put(KEY_ITEMS, itemsObj)
            .put(KEY_DAYS, daysObj)
            .put(KEY_HOUR_DAYS, hourDaysObj)
            .put(KEY_SESSIONS, sessionsArr)
            .toString()
        prefs.edit().putString(KEY_STATE, root).apply()
    }

    private fun parseKind(raw: String): LocalListeningKind {
        return runCatching { LocalListeningKind.valueOf(raw) }.getOrDefault(LocalListeningKind.Music)
    }

    private data class ItemAggregate(
        val id: String,
        val title: String,
        val subtitle: String?,
        val kind: LocalListeningKind,
        val timeListeningSeconds: Long,
        val playCount: Int,
        val lastPlayedAt: Long,
    ) {
        fun toStat() = LocalListeningItemStat(
            id = id,
            title = title,
            subtitle = subtitle,
            kind = kind,
            timeListeningSeconds = timeListeningSeconds,
            playCount = playCount,
            lastPlayedAt = lastPlayedAt,
        )
    }

    private data class SessionAggregate(
        val itemId: String,
        var title: String,
        var subtitle: String?,
        var kind: LocalListeningKind,
        val date: String,
        var timeListeningSeconds: Long,
        var endedAt: Long,
    ) {
        fun toStat() = LocalListeningSessionStat(
            id = itemId,
            title = title,
            subtitle = subtitle,
            kind = kind,
            date = date,
            timeListeningSeconds = timeListeningSeconds,
            endedAt = endedAt,
        )
    }

    private data class MutableState(
        val items: MutableMap<String, ItemAggregate> = mutableMapOf(),
        val days: MutableMap<String, Long> = mutableMapOf(),
        val hourDays: MutableMap<String, LongArray> = mutableMapOf(),
        val sessions: MutableList<SessionAggregate> = mutableListOf(),
    )

    private companion object {
        const val PREFS_NAME = "soundnav_local_listening_stats"
        const val KEY_STATE = "state"
        const val KEY_ITEMS = "items"
        const val KEY_DAYS = "days"
        const val KEY_HOUR_DAYS = "hourDays"
        const val KEY_SESSIONS = "sessions"
        const val KEY_ID = "id"
        const val KEY_TITLE = "title"
        const val KEY_SUBTITLE = "subtitle"
        const val KEY_KIND = "kind"
        const val KEY_SECONDS = "seconds"
        const val KEY_PLAY_COUNT = "playCount"
        const val KEY_LAST_PLAYED_AT = "lastPlayedAt"
        const val KEY_DATE = "date"
        const val KEY_ENDED_AT = "endedAt"
        const val MAX_TOP_ITEMS = 10
        const val MAX_RECENT_SESSIONS = 12
        const val MAX_STORED_SESSIONS = 80
        const val MAX_STORED_ITEMS = 400
        const val MAX_DAY_KEYS = 120
        const val SESSION_MERGE_WINDOW_MS = 30 * 60 * 1000L
    }
}
