package com.kimwansu.alarmapp

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat

/** 알람 목록 화면. */
class MainActivity : AppCompatActivity() {

    private lateinit var root: FrameLayout
    private lateinit var listContainer: LinearLayout
    private lateinit var nextAlarmView: TextView
    private lateinit var bannerView: LinearLayout
    private lateinit var bannerText: TextView
    private lateinit var bannerButton: TextView

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(this, "알림 권한이 없으면 알람 화면이 뜨지 않을 수 있어요", Toast.LENGTH_LONG).show()
            }
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        AdManager.preload(this)
        maybeAskNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun buildUi() {
        root = FrameLayout(this)
        root.setBackgroundColor(Palette.BG)

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        root.addView(
            content,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        // 헤더
        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setPadding(dp(24), dp(20), dp(24), dp(12))
        val title = textView("⏰ 딱깨움 알람", 26f, Palette.TEXT, true)
        header.addView(title)
        nextAlarmView = textView("", 15f, Palette.TEXT_SUB, false)
        val nlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        nlp.topMargin = dp(6)
        header.addView(nextAlarmView, nlp)
        content.addView(header)

        // 권한 안내 배너 (필요할 때만 보임)
        bannerView = LinearLayout(this)
        bannerView.orientation = LinearLayout.HORIZONTAL
        bannerView.gravity = Gravity.CENTER_VERTICAL
        bannerView.background = rounded(Palette.BANNER, 18, Palette.BANNER_STROKE, 1)
        bannerView.setPadding(dp(16), dp(10), dp(10), dp(10))
        bannerText = textView("", 14f, Palette.BANNER_TEXT, false)
        bannerText.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        bannerView.addView(bannerText)
        bannerButton = textView("허용", 14f, Palette.WHITE, true)
        bannerButton.gravity = Gravity.CENTER
        bannerButton.setPadding(dp(14), dp(8), dp(14), dp(8))
        bannerButton.background = ripple(rounded(Palette.ACCENT, 14), 0x55FFFFFF)
        bannerButton.setOnClickListener { onBannerClicked() }
        bannerView.addView(bannerButton)
        val blp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        blp.setMargins(dp(20), 0, dp(20), dp(8))
        content.addView(bannerView, blp)

        // 알람 목록 (스크롤)
        val scroll = ScrollView(this)
        val listHolder = LinearLayout(this)
        listHolder.orientation = LinearLayout.VERTICAL
        listHolder.setPadding(dp(20), dp(8), dp(20), dp(96))
        scroll.addView(
            listHolder,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        )
        content.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        listContainer = listHolder

        // 추가 버튼 (FAB)
        val fab = TextView(this)
        fab.text = "+"
        fab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
        fab.setTextColor(Palette.WHITE)
        fab.gravity = Gravity.CENTER
        fab.background = ripple(rounded(Palette.ACCENT, 32), 0x55FFFFFF)
        fab.elevation = dp(8).toFloat()
        fab.setOnClickListener { startActivity(Intent(this, EditActivity::class.java)) }
        val fabLp = FrameLayout.LayoutParams(dp(64), dp(64), Gravity.END or Gravity.BOTTOM)
        fabLp.setMargins(dp(20), dp(20), dp(20), dp(20))
        root.addView(fab, fabLp)

        applyEdgeToEdge(this, root)
        setContentView(root)
    }

    private fun refresh() {
        refreshBanner()

        val alarms = AlarmStore.load(this)
        listContainer.removeAllViews()
        if (alarms.isEmpty()) {
            val empty = textView("아직 알람이 없어요.\n오른쪽 아래 + 버튼으로\n첫 알람을 만들어 보세요.", 17f, Palette.TEXT_SUB, false)
            empty.gravity = Gravity.CENTER
            val elp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            elp.setMargins(0, dp(90), 0, 0)
            listContainer.addView(empty, elp)
        } else {
            val sorted = alarms.sortedWith(
                compareBy({ if (it.enabled) 0 else 1 }, { it.hour }, { it.minute })
            )
            for (a in sorted) listContainer.addView(buildAlarmCard(a))
        }

        // 다음 알람 요약
        val now = System.currentTimeMillis()
        var nextAt = Long.MAX_VALUE
        for (a in alarms) {
            if (!a.enabled) continue
            val t = AlarmTime.nextTriggerMillis(a.hour, a.minute, a.days, now)
            if (t < nextAt) nextAt = t
        }
        nextAlarmView.text = if (nextAt == Long.MAX_VALUE) {
            "예약된 알람이 없어요"
        } else {
            "다음 알람 · " + AlarmTime.formatTimeOfMillis(nextAt) + " · " + AlarmTime.remainingText(nextAt, now)
        }
    }

    private fun buildAlarmCard(alarm: Alarm): View {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = ripple(rounded(Palette.CARD, 24, Palette.STROKE, 1), 0x22FF5A3C)
        card.elevation = dp(2).toFloat()
        card.setPadding(dp(20), dp(16), dp(14), dp(12))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(14)
        card.layoutParams = lp

        // 윗줄: 큰 시간 + 켜기/끄기 스위치
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        val timeText = textView(
            AlarmTime.formatTime(alarm.hour, alarm.minute),
            34f,
            if (alarm.enabled) Palette.TEXT else Palette.TEXT_SUB,
            true
        )
        top.addView(timeText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val sw = SwitchCompat(this)
        sw.isChecked = alarm.enabled
        sw.setThumbTintList(ColorStateList.valueOf(Palette.ACCENT))
        sw.setTrackTintList(
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf(-android.R.attr.state_checked)),
                intArrayOf(Palette.ON_TRACK, Palette.OFF_TRACK)
            )
        )
        sw.setOnCheckedChangeListener { _, isChecked ->
            alarm.enabled = isChecked
            AlarmStore.upsert(this, alarm)
            if (isChecked) {
                AlarmScheduler.schedule(this, alarm)
                if (!AlarmScheduler.canScheduleExact(this)) {
                    Toast.makeText(this, "정확한 알람 권한이 꺼져 있어 알람이 늦게 울릴 수 있어요", Toast.LENGTH_LONG).show()
                }
            } else {
                AlarmScheduler.cancel(this, alarm.id)
            }
            refresh()
        }
        top.addView(sw)
        card.addView(top)

        // 아랫줄: 반복 요일 · 이름 · 삭제
        val mid = LinearLayout(this)
        mid.orientation = LinearLayout.HORIZONTAL
        mid.gravity = Gravity.CENTER_VERTICAL
        val mlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        mlp.topMargin = dp(6)

        val infoCol = LinearLayout(this)
        infoCol.orientation = LinearLayout.VERTICAL
        val repeatText = textView(
            AlarmTime.repeatText(alarm.days),
            15f,
            if (alarm.enabled) Palette.ACCENT else Palette.TEXT_SUB,
            true
        )
        infoCol.addView(repeatText)
        val subLabel = when {
            alarm.label.isNotBlank() -> alarm.label
            !alarm.sound -> "소리 없음"
            else -> SoundOption.byKey(alarm.soundKey).title
        }
        val subText = textView(subLabel, 14f, Palette.TEXT_SUB, false)
        val slp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        slp.topMargin = dp(3)
        infoCol.addView(subText, slp)
        mid.addView(infoCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val deleteBtn = textView("삭제", 14f, Palette.TEXT_SUB, true)
        deleteBtn.setPadding(dp(14), dp(8), dp(6), dp(8))
        deleteBtn.setOnClickListener { confirmDelete(alarm) }
        mid.addView(deleteBtn)
        card.addView(mid, mlp)

        card.setOnClickListener {
            val i = Intent(this, EditActivity::class.java)
            i.putExtra(EditActivity.EXTRA_ALARM_ID, alarm.id)
            startActivity(i)
        }
        return card
    }

    private fun confirmDelete(alarm: Alarm) {
        AlertDialog.Builder(this)
            .setTitle("알람 삭제")
            .setMessage(AlarmTime.formatTime(alarm.hour, alarm.minute) + " 알람을 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                AlarmScheduler.cancel(this, alarm.id)
                AlarmStore.remove(this, alarm.id)
                refresh()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    // ---------------------------------------------------------------- 권한

    private fun missingNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        }
        return false
    }

    private fun fullScreenIntentAllowed(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return nm.canUseFullScreenIntent()
        }
        return true
    }

    private fun refreshBanner() {
        val msg: String?
        val btn: String
        when {
            missingNotificationPermission() -> {
                msg = "알람이 울릴 때 화면을 띄우려면 알림 권한이 필요해요."
                btn = "허용"
            }
            !AlarmScheduler.canScheduleExact(this) -> {
                msg = "정확한 알람 권한이 꺼져 있어 알람이 늦게 울릴 수 있어요."
                btn = "설정"
            }
            !fullScreenIntentAllowed() -> {
                msg = "잠금화면 위 알람 화면 권한이 꺼져 있어요. 켜면 더 확실하게 울려요."
                btn = "설정"
            }
            else -> {
                msg = null
                btn = ""
            }
        }
        if (msg == null) {
            bannerView.visibility = View.GONE
        } else {
            bannerView.visibility = View.VISIBLE
            bannerText.text = msg
            bannerButton.text = btn
        }
    }

    private fun onBannerClicked() {
        when {
            missingNotificationPermission() -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            !AlarmScheduler.canScheduleExact(this) -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + packageName)
                            )
                        )
                    } catch (e: Exception) {
                        openAppSettings()
                    }
                }
            }
            !fullScreenIntentAllowed() -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + packageName)
                            )
                        )
                    } catch (e: Exception) {
                        openAppSettings()
                    }
                }
            }
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName))
            )
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!missingNotificationPermission()) return
        val sp = getSharedPreferences("alarm_ui", Context.MODE_PRIVATE)
        if (sp.getBoolean("asked_notif", false)) return
        sp.edit().putBoolean("asked_notif", true).apply()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
