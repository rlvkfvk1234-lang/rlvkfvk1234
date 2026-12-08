package com.kimwansu.jangginorogada;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.ConsumeResponseListener;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * '장기 노(로)가다' 앱 본체.
 * assets/index.html 게임을 WebView 로 띄우고, 광고(AdMob), 달 충전(Google Play 인앱결제),
 * 한국어 음성 안내(TTS)를 JavaScript 브리지(AndroidAds / AndroidBilling / AndroidTTS)로 연결한다.
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "JanggiApp";

    /** AdMob 전면 광고 단위 ID */
    private static final String INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-8350312636758479/5169217450";
    /** 광고 로드 실패 후 재시도 간격 (ms) */
    private static final long RETRY_DELAY_MS = 20_000L;
    /** 결제 서비스 연결 대기 한도 (ms) */
    private static final long BILLING_CONNECT_TIMEOUT_MS = 15_000L;

    private WebView webView;

    // ---- 음성 (한국어 TTS) ----
    private TextToSpeech tts;
    /** TTS 엔진 초기화가 끝났는지. 초기화 전에 들어온 발화 요청은 버린다. */
    private volatile boolean ttsReady = false;

    // ---- 광고 ----
    private InterstitialAd interstitialAd;
    private boolean loadingAd = false;

    // ---- 결제 ----
    private BillingClient billingClient;
    private boolean billingConnecting = false;
    private String pendingSku = null;
    private final Map<String, ProductDetails> productCache = new HashMap<>();

    private final Handler handler = new Handler(Looper.getMainLooper());

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF261A11); // 게임 배경과 같은 어두운 나무색 (흰 화면 깜빡임 방지)
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        // 게임(HTML)에서 window.AndroidAds.showInterstitial() /
        // window.AndroidBilling.purchase(sku) / window.AndroidTTS.speak(text, pitch, rate) 로 호출한다.
        webView.addJavascriptInterface(new AndroidAds(this), "AndroidAds");
        webView.addJavascriptInterface(new AndroidBilling(this), "AndroidBilling");
        webView.addJavascriptInterface(new AndroidTTS(this), "AndroidTTS");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        // 한국어 TTS 엔진 초기화 (WebView 의 speechSynthesis 는 안드로이드에서 동작하지 않아 네이티브 TTS 로 읽어 준다)
        initTts();
        // AdMob 초기화 후 첫 전면 광고를 미리 받아 둔다.
        MobileAds.initialize(this, initializationStatus -> loadInterstitial());
        // 인앱결제 클라이언트 연결 (첫 구매 때 기다리지 않도록 미리 붙여 둔다)
        initBilling();
    }

    // ------------------------------------------------------------------
    // 음성 (한국어 TTS) — 게임의 "영~~ 차!! 장군!!", 초읽기 카운트다운
    // ------------------------------------------------------------------

    /** 네이티브 TTS 엔진을 초기화하고 한국어 음성을 설정한다. */
    private void initTts() {
        if (tts != null) return;
        tts = new TextToSpeech(getApplicationContext(), status -> {
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "TTS 초기화 실패: " + status);
                return;
            }
            int lang = tts.setLanguage(Locale.KOREAN);
            if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                // 기기에 한국어 음성 데이터가 없으면 발화는 되지 않지만 앱은 그대로 동작해야 한다.
                Log.w(TAG, "한국어 TTS 음성 데이터 없음: " + lang);
            }
            ttsReady = true;
            Log.i(TAG, "TTS 준비됨 (한국어)");
        });
    }

    /** UI 스레드에서 실제 발화. pitch/rate 는 TTS 엔진이 받는 범위로 잘라 넣는다. */
    private void speakNow(String text, float pitch, float rate) {
        if (text == null || text.trim().isEmpty()) return;
        if (tts == null || !ttsReady) {
            Log.w(TAG, "TTS 준비 전이라 발화를 건너뜀: " + text);
            return;
        }
        try {
            tts.setPitch(Math.max(0.25f, Math.min(2.0f, pitch)));
            tts.setSpeechRate(Math.max(0.3f, Math.min(2.0f, rate)));
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jg_tts_" + System.currentTimeMillis());
        } catch (Exception e) {
            Log.w(TAG, "TTS 발화 실패: " + e.getMessage());
        }
    }

    /** 게임(JavaScript)에서 호출하는 음성 다리. */
    public static class AndroidTTS {
        private final MainActivity activity;

        AndroidTTS(MainActivity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void speak(final String text, final float pitch, final float rate) {
            activity.runOnUiThread(() -> activity.speakNow(text, pitch, rate));
        }
    }

    // ------------------------------------------------------------------
    // 광고 (AdMob 전면)
    // ------------------------------------------------------------------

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
                            Log.w(TAG, "전면 광고 로드 실패: " + adError.getMessage());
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
                notifyWeb("onAdShown");
            }

            @Override
            public void onAdDismissedFullScreenContent() {
                interstitialAd = null;
                resumeWebContent();
                notifyWeb("onAdClosed");
                handler.postDelayed(() -> notifyWeb("onAdClosed"), 400);
                loadInterstitial();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                interstitialAd = null;
                resumeWebContent();
                notifyWeb("onAdClosed");
                handler.postDelayed(() -> notifyWeb("onAdClosed"), 400);
                loadInterstitial();
            }
        });
    }

    /** 광고가 닫힌 뒤 WebView 를 다시 살린다 (일부 기기에서 광고 후 화면이 멈춘 채 남는 문제 방지). */
    private void resumeWebContent() {
        if (webView == null) return;
        try {
            webView.onResume();
            webView.resumeTimers();
        } catch (Exception ignored) {
        }
    }

    /** 게임(JavaScript)에서 호출하는 광고 다리. JS 브리지는 public 클래스·public 메서드만 호출된다. */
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
                try {
                    ad.show(activity);
                } catch (Exception e) {
                    activity.interstitialAd = null;
                    activity.notifyWeb("onAdClosed");
                    activity.loadInterstitial();
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // 인앱결제 (Google Play Billing) — 달 충전
    // ------------------------------------------------------------------

    private void initBilling() {
        if (billingClient != null) return;
        billingClient = BillingClient.newBuilder(getApplicationContext())
                .setListener(new PurchasesUpdatedListener() {
                    @Override
                    public void onPurchasesUpdated(@NonNull BillingResult billingResult, List<Purchase> purchases) {
                        handlePurchasesUpdated(billingResult, purchases);
                    }
                })
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .build();
        connectBilling();
    }

    private void connectBilling() {
        if (billingClient == null || billingConnecting || billingClient.isReady()) return;
        billingConnecting = true;
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
                billingConnecting = false;
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    Log.i(TAG, "결제 서비스 연결됨");
                    consumeLeftovers();
                    String sku = pendingSku;
                    pendingSku = null;
                    if (sku != null) queryAndLaunch(sku);
                } else {
                    Log.w(TAG, "결제 서비스 연결 실패: " + billingResult.getResponseCode());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                billingConnecting = false;
                Log.w(TAG, "결제 서비스 연결 끊김");
            }
        });
    }

    /** 구매 요청. 연결이 아직 안 됐으면 붙은 뒤에 이어서 진행한다. */
    private void startPurchase(String sku) {
        if (sku == null || sku.trim().isEmpty()) {
            callBillingError("상품 정보가 없습니다.");
            return;
        }
        if (billingClient == null) initBilling();
        if (billingClient.isReady()) {
            queryAndLaunch(sku);
            return;
        }
        pendingSku = sku;
        connectBilling();
        // 연결이 오래 걸리면 게임이 계속 기다리지 않도록 알려 준다(연결되면 pendingSku 로 다시 진행).
        handler.postDelayed(() -> {
            if (pendingSku != null && !billingClient.isReady()) {
                pendingSku = null;
                callBillingError("결제 서비스에 연결하지 못했습니다. 잠시 후 다시 시도해 주세요.");
            }
        }, BILLING_CONNECT_TIMEOUT_MS);
    }

    /** 상품 정보를 (캐시에 없으면) 조회한 뒤 결제 창을 띄운다. */
    private void queryAndLaunch(String sku) {
        ProductDetails cached = productCache.get(sku);
        if (cached != null) {
            launchFlow(cached);
            return;
        }
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(sku)
                                .setProductType(BillingClient.ProductType.INAPP)
                                .build()))
                .build();
        billingClient.queryProductDetailsAsync(params, (billingResult, productDetailsList) -> {
            if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK
                    || productDetailsList == null || productDetailsList.isEmpty()) {
                Log.w(TAG, "상품 조회 실패: " + sku + " / " + billingResult.getResponseCode());
                callBillingError("상품을 찾을 수 없습니다 (" + sku + ")");
                return;
            }
            ProductDetails details = productDetailsList.get(0);
            productCache.put(sku, details);
            launchFlow(details);
        });
    }

    private void launchFlow(ProductDetails details) {
        List<BillingFlowParams.ProductDetailsParams> list = new ArrayList<>();
        list.add(BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .build());
        BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(list)
                .build();
        BillingResult result = billingClient.launchBillingFlow(this, flowParams);
        if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "결제 창 열기 실패: " + result.getResponseCode());
            callBillingError("결제 창을 열 수 없습니다 (" + result.getResponseCode() + ")");
        }
    }

    private void handlePurchasesUpdated(BillingResult billingResult, List<Purchase> purchases) {
        int code = billingResult.getResponseCode();
        if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase purchase : purchases) handlePurchase(purchase);
        } else if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
            callBillingError("결제가 취소되었습니다.");
        } else {
            String msg = billingResult.getDebugMessage() == null ? "" : billingResult.getDebugMessage();
            Log.w(TAG, "결제 오류: " + code + " " + msg);
            callBillingError("결제 오류 (" + code + ") " + msg);
        }
    }

    /** 결제 완료 → 소비(consume) → 게임에 지급 알림(window.onBillingSuccess). */
    private void handlePurchase(Purchase purchase) {
        if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED) {
            // 보류(PENDING) 결제: 승인되면 다시 콜백이 온다.
            callBillingError("결제가 보류 중입니다. 승인되면 자동으로 반영됩니다.");
            return;
        }
        final String sku = purchase.getProducts().isEmpty() ? "" : purchase.getProducts().get(0);
        ConsumeParams consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.getPurchaseToken())
                .build();
        billingClient.consumeAsync(consumeParams, new ConsumeResponseListener() {
            @Override
            public void onConsumeResponse(@NonNull BillingResult billingResult, @NonNull String purchaseToken) {
                if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                    // 소비에 실패해도 결제는 이미 끝났으니 지급은 하고, 남은 구매는 다음 실행 때 정리한다.
                    Log.w(TAG, "소비 실패: " + billingResult.getResponseCode());
                }
                callJs("onBillingSuccess", JSONObject.quote(sku));
            }
        });
    }

    /** 이전 실행에서 소비되지 않고 남은 구매를 조용히 정리한다(같은 상품 재구매가 막히지 않도록). */
    private void consumeLeftovers() {
        if (billingClient == null || !billingClient.isReady()) return;
        billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                (billingResult, purchases) -> {
                    if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK || purchases == null) return;
                    for (Purchase purchase : purchases) {
                        if (purchase.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
                        billingClient.consumeAsync(
                                ConsumeParams.newBuilder().setPurchaseToken(purchase.getPurchaseToken()).build(),
                                (r, token) -> {
                                });
                    }
                });
    }

    /** 게임(JavaScript)에서 호출하는 결제 다리. */
    public static class AndroidBilling {
        private final MainActivity activity;

        AndroidBilling(MainActivity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void purchase(String sku) {
            activity.runOnUiThread(() -> activity.startPurchase(sku));
        }
    }

    // ------------------------------------------------------------------
    // WebView ↔ JavaScript
    // ------------------------------------------------------------------

    private void callBillingError(String message) {
        callJs("onBillingError", JSONObject.quote(message == null ? "" : message));
    }

    /** window.<함수명>(<인자>) 을 호출한다. 게임에 그 함수가 없으면 아무 일도 하지 않는다. */
    private void callJs(final String functionName, final String jsonArg) {
        if (webView == null) return;
        final String script = "(function(){try{if(window." + functionName + "){window."
                + functionName + "(" + jsonArg + ");}}catch(e){}})();";
        webView.post(() -> {
            if (webView == null) return;
            webView.evaluateJavascript(script, null);
        });
    }

    /** 인자 없는 window.<함수명>() 호출. */
    private void notifyWeb(final String functionName) {
        if (webView == null) return;
        webView.post(() -> {
            if (webView == null) return;
            webView.evaluateJavascript(
                    "(window." + functionName + " && window." + functionName + "());", null);
        });
    }

    // ------------------------------------------------------------------
    // 생명주기 / 뒤로가기
    // ------------------------------------------------------------------

    @Override
    protected void onResume() {
        super.onResume();
        resumeWebContent();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
            ttsReady = false;
        }
        if (billingClient != null) {
            try {
                billingClient.endConnection();
            } catch (Exception ignored) {
            }
            billingClient = null;
        }
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidAds");
            webView.removeJavascriptInterface("AndroidBilling");
            webView.removeJavascriptInterface("AndroidTTS");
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
