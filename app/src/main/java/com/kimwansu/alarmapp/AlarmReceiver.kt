package com.kimwansu.alarmapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/** AlarmManager 예약이 도착하면 울림 서비스를 시작한다. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != ACTION_RING) return
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        val alarm = AlarmStore.find(context, alarmId) ?: return
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false)

        if (!isSnooze) {
            if (alarm.days != 0) {
                // 반복 알람: 울리는 순간 다음 회차를 미리 예약해 둔다 (화면을 못 봐도 다음 알람이 사라지지 않게).
                AlarmScheduler.schedule(context, alarm)
            } else {
                // 한 번만 알람: 울렸으니 꺼진 상태로 저장한다. (울림 화면·스누즈는 저장된 알람을 그대로 읽는다)
                alarm.enabled = false
                AlarmStore.upsert(context, alarm)
                AlarmScheduler.cancel(context, alarm.id)
            }
        }

        val svc = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE, isSnooze)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svc)
            } else {
                context.startService(svc)
            }
        } catch (e: Exception) {
            Log.w(TAG, "foreground service start failed, launching RingActivity directly", e)
            try {
                val ring = Intent(context, RingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE, isSnooze)
                }
                context.startActivity(ring)
            } catch (e2: Exception) {
                Log.w(TAG, "RingActivity launch failed", e2)
            }
        }
    }

    companion object {
        const val ACTION_RING = "com.kimwansu.alarmapp.action.RING"
        private const val TAG = "AlarmReceiver"
    }
}
