package com.kimwansu.alarmapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 알람 한 개.
 * days 비트마스크: bit0=월, bit1=화, ... bit6=일. 0 이면 "한 번만" 울리는 알람.
 * sound: 소리 켜기/끄기, soundKey: 어떤 소리인지(SoundOption.KEY_*).
 */
data class Alarm(
    var id: Long = 0L,
    var hour: Int = 7,
    var minute: Int = 0,
    var days: Int = 0,
    var label: String = "",
    var sound: Boolean = true,
    var vibrate: Boolean = true,
    var snoozeMinutes: Int = 5,
    var soundKey: String = SoundOption.DEFAULT_KEY,
    var enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("hour", hour)
        put("minute", minute)
        put("days", days)
        put("label", label)
        put("sound", sound)
        put("vibrate", vibrate)
        put("snooze", snoozeMinutes)
        put("soundKey", soundKey)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(o: JSONObject): Alarm = Alarm(
            id = o.optLong("id", 0L),
            hour = o.optInt("hour", 7),
            minute = o.optInt("minute", 0),
            days = o.optInt("days", 0),
            label = o.optString("label", ""),
            sound = o.optBoolean("sound", true),
            vibrate = o.optBoolean("vibrate", true),
            snoozeMinutes = o.optInt("snooze", 5),
            soundKey = o.optString("soundKey", SoundOption.DEFAULT_KEY),
            enabled = o.optBoolean("enabled", true)
        )
    }
}

/** 알람 목록을 SharedPreferences(JSON)에 저장한다. */
object AlarmStore {
    private const val PREFS = "alarm_store"
    private const val KEY = "alarms_json"

    fun load(context: Context): MutableList<Alarm> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY, null) ?: return mutableListOf()
        val list = mutableListOf<Alarm>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                list.add(Alarm.fromJson(arr.getJSONObject(i)))
            }
        } catch (e: Exception) {
            // 저장 데이터가 깨졌으면 빈 목록으로 시작한다.
        }
        return list
    }

    fun save(context: Context, alarms: List<Alarm>) {
        val arr = JSONArray()
        for (a in alarms) arr.put(a.toJson())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }

    fun find(context: Context, id: Long): Alarm? =
        if (id < 0) null else load(context).firstOrNull { it.id == id }

    fun upsert(context: Context, alarm: Alarm) {
        val list = load(context)
        val idx = list.indexOfFirst { it.id == alarm.id }
        if (idx >= 0) list[idx] = alarm else list.add(alarm)
        save(context, list)
    }

    fun remove(context: Context, id: Long) {
        val list = load(context)
        list.removeAll { it.id == id }
        save(context, list)
    }
}
