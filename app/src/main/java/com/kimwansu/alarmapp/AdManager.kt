package com.kimwansu.alarmapp

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * 전면 광고 한 개를 미리 받아 두고, 오직 "알람 끄기"를 눌렀을 때만 보여 준다.
 * (스누즈·앱 열기에서는 절대 광고를 보여 주지 않는다.)
 * 광고가 없거나 실패·오프라인이면 알람 화면을 바로 닫는다 — 광고가 알람 끄기를 막지 않는다.
 */
object AdManager {
    private const val TAG = "AdManager"
    private var interstitial: InterstitialAd? = null
    private var loading = false

    /** 앱이 열렸을 때 · 울림 화면이 열렸을 때 미리 받아 둔다. */
    fun preload(context: Context) {
        if (interstitial != null || loading) return
        loading = true
        val appContext = context.applicationContext
        try {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                appContext,
                appContext.getString(R.string.admob_interstitial_id),
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        loading = false
                        interstitial = ad
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        loading = false
                        interstitial = null
                        Log.w(TAG, "ad load failed: " + adError.message)
                    }
                }
            )
        } catch (e: Exception) {
            loading = false
            Log.w(TAG, "ad load exception", e)
        }
    }

    /** 준비된 전면 광고를 보여 주고, 닫히거나 실패하면 정확히 한 번 onFinished 를 부른다. */
    fun showIfReady(activity: Activity, onFinished: () -> Unit) {
        val ad = interstitial
        interstitial = null
        if (ad == null) {
            preload(activity)
            onFinished()
            return
        }
        var done = false
        val finishOnce = {
            if (!done) {
                done = true
                preload(activity)
                onFinished()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                finishOnce()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "ad show failed: " + adError.message)
                finishOnce()
            }
        }
        try {
            ad.show(activity)
        } catch (e: Exception) {
            Log.w(TAG, "ad show exception", e)
            finishOnce()
        }
    }
}
