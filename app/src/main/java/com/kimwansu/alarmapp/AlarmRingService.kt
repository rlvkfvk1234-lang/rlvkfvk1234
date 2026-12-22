package com.kimwansu.alarmapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * 알람이 울리는 동안 소리(8초 페이드인) + 진동 + 잠금화면 전체 화면 알림을 담당하는 전경 서비스.
 *
 * "알람 끄기" / 스누즈를 누르는 순간 RingActivity 가 stopNow() 를 불러 소리·진동을
 * 즉시 끊는다 (광고가 뜨기 전에).
 */
class AlarmRingService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var ringing = false
    private var alarmId: Long = -1L
    private var snooze: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopAll()
            stopSelf()
            return START_NOT_STICKY
        }
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val alarm = AlarmStore.find(this, id)
        if (alarm == null) {
            stopAll()
            stopSelf()
            return START_NOT_STICKY
        }
        alarmId = id
        currentAlarmId = id
        snooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false)

        ensureChannel()
        val notification = buildNotification(alarm)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startForeground failed", e)
            try {
                launchRingActivity(id, snooze)
            } catch (e2: Exception) {
                // ignore
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (!ringing) {
            ringing = true
            startRinging(alarm)
        }
        // 잠금화면 위 전체 화면 인텐트가 대신 띄워 주지만, 허용되는 기기에서는 바로 화면도 띄워 본다.
        try {
            launchRingActivity(id, snooze)
        } catch (e: Exception) {
            // Android 10+ 백그라운드 활동 시작 제한 → 알림의 전체 화면 인텐트가 대신 띄운다.
        }
        return START_NOT_STICKY
    }

    private fun launchRingActivity(id: Long, isSnooze: Boolean) {
        val ring = Intent(this, RingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
            putExtra(AlarmScheduler.EXTRA_SNOOZE, isSnooze)
        }
        startActivity(ring)
    }

    private fun startRinging(alarm: Alarm) {
        acquireWakeLock()
        if (alarm.vibrate) startVibration()
        if (alarm.sound) startSound(alarm.soundKey)
    }

    private fun startSound(soundKey: String) {
        val option = SoundOption.byKey(soundKey)
        if (option.rawResId == 0) {
            startSystemAlarmSound()
            return
        }
        try {
            val mp = createRawPlayer(option.rawResId)
                ?: throw IllegalStateException("MediaPlayer returned null")
            mp.setVolume(FADE_START_VOLUME, FADE_START_VOLUME)
            mp.start()
            mediaPlayer = mp
            startFadeIn(mp)
        } catch (e: Exception) {
            Log.w(TAG, "built-in sound failed, falling back to system alarm tone", e)
            startSystemAlarmSound()
        }
    }

    /**
     * res/raw 의 내장 알람음 플레이어. 준비(prepare)까지 끝난 상태로 돌려준다.
     * 알람 스트림(USAGE_ALARM)으로 재생하도록 prepare 전에 AudioAttributes 를 정한다.
     */
    private fun createRawPlayer(resId: Int): MediaPlayer? {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        try {
            val afd = resources.openRawResourceFd(resId)
            if (afd != null) {
                val mp = MediaPlayer()
                try {
                    mp.setAudioAttributes(attrs)
                    afd.use { fd -> mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
                    mp.isLooping = true
                    mp.prepare()
                    return mp
                } catch (e: Exception) {
                    try {
                        mp.release()
                    } catch (x: Exception) {
                        // ignore
                    }
                    throw e
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "openRawResourceFd failed, falling back to MediaPlayer.create", e)
        }
        val mp = MediaPlayer.create(this, resId) ?: return null
        mp.setAudioAttributes(attrs)
        mp.isLooping = true
        return mp
    }

    private fun startSystemAlarmSound() {
        try {
            var uri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (uri == null) return
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(applicationContext, uri)
            mp.isLooping = true
            mp.prepare()
            mp.setVolume(FADE_START_VOLUME, FADE_START_VOLUME)
            mp.start()
            mediaPlayer = mp
            startFadeIn(mp)
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer alarm tone failed, trying Ringtone", e)
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: return
                val r = RingtoneManager.getRingtone(applicationContext, uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) r.isLooping = true
                r.play()
                ringtone = r
            } catch (e2: Exception) {
                Log.w(TAG, "system alarm tone failed", e2)
            }
        }
    }

    /** 볼륨을 8초에 걸쳐 아주 작은 소리에서 서서히 올린다. */
    private fun startFadeIn(mp: MediaPlayer) {
        val startedAt = SystemClock.elapsedRealtime()
        val run = object : Runnable {
            override fun run() {
                if (mediaPlayer !== mp || !ringing) return
                val elapsed = (SystemClock.elapsedRealtime() - startedAt).toFloat()
                val p = (elapsed / FADE_IN_MS).coerceIn(0f, 1f)
                val v = FADE_START_VOLUME + (1f - FADE_START_VOLUME) * p
                try {
                    mp.setVolume(v, v)
                } catch (e: Exception) {
                    return
                }
                if (p < 1f) handler.postDelayed(this, 100L)
            }
        }
        handler.post(run)
    }

    private fun startVibration() {
        try {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!v.hasVibrator()) return
            val pattern = longArrayOf(0L, 800L, 600L, 800L, 600L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, 0)
            }
            vibrator = v
        } catch (e: Exception) {
            Log.w(TAG, "vibration failed", e)
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ddakkaeum:ring")
            wl.setReferenceCounted(false)
            wl.acquire(10 * 60 * 1000L)
            wakeLock = wl
        } catch (e: Exception) {
            Log.w(TAG, "wake lock failed", e)
        }
    }

    private fun buildNotification(alarm: Alarm): Notification {
        val fullIntent = Intent(this, RingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_SNOOZE, snooze)
        }
        val pi = PendingIntent.getActivity(
            this,
            1,
            fullIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = AlarmTime.formatTime(alarm.hour, alarm.minute) + " 알람"
        val text = if (alarm.label.isNotBlank()) alarm.label else "딱깨움 알람"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setSound(null)
            .setVibrate(null)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(CHANNEL_ID, "알람 울림", NotificationManager.IMPORTANCE_HIGH)
                ch.description = "알람이 울릴 때 표시되는 알림"
                ch.enableVibration(false)
                ch.setSound(null, null)
                ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                nm.createNotificationChannel(ch)
            }
        }
    }

    /** 소리·진동·알림·워크락을 즉시 멈춘다. 여러 번 불려도 안전하다. */
    fun stopAll() {
        ringing = false
        handler.removeCallbacksAndMessages(null)
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (e: Exception) {
                // 이미 해제됐을 수 있다
            }
            try {
                mp.release()
            } catch (e: Exception) {
                // ignore
            }
        }
        val rt = ringtone
        ringtone = null
        if (rt != null) {
            try {
                rt.stop()
            } catch (e: Exception) {
                // ignore
            }
        }
        val vb = vibrator
        vibrator = null
        if (vb != null) {
            try {
                vb.cancel()
            } catch (e: Exception) {
                // ignore
            }
        }
        val wl = wakeLock
        wakeLock = null
        if (wl != null) {
            try {
                if (wl.isHeld) wl.release()
            } catch (e: Exception) {
                // ignore
            }
        }
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            // ignore
        }
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_ID)
        } catch (e: Exception) {
            // ignore
        }
    }

    override fun onDestroy() {
        isRunning = false
        if (currentAlarmId == alarmId) currentAlarmId = -1L
        stopAll()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "alarm_ring_channel"
        const val NOTIF_ID = 7001
        const val ACTION_START = "com.kimwansu.alarmapp.action.START_RING"
        const val ACTION_STOP = "com.kimwansu.alarmapp.action.STOP_RING"
        private const val FADE_IN_MS = 8000f
        private const val FADE_START_VOLUME = 0.06f
        private const val TAG = "AlarmRingService"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var currentAlarmId: Long = -1L
            private set

        @Volatile
        private var instance: AlarmRingService? = null

        /** 소리·진동을 동기적으로 즉시 멈추고 서비스를 종료한다. */
        fun stopNow(context: Context) {
            try {
                instance?.stopAll()
            } catch (e: Exception) {
                // ignore
            }
            try {
                context.stopService(Intent(context, AlarmRingService::class.java))
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}
