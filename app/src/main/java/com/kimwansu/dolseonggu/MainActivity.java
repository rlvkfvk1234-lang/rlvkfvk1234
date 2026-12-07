package com.kimwansu.dolseonggu;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

public class MainActivity extends AppCompatActivity {
    /** AdMob 전면 광고 단위 ID */
    private static final String INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-8350312636758479/4975159228";
    /** 광고 로드 실패 후 재시도 간격 (ms) */
    private static final long RETRY_DELAY_MS = 20_000L;

    private WebView webView;
    private InterstitialAd interstitialAd;
    private boolean loadingAd = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        webView.setWebViewClient(new WebViewClient());
        // 게임(HTML)에서 window.AndroidAds.showInterstitial() 로 전면 광고를 요청한다.
        webView.addJavascriptInterface(new AndroidAds(this), "AndroidAds");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        // AdMob 초기화 후 첫 전면 광고를 미리 받아 둔다.
        MobileAds.initialize(this, initializationStatus -> loadInterstitial());
    }

    /** 전면 광고 미리 로드. 이미 받아 둔 광고가 있거나 로딩 중이면 아무 것도 하지 않는다. */
    private void loadInterstitial() {
        runOnUiThread(() -> {
            if (interstitialAd != null || loadingAd) return;
            loadingAd = true;
            InterstitialAd.load(this, INTERSTITIAL_AD_UNIT_ID, new AdRequest.Builder().build(),
                    new InterstitialAdLoadCallback() {
                        @Override
                        public void onAdLoaded(@NonNull InterstitialAd ad) {
                            loadingAd = false;
                            interstitialAd = ad;
                            attachCallback(ad);
                        }

                        @Override
                        public void onAdFailedToLoad(@NonNull LoadAdError adError) {
                            loadingAd = false;
                            interstitialAd = null;
                            // 네트워크가 잠깐 끊긴 경우 등을 위해 조금 뒤 다시 시도한다.
                            handler.postDelayed(MainActivity.this::loadInterstitial, RETRY_DELAY_MS);
                        }
                    });
        });
    }

    private void attachCallback(final InterstitialAd ad) {
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdShowedFullScreenContent() {
                // 광고가 실제로 떴음을 게임 쪽에 알려 안전 타임아웃을 멈추게 한다.
                notifyWeb("onAdShown");
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                interstitialAd = null;
                notifyWeb("onAdClosed");
                loadInterstitial();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                interstitialAd = null;
                notifyWeb("onAdClosed");
                loadInterstitial();
            }
        });
    }

    /** 게임(JavaScript)에서 호출하는 다리. JS 브리지는 public 클래스·public 메서드만 안전하게 호출된다. */
    public static class AndroidAds {
        private final MainActivity activity;

        AndroidAds(MainActivity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void showInterstitial() {
            activity.runOnUiThread(() -> {
                InterstitialAd ad = activity.interstitialAd;
                if (ad == null) {
                    // 아직 광고가 준비되지 않았으면 게임이 멈추지 않도록 바로 닫힘 콜백을 주고 다시 로드한다.
                    activity.notifyWeb("onAdClosed");
                    activity.loadInterstitial();
                    return;
                }
                ad.show(activity);
            });
        }
    }

    /** index.html 안의 window.<functionName>() 을 호출한다. */
    private void notifyWeb(final String functionName) {
        if (webView == null) return;
        webView.post(() -> {
            if (webView == null) return;
            webView.evaluateJavascript(
                    "(window." + functionName + " && window." + functionName + "());", null);
        });
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidAds");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
