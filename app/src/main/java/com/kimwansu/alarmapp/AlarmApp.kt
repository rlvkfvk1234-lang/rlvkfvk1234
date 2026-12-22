package com.kimwansu.alarmapp

import android.app.Application
import com.google.android.gms.ads.MobileAds

class AlarmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            MobileAds.initialize(this) { }
        } catch (e: Exception) {
            // 광고 초기화 실패가 알람 기능을 막지 않는다.
        }
    }
}
