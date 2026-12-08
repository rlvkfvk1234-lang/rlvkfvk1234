# 장기 노(로)가다 — Android

`janggi-android` 브랜치입니다. `main`(돌성구)은 그대로 두고, 이 브랜치 루트에 '장기 노(로)가다' 안드로이드 프로젝트를 올려 빌드합니다.

- 패키지: `com.kimwansu.jangginorogada`
- 버전: versionCode `4` / versionName `1.0.3`
- minSdk 24 / targetSdk 36 / compileSdk 36
- 광고: AdMob 전면 광고 (`AndroidAds.showInterstitial()`, 앱 ID `ca-app-pub-8350312636758479~1070190349`, 단위 `.../5169217450` (돌성구와 분리된 전용 AdMob 앱))
- 결제: Google Play 인앱결제 (`AndroidBilling.purchase(sku)`, `janggi_moon_50/100/300/500/1000`, 소비 후 `window.onBillingSuccess(sku)`)
- 음성: 네이티브 한국어 TTS (`AndroidTTS.speak(text, pitch, rate)`, `android.speech.tts.TextToSpeech` + `Locale.KOREAN`). WebView 의 `speechSynthesis` 가 안드로이드에서 무음이라 네이티브로 읽는다. Android 11+ TTS 엔진 탐색을 위해 매니페스트에 `<queries>` `TTS_SERVICE` 선언.
- 효과음: Web Audio 로 합성한다. 앱 입장음 `playEnterApp()` ("뜨르르른~" 5음 아르페지오 D4·E4·G4·A4·D5, 첫 터치에서 1회) 와 대국실 입장 한옥 나무 미닫이문 `playSlidingDoor()` ("드르르륵- 탁!", 레일 마찰 노이즈 + 문설주 타격).
- 게임 원본: `app/src/main/assets/index.html` — `mini-apps/janggi/index.html`을 그대로 복사

## 빌드

`main`의 `Build AAB` 워크플로(`.github/workflows/main.yml`)를 이 브랜치 ref로 수동 실행합니다.
(워크플로 파일은 `main` 것을 그대로 쓰고, 이 브랜치 루트가 곧 앱 프로젝트이므로 `gradle bundleRelease assembleDebug` 가 이 앱을 빌드합니다.)

```
gh workflow run main.yml -R rlvkfvk1234-lang/rlvkfvk1234 --ref janggi-android
```

로컬 빌드:

```
gradle bundleRelease assembleDebug assembleRelease
```

## 서명

업로드용 AAB는 빌드 산출물을 업로드 키스토어(`CN=Kim Wansu`, alias `dolseonggu`)로 `jarsigner` 서명해 만듭니다.
