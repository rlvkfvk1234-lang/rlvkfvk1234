package com.kimwansu.alarmapp

/** 알람 소리 한 가지. rawResId == 0 이면 기기 기본 알람음. */
data class SoundChoice(val key: String, val title: String, val subtitle: String, val rawResId: Int)

/** 알람 소리 선택지 목록. */
object SoundOption {
    const val KEY_MORNING_SUN = "morning_sun"
    const val KEY_CLEAR_PIANO = "clear_piano"
    const val KEY_MARIMBA = "marimba"
    const val KEY_SYSTEM = "system"
    const val DEFAULT_KEY = KEY_MORNING_SUN

    val ALL: List<SoundChoice> = listOf(
        SoundChoice(KEY_MORNING_SUN, "아침 햇살", "부드러운 벨", R.raw.alarm_morning_sun),
        SoundChoice(KEY_CLEAR_PIANO, "맑은 피아노", "잔잔한 멜로디", R.raw.alarm_clear_piano),
        SoundChoice(KEY_MARIMBA, "산뜻한 마림바", "통통 튀는 아침", R.raw.alarm_marimba),
        SoundChoice(KEY_SYSTEM, "휴대폰 기본 알람음", "기기에 설정된 알람 소리", 0)
    )

    fun byKey(key: String): SoundChoice = ALL.firstOrNull { it.key == key } ?: ALL[0]

    fun displayName(key: String): String {
        val o = byKey(key)
        return if (o.rawResId == 0) o.title else "${o.title} (${o.subtitle})"
    }
}
