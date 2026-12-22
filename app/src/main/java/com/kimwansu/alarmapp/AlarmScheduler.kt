package com.kimwansu.alarmapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/** AlarmManager.setAlarmClock 로 정확한 알람을 예약/취소한다. */
object AlarmScheduler {
    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_SNOOZE = "is_snooze"
    private const val SNOOZE_OFFSET = 100000

    private fun ringIntent(context: Context, requestCode: Int, alarmId: Long): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_RING
            data = Uri.parse("alarm://ring/" + requestCode)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE, requestCode >= SNOOZE_OFFSET)
        }

    private fun ringPendingIntent(context: Context, requestCode: Int, alarmId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            ringIntent(context, requestCode, alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** 알람 하나를 다음 시각에 맞춰 예약한다. enabled=false 면 기존 예약만 지운다. */
    fun schedule(context: Context, alarm: Alarm) {
        cancel(context, alarm.id)
        if (!alarm.enabled) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = AlarmTime.nextTriggerMillis(alarm.hour, alarm.minute, alarm.days, System.currentTimeMillis())
        setAlarmClock(context, am, alarm.id.toInt(), triggerAt, alarm.id)
    }

    /** 스누즈: 지금부터 minutes 분 뒤 한 번만 울리게 예약한다. */
    fun scheduleSnooze(context: Context, alarmId: Long, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60L * 1000L
        val code = alarmId.toInt() + SNOOZE_OFFSET
        cancelCode(context, am, code, alarmId)
        setAlarmClock(context, am, code, triggerAt, alarmId)
    }

    private fun setAlarmClock(context: Context, am: AlarmManager, requestCode: Int, triggerAt: Long, alarmId: Long) {
        val pi = ringPendingIntent(context, requestCode, alarmId)
        // 시스템 '다음 알람' 표시를 누르면 알람 목록이 열리게 한다.
        // (울림 화면(RingActivity)은 실제로 울릴 때만 뜨도록 여기서 가리키지 않는다)
        val showIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
        try {
            am.setAlarmClock(info, pi)
        } catch (e: SecurityException) {
            // 정확한 알람 권한이 회수된 경우: 대략 알람으로라도 울리게 한다.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun cancelCode(context: Context, am: AlarmManager, requestCode: Int, alarmId: Long) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            ringIntent(context, requestCode, alarmId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    /** 일반 예약 + 스누즈 예약을 모두 취소한다. */
    fun cancel(context: Context, alarmId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelCode(context, am, alarmId.toInt(), alarmId)
        cancelCode(context, am, alarmId.toInt() + SNOOZE_OFFSET, alarmId)
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return am.canScheduleExactAlarms()
        }
        return true
    }
}
