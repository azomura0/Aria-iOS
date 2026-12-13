package ru.muz.stats

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.*
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import platform.Foundation.NSUserDefaults

@Target(AnnotationTarget.FUNCTION)
internal annotation class StatsSynchronized

internal class LocalDate private constructor(private val date: kotlinx.datetime.LocalDate) {
    val dayOfMonth get() = date.dayOfMonth
    val monthValue get() = date.monthNumber
    val dayOfWeek get() = Weekday(date.dayOfWeek.isoDayNumber)
    fun toEpochDay() = date.toEpochDays().toLong()
    fun withDayOfMonth(day: Int) = LocalDate(kotlinx.datetime.LocalDate(date.year, date.monthNumber, day))
    fun minusMonths(months: Long) = plusMonths(-months)
    fun plusMonths(months: Long) = LocalDate(date.plus(months.toInt(), DateTimeUnit.MONTH))

    data class Weekday(val value: Int)

    companion object {
        fun ofEpochDay(day: Long) = LocalDate(kotlinx.datetime.LocalDate.fromEpochDays(day.toInt()))
    }
}

@OptIn(ExperimentalTime::class)
internal object SystemStatsClock : StatsClock {
    private fun now() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    override fun epochDay(): Long = now().date.toEpochDays().toLong()
    override fun hour(): Int = now().hour
}

internal class IOSStatsStore(private val account: String) : StatsStore {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val key = "aria.stats." + account
    override fun read(): String? = defaults.stringForKey(key)
    override fun write(value: String) = defaults.setObject(value, forKey = key)
}

internal class JSONObject private constructor(private val values: MutableMap<String, JsonElement>) {
    constructor() : this(linkedMapOf())
    constructor(raw: String) : this(Json.parseToJsonElement(raw).jsonObject.toMutableMap())
    internal constructor(obj: JsonObject) : this(obj.toMutableMap())
    fun keys(): Set<String> = values.keys
    fun optLong(key: String) = (values[key] as? JsonPrimitive)?.longOrNull ?: 0L
    fun optInt(key: String) = (values[key] as? JsonPrimitive)?.intOrNull ?: 0
    fun optString(key: String) = (values[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
    fun optJSONObject(key: String) = (values[key] as? JsonObject)?.let(::JSONObject)
    fun optJSONArray(key: String) = (values[key] as? JsonArray)?.let(::JSONArray)
    fun put(key: String, value: Any) { values[key] = value.toJson() }
    fun json() = JsonObject(values)
    override fun toString() = json().toString()
}

internal class JSONArray private constructor(private val values: MutableList<JsonElement>) {
    constructor() : this(mutableListOf())
    internal constructor(array: JsonArray) : this(array.toMutableList())
    fun length() = values.size
    fun optLong(index: Int) = (values.getOrNull(index) as? JsonPrimitive)?.longOrNull ?: 0L
    fun optInt(index: Int) = (values.getOrNull(index) as? JsonPrimitive)?.intOrNull ?: 0
    fun optString(index: Int) = (values.getOrNull(index) as? JsonPrimitive)?.contentOrNull.orEmpty()
    fun put(value: Any): JSONArray = apply { values.add(value.toJson()) }
    fun json() = JsonArray(values)
}

private fun Any.toJson(): JsonElement = when (this) {
    is JSONObject -> json()
    is JSONArray -> json()
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    else -> error("Unsupported statistics value")
}

internal fun <K> MutableMap<K, Long>.merge(key: K, value: Long, combine: (Long, Long) -> Long) {
    this[key] = this[key]?.let { combine(it, value) } ?: value
}
