package ru.muz.stats

import android.content.Context
import java.time.LocalTime

internal typealias JSONObject = org.json.JSONObject
internal typealias JSONArray = org.json.JSONArray
internal typealias LocalDate = java.time.LocalDate
internal typealias StatsSynchronized = kotlin.jvm.Synchronized

internal object SystemStatsClock : StatsClock {
    override fun epochDay(): Long = LocalDate.now().toEpochDay()
    override fun hour(): Int = LocalTime.now().hour
}

@Volatile
private var statsInstance: ListeningStats? = null

internal fun ListeningStats.Companion.shared(context: Context): ListeningStats =
    statsInstance ?: synchronized(this) {
        statsInstance ?: ListeningStats(PrefsStatsStore(context.applicationContext)).also { statsInstance = it }
    }

internal class PrefsStatsStore(context: Context) : StatsStore {
    private val prefs = context.getSharedPreferences("listening_stats", Context.MODE_PRIVATE)

    override fun read(): String? {
        prefs.getString(KEY_BLOB, null)?.let { return it }
        val time = prefs.getLong(KEY_TIME, 0L)
        val starts = prefs.getInt(KEY_STARTS, 0)
        val days = prefs.getInt(KEY_DAYS, 0)
        val artistsRaw = prefs.getString(KEY_ARTISTS, null)
        if (time == 0L && starts == 0 && days == 0 && artistsRaw.isNullOrBlank()) return null
        val json = JSONObject()
        json.put("v", 2)
        json.put("carryMs", time)
        json.put("carryStarts", starts)
        json.put("legacyDays", days)
        json.put("days", JSONObject())
        json.put("hours", JSONArray().apply { repeat(24) { put(0L) } })
        json.put("tracks", JSONObject())
        val artists = JSONObject()
        if (!artistsRaw.isNullOrBlank()) {
            runCatching {
                val old = JSONObject(artistsRaw)
                old.keys().forEach { name ->
                    artists.put(name, JSONArray().put(old.optLong(name)).put(0))
                }
            }
        }
        json.put("artists", artists)
        val blob = json.toString()
        prefs.edit()
            .putString(KEY_BLOB, blob)
            .remove(KEY_TIME)
            .remove(KEY_STARTS)
            .remove(KEY_ARTISTS)
            .remove(KEY_DAYS)
            .remove(KEY_LAST_DAY)
            .apply()
        return blob
    }

    override fun write(value: String) {
        prefs.edit().putString(KEY_BLOB, value).apply()
    }

    private companion object {
        const val KEY_BLOB = "history_v2"
        const val KEY_TIME = "listened_ms"
        const val KEY_STARTS = "track_starts"
        const val KEY_ARTISTS = "artist_ms"
        const val KEY_DAYS = "active_days"
        const val KEY_LAST_DAY = "last_active_day"
    }
}
