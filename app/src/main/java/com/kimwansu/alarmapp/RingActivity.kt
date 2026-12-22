package com.kimwansu.alarmapp

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * 알람이 울릴 때 잠금화면 위에 뜨는 전체 화면.
 * - [알람 끄기]: 소리·진동을 즉시 멈추고 → (준비된 전면 광고 1회) → 화면을 닫는다.
 * - [N분 뒤 다시 울림 (스누즈)]: 소리·진동을 즉시 멈추고 스누즈만 예약한다. (광고 없음)
 */
class RingActivity : AppCompatActivity() {

    private var alarmId: Long = -1L
    private var alarm: Alarm? = null
    private var handled = false

    private lateinit var timeView: TextView
    private lateinit var labelView: TextView
    private lateinit var dismissButton: TextView
    private lateinit var snoozeButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId < 0) alarmId = AlarmRingService.currentAlarmId
        alarm = AlarmStore.find(this, alarmId)
        if (alarm == null) {
            AlarmRingService.stopNow(this)
            finish()
            return
        }
        // 알림 권한 등으로 전경 서비스가 아직 안 떠 있으면, 화면이 떴으니 여기서 시작한다.
        if (!AlarmRingService.isRunning) {
            val svc = Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_START
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_SNOOZE, intent?.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false) ?: false)
            }
            try {
                ContextCompat.startForegroundService(this, svc)
            } catch (e: Exception) {
                // 서비스 시작이 막히면 화면만이라도 보여 준다.
            }
        }
        buildUi()
        bindAlarm()
        // 광고가 없거나 실패하면 알람 화면을 바로 닫는다
        AdManager.preload(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (newId >= 0 && newId != alarmId) {
            alarmId = newId
            handled = false
            alarm = AlarmStore.find(this, alarmId)
            bindAlarm()
        }
    }

    private fun buildUi() {
        val root = FrameLayout(this)
        root.setBackgroundColor(Palette.BG)

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER_HORIZONTAL
        column.setPadding(dp(28), dp(36), dp(28), dp(28))
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val tag = textView("⏰ 딱깨움 알람", 18f, Palette.ACCENT, true)
        column.addView(tag)
        column.addView(spacer(30))

        timeView = textView("", 76f, Palette.TEXT, true)
        timeView.gravity = Gravity.CENTER
        column.addView(timeView)
        column.addView(spacer(16))

        labelView = textView("", 22f, Palette.TEXT_SUB, false)
        labelView.gravity = Gravity.CENTER
        column.addView(labelView)
        column.addView(spacer(0, 1f))

        snoozeButton = textView("", 20f, Palette.ACCENT, true)
        snoozeButton.gravity = Gravity.CENTER
        snoozeButton.background = ripple(rounded(Palette.CARD, 24, Palette.ACCENT, 2), 0x33FF5A3C)
        snoozeButton.setOnClickListener { onSnoozeTapped() }
        val slp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64))
        slp.bottomMargin = dp(14)
        column.addView(snoozeButton, slp)

        dismissButton = textView("알람 끄기", 26f, Palette.WHITE, true)
        dismissButton.gravity = Gravity.CENTER
        dismissButton.background = ripple(rounded(Palette.ACCENT, 28), 0x55FFFFFF)
        dismissButton.setOnClickListener { onDismissTapped() }
        column.addView(
            dismissButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(88))
        )

        applyEdgeToEdge(this, root)
        setContentView(root)
    }

    private fun bindAlarm() {
        val a = alarm ?: return
        timeView.text = AlarmTime.formatTime(a.hour, a.minute)
        labelView.text = if (a.label.isNotBlank()) a.label else "딱깨움 알람"
        if (a.snoozeMinutes > 0) {
            snoozeButton.text = "${a.snoozeMinutes}분 뒤 다시 울림 (스누즈)"
            snoozeButton.visibility = android.view.View.VISIBLE
        } else {
            snoozeButton.visibility = android.view.View.GONE
        }
        dismissButton.isEnabled = true
        snoozeButton.isEnabled = true
    }

    /** 알람 끄기: 소리를 즉시 멈추고 → 전면 광고(준비된 경우) → 화면 닫기. */
    private fun onDismissTapped() {
        if (handled) return
        handled = true
        dismissButton.isEnabled = false
        snoozeButton.isEnabled = false

        // 1) 소리·진동 즉시 정지 (광고가 뜨기 전에)
        AlarmRingService.stopNow(this)

        // 2) 예약 정리 / 다음 알람 예약 (저장된 최신 상태를 다시 읽는다)
        val a = alarm
        if (a != null) {
            val latest = AlarmStore.find(this, a.id) ?: a
            if (latest.days == 0 || !latest.enabled) {
                // 한 번만 알람, 또는 울리는 동안 사용자가 꺼 둔 알람
                latest.enabled = false
                AlarmStore.upsert(this, latest)
                AlarmScheduler.cancel(this, latest.id)
            } else {
                AlarmScheduler.schedule(this, latest)
            }
        }

        // 3) 준비된 전면 광고를 1회 보여 주고, 닫히거나 실패하면 화면을 닫는다.
        AdManager.showIfReady(this) {
            finish()
        }
    }

    /** 스누즈: 소리를 즉시 멈추고 N분 뒤 다시 울리게 예약. 광고는 보여 주지 않는다. */
    private fun onSnoozeTapped() {
        if (handled) return
        handled = true
        dismissButton.isEnabled = false
        snoozeButton.isEnabled = false

        AlarmRingService.stopNow(this)

        val a = alarm
        if (a != null) {
            val latest = AlarmStore.find(this, a.id) ?: a
            val mins = if (latest.snoozeMinutes > 0) latest.snoozeMinutes else 5
            AlarmScheduler.cancel(this, latest.id)
            if (latest.days == 0 || latest.enabled) {
                // 반복 알람이면 다음 정규 회차도 다시 예약
                if (latest.days != 0) AlarmScheduler.schedule(this, latest)
                AlarmScheduler.scheduleSnooze(this, latest.id, mins)
            }
        }
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // 울리는 동안에는 뒤로가기로 닫지 않는다. '알람 끄기' 또는 '스누즈'만 허용.
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
