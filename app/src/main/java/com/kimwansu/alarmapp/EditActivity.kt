package com.kimwansu.alarmapp

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

/** 알람 추가 / 수정 화면. */
class EditActivity : AppCompatActivity() {

    private var alarmId: Long = -1L
    private var existing: Alarm? = null

    private var daysMask: Int = 0
    private var snoozeMinutes: Int = 5
    private var selectedSoundKey: String = SoundOption.DEFAULT_KEY

    private lateinit var timePicker: TimePicker
    private lateinit var repeatSummary: TextView
    private lateinit var dayButtons: Array<TextView>
    private lateinit var presetChips: Array<TextView>
    private lateinit var labelInput: EditText
    private lateinit var soundSwitch: SwitchCompat
    private lateinit var vibrateSwitch: SwitchCompat
    private lateinit var soundRows: Array<LinearLayout>
    private lateinit var soundDots: Array<TextView>
    private lateinit var previewButton: TextView
    private lateinit var snoozeChips: Array<TextView>

    private var previewPlayer: MediaPlayer? = null
    private var previewRingtone: Ringtone? = null
    private var previewStopRunnable: Runnable? = null
    private val previewHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
        existing = if (alarmId >= 0) AlarmStore.find(this, alarmId) else null
        val e = existing
        if (e != null) {
            daysMask = e.days
            snoozeMinutes = e.snoozeMinutes
            selectedSoundKey = e.soundKey
        } else {
            daysMask = 0
            snoozeMinutes = 5
            selectedSoundKey = SoundOption.DEFAULT_KEY
        }
        buildUi()
        updateDayUi()
        updateSoundUi()
        updateSnoozeUi()
    }

    override fun onStop() {
        super.onStop()
        stopPreview()
    }

    override fun onDestroy() {
        stopPreview()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- UI

    private fun buildUi() {
        val root = FrameLayout(this)
        root.setBackgroundColor(Palette.BG)

        val outer = LinearLayout(this)
        outer.orientation = LinearLayout.VERTICAL
        root.addView(
            outer,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        // 상단 바
        val topBar = LinearLayout(this)
        topBar.orientation = LinearLayout.HORIZONTAL
        topBar.gravity = Gravity.CENTER_VERTICAL
        topBar.setPadding(dp(12), dp(10), dp(12), dp(6))
        val cancelBtn = textView("취소", 16f, Palette.TEXT_SUB, true)
        cancelBtn.setPadding(dp(12), dp(10), dp(12), dp(10))
        cancelBtn.setOnClickListener { finish() }
        topBar.addView(cancelBtn)
        val title = textView(if (existing != null) "알람 수정" else "알람 추가", 20f, Palette.TEXT, true)
        title.gravity = Gravity.CENTER
        topBar.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val deleteTop = textView("삭제", 16f, Palette.ACCENT, true)
        deleteTop.setPadding(dp(12), dp(10), dp(12), dp(10))
        deleteTop.visibility = if (existing != null) View.VISIBLE else View.INVISIBLE
        deleteTop.setOnClickListener { onDeleteClicked() }
        topBar.addView(deleteTop)
        outer.addView(topBar)

        // 스크롤 내용
        val scroll = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(20), dp(4), dp(20), dp(24))
        scroll.addView(
            col,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        )
        outer.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // 시간 선택
        timePicker = TimePicker(this)
        timePicker.setIs24HourView(false)
        timePicker.setBackgroundColor(Color.TRANSPARENT)
        val e = existing
        if (e != null) {
            timePicker.hour = e.hour
            timePicker.minute = e.minute
        } else {
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.HOUR_OF_DAY, 1)
            timePicker.hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            timePicker.minute = 0
        }
        val tplp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        tplp.gravity = Gravity.CENTER_HORIZONTAL
        tplp.topMargin = dp(4)
        col.addView(timePicker, tplp)

        // 반복
        col.addView(spaceTop(dp(8)))
        val repeatHeader = LinearLayout(this)
        repeatHeader.orientation = LinearLayout.HORIZONTAL
        repeatHeader.gravity = Gravity.CENTER_VERTICAL
        repeatHeader.addView(
            textView("반복", 15f, Palette.TEXT_SUB, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        repeatSummary = textView("", 14f, Palette.ACCENT, true)
        repeatHeader.addView(repeatSummary)
        col.addView(repeatHeader)

        val dayRow = LinearLayout(this)
        dayRow.orientation = LinearLayout.HORIZONTAL
        val drlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        drlp.topMargin = dp(10)
        dayButtons = Array(7) { i ->
            val tv = textView(AlarmTime.DAY_LABELS[i], 15f, Palette.TEXT_SUB, true)
            tv.gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(0, dp(42), 1f)
            lp.setMargins(dp(2), 0, dp(2), 0)
            tv.layoutParams = lp
            tv.setOnClickListener {
                daysMask = daysMask xor (1 shl i)
                updateDayUi()
            }
            dayRow.addView(tv)
            tv
        }
        col.addView(dayRow, drlp)

        val presetRow = LinearLayout(this)
        presetRow.orientation = LinearLayout.HORIZONTAL
        val prlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        prlp.topMargin = dp(10)
        val presetLabels = arrayOf("매일", "평일", "주말", "한 번만")
        val presetValues = intArrayOf(127, 31, 96, 0)
        presetChips = Array(4) { i ->
            val tv = textView(presetLabels[i], 13f, Palette.TEXT_SUB, true)
            tv.gravity = Gravity.CENTER
            tv.setPadding(dp(4), dp(8), dp(4), dp(8))
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(dp(3), 0, dp(3), 0)
            tv.layoutParams = lp
            tv.setOnClickListener {
                daysMask = presetValues[i]
                updateDayUi()
            }
            presetRow.addView(tv)
            tv
        }
        col.addView(presetRow, prlp)

        // 알람 이름
        val labelTitle = textView("알람 이름", 15f, Palette.TEXT_SUB, true)
        val ltlp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        ltlp.topMargin = dp(22)
        col.addView(labelTitle, ltlp)

        labelInput = EditText(this)
        labelInput.hint = "예: 기상, 약 먹기"
        labelInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        labelInput.setTextColor(Palette.TEXT)
        labelInput.setHintTextColor(Palette.HINT)
        labelInput.background = rounded(Palette.CARD, 16, Palette.STROKE, 1)
        labelInput.setPadding(dp(16), dp(14), dp(16), dp(14))
        labelInput.isSingleLine = true
        labelInput.inputType = InputType.TYPE_CLASS_TEXT
        labelInput.imeOptions = EditorInfo.IME_ACTION_DONE
        if (e != null) {
            labelInput.setText(e.label)
            labelInput.setSelection(labelInput.text.length)
        }
        val lilp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lilp.topMargin = dp(10)
        col.addView(labelInput, lilp)

        // 소리 카드
        val soundCard = LinearLayout(this)
        soundCard.orientation = LinearLayout.VERTICAL
        soundCard.background = rounded(Palette.CARD, 22, Palette.STROKE, 1)
        soundCard.setPadding(dp(16), dp(14), dp(16), dp(14))
        val sclp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        sclp.topMargin = dp(22)
        col.addView(soundCard, sclp)

        val soundHeader = LinearLayout(this)
        soundHeader.orientation = LinearLayout.HORIZONTAL
        soundHeader.gravity = Gravity.CENTER_VERTICAL
        soundHeader.addView(
            textView("알람 소리", 16f, Palette.TEXT, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        soundSwitch = makeSwitch()
        soundSwitch.isChecked = if (e != null) e.sound else true
        soundSwitch.setOnCheckedChangeListener { _, _ ->
            if (!soundSwitch.isChecked) stopPreview()
        }
        soundHeader.addView(soundSwitch)
        soundCard.addView(soundHeader)

        // 소리 선택 목록 (3종 내장 + 휴대폰 기본 알람음)
        val soundListLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        soundListLp.topMargin = dp(8)
        val soundList = LinearLayout(this)
        soundList.orientation = LinearLayout.VERTICAL
        soundRows = Array(SoundOption.ALL.size) { i ->
            val opt = SoundOption.ALL[i]
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(14), dp(11), dp(14), dp(11))
            val rlp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            rlp.bottomMargin = dp(6)
            row.layoutParams = rlp
            val name = textView(SoundOption.displayName(opt.key), 15f, Palette.TEXT, false)
            row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            val dot = textView("●", 15f, Palette.ACCENT, false)
            row.addView(dot)
            row.setOnClickListener {
                selectedSoundKey = opt.key
                if (!soundSwitch.isChecked) soundSwitch.isChecked = true
                stopPreview()
                updateSoundUi()
                startPreview()
            }
            soundList.addView(row)
            row
        }
        soundDots = Array(SoundOption.ALL.size) { i ->
            (soundRows[i].getChildAt(1) as TextView)
        }
        soundCard.addView(soundList, soundListLp)

        // 미리듣기 버튼
        val previewRow = LinearLayout(this)
        previewRow.orientation = LinearLayout.HORIZONTAL
        val prvLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        prvLp.topMargin = dp(4)
        previewButton = textView("▶ 미리듣기", 15f, Palette.ACCENT, true)
        previewButton.gravity = Gravity.CENTER
        previewButton.setPadding(dp(18), dp(12), dp(18), dp(12))
        previewButton.background = ripple(rounded(Palette.ACCENT_SOFT, 16), 0x33FF5A3C)
        previewButton.setOnClickListener { onPreviewClicked() }
        previewRow.addView(
            previewButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        soundCard.addView(previewRow, prvLp)

        // 진동 · 스누즈 카드
        val etcCard = LinearLayout(this)
        etcCard.orientation = LinearLayout.VERTICAL
        etcCard.background = rounded(Palette.CARD, 22, Palette.STROKE, 1)
        etcCard.setPadding(dp(16), dp(14), dp(16), dp(14))
        val eclp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        eclp.topMargin = dp(16)
        col.addView(etcCard, eclp)

        val vibRow = LinearLayout(this)
        vibRow.orientation = LinearLayout.HORIZONTAL
        vibRow.gravity = Gravity.CENTER_VERTICAL
        vibRow.addView(
            textView("진동", 16f, Palette.TEXT, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        vibrateSwitch = makeSwitch()
        vibrateSwitch.isChecked = if (e != null) e.vibrate else true
        vibRow.addView(vibrateSwitch)
        etcCard.addView(vibRow)

        val divider = View(this)
        divider.setBackgroundColor(Palette.DIVIDER)
        val dlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        dlp.topMargin = dp(14)
        dlp.bottomMargin = dp(14)
        etcCard.addView(divider, dlp)

        val snoozeHeader = LinearLayout(this)
        snoozeHeader.orientation = LinearLayout.HORIZONTAL
        snoozeHeader.gravity = Gravity.CENTER_VERTICAL
        snoozeHeader.addView(
            textView("스누즈", 16f, Palette.TEXT, true),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        val skipLabel = textView("알람 끄기 화면에 다시 울림 버튼 표시", 12f, Palette.TEXT_SUB, false)
        snoozeHeader.addView(skipLabel)
        etcCard.addView(snoozeHeader)

        val snoozeRow = LinearLayout(this)
        snoozeRow.orientation = LinearLayout.HORIZONTAL
        val srLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        srLp.topMargin = dp(10)
        val snoozeLabels = arrayOf("없음", "5분", "10분")
        val snoozeValues = intArrayOf(0, 5, 10)
        snoozeChips = Array(3) { i ->
            val tv = textView(snoozeLabels[i], 14f, Palette.TEXT_SUB, true)
            tv.gravity = Gravity.CENTER
            tv.setPadding(dp(4), dp(10), dp(4), dp(10))
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(dp(3), 0, dp(3), 0)
            tv.layoutParams = lp
            tv.setOnClickListener {
                snoozeMinutes = snoozeValues[i]
                updateSnoozeUi()
            }
            snoozeRow.addView(tv)
            tv
        }
        etcCard.addView(snoozeRow, srLp)

        // 하단 저장 버튼
        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.setPadding(dp(20), dp(8), dp(20), dp(16))
        val saveBtn = textView("저장", 20f, Palette.WHITE, true)
        saveBtn.gravity = Gravity.CENTER
        saveBtn.background = ripple(rounded(Palette.ACCENT, 24), 0x55FFFFFF)
        saveBtn.setOnClickListener { onSaveClicked() }
        bottom.addView(
            saveBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(60))
        )
        outer.addView(bottom)

        applyEdgeToEdge(this, root)
        setContentView(root)
    }

    private fun makeSwitch(): SwitchCompat {
        val sw = SwitchCompat(this)
        sw.setThumbTintList(ColorStateList.valueOf(Palette.ACCENT))
        sw.setTrackTintList(
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf(-android.R.attr.state_checked)),
                intArrayOf(Palette.ON_TRACK, Palette.OFF_TRACK)
            )
        )
        return sw
    }

    private fun spaceTop(dpValue: Int): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(dpValue)
        )
        return v
    }

    private fun updateDayUi() {
        for (i in 0..6) {
            val on = ((daysMask shr i) and 1) == 1
            val b = dayButtons[i]
            b.background = rounded(if (on) Palette.ACCENT else Palette.CHIP_OFF, 21)
            b.setTextColor(if (on) Palette.WHITE else Palette.TEXT_SUB)
        }
        val presetValues = intArrayOf(127, 31, 96, 0)
        for (i in presetChips.indices) {
            val on = daysMask == presetValues[i]
            presetChips[i].background = rounded(
                if (on) Palette.ACCENT_SOFT else Palette.CARD,
                14,
                if (on) Palette.ACCENT else Palette.STROKE,
                1
            )
            presetChips[i].setTextColor(if (on) Palette.ACCENT else Palette.TEXT_SUB)
        }
        repeatSummary.text = AlarmTime.repeatText(daysMask)
    }

    private fun updateSoundUi() {
        for (i in SoundOption.ALL.indices) {
            val opt = SoundOption.ALL[i]
            val on = opt.key == selectedSoundKey
            soundRows[i].background = rounded(
                if (on) Palette.ACCENT_SOFT else Palette.CHIP_OFF,
                14,
                if (on) Palette.ACCENT else null,
                if (on) 1 else 0
            )
            (soundRows[i].getChildAt(0) as TextView).setTextColor(if (on) Palette.ACCENT else Palette.TEXT)
            (soundRows[i].getChildAt(0) as TextView).setTypeface(
                Typeface.create(Typeface.DEFAULT, if (on) Typeface.BOLD else Typeface.NORMAL)
            )
            soundDots[i].visibility = if (on) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun updateSnoozeUi() {
        val snoozeValues = intArrayOf(0, 5, 10)
        for (i in snoozeChips.indices) {
            val on = snoozeMinutes == snoozeValues[i]
            snoozeChips[i].background = rounded(
                if (on) Palette.ACCENT_SOFT else Palette.CHIP_OFF,
                14,
                if (on) Palette.ACCENT else null,
                if (on) 1 else 0
            )
            snoozeChips[i].setTextColor(if (on) Palette.ACCENT else Palette.TEXT_SUB)
        }
    }

    // ---------------------------------------------------------------- 미리듣기

    private fun onPreviewClicked() {
        if (previewPlayer != null || previewRingtone != null) {
            stopPreview()
            return
        }
        if (!soundSwitch.isChecked) soundSwitch.isChecked = true
        startPreview()
    }

    private fun startPreview() {
        stopPreview()
        val option = SoundOption.byKey(selectedSoundKey)
        try {
            if (option.rawResId != 0) {
                val mp = MediaPlayer.create(this, option.rawResId) ?: return
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                mp.isLooping = false
                mp.setVolume(0.85f, 0.85f)
                mp.setOnCompletionListener { stopPreview() }
                mp.start()
                previewPlayer = mp
            } else {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: return
                val r = RingtoneManager.getRingtone(applicationContext, uri)
                r.play()
                previewRingtone = r
            }
            val stopRun = Runnable { stopPreview() }
            previewStopRunnable = stopRun
            previewHandler.postDelayed(stopRun, 15000L)
            previewButton.text = "■ 정지"
        } catch (e: Exception) {
            Toast.makeText(this, "이 소리를 재생할 수 없어요", Toast.LENGTH_SHORT).show()
            stopPreview()
        }
    }

    private fun stopPreview() {
        val r = previewStopRunnable
        previewStopRunnable = null
        if (r != null) previewHandler.removeCallbacks(r)
        val mp = previewPlayer
        previewPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (e: Exception) {
                // ignore
            }
            try {
                mp.release()
            } catch (e: Exception) {
                // ignore
            }
        }
        val rt = previewRingtone
        previewRingtone = null
        if (rt != null) {
            try {
                rt.stop()
            } catch (e: Exception) {
                // ignore
            }
        }
        if (::previewButton.isInitialized) previewButton.text = "▶ 미리듣기"
    }

    // ---------------------------------------------------------------- 저장 / 삭제

    private fun onSaveClicked() {
        stopPreview()
        val hour = timePicker.hour
        val minute = timePicker.minute
        val label = labelInput.text.toString().trim()
        val soundOn = soundSwitch.isChecked
        val vibrateOn = vibrateSwitch.isChecked

        val a = existing
        if (a != null) {
            a.hour = hour
            a.minute = minute
            a.days = daysMask
            a.label = label
            a.sound = soundOn
            a.vibrate = vibrateOn
            a.snoozeMinutes = snoozeMinutes
            a.soundKey = selectedSoundKey
            a.enabled = true
            AlarmStore.upsert(this, a)
            AlarmScheduler.schedule(this, a)
        } else {
            val list = AlarmStore.load(this)
            var maxId = 0L
            for (x in list) if (x.id > maxId) maxId = x.id
            val n = Alarm(
                id = maxId + 1,
                hour = hour,
                minute = minute,
                days = daysMask,
                label = label,
                sound = soundOn,
                vibrate = vibrateOn,
                snoozeMinutes = snoozeMinutes,
                soundKey = selectedSoundKey,
                enabled = true
            )
            AlarmStore.upsert(this, n)
            AlarmScheduler.schedule(this, n)
        }
        if (!AlarmScheduler.canScheduleExact(this)) {
            Toast.makeText(this, "정확한 알람 권한이 꺼져 있어 알람이 늦게 울릴 수 있어요", Toast.LENGTH_LONG).show()
        }
        Toast.makeText(this, AlarmTime.formatTime(hour, minute) + " 알람 저장", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun onDeleteClicked() {
        val a = existing ?: return
        stopPreview()
        AlarmScheduler.cancel(this, a.id)
        AlarmStore.remove(this, a.id)
        finish()
    }

    companion object {
        const val EXTRA_ALARM_ID = "edit_alarm_id"
    }
}
