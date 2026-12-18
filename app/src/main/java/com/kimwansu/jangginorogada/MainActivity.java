package com.kimwansu.jangginorogada;

import android.annotation.SuppressLint;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * '장기 노(로)가다' 앱 본체.
 * assets/index.html 게임을 WebView 로 띄우고, 광고(AdMob), 달 충전(Google Play 인앱결제),
 * 한국어 음성 안내(TTS), 효과음(SoundPool·AudioTrack)을 JavaScript 브리지
 * (AndroidAds / AndroidBilling / AndroidTTS / AndroidAudio)로 연결한다.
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

    // ---- 효과음 (네이티브 AudioTrack) ----
    /** 앱 입장음("뜨르르른~")을 이미 재생했는지. 앱이 뜰 때 한 번만 울리게 하는 잠금. */
    private volatile boolean enterSoundPlayed = false;
    /** 효과음 합성 샘플레이트 (16비트 모노 PCM) */
    private static final int SAMPLE_RATE = 44_100;

    // ---- 착수음 (네이티브 SoundPool — 실제 녹음 원목 소리) ----
    /** res/raw 의 실제 녹음 MP3 를 미리 올려 두고 지연 없이 재생하는 플레이어. */
    private SoundPool soundPool;
    private int sfxSlideId;     // 졸(S) · 사(G) · 왕(K) — 나무판 위를 스윽~ 톡
    private int sfxChariotId;   // 차(R) · 포(P) — 단단하고 묵직한 원목 보드 타격
    private int sfxElephantId;  // 상(E) — 가장 묵직한 원목 "쿵!"
    private int sfxHorseId;     // 마(H) — 묵직한 나무 보드 타격
    private int sfxBombId;      // 장군 · 멍군 — 손이 판을 내리치는 강타
    /**
     * 성우 음성 19종 — 종류 이름("check", "cnt7" …) → SoundPool 사운드 id.
     * 표로 관리해서 음성이 늘어도 재생 코드를 고칠 필요가 없다.
     */
    private final Map<String, Integer> voiceMap = new HashMap<>();
    /** 로드가 끝난 사운드 id. 로드 전에 play() 를 불러도 조용히 넘어가도록 확인한다. */
    private final Set<Integer> loadedSfxIds = Collections.synchronizedSet(new HashSet<>());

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
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // 화면이 다 뜨면 네이티브에서 직접 "뜨르르른~" 입장음을 한 번 울린다.
                // (터치가 없어도, WebView 오디오가 막혀 있어도 무조건 소리가 나도록 하는 안전장치)
                playEnterSoundOnce();
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        // 게임(HTML)에서 window.AndroidAds.showInterstitial() /
        // window.AndroidBilling.purchase(sku) / window.AndroidTTS.speak(text, pitch, rate) /
        // window.AndroidAudio.playEnter() · playSlidingDoor() 로 호출한다.
        webView.addJavascriptInterface(new AndroidAds(this), "AndroidAds");
        webView.addJavascriptInterface(new AndroidBilling(this), "AndroidBilling");
        webView.addJavascriptInterface(new AndroidTTS(this), "AndroidTTS");
        webView.addJavascriptInterface(new AndroidAudio(this), "AndroidAudio");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        // 한국어 TTS 엔진 초기화 (WebView 의 speechSynthesis 는 안드로이드에서 동작하지 않아 네이티브 TTS 로 읽어 준다)
        initTts();
        // 착수음(실제 녹음 원목 MP3) 플레이어 초기화 — 첫 수부터 바로 울리도록 미리 로드한다.
        initSoundPool();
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
            // 기본 보이스는 여성 음성이라 pitch 를 내려도 톤이 뭉개지기만 했다.
            // 한국어 남성 보이스가 기기에 있으면 그것으로 바꿔 "굵은 남자 목소리"를 낸다.
            applyKoreanMaleVoice();
            ttsReady = true;
            Log.i(TAG, "TTS 준비됨 (한국어)");
        });
    }

    /**
     * 설치된 TTS 엔진의 한국어 보이스 중 남성 음성을 골라 설정한다.
     * 구글 TTS 는 남성 이름에 ism / kod 를 붙이고(ko-kr-x-ism-*, ko-kr-x-kod-*),
     * 삼성·기타 엔진은 이름이나 특징(feature)에 male / man / kor-m 을 넣는다.
     * 없으면 아무 것도 하지 않고 기본 한국어 보이스를 그대로 쓴다.
     */
    private void applyKoreanMaleVoice() {
        if (tts == null) return;
        try {
            Set<Voice> voices = tts.getVoices();
            if (voices == null || voices.isEmpty()) {
                Log.w(TAG, "TTS 보이스 목록 없음 — 기본 보이스 유지");
                return;
            }
            Voice best = null;
            int bestScore = 0;
            for (Voice v : voices) {
                if (v == null || v.getLocale() == null) continue;
                if (!"ko".equals(v.getLocale().getLanguage())) continue;
                String name = v.getName() == null ? "" : v.getName().toLowerCase(Locale.ROOT);
                Set<String> feats = v.getFeatures();
                String feat = feats == null ? "" : feats.toString().toLowerCase(Locale.ROOT);
                // "female" 안에도 "male" 이 들어 있으니 먼저 걸러 낸다.
                boolean female = name.contains("female") || feat.contains("female");
                boolean male = !female && (name.contains("ism") || name.contains("kod")
                        || name.contains("male") || name.contains("man") || name.contains("kor-m")
                        || feat.contains("male"));
                if (!male) continue;
                int score = 10;
                if (feat.contains("notinstalled")) score -= 6; // 음성 데이터 미설치 → 재생 실패 위험
                if (name.contains("network")) score -= 1;      // 통신 필요 → 로컬 음성을 먼저
                if (name.contains("ism") || name.contains("kod")) score += 2;
                if (score > bestScore) {
                    bestScore = score;
                    best = v;
                }
            }
            if (best != null) {
                int res = tts.setVoice(best);
                Log.i(TAG, "TTS 한국어 남성 보이스 적용: " + best.getName() + " (result=" + res + ")");
            } else {
                Log.w(TAG, "한국어 남성 보이스 없음 — 기본 보이스 유지");
            }
        } catch (Exception e) {
            Log.w(TAG, "남성 보이스 선택 실패: " + e.getMessage());
        }
    }

    /** UI 스레드에서 실제 발화. pitch/rate 는 TTS 엔진이 받는 범위로 잘라 넣는다. */
    private void speakNow(String text, float pitch, float rate) {
        if (text == null || text.trim().isEmpty()) return;
        if (tts == null || !ttsReady) {
            Log.w(TAG, "TTS 준비 전이라 발화를 건너뜀: " + text);
            return;
        }
        try {
            // 0.25 미만 / 2.0 초과는 삼성·구글 TTS 엔진이 아예 무음으로 처리하는 경우가 있어
            // 1.0.4 에서 검증된 안전 범위로 잘라 넣는다.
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
    // 효과음 (네이티브 AudioTrack) — 앱 입장 "뜨르르른~" / 대국실 미닫이문 "드르르륵- 탁!"
    // WebView 의 Web Audio 는 기기·설정에 따라 소리가 안 나는 경우가 있어서
    // AudioTrack 으로 파형을 직접 합성해 재생한다.
    // ------------------------------------------------------------------

    /** 앱 입장음은 앱이 뜰 때 한 번만. JS 가 다시 불러도 이미 울렸으면 무시한다. */
    void playEnterSoundOnce() {
        synchronized (this) {
            if (enterSoundPlayed) return;
            enterSoundPlayed = true;
        }
        playPcm(synthEnterSound());
    }

    void playEnterSound() {
        playPcm(synthEnterSound());
    }

    void playSlidingDoorSound() {
        playPcm(synthSlidingDoor());
    }

    /**
     * 착수음 플레이어 준비. res/raw 의 실제 녹음 원목 MP3 5개를 미리 로드해 둔다.
     * USAGE_MEDIA / CONTENT_TYPE_SONIFICATION 으로 두어 게임 부스터·사운드 어시스턴트가
     * 효과음을 무음 처리하는 경우를 피하고, 기기 미디어 볼륨을 그대로 따른다.
     */
    private void initSoundPool() {
        if (soundPool != null) return;
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(12)
                    .setAudioAttributes(attrs)
                    .build();
            soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
                if (status == 0) {
                    loadedSfxIds.add(sampleId);
                } else {
                    Log.w(TAG, "효과음 로드 실패: id=" + sampleId + ", status=" + status);
                }
            });
            sfxSlideId = soundPool.load(this, R.raw.sfx_slide, 1);
            sfxChariotId = soundPool.load(this, R.raw.sfx_chariot, 1);
            sfxElephantId = soundPool.load(this, R.raw.sfx_elephant, 1);
            sfxHorseId = soundPool.load(this, R.raw.sfx_horse, 1);
            sfxBombId = soundPool.load(this, R.raw.sfx_bomb, 1);
            // 성우 음성 19종 (장군 · 멍군 · 한 수 쉼 · 이동 불가 · 외통승 · 외통패
            //                  + 시간안내 3종 + 초읽기 10~1초) — TTS 대신 실제 녹음 MP3
            voiceMap.clear();
            loadVoice("check", R.raw.sfx_voice_check);
            loadVoice("meong", R.raw.sfx_voice_meong);
            loadVoice("pass", R.raw.sfx_voice_pass);
            loadVoice("invalid", R.raw.sfx_voice_invalid);
            loadVoice("win", R.raw.sfx_voice_win);
            loadVoice("lose", R.raw.sfx_voice_lose);
            loadVoice("time2m", R.raw.sfx_time_2m);
            loadVoice("time1m", R.raw.sfx_time_1m);
            loadVoice("time30s", R.raw.sfx_time_30s);
            for (int n = 1; n <= 10; n++) {
                int resId = VOICE_COUNT_RES[n - 1];
                loadVoice("cnt" + n, resId);
            }
            Log.i(TAG, "착수음 SoundPool 준비: slide=" + sfxSlideId + " chariot=" + sfxChariotId
                    + " elephant=" + sfxElephantId + " horse=" + sfxHorseId + " bomb=" + sfxBombId);
            Log.i(TAG, "성우 음성 SoundPool 준비 " + voiceMap.size() + "종: " + voiceMap);
        } catch (Throwable t) {
            Log.w(TAG, "착수음 SoundPool 초기화 실패: " + t.getMessage());
            soundPool = null;
        }
    }

    /** 초읽기 10~1초("하나"~"열") 음성 리소스. 인덱스 0 이 cnt1. */
    private static final int[] VOICE_COUNT_RES = {
            R.raw.sfx_cnt_1, R.raw.sfx_cnt_2, R.raw.sfx_cnt_3, R.raw.sfx_cnt_4, R.raw.sfx_cnt_5,
            R.raw.sfx_cnt_6, R.raw.sfx_cnt_7, R.raw.sfx_cnt_8, R.raw.sfx_cnt_9, R.raw.sfx_cnt_10
    };

    /** 음성 이름 → 사운드 id 를 표에 올린다. 실제 디코딩은 SoundPool 이 비동기로 끝낸다. */
    private void loadVoice(String key, int resId) {
        if (soundPool == null) return;
        int id = soundPool.load(this, resId, 1);
        voiceMap.put(key, id);
    }

    /**
     * SoundPool 효과음 하나를 재생한다.
     * rate 가 1 보다 작으면 낮고 느리게(더 묵직하게) 들린다.
     */
    private void playSfx(int soundId, int priority, float rate) {
        SoundPool pool = soundPool;
        if (pool == null || soundId == 0) return;
        if (!loadedSfxIds.contains(soundId)) {
            // 아직 디코딩이 끝나지 않은 사운드 — play() 가 0 을 돌려주고 조용히 지나가므로 건너뛴다.
            Log.d(TAG, "효과음 로드 전 재생 요청 무시: id=" + soundId);
            return;
        }
        try {
            if (pool.play(soundId, 1.0f, 1.0f, priority, 0, rate) == 0) {
                Log.d(TAG, "효과음 stream 없음: id=" + soundId);
            }
        } catch (Throwable t) {
            Log.w(TAG, "효과음 재생 실패: " + t.getMessage());
        }
    }

    /** 기물을 판에 놓는 소리. pieceType 은 S 졸·병 / G 사 / K 왕 / E 상 / H 마 / R 차 / P 포. */
    void playClackSound(String pieceType) {
        String pt = (pieceType == null || pieceType.trim().isEmpty())
                ? "R" : pieceType.trim().toUpperCase(Locale.ROOT);
        switch (pt) {
            case "S": // 졸·병
            case "G": // 사
            case "K": // 왕
                playSfx(sfxSlideId, 1, 1.0f);
                break;
            case "E": // 상 — 가장 묵직한 원목 "쿵!"
                playSfx(sfxElephantId, 1, 0.88f);
                break;
            case "H": // 마 — 묵직한 나무 보드 타격
                playSfx(sfxHorseId, 1, 0.95f);
                break;
            case "R": // 차
            case "P": // 포
            default:  // 그 밖의 값도 차·포 소리로
                playSfx(sfxChariotId, 1, 0.95f);
                break;
        }
    }

    /** 장군·멍군처럼 손이 판을 내리치는 순간의 묵직한 강타음. 0.85배속으로 더 무겁게. */
    void playBombSound() {
        playSfx(sfxBombId, 2, 0.85f);
    }

    /**
     * 성우 녹음 음성 재생. kind 는 check(장군) / meong(멍군) / pass(한 수 쉼) / invalid(이동 불가)
     * / win(외통승) / lose(외통패) / time2m·time1m·time30s(시간 안내) / cnt1~cnt10(초읽기).
     * 기기 TTS 대신 res/raw 의 실제 성우 MP3 를 그대로 재생한다.
     */
    void playVoiceSound(String kind) {
        String k = (kind == null) ? "" : kind.trim().toLowerCase(Locale.ROOT);
        Integer id = voiceMap.get(k);
        if (id == null || id == 0) {
            Log.w(TAG, "알 수 없는 음성 종류: \"" + k + "\"");
            return;
        }
        playSfx(id, 3, 1.0f);
    }

    /**
     * 16비트 모노 PCM 을 AudioTrack(USAGE_MEDIA / CONTENT_TYPE_MUSIC) 으로 재생한다.
     * 삼성 게임 부스터·사운드 어시스턴트 등이 USAGE_GAME 을 무음 처리하는 경우가 있어
     * 가장 호환성이 높은 미디어 속성 + MODE_STREAM(재생 먼저, 스트리밍 write)으로 낸다.
     */
    private void playPcm(final short[] pcm) {
        new Thread(() -> {
            AudioTrack track = null;
            try {
                int minBuf = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                int bufSize = Math.max((minBuf > 0 ? minBuf : 0) * 2, 8192);
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(bufSize)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
                if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                    Log.w(TAG, "효과음 AudioTrack 초기화 실패");
                    track.release();
                    return;
                }
                track.setVolume(1.0f);
                track.play();
                int offset = 0;
                while (offset < pcm.length) {
                    int written = track.write(pcm, offset, pcm.length - offset);
                    if (written <= 0) {
                        Log.w(TAG, "효과음 AudioTrack write 실패: " + written);
                        break;
                    }
                    offset += written;
                }
                // 재생이 끝날 때까지 기다렸다가 정리한다.
                Thread.sleep((long) (1000.0 * pcm.length / SAMPLE_RATE) + 400L);
            } catch (Exception e) {
                Log.w(TAG, "효과음 재생 실패: " + e.getMessage());
            } finally {
                if (track != null) {
                    try {
                        track.stop();
                    } catch (Exception ignored) {
                    }
                    track.release();
                }
            }
        }, "JanggiAudio").start();
    }

    /**
     * 로비 입장음 — 가야금/어쿠스틱 현악 화음 (Karplus-Strong 발현 모델, 약 1.4초).
     *
     * 전자음(삼각파·사인 오실레이터)을 전혀 쓰지 않는다. 대신 실제 현을 뜯는 물리 모델로 만든다:
     * 길이 N = SR/freq 의 딜레이 버퍼를 부드러운 저역 통과 노이즈(어택 스무딩)로 채우고,
     * 매 샘플마다 0.996 감쇠 + 인접 샘플 평균(0.5 * (cur + next))으로 돌려 넣으면
     * 배음이 서서히 어두워지며 맑고 따뜻한 현악 소리로 울린다.
     * D4 · F#4 · D5 · E5 를 0.11초 간격으로 뜯어 올린다.
     */
    private static short[] synthEnterSound() {
        final double[] notes = {293.66, 440.00, 587.33, 659.25}; // D4 F#4 D5 E5
        final float[] level = {0.95f, 0.80f, 0.72f, 0.62f};     // 낮은 줄이 조금 더 세게
        // 발현 노이즈(여기)의 배음 배분은 시드마다 달라서, 기본음이 가장 세고 배음이 1/k 로
        // 부드럽게 줄어드는 시드를 음마다 골라 고정했다(칠 때마다 음색이 달라지지 않게).
        final long[] seeds = {355L, 23L, 340L, 237L};
        final int total = (int) Math.round(SAMPLE_RATE * 1.45);
        final float[] mix = new float[total];

        for (int idx = 0; idx < notes.length; idx++) {
            final double freq = notes[idx];
            final int n = Math.max(4, (int) Math.round(SAMPLE_RATE / freq));
            final float[] delay = new float[n];
            final Random rnd = new Random(seeds[idx]);

            // 1) 딜레이 버퍼를 저역 통과 노이즈(어택 스무딩)로 채운다 — 뜯는 순간의 부드러운 배음
            float lp = 0f;
            float mean = 0f;
            for (int k = 0; k < n; k++) {
                float white = rnd.nextFloat() * 2f - 1f;
                lp += 0.40f * (white - lp);
                delay[k] = lp;
                mean += lp;
            }
            // DC 성분을 빼야 저음 웅~ 하는 덜컹임 없이 줄 소리만 남는다
            mean /= n;
            for (int k = 0; k < n; k++) {
                delay[k] -= mean;
            }

            // 2) Karplus-Strong 되먹임: 0.996 감쇠 + 인접 샘플 평균 → 맑고 따뜻한 현 울림
            final int from = (int) Math.round((0.02 + idx * 0.11) * SAMPLE_RATE);
            final int len = Math.min(total - from, (int) Math.round(SAMPLE_RATE * 1.43)); // 버퍼 끝까지 자연스럽게 울린다
            if (from < 0 || len <= 0) {
                continue;
            }
            final float[] raw = new float[len];
            float peak = 0f;
            int p = 0;
            for (int i = 0; i < len; i++) {
                final float cur = delay[p];
                final float nxt = delay[(p + 1) % n];
                delay[p] = 0.996f * 0.5f * (cur + nxt);
                p = (p + 1) % n;
                raw[i] = cur;
                final float a = Math.abs(cur);
                if (a > peak) {
                    peak = a;
                }
            }
            if (peak < 0.000001f) {
                continue;
            }

            // 3) 음마다 피크를 level 로 맞추고, 앞 2ms 페이드인 · 끝 60ms 페이드아웃으로 클릭을 없앤다
            final float gain = level[idx] / peak;
            final int fadeIn = Math.max(1, (int) Math.round(SAMPLE_RATE * 0.002));
            final int fadeOut = Math.max(1, (int) Math.round(SAMPLE_RATE * 0.060));
            for (int i = 0; i < len; i++) {
                float v = raw[i] * gain;
                if (i < fadeIn) {
                    v *= i / (float) fadeIn;
                }
                final int left = len - i;
                if (left < fadeOut) {
                    v *= left / (float) fadeOut;
                }
                mix[from + i] += v;
            }
        }
        return toPcm16(mix, 0.88f);
    }

    /**
     * 한옥 나무 미닫이문 "드르르륵- 탁!"
     * 0~0.42초: 문지방 나무 홈을 긁는 레일 마찰 노이즈(밴드패스 640→320Hz, 덜컹거림 변조)
     * 0.42초: 문설주에 닿아 멈추는 저음 타격(185→62Hz)
     */
    private static short[] synthSlidingDoor() {
        final int total = (int) (SAMPLE_RATE * 0.62);
        float[] mix = new float[total];

        // 1) 레일 마찰음
        final double slideDur = 0.44;
        final int n = (int) (SAMPLE_RATE * slideDur);
        final Random rnd = new Random(20261209L);
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        double b0 = 0, b1 = 0, b2 = 0, a1 = 0, a2 = 0;
        final int block = 128; // 128샘플마다 필터 중심주파수를 다시 계산(고정 주파수보다 자연스럽게 내려간다)
        final double q = 1.4;
        for (int i = 0; i < n; i++) {
            if (i % block == 0) {
                double fc = 640.0 - 320.0 * ((double) i / n);
                double w0 = 2.0 * Math.PI * fc / SAMPLE_RATE;
                double alpha = Math.sin(w0) / (2.0 * q);
                double a0 = 1.0 + alpha;
                b0 = alpha / a0;
                b1 = 0.0;
                b2 = -alpha / a0;
                a1 = -2.0 * Math.cos(w0) / a0;
                a2 = (1.0 - alpha) / a0;
            }
            double x = rnd.nextDouble() * 2.0 - 1.0;
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1;
            x1 = x;
            y2 = y1;
            y1 = y;
            double p = (double) i / n;
            double rattle = 0.6 + 0.4 * Math.sin(p * Math.PI * 26.0); // 문지방 홈 덜컹거림
            double env = Math.sin(Math.min(1.0, p * 4.0) * Math.PI * 0.5) * Math.pow(1.0 - p * 0.35, 1.1);
            mix[i] += (float) (y * rattle * env * 2.2);
        }

        // 2) 문설주에 닿는 "탁!"
        final double stopT = 0.42;
        final double thudDur = 0.15;
        int from = (int) Math.floor(stopT * SAMPLE_RATE);
        int to = Math.min(total, from + (int) Math.floor(thudDur * SAMPLE_RATE));
        double phase = 0;
        int prev = from;
        for (int i = from; i < to; i++) {
            double t = (i - from) / (double) SAMPLE_RATE;
            // 185Hz → 62Hz 로 떨어지는 저음
            double freq = 62.0 + (185.0 - 62.0) * Math.exp(-18.0 * t);
            phase += 2.0 * Math.PI * freq * (i - prev) / (double) SAMPLE_RATE;
            prev = i;
            double tri = (2.0 / Math.PI) * Math.asin(Math.sin(phase));
            double env = Math.exp(-16.0 * t);
            mix[i] += (float) (0.85 * env * tri);
        }

        return toPcm16(mix, 0.95f);
    }

    /** float 파형을 16비트 PCM 으로. 피크를 gain(0~1)까지 키워 "충분한 음량"으로 만든다. */
    private static short[] toPcm16(float[] mix, float gain) {
        float peak = 0f;
        for (float v : mix) {
            float a = Math.abs(v);
            if (a > peak) peak = a;
        }
        float scale = peak > 0.0001f ? (gain / peak) : 0f;
        short[] out = new short[mix.length];
        for (int i = 0; i < mix.length; i++) {
            float v = mix[i] * scale;
            if (v > 1f) v = 1f;
            if (v < -1f) v = -1f;
            out[i] = (short) Math.round(v * 32767f);
        }
        return out;
    }

    /** 게임(JavaScript)에서 호출하는 효과음 다리. */
    public static class AndroidAudio {
        private final MainActivity activity;

        AndroidAudio(MainActivity activity) {
            this.activity = activity;
        }

        /** 앱 입장음. 앱 실행 중 이미 울렸으면 무시된다. */
        @JavascriptInterface
        public void playEnter() {
            activity.playEnterSoundOnce();
        }

        /** 대국실 입장 미닫이문 소리. 부를 때마다 재생된다. */
        @JavascriptInterface
        public void playSlidingDoor() {
            activity.playSlidingDoorSound();
        }

        /** 기물 착수음. pieceType 은 S 졸·병 / G 사 / K 왕 / E 상 / H 마 / R 차 / P 포. */
        @JavascriptInterface
        public void playClack(final String pieceType) {
            activity.playClackSound(pieceType);
        }

        /** 장군·멍군 손 타격음(묵직한 '쾅!!'). */
        @JavascriptInterface
        public void playBomb() {
            activity.playBombSound();
        }

        /**
         * 성우 녹음 음성. kind 는 check(장군) / meong(멍군) / pass(한 수 쉼) / invalid(이동 불가)
         * / win(외통승) / lose(외통패) / time2m·time1m·time30s / cnt1~cnt10(초읽기).
         */
        @JavascriptInterface
        public void playVoice(final String kind) {
            activity.playVoiceSound(kind);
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

        /**
         * 전면 광고가 미리 받아져 있는지. JS 는 이 값이 false 일 때 광고 시청을 시작하지 않고
         * "잠시 후 다시" 안내만 보여 준다 (광고 없이 보상이 나가는 일을 막는다).
         */
        @JavascriptInterface
        public boolean isLoaded() {
            return activity.interstitialAd != null;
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
        // Billing Library 8.x: onProductDetailsResponse 가 List<ProductDetails> 대신
        // QueryProductDetailsResult 를 넘긴다. 상품 목록은 getProductDetailsList() 로 꺼낸다.
        billingClient.queryProductDetailsAsync(params, (billingResult, queryResult) -> {
            List<ProductDetails> productDetailsList =
                    queryResult == null ? null : queryResult.getProductDetailsList();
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
        if (soundPool != null) soundPool.autoResume();
        resumeWebContent();
    }

    @Override
    protected void onPause() {
        if (soundPool != null) soundPool.autoPause();
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (soundPool != null) {
            try {
                soundPool.release();
            } catch (Exception ignored) {
            }
            soundPool = null;
            loadedSfxIds.clear();
        }
        voiceMap.clear();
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
            webView.removeJavascriptInterface("AndroidAudio");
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
