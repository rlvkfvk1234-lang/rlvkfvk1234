package com.kimwansu.alarmapp

import java.util.Calendar
import java.util.Locale

/** 알람 시각 계산 · 표시 문자열 도우미. */
object AlarmTime {
    val DAY_LABELS = arrayOf("월", "화", "수", "목", "금", "토", "일")

    /** Calendar.DAY_OF_WEEK(1=일 .. 7=토) → 비트 인덱스(0=월 .. 6=일). */
    fun bitIndexOf(dow: Int): Int = (dow + 5) % 7

    /**
     * 지금(now) 이후로 이 알람이 다음에 울릴 시각(ms).
     * days == 0 이면 한 번만: 오늘 그 시각이 지났으면 내일 같은 시각.
     * days != 0 이면 선택한 요일 중 가장 가까운 시각.
     */
    fun nextTriggerMillis(hour: Int, minute: Int, days: Int, now: Long): Long {
        if (days == 0) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        for (offset in 0..7) {
            val c = Calendar.getInstance()
            c.timeInMillis = now
            c.add(Calendar.DAY_OF_YEAR, offset)
            c.set(Calendar.HOUR_OF_DAY, hour)
            c.set(Calendar.MINUTE, minute)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            val bit = bitIndexOf(c.get(Calendar.DAY_OF_WEEK))
            if (((days shr bit) and 1) == 1 && c.timeInMillis > now) {
                return c.timeInMillis
            }
        }
        return now + 24L * 60L * 60L * 1000L
    }

    /** "오전 07:00" 형식. */
    fun formatTime(hour: Int, minute: Int): String {
        val ampm = if (hour < 12) "오전" else "오후"
        val h12 = hour % 12
        val shown = if (h12 == 0) 12 else h12
        return String.format(Locale.KOREA, "%s %02d:%02d", ampm, shown, minute)
    }

    fun formatTimeOfMillis(millis: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        return formatTime(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    fun repeatText(days: Int): String {
        if (days == 0) return "한 번만"
        if (days == 127) return "매일"
        if (days == 31) return "평일 (월~금)"
        if (days == 96) return "주말 (토·일)"
        val sb = StringBuilder()
        for (i in 0..6) {
            if (((days shr i) and 1) == 1) {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(DAY_LABELS[i])
            }
        }
        return sb.toString()
    }

    /** "3시간 12분 후" 같은 남은 시간 안내. */
    fun remainingText(triggerAt: Long, now: Long): String {
        val diff = (triggerAt - now).coerceAtLeast(0L)
        val totalMin = diff / 60000L
        val d = totalMin / (60L * 24L)
        val h = (totalMin % (60L * 24L)) / 60L
        val m = totalMin % 60L
        return when {
            d > 0 -> "${d}일 ${h}시간 후"
            h > 0 -> "${h}시간 ${m}분 후"
            m > 0 -> "${m}분 후"
            else -> "곧 울려요"
        }
    }
}
