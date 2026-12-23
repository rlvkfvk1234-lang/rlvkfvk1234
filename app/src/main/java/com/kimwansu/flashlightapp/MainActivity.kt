package com.kimwansu.flashlightapp

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.kimwansu.flashlightapp.widget.PowerButtonView

class MainActivity : AppCompatActivity(), TorchController.Listener {

    private companion object {
        /** 스플래시/광고 로드 최대 대기 시간 — 넘으면 바로 플래시 화면을 보여 준다. */
        const val ENTRY_AD_TIMEOUT_MS = 2500L
        /** 백그라운드에서 돌아왔을 때 광고를 다시 보여 줄 최소 경과 시간. */
        const val RETURN_AD_COOLDOWN_MS = 30_000L
        const val PREFS_NAME = "flashlight_prefs"
        const val PREF_BRIGHTNESS = "brightness_level"
    }

    private lateinit var torch: TorchController
    private lateinit var powerButton: PowerButtonView
    private lateinit var statusText: TextView
    private lateinit var subStatusText: TextView
    private lateinit var onTint: View
    private lateinit var splashOverlay: View
    private lateinit var brightnessValue: TextView
    private lateinit var brightnessSeek: SeekBar
    private lateinit var brightnessUnsupported: TextView
    private lateinit var blinkChips: List<Pair<TorchController.BlinkMode, TextView>>
    private lateinit var screenLightCard: View

    private val mainHandler = Handler(Looper.getMainLooper())
    private var entryTimeoutRunnable: Runnable? = null
    private var errorMessage: String? = null
    private var updatingUi = false

    // 진입 광고 상태
    private var pendingEntryFlow = false
    private var firstResumeDone = false
    private var backgroundedAt = -1L
    private var showingInterstitial = false
    private var interstitialAd: InterstitialAd? = null
    private var loadingInterstitial = false
    private var adsInitialized = false
    private var suppressResumeAd = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupEdgeToEdge()

        powerButton = findViewById(R.id.powerButton)
        statusText = findViewById(R.id.statusText)
        subStatusText = findViewById(R.id.subStatusText)
        onTint = findViewById(R.id.onTint)
        splashOverlay = findViewById(R.id.splashOverlay)
        brightnessValue = findViewById(R.id.brightnessValue)
        brightnessSeek = findViewById(R.id.brightnessSeek)
        brightnessUnsupported = findViewById(R.id.brightnessUnsupported)
        screenLightCard = findViewById(R.id.screenLightCard)

        blinkChips = listOf(
            TorchController.BlinkMode.OFF to findViewById(R.id.chipOff),
            TorchController.BlinkMode.SLOW to findViewById(R.id.chipSlow),
            TorchController.BlinkMode.NORMAL to findViewById(R.id.chipNormal),
            TorchController.BlinkMode.FAST to findViewById(R.id.chipFast),
            TorchController.BlinkMode.SOS to findViewById(R.id.chipSos)
        )

        torch = TorchController(this, this)

        // 마지막으로 고른 밝기 복원 (없으면 기본값 = 최대)
        val savedLevel = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getInt(PREF_BRIGHTNESS, -1)
        if (savedLevel > 0) {
            torch.setStrengthLevel(savedLevel)
        }

        setupViews()
        renderAll()

        MobileAds.initialize(this) {
            adsInitialized = true
            if (isFinishing || isDestroyed) return@initialize
            if (pendingEntryFlow && !showingInterstitial && interstitialAd == null) {
                loadInterstitial()
            } else {
                preloadInterstitial()
            }
        }
        beginEntryFlow()
    }

    /**
     * targetSdk 36(Android 15/16)의 edge-to-edge 강제 환경에서도 상단 상태바·디스플레이 컷아웃,
     * 하단 내비게이션 바에 내용이 겹치지 않도록 스크롤 영역에 시스템 인셋만큼 여백을 준다.
     * (배경 그라데이션·켜짐 틴트·스플래시는 화면 전체를 그대로 채운다.)
     */
    @Suppress("DEPRECATION")
    private fun setupEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // 밝은 배경 뒤로 상태바·내비게이션 바가 비치므로 어두운 아이콘으로 표시한다.
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true

        // 인셋 영역에도 같은 배경 그라데이션이 이어지도록 바 색을 투명으로 둔다.
        window.statusBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.navigationBarColor = Color.TRANSPARENT
        }

        val root = findViewById<View>(R.id.root)
        val scroll = findViewById<ScrollView>(R.id.mainScroll)
        val baseLeft = scroll.paddingLeft
        val baseTop = scroll.paddingTop
        val baseRight = scroll.paddingRight
        val baseBottom = scroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            scroll.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun setupViews() {
        powerButton.setOnClickListener {
            errorMessage = null
            torch.togglePower()
        }

        blinkChips.forEach { (mode, view) ->
            view.setOnClickListener {
                errorMessage = null
                torch.setBlinkMode(mode)
            }
        }

        brightnessSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser || updatingUi) return
                errorMessage = null
                torch.setStrengthLevel(progress + 1)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        screenLightCard.setOnClickListener {
            errorMessage = null
            // 화면 조명에서 돌아오는 것은 '앱 재진입'이 아니므로 광고를 띄우지 않는다.
            suppressResumeAd = true
            torch.turnOffAll()
            startActivity(Intent(this, ScreenLightActivity::class.java))
        }
    }

    // ---------------------------------------------------------------------
    // 플래시 진입 광고 (앱 시작 / 30초 이상 백그라운드 후 복귀)
    // ---------------------------------------------------------------------

    private fun beginEntryFlow() {
        if (pendingEntryFlow || showingInterstitial) return
        pendingEntryFlow = true
        backgroundedAt = -1L
        showSplash()

        val timeout = Runnable {
            if (pendingEntryFlow && !showingInterstitial) {
                finishEntryFlow()
            }
        }
        entryTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, ENTRY_AD_TIMEOUT_MS)

        val readyAd = interstitialAd
        if (readyAd != null) {
            showInterstitial(readyAd)
        } else if (adsInitialized) {
            // 로딩이 오래 걸려도 2.5초 뒤엔 플래시 화면을 먼저 보여 준다.
            loadInterstitial()
        }
    }

    private fun loadInterstitial() {
        if (!adsInitialized) return
        if (loadingInterstitial || interstitialAd != null || showingInterstitial) return
        loadingInterstitial = true
        InterstitialAd.load(
            this,
            getString(R.string.admob_interstitial_id),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialAd = ad
                    if (pendingEntryFlow && !showingInterstitial) {
                        showInterstitial(ad)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    if (pendingEntryFlow && !showingInterstitial) {
                        // 오프라인이거나 광고가 없으면 바로 플래시 화면을 보여 준다.
                        finishEntryFlow()
                    }
                }
            }
        )
    }

    private fun preloadInterstitial() {
        if (!adsInitialized) return
        if (interstitialAd != null || loadingInterstitial || showingInterstitial) return
        loadInterstitial()
    }

    private fun showInterstitial(ad: InterstitialAd) {
        if (showingInterstitial) return
        showingInterstitial = true
        interstitialAd = null
        entryTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        entryTimeoutRunnable = null

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingInterstitial = false
                finishEntryFlow()
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                showingInterstitial = false
                finishEntryFlow()
                preloadInterstitial()
            }
        }

        try {
            ad.show(this)
        } catch (_: Exception) {
            showingInterstitial = false
            finishEntryFlow()
            preloadInterstitial()
        }
    }

    private fun finishEntryFlow() {
        if (!pendingEntryFlow && splashOverlay.visibility != View.VISIBLE) return
        pendingEntryFlow = false
        entryTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        entryTimeoutRunnable = null
        backgroundedAt = -1L
        hideSplash()
        mainHandler.postDelayed({ preloadInterstitial() }, 600L)
    }

    private fun showSplash() {
        splashOverlay.animate().cancel()
        splashOverlay.alpha = 1f
        splashOverlay.visibility = View.VISIBLE
    }

    private fun hideSplash() {
        if (splashOverlay.visibility != View.VISIBLE) return
        splashOverlay.animate().cancel()
        splashOverlay.animate()
            .alpha(0f)
            .setDuration(200L)
            .withEndAction {
                splashOverlay.visibility = View.GONE
                splashOverlay.alpha = 1f
            }
            .start()
    }

    // ---------------------------------------------------------------------
    // 생명주기
    // ---------------------------------------------------------------------

    override fun onResume() {
        super.onResume()
        if (!firstResumeDone) {
            firstResumeDone = true
            return
        }
        if (suppressResumeAd) {
            suppressResumeAd = false
            backgroundedAt = -1L
            renderAll()
            return
        }
        if (showingInterstitial || pendingEntryFlow) return
        val leftAt = backgroundedAt
        backgroundedAt = -1L
        if (leftAt >= 0 && SystemClock.elapsedRealtime() - leftAt >= RETURN_AD_COOLDOWN_MS) {
            beginEntryFlow()
        } else {
            renderAll()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!showingInterstitial && !suppressResumeAd) {
            backgroundedAt = SystemClock.elapsedRealtime()
        }
        // 깜빡임이 백그라운드에서 계속 돌지 않도록 정리 (켜 둔 밝은 플래시는 유지)
        torch.onAppBackground()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        torch.release()
        super.onDestroy()
    }

    // ---------------------------------------------------------------------
    // TorchController.Listener
    // ---------------------------------------------------------------------

    override fun onTorchStateChanged() {
        if (::torch.isInitialized) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putInt(PREF_BRIGHTNESS, torch.strengthLevel)
                .apply()
        }
        renderAll()
    }

    override fun onFlashError(message: String) {
        errorMessage = message
        renderAll()
    }

    // ---------------------------------------------------------------------
    // 화면 갱신
    // ---------------------------------------------------------------------

    private fun renderAll() {
        val active = torch.isActive
        val blinking = active && torch.blinkMode != TorchController.BlinkMode.OFF

        powerButton.setOn(active, animate = true)
        powerButton.alpha = if (torch.hasFlash) 1f else 0.4f

        statusText.text = when {
            !active -> getString(R.string.status_off)
            blinking -> getString(R.string.status_blinking)
            else -> getString(R.string.status_on)
        }
        statusText.setTextColor(getColor(if (active) R.color.status_on else R.color.text_primary))

        val msg = errorMessage
        if (msg != null) {
            subStatusText.text = msg
            subStatusText.setTextColor(getColor(R.color.error))
        } else {
            subStatusText.text = buildSubStatus(active, blinking)
            subStatusText.setTextColor(getColor(R.color.text_secondary))
        }

        onTint.animate().cancel()
        onTint.animate().alpha(if (active) 0.55f else 0f).setDuration(260L).start()

        updatingUi = true
        for ((mode, view) in blinkChips) {
            view.isSelected = torch.blinkMode == mode
        }

        if (torch.supportsBrightness) {
            brightnessSeek.visibility = View.VISIBLE
            brightnessUnsupported.visibility = View.GONE
            brightnessSeek.max = (torch.maxStrength - 1).coerceAtLeast(0)
            brightnessSeek.progress = (torch.strengthLevel - 1).coerceAtLeast(0)
            brightnessSeek.isEnabled = torch.hasFlash
            brightnessValue.text = if (torch.strengthLevel >= torch.maxStrength) {
                getString(R.string.brightness_value_max, torch.strengthLevel, torch.maxStrength)
            } else {
                getString(R.string.brightness_value_format, torch.strengthLevel, torch.maxStrength)
            }
        } else {
            brightnessSeek.visibility = View.GONE
            brightnessUnsupported.visibility = View.VISIBLE
            brightnessValue.text = getString(R.string.brightness_unsupported_short)
        }
        updatingUi = false
    }

    private fun buildSubStatus(active: Boolean, blinking: Boolean): String {
        if (!torch.hasFlash) return getString(R.string.msg_no_flash)
        if (!active) return getString(R.string.sub_off)
        if (blinking) {
            return when (torch.blinkMode) {
                TorchController.BlinkMode.SLOW -> getString(R.string.sub_blink_slow)
                TorchController.BlinkMode.NORMAL -> getString(R.string.sub_blink_normal)
                TorchController.BlinkMode.FAST -> getString(R.string.sub_blink_fast)
                TorchController.BlinkMode.SOS -> getString(R.string.sub_blink_sos)
                else -> ""
            }
        }
        return if (torch.supportsBrightness) {
            if (torch.strengthLevel >= torch.maxStrength) {
                getString(R.string.sub_on_max, torch.strengthLevel, torch.maxStrength)
            } else {
                getString(R.string.sub_on_brightness, torch.strengthLevel, torch.maxStrength)
            }
        } else {
            getString(R.string.sub_on)
        }
    }
}
