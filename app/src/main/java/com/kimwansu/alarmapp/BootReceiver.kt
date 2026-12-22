package com.kimwansu.alarmapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 재부팅·시간 변경·앱 업데이트 뒤에 켜져 있는 알람을 모두 다시 예약한다. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == QUICKBOOT_POWERON
        ) {
            val alarms = AlarmStore.load(context)
            for (a in alarms) {
                if (a.enabled) AlarmScheduler.schedule(context, a) else AlarmScheduler.cancel(context, a.id)
            }
        }
    }

    companion object {
        private const val QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
